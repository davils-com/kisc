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

import com.davils.kisc.core.connection.ConnectionPhase
import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kollect.core.Family
import com.davils.kollect.core.MeterRegistry
import com.davils.kollect.core.meter.Counter
import com.davils.kollect.core.meter.Gauge
import com.davils.kollect.core.meter.Timer
import kotlin.time.Duration

private const val PRESENCE: String = "presence"
private const val OUTCOME: String = "outcome"
private const val KIND: String = "kind"
private const val PHASE: String = "phase"
private const val ESTABLISHED: String = "established"
private const val FAILED: String = "failed"
private const val ACTIVE: Double = 1.0
private const val INACTIVE: Double = 0.0

internal class PresenceMeters(registry: MeterRegistry, private val name: String) {
    private val connections: Family<Counter> = familyOf(
        registry = registry,
        metric = CONNECTIONS,
        text = CONNECTIONS_TEXT,
        label = OUTCOME,
    )
    private val updates: Family<Counter> = familyOf(
        registry = registry,
        metric = UPDATES,
        text = UPDATES_TEXT,
        label = OUTCOME,
    )
    private val interactions: Family<Counter> = familyOf(
        registry = registry,
        metric = INTERACTIONS,
        text = INTERACTIONS_TEXT,
        label = KIND,
    )
    private val phases: Family<Gauge> = phasesOf(registry)
    private val durations: Timer = durationOf(registry)
    private val streak: Gauge = gaugeOf(registry)
    private val rejectedEvents: Counter = counterOf(registry)

    fun phase(current: ConnectionPhase) {
        ConnectionPhase.entries.forEach { phase ->
            val gauge = phases.with(name, phase.name.lowercase())
            gauge.set(ACTIVE.takeIf { phase == current } ?: INACTIVE)
        }
    }

    fun connected() {
        connections.with(name, ESTABLISHED).increment()
    }

    fun unreachable() {
        connections.with(name, FAILED).increment()
    }

    fun updated(outcome: String) {
        updates.with(name, outcome).increment()
    }

    fun answered(elapsed: Duration) {
        durations.record(elapsed)
    }

    fun interacted(kind: InteractionKind) {
        interactions.with(name, kind.name.lowercase()).increment()
    }

    fun rejections(count: Int) {
        streak.set(count.toDouble())
    }

    fun rejectedEvent() {
        rejectedEvents.increment()
    }

    private fun familyOf(registry: MeterRegistry, metric: String, text: String, label: String): Family<Counter> {
        val registration = registry.counter(metric) {
            description = text
            labelKeys(PRESENCE, label)
        }
        return registration.family
    }

    private fun phasesOf(registry: MeterRegistry): Family<Gauge> {
        val registration = registry.gauge(PHASES) {
            description = PHASES_TEXT
            labelKeys(PRESENCE, PHASE)
        }
        return registration.family
    }

    private fun durationOf(registry: MeterRegistry): Timer {
        val registration = registry.timer(DURATION) {
            description = DURATION_TEXT
            labelKeys(PRESENCE)
        }
        return registration.family.with(name)
    }

    private fun gaugeOf(registry: MeterRegistry): Gauge {
        val registration = registry.gauge(STREAK) {
            description = STREAK_TEXT
            labelKeys(PRESENCE)
        }
        return registration.family.with(name)
    }

    private fun counterOf(registry: MeterRegistry): Counter {
        val registration = registry.counter(REJECTED_EVENTS) {
            description = REJECTED_EVENTS_TEXT
            labelKeys(PRESENCE)
        }
        return registration.family.with(name)
    }

    companion object {
        const val CONNECTIONS: String = "kisc.presence.connections"
        const val UPDATES: String = "kisc.presence.updates"
        const val INTERACTIONS: String = "kisc.presence.interactions"
        const val PHASES: String = "kisc.presence.phase"
        const val DURATION: String = "kisc.presence.update.duration"
        const val STREAK: String = "kisc.presence.rejected_streak"
        const val REJECTED_EVENTS: String = "kisc.presence.rejected_events"
        private const val CONNECTIONS_TEXT: String = "The attempts to reach Discord, by whether they reached it."
        private const val UPDATES_TEXT: String = "The updates of the activity, by how Discord took them."
        private const val INTERACTIONS_TEXT: String = "The interactions Discord delivered, by their kind."
        private const val PHASES_TEXT: String = "The phase of the connection to Discord: 1 for the current one."
        private const val DURATION_TEXT: String = "How long Discord took to answer an update of the activity."
        private const val STREAK_TEXT: String = "The updates Discord rejected in a row."
        private const val REJECTED_EVENTS_TEXT: String = "The events of a presence that its event bus did not take."
    }
}
