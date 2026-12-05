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

import com.davils.kisc.core.DiscordPresence
import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.interaction.JoinAnswer
import com.davils.kisc.core.interaction.JoinResponder
import com.davils.kisc.core.outcome.ReplyResult
import com.davils.kisc.core.outcome.UpdateResult
import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import com.davils.kollect.core.health.Health
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch

/**
 * A [DiscordPresence] that records what it is told, for tests of code that uses a presence.
 *
 * It never connects: [show] and [clear] answer [updateResult], the answers to requests to join answer
 * [replyResult], and a test sets the [state] with [report] and delivers interactions with [join], [spectate] and
 * [requestToJoin]. After [close], updates answer [UpdateResult.Closed] and replies [ReplyResult.Closed].
 *
 * Thread safe. Keep it out of production class paths.
 *
 * @param updateResult the answer of every update; [UpdateResult.Applied] by default.
 * @param replyResult the answer of every reply; [ReplyResult.Sent] by default.
 * @param health the answer of [check]; [Health.Up] by default.
 * @since 1.0.0
 */
@OptIn(ExperimentalAtomicApi::class)
public class RecordingPresence(
    private val updateResult: UpdateResult = UpdateResult.Applied,
    private val replyResult: ReplyResult = ReplyResult.Sent,
    private val health: Health = Health.Up,
) : DiscordPresence {
    private val mutableState = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    private val mutableActivity = MutableStateFlow<Activity?>(null)
    private val mutableInteractions = MutableSharedFlow<Interaction>(extraBufferCapacity = BUFFER)
    private val mutableUpdates = MutableStateFlow<List<Activity?>>(emptyList())
    private val mutableAccepted = MutableStateFlow<List<DiscordUserId>>(emptyList())
    private val mutableRejected = MutableStateFlow<List<DiscordUserId>>(emptyList())
    private val startCount = AtomicInt(0)
    private val closed = AtomicBoolean(false)
    private val responder = JoinResponder { user, answer -> answered(user, answer) }

    override val state: StateFlow<ConnectionState> = mutableState.asStateFlow()

    override val activity: StateFlow<Activity?> = mutableActivity.asStateFlow()

    override val interactions: Flow<Interaction> = mutableInteractions.asSharedFlow()

    /**
     * Every update, in order; `null` for a clear.
     *
     * @since 1.0.0
     */
    public val updates: StateFlow<List<Activity?>> = mutableUpdates.asStateFlow()

    /**
     * The users invited through a request to join, in order.
     *
     * @since 1.0.0
     */
    public val acceptedUsers: StateFlow<List<DiscordUserId>> = mutableAccepted.asStateFlow()

    /**
     * The users turned down through a request to join, in order.
     *
     * @since 1.0.0
     */
    public val rejectedUsers: StateFlow<List<DiscordUserId>> = mutableRejected.asStateFlow()

    /**
     * How often [start] was called.
     *
     * @since 1.0.0
     */
    public val starts: Int get() = startCount.load()

    /**
     * Whether [close] was called.
     *
     * @since 1.0.0
     */
    public val isClosed: Boolean get() = closed.load()

    /**
     * Sets [state].
     *
     * @param state the state.
     * @since 1.0.0
     */
    public fun report(state: ConnectionState) {
        mutableState.value = state
    }

    /**
     * Delivers an invitation to join with [secret].
     *
     * @param secret the join secret.
     * @since 1.0.0
     */
    public suspend fun join(secret: String) {
        mutableInteractions.emit(Interaction.Join(secret))
    }

    /**
     * Delivers an invitation to spectate with [secret].
     *
     * @param secret the spectate secret.
     * @since 1.0.0
     */
    public suspend fun spectate(secret: String) {
        mutableInteractions.emit(Interaction.Spectate(secret))
    }

    /**
     * Delivers a request of [user] to join; its answer is recorded in [acceptedUsers] or [rejectedUsers].
     *
     * @param user who asks.
     * @since 1.0.0
     */
    public suspend fun requestToJoin(user: DiscordUser) {
        mutableInteractions.emit(Interaction.JoinRequest(user, responder))
    }

    /**
     * Counts the call in [starts].
     *
     * @since 1.0.0
     */
    override fun start() {
        startCount.incrementAndFetch()
    }

    /**
     * Records [activity] and answers the configured result.
     *
     * @param activity the activity.
     * @return the configured result, or [UpdateResult.Closed] after [close].
     * @since 1.0.0
     */
    override suspend fun show(activity: Activity): UpdateResult = recorded(activity)

    /**
     * Records a clear and answers the configured result.
     *
     * @return the configured result, or [UpdateResult.Closed] after [close].
     * @since 1.0.0
     */
    override suspend fun clear(): UpdateResult = recorded(activity = null)

    /**
     * Closes the presence and sets [state] to [ConnectionState.Closed].
     *
     * @since 1.0.0
     */
    override suspend fun close() {
        closed.store(true)
        mutableState.value = ConnectionState.Closed
    }

    /**
     * Returns the configured health.
     *
     * @return the health.
     * @since 1.0.0
     */
    override suspend fun check(): Health = health

    /**
     * Shows how many updates were recorded and whether the presence is closed.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "RecordingPresence(updates=${updates.value.size}, closed=$isClosed)"

    private fun recorded(activity: Activity?): UpdateResult {
        if (closed.load()) return UpdateResult.Closed
        mutableUpdates.update { recorded -> recorded + activity }
        mutableActivity.value = activity
        return updateResult
    }

    private fun answered(user: DiscordUserId, answer: JoinAnswer): ReplyResult {
        if (closed.load()) return ReplyResult.Closed
        val target = when (answer) {
            JoinAnswer.Accept -> mutableAccepted
            JoinAnswer.Reject -> mutableRejected
        }
        target.update { recorded -> recorded + user }
        return replyResult
    }

    private companion object {
        const val BUFFER: Int = 64
    }
}
