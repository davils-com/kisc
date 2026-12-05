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

package com.davils.kisc.core.connection

import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.konnect.testing.ipc.TestIpc
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.time.Duration.Companion.seconds

private const val NEXT_ATTEMPT: Int = 3
private val user = DiscordUser(id = DiscordUserId("1"), username = "kisc")
private val other = DiscordUser(id = DiscordUserId("2"), username = "kisc")
private val pipe = IpcAddress.WindowsPipe("discord-ipc-0")
private val otherPipe = IpcAddress.WindowsPipe("discord-ipc-1")
private val waiting = ConnectionState.Waiting(attempt = 2, retryIn = 1.seconds, failure = DiscordFailure.NotRunning)
private val connected = ConnectionState.Connected(user = user, endpoint = pipe)
private val stopped = ConnectionState.Stopped(DiscordFailure.TimedOut)

class ConnectionStateTest : FunSpec({
    context("phases") {
        test("name the phase of every state") {
            ConnectionState.Idle.phase shouldBe ConnectionPhase.Idle
            ConnectionState.Connecting(attempt = 1).phase shouldBe ConnectionPhase.Connecting
            connected.phase shouldBe ConnectionPhase.Connected
            waiting.phase shouldBe ConnectionPhase.Waiting
            stopped.phase shouldBe ConnectionPhase.Stopped
            ConnectionState.Closed.phase shouldBe ConnectionPhase.Closed
        }
    }

    context("identity") {
        test("compares connecting by its attempt") {
            val connecting = ConnectionState.Connecting(attempt = 1)

            connecting shouldBe ConnectionState.Connecting(attempt = 1)
            connecting.hashCode() shouldBe 1
            connecting shouldNotBe ConnectionState.Connecting(attempt = 2)
            connecting.toString() shouldBe "Connecting(attempt=1)"
        }

        test("compares connected by user and endpoint") {
            val same = ConnectionState.Connected(user = user, endpoint = pipe)

            connected shouldBe same
            connected.hashCode() shouldBe same.hashCode()
            connected shouldNotBe ConnectionState.Connected(user = other, endpoint = pipe)
            connected shouldNotBe ConnectionState.Connected(user = user, endpoint = otherPipe)
            connected.toString() shouldBe "Connected(user=$user, endpoint=$pipe)"
        }

        test("compares waiting by every value") {
            val same = ConnectionState.Waiting(attempt = 2, retryIn = 1.seconds, failure = DiscordFailure.NotRunning)
            val later = ConnectionState.Waiting(
                attempt = NEXT_ATTEMPT,
                retryIn = 1.seconds,
                failure = DiscordFailure.NotRunning,
            )
            val longer = ConnectionState.Waiting(attempt = 2, retryIn = 2.seconds, failure = DiscordFailure.NotRunning)
            val timedOut = ConnectionState.Waiting(attempt = 2, retryIn = 1.seconds, failure = DiscordFailure.TimedOut)

            waiting shouldBe same
            waiting.hashCode() shouldBe same.hashCode()
            waiting shouldNotBe later
            waiting shouldNotBe longer
            waiting shouldNotBe timedOut
            waiting.toString() shouldBe "Waiting(attempt=2, retryIn=1s, failure=NotRunning)"
        }

        test("compares stopped by its failure") {
            stopped shouldBe ConnectionState.Stopped(DiscordFailure.TimedOut)
            stopped.hashCode() shouldBe DiscordFailure.TimedOut.hashCode()
            stopped shouldNotBe ConnectionState.Closed
            stopped.toString() shouldBe "Stopped(TimedOut)"
        }
    }

    context("peers") {
        test("compare an untrusted peer") {
            val untrusted = DiscordFailure.Untrusted(TestIpc.SERVER)

            untrusted shouldBe DiscordFailure.Untrusted(TestIpc.SERVER)
            untrusted.hashCode() shouldBe TestIpc.SERVER.hashCode()
            untrusted shouldNotBe DiscordFailure.NotRunning
            untrusted.toString() shouldBe "Untrusted(${TestIpc.SERVER})"
        }
    }
})
