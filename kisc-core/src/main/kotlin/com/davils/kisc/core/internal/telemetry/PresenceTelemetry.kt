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

package com.davils.kisc.core.internal.telemetry

import com.davils.kisc.core.PresenceConfiguration
import com.davils.kisc.core.PresenceEvent
import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.connection.ConnectionPhase
import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.internal.session.ConnectAttempt
import com.davils.kisc.core.outcome.UpdateResult
import com.davils.kollect.core.health.Health
import com.davils.kollect.core.health.ReasonCode
import com.davils.kollect.core.trace.SpanKind
import com.davils.kollect.core.trace.traced
import com.davils.konfetti.core.EventBus
import com.davils.konfetti.core.Topic
import com.davils.konfetti.core.publish.PublishResult
import com.davils.kore.core.failure.isolated
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch

private const val CONNECT_OPERATION: String = "kisc.connect"
private const val UPDATE_OPERATION: String = "kisc.activity.update"
private const val REPLY_OPERATION: String = "kisc.interaction.reply"
private const val APPLICATION_ATTRIBUTE: String = "kisc.application"
private const val PRESENCE_ATTRIBUTE: String = "kisc.presence"
private const val APPLIED: String = "applied"
private const val SUPERSEDED: String = "superseded"
private const val DEFERRED: String = "deferred"
private const val REJECTED: String = "rejected"
private const val CLOSED: String = "closed"
private val inactivePhases: Set<ConnectionPhase> = setOf(ConnectionPhase.Stopped, ConnectionPhase.Closed)

@OptIn(ExperimentalAtomicApi::class)
internal class PresenceTelemetry(private val configuration: PresenceConfiguration) {
    private val name: String = configuration.name
    private val log = PresenceLog(configuration.logger, name)
    private val meters: PresenceMeters? = configuration.meters?.let { registry -> PresenceMeters(registry, name) }
    private val topic: Topic<PresenceEvent>? = configuration.events?.let { bus -> topicOf(bus) }
    private val streak = AtomicInt(0)

    val rejectedStreak: Int get() = streak.load()

    init {
        meters?.phase(ConnectionPhase.Idle)
    }

    fun phase(state: ConnectionState) {
        meters?.phase(state.phase)
        val stopped = state as? ConnectionState.Stopped ?: return
        log.stopped(stopped.failure)
        emit(PresenceEvent.Stopped(name, stopped.failure))
    }

    suspend fun connecting(block: suspend () -> ConnectAttempt): ConnectAttempt {
        val attempt = configuration.tracer.traced(CONNECT_OPERATION, SpanKind.Client) { span ->
            span.attribute(key = APPLICATION_ATTRIBUTE, value = configuration.application.value)
            span.attribute(key = PRESENCE_ATTRIBUTE, value = name)
            block()
        }
        if (attempt is ConnectAttempt.Failed) unreachable(attempt.failure)
        return attempt
    }

    fun connected(established: ConnectAttempt.Established) {
        meters?.connected()
        log.connected(established.endpoint)
        emit(PresenceEvent.Connected(name, established.user, established.endpoint))
    }

    fun disconnected(failure: DiscordFailure) {
        log.disconnected(failure)
        emit(PresenceEvent.Disconnected(name, failure))
    }

    suspend fun <T> updating(block: suspend () -> T): T =
        configuration.tracer.traced(UPDATE_OPERATION, SpanKind.Client) { span ->
            span.attribute(key = PRESENCE_ATTRIBUTE, value = name)
            val began = configuration.timeSource.markNow()
            block().also { meters?.answered(began.elapsedNow()) }
        }

    suspend fun <T> replying(block: suspend () -> T): T =
        configuration.tracer.traced(REPLY_OPERATION, SpanKind.Client) { span ->
            span.attribute(key = PRESENCE_ATTRIBUTE, value = name)
            block()
        }

    fun updated(activity: Activity?, result: UpdateResult) {
        meters?.updated(outcomeOf(result))
        when (result) {
            is UpdateResult.Applied -> applied(activity)
            is UpdateResult.Rejected -> rejected(activity, result)
            is UpdateResult.Superseded, is UpdateResult.Deferred, is UpdateResult.Closed -> Unit
        }
    }

    fun interacted(interaction: Interaction) {
        meters?.interacted(interaction.kind)
        log.interacted(interaction)
        emit(PresenceEvent.InteractionReceived(name, interaction))
    }

    fun health(state: ConnectionState): Health {
        val down = Health.down(ReasonCode.StateMatched).takeIf { state.phase in inactivePhases }
        val isDegraded = rejectedStreak >= configuration.rejectionThreshold
        val degraded = Health.degraded(ReasonCode.ThresholdCrossed).takeIf { isDegraded }
        return down ?: degraded ?: Health.Up
    }

    private fun unreachable(failure: DiscordFailure) {
        meters?.unreachable()
        log.unreachable(failure)
    }

    private fun applied(activity: Activity?) {
        streak.store(0)
        meters?.rejections(0)
        log.applied()
        emit(PresenceEvent.UpdateApplied(name, activity))
    }

    private fun rejected(activity: Activity?, result: UpdateResult.Rejected) {
        val count = streak.incrementAndFetch()
        meters?.rejections(count)
        log.rejected(result.error)
        emit(PresenceEvent.UpdateRejected(name, activity, result.error))
    }

    private fun emit(event: PresenceEvent) {
        val target = topic?.takeIf { listened -> listened.hasConsumers } ?: return
        val result = isolated { target.offer(event) }.getOrNull()
        if (result is PublishResult.Published) return
        meters?.rejectedEvent()
    }

    private fun outcomeOf(result: UpdateResult): String = when (result) {
        is UpdateResult.Applied -> APPLIED
        is UpdateResult.Superseded -> SUPERSEDED
        is UpdateResult.Deferred -> DEFERRED
        is UpdateResult.Rejected -> REJECTED
        is UpdateResult.Closed -> CLOSED
    }

    private companion object {
        fun topicOf(bus: EventBus): Topic<PresenceEvent>? = isolated {
            if (PresenceEvent.TOPIC !in bus) bus.declare(PresenceEvent.TOPIC)
            bus[PresenceEvent.TOPIC]
        }.getOrNull()
    }
}
