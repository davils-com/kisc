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
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.fixture.connected
import com.davils.kisc.core.fixture.fakeDiscord
import com.davils.kisc.core.fixture.presenceOf
import com.davils.kisc.core.fixture.reached
import com.davils.kollect.core.health.Health
import com.davils.kollect.core.health.HealthStatus
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.seconds

private const val INVALID_CLIENT: String = "Invalid Client ID"
private const val INVALID_CLIENT_ID: Int = DiscordFailure.Rejected.INVALID_CLIENT_ID

class PresenceConnectionTest : FunSpec({
    context("connecting") {
        test("reaches Discord and reports the user it runs for") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)

                presence.state.value shouldBe ConnectionState.Idle
                val expected = ConnectionState.Connected(user = discord.user, endpoint = discord.endpoint)
                presence.connected() shouldBe expected
                discord.connections shouldBe 1
                presence.check() shouldBe Health.Up
                presence.close()
            }
        }

        test("waits and tries again while Discord is not running") {
            runTest {
                val discord = fakeDiscord()
                discord.goOffline()
                val presence = presenceOf(discord)
                presence.start()

                presence.reached<ConnectionState.Waiting>() shouldBe ConnectionState.Waiting(
                    attempt = 2,
                    retryIn = 1.seconds,
                    failure = DiscordFailure.NotRunning,
                )
                presence.check() shouldBe Health.Up
                discord.goOnline()
                presence.reached<ConnectionState.Connected>().user shouldBe discord.user
                presence.close()
            }
        }

        test("stops for good when Discord refuses the application") {
            runTest {
                val discord = fakeDiscord()
                discord.refuseHandshakes(DiscordFailure.Rejected.INVALID_CLIENT_ID, INVALID_CLIENT)
                val presence = presenceOf(discord)
                presence.start()

                val stopped = presence.reached<ConnectionState.Stopped>()

                val refusal = DiscordFailure.Rejected(code = INVALID_CLIENT_ID, message = INVALID_CLIENT)
                stopped.failure shouldBe refusal
                presence.check().status shouldBe HealthStatus.Down
                discord.connections shouldBe 1
            }
        }

        test("stops once the attempts run out") {
            runTest {
                val discord = fakeDiscord()
                discord.goOffline()
                val presence = presenceOf(discord, reconnect = { maxAttempts = 2 })
                presence.start()

                presence.reached<ConnectionState.Stopped>().failure shouldBe DiscordFailure.NotRunning
            }
        }

        test("gives up a handshake that Discord never answers") {
            runTest {
                val discord = fakeDiscord()
                discord.ignoreHandshakes()
                val presence = presenceOf(discord, reconnect = { maxAttempts = 1 }) { handshakeTimeout = 1.seconds }
                presence.start()

                presence.reached<ConnectionState.Stopped>().failure shouldBe DiscordFailure.TimedOut
            }
        }

        test("connects again after Discord dropped the connection") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)
                presence.connected()

                discord.disconnect()

                presence.reached<ConnectionState.Waiting>().failure shouldBe DiscordFailure.ConnectionLost
                presence.reached<ConnectionState.Connected>()
                discord.connections shouldBe 2
                presence.close()
            }
        }

        test("starts the count of attempts anew after a stable connection") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord, reconnect = { stableAfter = 1.seconds })
                presence.connected()
                delay(2.seconds)

                discord.disconnect()

                presence.reached<ConnectionState.Waiting>().attempt shouldBe 2
                presence.close()
            }
        }

        test("starts only once and never after it was closed") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)
                presence.connected()

                presence.start()
                delay(1.seconds)
                discord.connections shouldBe 1
                presence.close()
                presence.close()
                presence.start()
                delay(1.seconds)

                presence.state.value shouldBe ConnectionState.Closed
                presence.check().status shouldBe HealthStatus.Down
                discord.connections shouldBe 1
            }
        }
    }
})
