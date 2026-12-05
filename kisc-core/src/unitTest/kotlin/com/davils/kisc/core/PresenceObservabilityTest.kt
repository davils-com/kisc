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

package com.davils.kisc.core

import com.davils.kheck.testing.RecordingLogger
import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.fixture.RecordingTracer
import com.davils.kisc.core.fixture.connected
import com.davils.kisc.core.fixture.editing
import com.davils.kisc.core.fixture.fakeDiscord
import com.davils.kisc.core.fixture.gaugeValue
import com.davils.kisc.core.fixture.presenceOf
import com.davils.kisc.core.fixture.reached
import com.davils.kisc.core.fixture.sum
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kisc.core.internal.telemetry.PresenceMeters
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kollect.core.meterRegistry
import com.davils.kollect.core.trace.SpanOutcome
import com.davils.konfetti.testing.EventRecorder
import com.davils.konfetti.testing.testEventBus
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

private const val SECRET: String = "secret"
private const val NAME: String = "editor"
private val rejection = DiscordError(code = 4000, message = "rejected")

class PresenceObservabilityTest : FunSpec({
    context("meters") {
        test("count connections, updates, interactions and the phase") {
            runTest {
                val discord = fakeDiscord()
                val registry = meterRegistry()
                val presence = presenceOf(discord) {
                    name = NAME
                    meters = registry
                    interactions = setOf(InteractionKind.Join)
                }
                presence.connected()
                discord.subscriptions.first { subscribed -> subscribed.isNotEmpty() }

                presence.show(editing)
                discord.rejectNextCommand(rejection)
                presence.show(editing)
                discord.join(SECRET)
                discord.updates.first { recorded -> recorded.isNotEmpty() }

                registry.sum(PresenceMeters.CONNECTIONS, NAME, "established") shouldBe 1.0
                registry.sum(PresenceMeters.UPDATES, NAME, "applied") shouldBe 1.0
                registry.sum(PresenceMeters.UPDATES, NAME, "rejected") shouldBe 1.0
                registry.gaugeValue(PresenceMeters.STREAK, NAME) shouldBe 1.0
                registry.gaugeValue(PresenceMeters.PHASES, NAME, "connected") shouldBe 1.0
                registry.gaugeValue(PresenceMeters.PHASES, NAME, "idle") shouldBe 0.0
                presence.close()
                registry.sum(PresenceMeters.INTERACTIONS, NAME, "join") shouldBe 1.0
                registry.gaugeValue(PresenceMeters.PHASES, NAME, "closed") shouldBe 1.0
            }
        }

        test("count attempts that did not reach Discord and deferred updates") {
            runTest {
                val discord = fakeDiscord()
                discord.goOffline()
                val registry = meterRegistry()
                val presence = presenceOf(discord, reconnect = { maxAttempts = 1 }) { meters = registry }

                presence.show(editing)
                presence.start()
                presence.reached<ConnectionState.Stopped>()

                registry.sum(PresenceMeters.CONNECTIONS, PresenceBuilder.DEFAULT_NAME, "failed") shouldBe 1.0
                registry.sum(PresenceMeters.UPDATES, PresenceBuilder.DEFAULT_NAME, "deferred") shouldBe 1.0
            }
        }
    }

    context("events") {
        test("tell what happened to the connection, the activity and the interactions") {
            runTest {
                val discord = fakeDiscord()
                val bus = testEventBus(backgroundScope) { timeSource = testScheduler.timeSource }
                val recorder = EventRecorder<PresenceEvent>()
                val presence = presenceOf(discord, reconnect = { maxAttempts = 1 }) {
                    name = NAME
                    events = bus
                    interactions = setOf(InteractionKind.Join)
                }
                bus[PresenceEvent.TOPIC].consume("recorder") { handle(recorder::record) }
                presence.connected()
                discord.subscriptions.first { subscribed -> subscribed.isNotEmpty() }

                presence.show(editing)
                discord.rejectNextCommand(rejection)
                presence.clear()
                discord.join(SECRET)
                discord.disconnect()
                presence.reached<ConnectionState.Stopped>()

                val events = recorder.awaitCount(6).map { envelope -> envelope.payload }
                events shouldContainAll listOf(
                    PresenceEvent.Connected(NAME, discord.user, discord.endpoint),
                    PresenceEvent.UpdateApplied(presence = NAME, activity = editing),
                    PresenceEvent.UpdateRejected(presence = NAME, activity = null, error = rejection),
                    PresenceEvent.InteractionReceived(presence = NAME, interaction = Interaction.Join(SECRET)),
                    PresenceEvent.Disconnected(presence = NAME, failure = DiscordFailure.ConnectionLost),
                    PresenceEvent.Stopped(presence = NAME, failure = DiscordFailure.ConnectionLost),
                )
            }
        }

        test("count the events a bus refuses") {
            runTest {
                val discord = fakeDiscord()
                val registry = meterRegistry()
                val bus = testEventBus(backgroundScope) { timeSource = testScheduler.timeSource }
                bus.declare(PresenceEvent.TOPIC) { orderBy { error("unordered") } }
                bus[PresenceEvent.TOPIC].consume("consumer") { handle { } }
                val presence = presenceOf(discord) {
                    events = bus
                    meters = registry
                }

                presence.connected()
                presence.close()

                registry.sum(PresenceMeters.REJECTED_EVENTS, PresenceBuilder.DEFAULT_NAME) shouldBeGreaterThan 0.0
            }
        }

        test("publish nothing while the topic has no consumers") {
            runTest {
                val discord = fakeDiscord()
                val bus = testEventBus(backgroundScope) { timeSource = testScheduler.timeSource }
                val presence = presenceOf(discord) { events = bus }

                presence.connected()
                presence.close()

                bus[PresenceEvent.TOPIC].metrics.published shouldBe 0L
            }
        }
    }

    context("tracing and logging") {
        test("follow connecting, updating and replying") {
            runTest {
                val discord = fakeDiscord()
                val tracer = RecordingTracer()
                val logger = RecordingLogger()
                val presence = presenceOf(discord) {
                    this.tracer = tracer
                    this.logger = logger
                }

                presence.connected()
                presence.show(editing)
                discord.rejectNextCommand(rejection)
                presence.show(editing)
                presence.close()

                tracer.operations shouldContain "kisc.connect"
                tracer.operations shouldContain "kisc.activity.update"
                tracer.outcomes shouldContain SpanOutcome.Ok
                tracer.attributes["kisc.application"] shouldBe "123456789012345678"
                logger.messages shouldContainAll listOf(
                    "connected to Discord",
                    "Discord took an update of the activity",
                    "Discord rejected an update of the activity",
                )
            }
        }
    }
})
