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

import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.core.user.DiscordUserId
import com.davils.kisc.testing.internal.WireFrame
import com.davils.kisc.testing.internal.WireFraming
import com.davils.konnect.ipc.client.IpcConnectResult
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.ipc.core.framing.IpcFramedConnection
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Duration.Companion.milliseconds

private const val MAX_FRAME: Int = 1024 * 1024
private const val INVALID_CLIENT: Int = 4000
private const val SET_ACTIVITY: String =
    """{"cmd":"SET_ACTIVITY","nonce":"1","args":{"pid":1,"activity":{"type":0,"details":"Editing","instance":false}}}"""

private suspend fun connectedTo(discord: FakeDiscord): IpcFramedConnection<WireFrame> {
    val connector = discord.connector(discord.endpoint)
    val result = connector.connect().shouldBeInstanceOf<IpcConnectResult.Connected>()
    settle()
    return result.connection.framed(WireFraming(MAX_FRAME))
}

private suspend fun settle() {
    delay(1.milliseconds)
}

private suspend fun IpcFramedConnection<WireFrame>.sendText(opcode: Int, text: String) {
    send(WireFrame(opcode = opcode, payload = text.encodeToByteString()))
}

private suspend fun IpcFramedConnection<WireFrame>.nextText(): Pair<Int, String> {
    val frame = receive().shouldBeInstanceOf<IpcFrameResult.Received<WireFrame>>().frame
    return frame.opcode to frame.payload.decodeToString()
}

class FakeDiscordTest : FunSpec({
    context("connections") {
        test("are accepted only at its endpoint while it is online") {
            runTest {
                val discord = FakeDiscord(backgroundScope)

                discord.connector(IpcAddress.WindowsPipe("other")).connect() shouldBe IpcConnectResult.NotFound
                discord.goOffline()
                discord.connector(discord.endpoint).connect() shouldBe IpcConnectResult.NotFound
                discord.goOnline()
                connectedTo(discord)

                discord.isConnected shouldBe true
                discord.connections shouldBe 1
                discord.toString() shouldContain "connected=true"
                discord.disconnect()
                settle()
                discord.isConnected shouldBe false
            }
        }
    }

    context("handshakes") {
        test("are greeted with the user") {
            runTest {
                val discord = FakeDiscord(backgroundScope)
                val client = connectedTo(discord)

                client.sendText(WireFrame.HANDSHAKE, """{"v":1,"client_id":"1"}""")

                val (opcode, text) = client.nextText()
                opcode shouldBe WireFrame.FRAME
                text shouldContain """"evt":"READY""""
                text shouldContain """"username":"kisc""""
            }
        }

        test("are refused or ignored when the test says so") {
            runTest {
                val discord = FakeDiscord(backgroundScope)
                discord.refuseHandshakes(code = INVALID_CLIENT, message = "Invalid Client ID")
                val refused = connectedTo(discord)
                refused.sendText(WireFrame.HANDSHAKE, "{}")
                refused.nextText() shouldBe (WireFrame.CLOSE to """{"code":4000,"message":"Invalid Client ID"}""")

                val quiet = FakeDiscord(backgroundScope)
                quiet.ignoreHandshakes()
                val ignored = connectedTo(quiet)
                ignored.sendText(WireFrame.HANDSHAKE, "{}")
                ignored.sendText(WireFrame.PING, "beat")
                ignored.nextText() shouldBe (WireFrame.PONG to "beat")
            }
        }
    }

    context("commands") {
        test("are recorded and answered") {
            runTest {
                val discord = FakeDiscord(backgroundScope)
                val client = connectedTo(discord)

                client.sendText(WireFrame.FRAME, SET_ACTIVITY)
                client.nextText().second shouldBe """{"cmd":"SET_ACTIVITY","nonce":"1"}"""
                client.sendText(WireFrame.FRAME, """{"cmd":"SET_ACTIVITY","nonce":"2","args":{"pid":1}}""")
                client.nextText()
                client.sendText(WireFrame.FRAME, """{"cmd":"SUBSCRIBE","nonce":"3","evt":"ACTIVITY_JOIN"}""")
                client.nextText()
                client.sendText(WireFrame.FRAME, """{"cmd":"SUBSCRIBE","nonce":"4","evt":"READY"}""")
                client.nextText()
                client.sendText(
                    WireFrame.FRAME,
                    """{"cmd":"SEND_ACTIVITY_JOIN_INVITE","nonce":"5","args":{"user_id":"7"}}""",
                )
                client.nextText()
                client.sendText(
                    WireFrame.FRAME,
                    """{"cmd":"CLOSE_ACTIVITY_REQUEST","nonce":"6","args":{"user_id":"8"}}""",
                )
                client.nextText()
                client.sendText(WireFrame.FRAME, """{"cmd":"CLOSE_ACTIVITY_REQUEST","nonce":"7"}""")
                client.nextText()
                client.sendText(WireFrame.FRAME, """{"cmd":"SET_ACTIVITY","nonce":"8","args":[]}""")
                client.nextText()

                discord.updates.value
                    .first()
                    ?.details shouldBe "Editing"
                discord.activity.value shouldBe null
                discord.subscriptions.value shouldBe setOf(InteractionKind.Join)
                discord.acceptedUsers.value shouldContainExactly listOf(DiscordUserId("7"))
                discord.rejectedUsers.value shouldContainExactly listOf(DiscordUserId("8"))
            }
        }

        test("are rejected, ignored or passed over when the test or the input says so") {
            runTest {
                val discord = FakeDiscord(backgroundScope)
                val client = connectedTo(discord)
                discord.rejectNextCommand(DiscordError(code = 4000, message = "no"))

                client.sendText(WireFrame.FRAME, "{")
                client.sendText(WireFrame.FRAME, "[]")
                client.sendText(WireFrame.FRAME, """{"cmd":"UNKNOWN","nonce":"0"}""")
                client.sendText(WireFrame.FRAME, SET_ACTIVITY)
                client.nextText().second shouldBe
                    """{"cmd":"SET_ACTIVITY","evt":"ERROR","nonce":"1","data":{"code":4000,"message":"no"}}"""
                discord.ignoreCommands()
                client.sendText(WireFrame.FRAME, SET_ACTIVITY)
                discord.updates.first { recorded -> recorded.isNotEmpty() }
                client.sendText(WireFrame.PING, "beat")

                client.nextText() shouldBe (WireFrame.PONG to "beat")
            }
        }
    }

    context("pings and frames") {
        test("ping the presence, count its pongs and end with a close") {
            runTest {
                val discord = FakeDiscord(backgroundScope)
                val client = connectedTo(discord)

                discord.ping()
                client.nextText() shouldBe (WireFrame.PING to "ping")
                discord.sendRaw(WireFrame.FRAME, "raw")
                client.nextText() shouldBe (WireFrame.FRAME to "raw")
                client.sendText(WireFrame.PONG, "ping")
                client.sendText(WireFrame.CLOSE, "{}")
                settle()

                discord.pongs shouldBe 1
                discord.isConnected shouldBe false
                client.receive() shouldBe IpcFrameResult.Closed
            }
        }

        test("ends a connection whose frame is too large") {
            runTest {
                val discord = FakeDiscord(backgroundScope)
                val client = connectedTo(discord)

                client.send(
                    WireFrame(opcode = WireFrame.FRAME, payload = "x".repeat(MAX_FRAME + 1).encodeToByteString()),
                )
                settle()

                discord.isConnected shouldBe false
                WireFrame(
                    opcode = 1,
                    payload = "x".encodeToByteString(),
                ).toString() shouldBe "WireFrame(opcode=1, size=1)"
            }
        }
    }

    context("interactions") {
        test("reach only a presence that subscribed") {
            runTest {
                val discord = FakeDiscord(backgroundScope)
                discord.ping()
                discord.sendRaw(WireFrame.FRAME, "ignored")
                discord.join("j") shouldBe false
                val client = connectedTo(discord)
                discord.spectate("s") shouldBe false

                client.sendText(WireFrame.FRAME, """{"cmd":"SUBSCRIBE","nonce":"1","evt":"ACTIVITY_JOIN_REQUEST"}""")
                client.nextText()

                discord.requestToJoin(FakeDiscord.DEFAULT_USER) shouldBe true
                client.nextText().second shouldContain """"evt":"ACTIVITY_JOIN_REQUEST""""
            }
        }
    }
})
