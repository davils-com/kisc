/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.davils.kisc.testing

import com.davils.kisc.core.DiscordTransport
import com.davils.kisc.core.Limits
import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import com.davils.kisc.testing.internal.FakeDiscordServer
import com.davils.kisc.testing.internal.WireFrame
import com.davils.kisc.testing.internal.WireFraming
import com.davils.kisc.testing.internal.WireJson
import com.davils.konnect.ipc.client.IpcConnectResult
import com.davils.konnect.ipc.client.IpcConnector
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.konnect.ipc.core.connection.IpcConnection
import com.davils.konnect.testing.ipc.TestIpc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch

private const val JOIN_EVENT: String = "ACTIVITY_JOIN"
private const val SPECTATE_EVENT: String = "ACTIVITY_SPECTATE"
private const val JOIN_REQUEST_EVENT: String = "ACTIVITY_JOIN_REQUEST"

/**
 * A Discord client in memory that a presence reaches through [connector], set as its
 * [transport][com.davils.kisc.core.PresenceBuilder.transport].
 *
 * The fake speaks the Discord IPC protocol on its own, independent of the code of kisc: it greets a presence, takes
 * its activities, subscriptions and replies, answers every command and records what it received. Tests steer it:
 * they take it offline, make it refuse the handshake or the next command, stop it from answering, and let it
 * deliver interactions and pings. Each connection is served in [scope].
 *
 * Thread safe. Keep it out of production class paths.
 *
 * @param scope the scope the connections are served in.
 * @property user the user the fake is logged in as; [DEFAULT_USER] by default.
 * @property endpoint the only endpoint the fake answers at; [DEFAULT_ENDPOINT] by default.
 * @since 1.0.0
 */
@OptIn(ExperimentalAtomicApi::class)
public class FakeDiscord(
    private val scope: CoroutineScope,
    public val user: DiscordUser = DEFAULT_USER,
    public val endpoint: IpcAddress = DEFAULT_ENDPOINT,
) : DiscordTransport {
    private val online = AtomicBoolean(true)
    private val refusal = AtomicReference<DiscordError?>(null)
    private val greeting = AtomicBoolean(true)
    private val answering = AtomicBoolean(true)
    private val rejections = MutableStateFlow<List<DiscordError>>(emptyList())
    private val active = AtomicReference<FakeDiscordServer?>(null)
    private val accepted = AtomicInt(0)
    private val pongCount = AtomicInt(0)
    private val mutableActivity = MutableStateFlow<Activity?>(null)
    private val mutableUpdates = MutableStateFlow<List<Activity?>>(emptyList())
    private val mutableSubscriptions = MutableStateFlow<Set<InteractionKind>>(emptySet())
    private val mutableAccepted = MutableStateFlow<List<DiscordUserId>>(emptyList())
    private val mutableRejected = MutableStateFlow<List<DiscordUserId>>(emptyList())

    /**
     * The activity Discord shows now, or `null`.
     *
     * @since 1.0.0
     */
    public val activity: StateFlow<Activity?> = mutableActivity.asStateFlow()

    /**
     * Every activity received, in order; `null` for a clear.
     *
     * @since 1.0.0
     */
    public val updates: StateFlow<List<Activity?>> = mutableUpdates.asStateFlow()

    /**
     * The kinds of interactions a presence subscribed to.
     *
     * @since 1.0.0
     */
    public val subscriptions: StateFlow<Set<InteractionKind>> = mutableSubscriptions.asStateFlow()

    /**
     * The users a presence invited, in order.
     *
     * @since 1.0.0
     */
    public val acceptedUsers: StateFlow<List<DiscordUserId>> = mutableAccepted.asStateFlow()

    /**
     * The users a presence turned down, in order.
     *
     * @since 1.0.0
     */
    public val rejectedUsers: StateFlow<List<DiscordUserId>> = mutableRejected.asStateFlow()

    /**
     * How many connections the fake accepted.
     *
     * @since 1.0.0
     */
    public val connections: Int get() = accepted.load()

    /**
     * How many pongs the fake received.
     *
     * @since 1.0.0
     */
    public val pongs: Int get() = pongCount.load()

    /**
     * Whether a presence is connected now.
     *
     * @since 1.0.0
     */
    public val isConnected: Boolean get() = active.load() != null

    internal val isAnsweringHandshakes: Boolean get() = greeting.load()

    internal val isAnsweringCommands: Boolean get() = answering.load()

    /**
     * Ends the connection and refuses new ones, as if Discord quit.
     *
     * @since 1.0.0
     */
    public fun goOffline() {
        online.store(false)
        disconnect()
    }

    /**
     * Accepts connections again.
     *
     * @since 1.0.0
     */
    public fun goOnline() {
        online.store(true)
    }

    /**
     * Ends the current connection, if there is one.
     *
     * @since 1.0.0
     */
    public fun disconnect() {
        active.load()?.close()
    }

    /**
     * Closes every handshake from now on with [code] and [message].
     *
     * @param code the close code.
     * @param message the close message.
     * @since 1.0.0
     */
    public fun refuseHandshakes(code: Int, message: String) {
        refusal.store(DiscordError(code, message))
    }

    /**
     * Never answers a handshake from now on.
     *
     * @since 1.0.0
     */
    public fun ignoreHandshakes() {
        greeting.store(false)
    }

    /**
     * Records commands from now on but never answers them.
     *
     * @since 1.0.0
     */
    public fun ignoreCommands() {
        answering.store(false)
    }

    /**
     * Answers the next command with [error] instead of taking it.
     *
     * @param error the error.
     * @since 1.0.0
     */
    public fun rejectNextCommand(error: DiscordError) {
        rejections.update { pending -> pending + error }
    }

    /**
     * Pings the connected presence, which answers with a pong.
     *
     * @param payload the payload of the ping.
     * @since 1.0.0
     */
    public suspend fun ping(payload: String = PING_PAYLOAD) {
        active.load()?.sendRaw(WireFrame.PING, payload)
    }

    /**
     * Sends a frame of [opcode] with [payload] as it is, to test how a presence takes broken input.
     *
     * @param opcode the opcode, 0 to 4 for the opcodes of Discord.
     * @param payload the payload.
     * @since 1.0.0
     */
    public suspend fun sendRaw(opcode: Int, payload: String) {
        active.load()?.sendRaw(opcode, payload)
    }

    /**
     * Delivers an invitation to join with [secret], if the presence subscribed to it.
     *
     * @param secret the join secret.
     * @return true if the interaction was delivered.
     * @since 1.0.0
     */
    public suspend fun join(secret: String): Boolean = dispatched(InteractionKind.Join, JOIN_EVENT, secretOf(secret))

    /**
     * Delivers an invitation to spectate with [secret], if the presence subscribed to it.
     *
     * @param secret the spectate secret.
     * @return true if the interaction was delivered.
     * @since 1.0.0
     */
    public suspend fun spectate(secret: String): Boolean =
        dispatched(InteractionKind.Spectate, SPECTATE_EVENT, secretOf(secret))

    /**
     * Delivers a request of [requester] to join, if the presence subscribed to it.
     *
     * @param requester who asks.
     * @return true if the interaction was delivered.
     * @since 1.0.0
     */
    public suspend fun requestToJoin(requester: DiscordUser): Boolean {
        val request = buildJsonObject { put(key = "user", element = WireJson.user(requester)) }
        return dispatched(InteractionKind.JoinRequest, JOIN_REQUEST_EVENT, request)
    }

    /**
     * Serves [connection] until it ends; [connector] calls it for every connection, a test may call it for a
     * connection of its own, such as one over a real socket.
     *
     * @param connection the connection to a presence.
     * @since 1.0.0
     */
    public suspend fun serve(connection: IpcConnection) {
        val server = FakeDiscordServer(connection.framed(WireFraming(Limits.DEFAULT_MAX_FRAME_SIZE)), this)
        active.store(server)
        accepted.incrementAndFetch()
        try {
            server.run()
        } finally {
            active.compareAndSet(expectedValue = server, newValue = null)
            connection.close()
        }
    }

    /**
     * Returns a connector that reaches the fake at [endpoint] while it is online, and reports
     * [IpcConnectResult.NotFound] for every other address.
     *
     * @param address the endpoint.
     * @return the connector.
     * @since 1.0.0
     */
    override fun connector(address: IpcAddress): IpcConnector = IpcConnector { connected(address) }

    /**
     * Shows the user, the endpoint and whether a presence is connected.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "FakeDiscord(user=$user, endpoint=$endpoint, connected=$isConnected)"

    internal fun handshakeRefusal(): DiscordError? = refusal.load()

    internal fun nextRejection(): DiscordError? {
        val pending = rejections.getAndUpdate { queued -> queued.drop(1) }
        return pending.firstOrNull()
    }

    internal fun recordUpdate(activity: Activity?) {
        mutableActivity.value = activity
        mutableUpdates.update { recorded -> recorded + activity }
    }

    internal fun recordSubscription(event: String?) {
        val kind = kindOf(event) ?: return
        mutableSubscriptions.update { recorded -> recorded + kind }
    }

    internal fun recordReply(user: String?, isAccepted: Boolean) {
        val id = user?.let { declared -> DiscordUserId(declared) } ?: return
        val target = mutableAccepted.takeIf { isAccepted } ?: mutableRejected
        target.update { recorded -> recorded + id }
    }

    internal fun recordPong() {
        pongCount.incrementAndFetch()
    }

    private fun connected(address: IpcAddress): IpcConnectResult {
        if (!online.load() || address != endpoint) return IpcConnectResult.NotFound
        val pair = TestIpc.connections()
        scope.launch { serve(pair.server) }
        return IpcConnectResult.Connected(pair.client)
    }

    private fun secretOf(secret: String): JsonElement = buildJsonObject { put(key = "secret", value = secret) }

    private suspend fun dispatched(kind: InteractionKind, event: String, data: JsonElement): Boolean {
        val server = active.load()?.takeIf { kind in subscriptions.value } ?: return false
        server.dispatch(event, data)
        return true
    }

    private fun kindOf(event: String?): InteractionKind? = kinds[event]

    /**
     * The defaults of the fake.
     *
     * @since 1.0.0
     */
    public companion object {
        private const val PING_PAYLOAD: String = "ping"

        private val kinds: Map<String, InteractionKind> = mapOf(
            JOIN_EVENT to InteractionKind.Join,
            SPECTATE_EVENT to InteractionKind.Spectate,
            JOIN_REQUEST_EVENT to InteractionKind.JoinRequest,
        )

        /**
         * The user of the fake by default.
         *
         * @since 1.0.0
         */
        public val DEFAULT_USER: DiscordUser = DiscordUser(
            id = DiscordUserId("100000000000000001"),
            username = "kisc",
            globalName = "kisc",
        )

        /**
         * The endpoint of the fake by default, the first named pipe of Discord.
         *
         * @since 1.0.0
         */
        public val DEFAULT_ENDPOINT: IpcAddress = IpcAddress.WindowsPipe("discord-ipc-0")
    }
}
