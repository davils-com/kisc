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

package com.davils.kisc.core.internal.protocol.mapper

import com.davils.kisc.core.activity.ActivityType
import com.davils.kisc.core.activity.StatusDisplay
import com.davils.kisc.core.activity.activity
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.internal.protocol.DiscordFrame
import com.davils.kisc.core.internal.protocol.DiscordOpcode
import com.davils.kisc.core.internal.protocol.dto.CloseDto
import com.davils.kisc.core.internal.protocol.dto.ErrorDto
import com.davils.kisc.core.internal.protocol.dto.UserDto
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import com.davils.konnect.ipc.client.IpcConnectResult
import com.davils.konnect.ipc.core.connection.IpcSystemError
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.testing.ipc.TestIpc
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.io.bytestring.ByteString
import kotlin.time.Instant

private const val WATCHING: Int = 3
private const val REJECTED: Int = 4000
private const val UNKNOWN_ERROR: Int = 1000
private const val OVERSIZED: Long = 10
private const val LIMIT: Int = 5
private val error = IpcSystemError(code = 2, description = "no such file")

class MapperTest : FunSpec({
    context("activities") {
        test("write every field Discord knows") {
            val full = activity {
                type = ActivityType.Competing
                details = "Editing Main.kt"
                detailsUrl = "https://example.com/d"
                state = "Workspace kisc"
                stateUrl = "https://example.com/s"
                statusDisplay = StatusDisplay.State
                timestamps {
                    start = Instant.fromEpochMilliseconds(1_000)
                    end = Instant.fromEpochMilliseconds(2_000)
                }
                largeImage("large") {
                    text = "Large"
                    url = "https://example.com/l"
                }
                party {
                    id = "party"
                    size(current = 1, max = 2)
                }
                secrets {
                    join = "join"
                    spectate = "spectate"
                    match = "match"
                }
                button(label = "Open", url = "https://example.com")
                isInstance = true
            }

            val text = ActivityMapper.toJson(full).toString()

            text shouldBe """{"type":5,"details":"Editing Main.kt","details_url":"https://example.com/d",""" +
                """"state":"Workspace kisc","state_url":"https://example.com/s","status_display_type":1,""" +
                """"timestamps":{"start":1000,"end":2000},"assets":{"large_image":"large","large_text":"Large",""" +
                """"large_url":"https://example.com/l"},"party":{"id":"party","size":[1,2]},""" +
                """"secrets":{"join":"join","spectate":"spectate","match":"match"},""" +
                """"buttons":[{"label":"Open","url":"https://example.com"}],"instance":true}"""
        }

        test("leave out what is not set") {
            val small = activity {
                type = ActivityType.Listening
                smallImage("small")
                party { }
                timestamps { }
            }

            val text = ActivityMapper.toJson(small).toString()

            text shouldBe """{"type":2,"timestamps":{},"assets":{"small_image":"small"},"party":{},"instance":false}"""
        }

        test("write the codes of every type and display") {
            ActivityCodes.codeOf(ActivityType.Playing) shouldBe 0
            ActivityCodes.codeOf(ActivityType.Watching) shouldBe WATCHING
            ActivityCodes.codeOf(StatusDisplay.Name) shouldBe 0
            ActivityCodes.codeOf(StatusDisplay.Details) shouldBe 2
        }
    }

    context("users") {
        test("read every field") {
            UserMapper.toDomain(UserDto(id = "1", username = "u", globalName = "G", avatar = "a")) shouldBe
                DiscordUser(id = DiscordUserId("1"), username = "u", globalName = "G", avatar = "a")
        }
    }

    context("failures") {
        test("map every refused connection") {
            FailureMapper.refused(IpcConnectResult.Connected(TestIpc.connections().client)) shouldBe
                DiscordFailure.ConnectionLost
            FailureMapper.refused(IpcConnectResult.NotFound) shouldBe DiscordFailure.NotRunning
            FailureMapper.refused(IpcConnectResult.AccessDenied) shouldBe DiscordFailure.AccessDenied
            FailureMapper.refused(IpcConnectResult.TimedOut) shouldBe DiscordFailure.TimedOut
            FailureMapper.refused(IpcConnectResult.ServerRejected(TestIpc.SERVER)) shouldBe
                DiscordFailure.Untrusted(TestIpc.SERVER)
            FailureMapper.refused(IpcConnectResult.Unavailable("none")) shouldBe DiscordFailure.Unavailable("none")
            FailureMapper.refused(IpcConnectResult.Failed(error)) shouldBe DiscordFailure.Failed(error)
        }

        test("map every ending of a connection") {
            val frame = DiscordFrame(opcode = DiscordOpcode.Frame, payload = ByteString())
            FailureMapper.ended(IpcFrameResult.Received(frame)).shouldBeInstanceOf<DiscordFailure.ProtocolViolation>()
            FailureMapper.ended(IpcFrameResult.Closed) shouldBe DiscordFailure.ConnectionLost
            FailureMapper.ended(IpcFrameResult.TooLarge(size = OVERSIZED, maxFrameSize = LIMIT)) shouldBe
                DiscordFailure.ProtocolViolation("a frame of 10 bytes exceeds the limit of 5")
            FailureMapper.ended(IpcFrameResult.Failed(error)) shouldBe DiscordFailure.Failed(error)
        }

        test("map closes and errors with or without a reason") {
            val reason = CloseDto(code = REJECTED, message = "m")
            val silent = CloseDto(code = REJECTED, message = null)
            FailureMapper.closed(reason) shouldBe DiscordFailure.Rejected(code = REJECTED, message = "m")
            FailureMapper.closed(silent) shouldBe DiscordFailure.Rejected(code = REJECTED, message = "")
            FailureMapper.closed(null).shouldBeInstanceOf<DiscordFailure.ProtocolViolation>()
            val error = ErrorDto(code = REJECTED, message = "m")
            val bare = ErrorDto(code = REJECTED, message = null)
            FailureMapper.error(error) shouldBe DiscordError(code = REJECTED, message = "m")
            FailureMapper.error(bare) shouldBe DiscordError(code = REJECTED, message = "")
            FailureMapper.error(null).code shouldBe UNKNOWN_ERROR
        }
    }
})
