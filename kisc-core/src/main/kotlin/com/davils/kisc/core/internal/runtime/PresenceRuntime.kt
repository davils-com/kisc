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

package com.davils.kisc.core.internal.runtime

import com.davils.kisc.core.DiscordPresence
import com.davils.kisc.core.PresenceConfiguration
import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.interaction.JoinAnswer
import com.davils.kisc.core.interaction.JoinResponder
import com.davils.kisc.core.internal.protocol.DiscordProtocol
import com.davils.kisc.core.internal.session.CommandResponse
import com.davils.kisc.core.internal.session.ConnectAttempt
import com.davils.kisc.core.internal.session.DiscordConnector
import com.davils.kisc.core.internal.session.DiscordSession
import com.davils.kisc.core.internal.sync.DesiredActivity
import com.davils.kisc.core.internal.sync.PresenceSynchronizer
import com.davils.kisc.core.internal.sync.UpdateTickets
import com.davils.kisc.core.internal.telemetry.PresenceTelemetry
import com.davils.kisc.core.outcome.ReplyResult
import com.davils.kisc.core.outcome.UpdateResult
import com.davils.kisc.core.user.DiscordUserId
import com.davils.kollect.core.health.Health
import com.davils.kontinuity.ratelimiter.RateLimiter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@OptIn(ExperimentalAtomicApi::class)
internal class PresenceRuntime(
    private val configuration: PresenceConfiguration,
    private val scope: CoroutineScope,
    connector: DiscordConnector,
    limiter: RateLimiter,
) : DiscordPresence,
    JoinResponder {
    private val mutableState = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    private val mutableActivity = MutableStateFlow<Activity?>(null)
    private val mutableInteractions = MutableSharedFlow<Interaction>(
        extraBufferCapacity = configuration.interactionCapacity,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private val desired = MutableStateFlow(DesiredActivity.NONE)
    private val tickets = UpdateTickets()
    private val requests = Mutex()
    private val runner = AtomicReference<Job?>(null)
    private val current = AtomicReference<DiscordSession?>(null)
    private val closed = AtomicBoolean(false)
    private val telemetry = PresenceTelemetry(configuration)
    private val synchronizer = PresenceSynchronizer(
        desired = desired,
        tickets = tickets,
        limiter = limiter,
        processId = configuration.processId,
        telemetry = telemetry,
    )
    private val loop = ConnectionLoop(
        reconnect = configuration.reconnect,
        entropy = configuration.entropy,
        timeSource = configuration.timeSource,
        connect = { telemetry.connecting { connector.connect() } },
        serve = { established -> served(established) },
        report = { state -> report(state) },
    )

    override val state: StateFlow<ConnectionState> = mutableState.asStateFlow()

    override val activity: StateFlow<Activity?> = mutableActivity.asStateFlow()

    override val interactions: Flow<Interaction> = mutableInteractions.asSharedFlow()

    override fun start() {
        val job = scope.launch(start = CoroutineStart.LAZY) { loop.run() }
        if (closed.load() || !runner.compareAndSet(expectedValue = null, newValue = job)) {
            job.cancel()
            return
        }
        job.start()
    }

    override suspend fun show(activity: Activity): UpdateResult = requested(activity)

    override suspend fun clear(): UpdateResult = requested(activity = null)

    override suspend fun close() {
        if (!closed.compareAndSet(expectedValue = false, newValue = true)) return
        val session = current.load()?.takeIf { configuration.isClearedOnClose }
        session?.setActivity(configuration.processId, activity = null)
        runner.load()?.cancelAndJoin()
        tickets.resolveAll(UpdateResult.Closed)
        report(ConnectionState.Closed)
    }

    override suspend fun reply(user: DiscordUserId, answer: JoinAnswer): ReplyResult {
        val session = current.load() ?: return unreachable()
        val command = when (answer) {
            JoinAnswer.Accept -> DiscordProtocol.SEND_ACTIVITY_JOIN_INVITE
            JoinAnswer.Reject -> DiscordProtocol.CLOSE_ACTIVITY_REQUEST
        }
        return replyOf(telemetry.replying { session.reply(command, user) })
    }

    override suspend fun check(): Health = telemetry.health(state.value)

    override fun toString(): String = "DiscordPresence(${configuration.name}, ${state.value})"

    private suspend fun requested(activity: Activity?): UpdateResult {
        if (closed.load()) return UpdateResult.Closed
        val ticket = requests.withLock { opened(activity) }
        val result = ticket.await()
        telemetry.updated(activity, result)
        return result
    }

    private fun opened(activity: Activity?): CompletableDeferred<UpdateResult> {
        val target = DesiredActivity(version = desired.value.version + 1, activity = activity)
        val ticket = tickets.open(target.version)
        desired.value = target
        mutableActivity.value = activity
        if (current.load() == null) tickets.resolve(target.version, UpdateResult.Deferred)
        return ticket
    }

    private suspend fun served(established: ConnectAttempt.Established): DiscordFailure {
        val session = DiscordSession(
            connection = established.connection,
            user = established.user,
            endpoint = established.endpoint,
            nonces = configuration.nonces,
            responseTimeout = configuration.responseTimeout,
            responder = this,
            onInteraction = { interaction -> interacted(interaction) },
        )
        current.store(session)
        report(ConnectionState.Connected(established.user, established.endpoint))
        telemetry.connected(established)
        try {
            return coroutineScope {
                val synchronizing = launch { synchronizer.synchronize(session) }
                val subscribing = launch { subscribe(session) }
                session.listen().also { failure ->
                    synchronizing.cancel()
                    subscribing.cancel()
                    telemetry.disconnected(failure)
                }
            }
        } finally {
            current.store(null)
            session.close()
            tickets.resolveAll(abandoned())
        }
    }

    private suspend fun subscribe(session: DiscordSession) {
        configuration.interactions.forEach { kind -> session.subscribe(DiscordProtocol.eventOf(kind)) }
    }

    private fun interacted(interaction: Interaction) {
        telemetry.interacted(interaction)
        mutableInteractions.tryEmit(interaction)
    }

    private fun report(state: ConnectionState) {
        mutableState.value = state
        telemetry.phase(state)
    }

    private fun abandoned(): UpdateResult = UpdateResult.Closed.takeIf { closed.load() } ?: UpdateResult.Deferred

    private fun unreachable(): ReplyResult = ReplyResult.Closed.takeIf { closed.load() } ?: ReplyResult.NotConnected

    private fun replyOf(response: CommandResponse): ReplyResult = when (response) {
        is CommandResponse.Succeeded -> ReplyResult.Sent
        is CommandResponse.Failed -> ReplyResult.Rejected(response.error)
        is CommandResponse.Lost -> ReplyResult.NotConnected
    }
}
