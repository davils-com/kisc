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

import com.davils.konnect.ipc.core.connection.IpcSystemError
import com.davils.konnect.testing.ipc.TestIpc
import com.davils.kore.testing.HostileFragments
import com.davils.kore.testing.isSafeToShow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private const val INVALID_CLIENT: Int = DiscordFailure.Rejected.INVALID_CLIENT_ID
private const val INVALID_ORIGIN: Int = DiscordFailure.Rejected.INVALID_ORIGIN
private const val FIRST: String = "first"
private const val SECOND: String = "second"
private val hostile: String = "x${HostileFragments.ESCAPE}[31m"
private val error = IpcSystemError(code = 1, description = "broken")

class DiscordFailureTest : FunSpec({
    context("permanence") {
        test("knows which failures trying again cannot cure") {
            DiscordFailure.NotRunning.isPermanent shouldBe false
            DiscordFailure.AccessDenied.isPermanent shouldBe false
            DiscordFailure.Untrusted(TestIpc.SERVER).isPermanent shouldBe false
            DiscordFailure.TimedOut.isPermanent shouldBe false
            DiscordFailure.Unavailable(FIRST).isPermanent shouldBe true
            DiscordFailure.Failed(error).isPermanent shouldBe false
            DiscordFailure.ProtocolViolation(FIRST).isPermanent shouldBe false
            DiscordFailure.ConnectionLost.isPermanent shouldBe false
            DiscordFailure.Rejected.PERMANENT_CODES.forEach { code ->
                DiscordFailure.Rejected(code = code, message = FIRST).isPermanent shouldBe true
            }
            val limited = DiscordFailure.Rejected(code = DiscordFailure.Rejected.RATE_LIMITED, message = FIRST)
            limited.isPermanent shouldBe false
        }
    }

    context("identity") {
        test("compares an unavailable platform and a broken protocol by their reason") {
            DiscordFailure.Unavailable(FIRST) shouldBe DiscordFailure.Unavailable(FIRST)
            DiscordFailure.Unavailable(FIRST).hashCode() shouldBe FIRST.hashCode()
            DiscordFailure.Unavailable(FIRST) shouldNotBe DiscordFailure.Unavailable(SECOND)
            DiscordFailure.Unavailable(FIRST) shouldNotBe DiscordFailure.NotRunning
            DiscordFailure.ProtocolViolation(FIRST) shouldNotBe DiscordFailure.NotRunning
            DiscordFailure.ProtocolViolation(FIRST) shouldBe DiscordFailure.ProtocolViolation(FIRST)
            DiscordFailure.ProtocolViolation(FIRST).hashCode() shouldBe FIRST.hashCode()
            DiscordFailure.ProtocolViolation(FIRST) shouldNotBe DiscordFailure.ProtocolViolation(SECOND)
        }

        test("compares a failure of the system by its error") {
            DiscordFailure.Failed(error) shouldBe DiscordFailure.Failed(error)
            DiscordFailure.Failed(error).hashCode() shouldBe error.hashCode()
            DiscordFailure.Failed(error) shouldNotBe DiscordFailure.NotRunning
            DiscordFailure.Failed(error).toString() shouldBe "Failed($error)"
        }

        test("compares a rejection by its code and message") {
            val rejected = DiscordFailure.Rejected(code = INVALID_CLIENT, message = FIRST)

            rejected shouldBe DiscordFailure.Rejected(code = INVALID_CLIENT, message = FIRST)
            rejected.hashCode() shouldBe DiscordFailure.Rejected(code = INVALID_CLIENT, message = FIRST).hashCode()
            rejected shouldNotBe DiscordFailure.Rejected(code = INVALID_ORIGIN, message = FIRST)
            rejected shouldNotBe DiscordFailure.Rejected(code = INVALID_CLIENT, message = SECOND)
            rejected shouldNotBe DiscordFailure.NotRunning
            rejected.toString() shouldBe "Rejected(code=4000, message=\"first\")"
        }
    }

    context("display") {
        test("escapes the text that comes from outside") {
            isSafeToShow(DiscordFailure.Unavailable(hostile).toString()) shouldBe true
            isSafeToShow(DiscordFailure.Rejected(code = INVALID_CLIENT, message = hostile).toString()) shouldBe true
            isSafeToShow(DiscordFailure.ProtocolViolation(hostile).toString()) shouldBe true
        }
    }
})
