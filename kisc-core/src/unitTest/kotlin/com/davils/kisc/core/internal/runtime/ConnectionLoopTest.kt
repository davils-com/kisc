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

import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.internal.session.ConnectAttempt
import com.davils.kisc.core.reconnect.ReconnectBuilder
import com.davils.kontinuity.core.backoff.exponential
import com.davils.kore.core.random.SecureEntropy
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.seconds

private const val ATTEMPTS: Int = 3

class ConnectionLoopTest : FunSpec({
    context("retrying") {
        test("grows the delay between failed attempts and stops when the policy says so") {
            runTest {
                val reconnect = ReconnectBuilder()
                reconnect.backoff = exponential(initial = 1.seconds, maximum = 8.seconds)
                reconnect.maxAttempts = ATTEMPTS
                val states = mutableListOf<ConnectionState>()
                val loop = ConnectionLoop(
                    reconnect = reconnect.build(),
                    entropy = SecureEntropy,
                    timeSource = testScheduler.timeSource,
                    connect = { ConnectAttempt.Failed(DiscordFailure.NotRunning) },
                    serve = { DiscordFailure.ConnectionLost },
                    report = { state -> states += state },
                )

                val began = testScheduler.timeSource.markNow()
                loop.run()

                states shouldContainExactly listOf(
                    ConnectionState.Connecting(1),
                    ConnectionState.Waiting(attempt = 2, retryIn = 1.seconds, failure = DiscordFailure.NotRunning),
                    ConnectionState.Connecting(2),
                    ConnectionState.Waiting(attempt = 3, retryIn = 2.seconds, failure = DiscordFailure.NotRunning),
                    ConnectionState.Connecting(ATTEMPTS),
                    ConnectionState.Stopped(DiscordFailure.NotRunning),
                )
                began.elapsedNow() shouldBe 3.seconds
            }
        }
    }

    context("jitter") {
        test("draws the jitter of the backoff from the entropy") {
            runTest {
                val reconnect = ReconnectBuilder()
                reconnect.maxAttempts = 2
                var draws = 0
                val loop = ConnectionLoop(
                    reconnect = reconnect.build(),
                    entropy = {
                        draws += 1
                        0L
                    },
                    timeSource = testScheduler.timeSource,
                    connect = { ConnectAttempt.Failed(DiscordFailure.NotRunning) },
                    serve = { DiscordFailure.ConnectionLost },
                    report = { },
                )

                loop.run()

                (draws > 0) shouldBe true
            }
        }
    }

    context("progress") {
        test("counts failures and keeps the last delay") {
            val failed = RetryProgress.FRESH.failed()
            val progress = failed.waited(2.seconds).failed()

            progress.failures shouldBe 2
            progress.nextAttempt shouldBe ATTEMPTS
            progress.previousDelay shouldBe 2.seconds
        }
    }
})
