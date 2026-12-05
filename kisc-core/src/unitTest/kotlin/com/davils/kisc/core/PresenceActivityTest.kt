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

import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.fixture.connected
import com.davils.kisc.core.fixture.debugging
import com.davils.kisc.core.fixture.editing
import com.davils.kisc.core.fixture.fakeDiscord
import com.davils.kisc.core.fixture.presenceOf
import com.davils.kisc.core.fixture.reached
import com.davils.kisc.core.fixture.reviewing
import com.davils.kisc.core.fixture.sum
import com.davils.kisc.core.internal.telemetry.PresenceMeters
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.core.outcome.UpdateResult
import com.davils.kollect.core.health.HealthStatus
import com.davils.kollect.core.meterRegistry
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.seconds

private const val REJECTED_CODE: Int = 4000

class PresenceActivityTest : FunSpec({
    context("showing an activity") {
        test("applies the activity and records it in Discord") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)
                presence.connected()

                presence.show(editing) shouldBe UpdateResult.Applied

                discord.activity.value shouldBe editing
                presence.activity.value shouldBe editing
                presence.close()
            }
        }

        test("defers an activity while disconnected and applies it once connected") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)

                presence.show(editing) shouldBe UpdateResult.Deferred
                presence.start()

                discord.activity.first { shown -> shown != null } shouldBe editing
                presence.close()
            }
        }

        test("reports what Discord rejected and degrades after rejections in a row") {
            runTest {
                val discord = fakeDiscord()
                val error = DiscordError(code = REJECTED_CODE, message = "child \"state\" fails")
                discord.rejectNextCommand(error)
                discord.rejectNextCommand(error)
                val presence = presenceOf(discord) { rejectionThreshold = 2 }
                presence.connected()

                presence.show(editing) shouldBe UpdateResult.Rejected(error)
                presence.check().status shouldBe HealthStatus.Up
                presence.show(editing) shouldBe UpdateResult.Rejected(error)
                presence.check().status shouldBe HealthStatus.Degraded
                presence.show(editing) shouldBe UpdateResult.Applied
                presence.check().status shouldBe HealthStatus.Up
                discord.updates.value shouldContainExactly listOf(editing)
                presence.close()
            }
        }

        test("supersedes an activity that a newer one replaced before it was sent") {
            runTest {
                val discord = fakeDiscord()
                val registry = meterRegistry()
                val presence = presenceOf(discord) {
                    updateLimit = 1
                    meters = registry
                }
                presence.connected()
                presence.show(editing) shouldBe UpdateResult.Applied

                val second = backgroundScope.async { presence.show(reviewing) }
                val third = backgroundScope.async { presence.show(debugging) }

                second.await() shouldBe UpdateResult.Superseded
                third.await() shouldBe UpdateResult.Applied
                discord.updates.value shouldContainExactly listOf(editing, debugging)
                registry.sum(PresenceMeters.UPDATES, PresenceBuilder.DEFAULT_NAME, "superseded") shouldBe 1.0
                presence.close()
            }
        }

        test("waits for the rate limit across more than one period") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord) {
                    updateLimit = 1
                    updatePeriod = 1.seconds
                }
                presence.connected()

                presence.show(editing) shouldBe UpdateResult.Applied
                presence.show(reviewing) shouldBe UpdateResult.Applied
                presence.show(debugging) shouldBe UpdateResult.Applied

                discord.updates.value shouldContainExactly listOf(editing, reviewing, debugging)
                presence.close()
            }
        }

        test("clears the activity it showed") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)
                presence.connected()
                presence.show(editing)

                presence.clear() shouldBe UpdateResult.Applied

                discord.updates.value shouldContainExactly listOf(editing, null)
                presence.activity.value shouldBe null
                presence.close()
            }
        }

        test("settles a clear before anything was shown without bothering Discord") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)
                presence.connected()

                presence.clear() shouldBe UpdateResult.Applied

                discord.updates.value shouldBe emptyList()
                presence.close()
            }
        }

        test("defers an activity whose answer never arrives and shows it again after reconnecting") {
            runTest {
                val discord = fakeDiscord()
                discord.ignoreCommands()
                val presence = presenceOf(discord) { responseTimeout = 1.seconds }
                presence.connected()

                presence.show(editing) shouldBe UpdateResult.Deferred

                discord.updates.first { recorded -> recorded.size == 2 } shouldContainExactly listOf(editing, editing)
                presence.close()
            }
        }

        test("shows the activity again after Discord restarted") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)
                presence.connected()
                presence.show(editing)

                discord.disconnect()
                presence.reached<ConnectionState.Waiting>()

                discord.updates.first { recorded -> recorded.size == 2 } shouldContainExactly listOf(editing, editing)
                discord.connections shouldBe 2
                presence.close()
            }
        }
    }

    context("closing") {
        test("clears the activity in Discord") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)
                presence.connected()
                presence.show(editing)

                presence.close()

                discord.updates.value shouldContainExactly listOf(editing, null)
            }
        }

        test("keeps the activity in Discord when asked to") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord) { isClearedOnClose = false }
                presence.connected()
                presence.show(editing)

                presence.close()

                discord.updates.value shouldContainExactly listOf(editing)
            }
        }

        test("answers every later update as closed") {
            runTest {
                val presence = presenceOf(fakeDiscord())

                presence.close()

                presence.show(editing) shouldBe UpdateResult.Closed
                presence.clear() shouldBe UpdateResult.Closed
            }
        }

        test("answers an update that was still waiting as closed") {
            runTest {
                val discord = fakeDiscord()
                discord.ignoreCommands()
                val registry = meterRegistry()
                val presence = presenceOf(discord) {
                    isClearedOnClose = false
                    meters = registry
                }
                presence.connected()

                val waiting = backgroundScope.async { presence.show(editing) }
                discord.updates.first { recorded -> recorded.isNotEmpty() }
                presence.close()

                waiting.await() shouldBe UpdateResult.Closed
                registry.sum(PresenceMeters.UPDATES, PresenceBuilder.DEFAULT_NAME, "closed") shouldBe 1.0
            }
        }
    }
})
