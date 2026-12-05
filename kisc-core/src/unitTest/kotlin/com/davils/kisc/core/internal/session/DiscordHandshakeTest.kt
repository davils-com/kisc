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

package com.davils.kisc.core.internal.session

import com.davils.kisc.core.ApplicationId
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.fixture.APPLICATION
import com.davils.kisc.core.fixture.DiscordPeer
import com.davils.kisc.core.fixture.MAX_FRAME
import com.davils.kisc.core.fixture.dispatched
import com.davils.kisc.core.fixture.messageOf
import com.davils.kisc.core.fixture.readyMessage
import com.davils.kisc.core.internal.protocol.DiscordFrame
import com.davils.kisc.core.internal.protocol.DiscordFraming
import com.davils.kisc.core.internal.protocol.DiscordOpcode
import com.davils.kisc.core.internal.protocol.DiscordProtocol
import com.davils.kisc.core.internal.session.fixture.WriteScriptedChannel
import com.davils.kisc.testing.FakeDiscord
import com.davils.konnect.ipc.core.connection.IpcConnection
import com.davils.konnect.ipc.core.connection.IpcWriteResult
import com.davils.konnect.ipc.core.framing.IpcFramedConnection
import com.davils.konnect.testing.ipc.TestIpc
import com.davils.kore.core.annotation.DavilsInternal
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Duration.Companion.seconds

private const val HEADER: Int = 8
private const val INVALID_CLIENT: Int = 4000
private val framing = DiscordFraming(MAX_FRAME)
private val handshake = DiscordHandshake(ApplicationId(APPLICATION), timeout = 5.seconds)
private val ready = HandshakeOutcome.Ready(FakeDiscord.DEFAULT_USER)
private val lost = HandshakeOutcome.Refused(DiscordFailure.ConnectionLost)

private fun framedPair(): Pair<IpcFramedConnection<DiscordFrame>, DiscordPeer> {
    val pair = TestIpc.connections()
    return pair.client.framed(framing) to DiscordPeer(pair.server)
}

@OptIn(DavilsInternal::class)
private fun scripted(vararg frames: DiscordFrame): IpcFramedConnection<DiscordFrame> {
    val incoming = frames.flatMap { frame ->
        val bytes = framing.encode(frame)
        listOf(bytes.substring(startIndex = 0, endIndex = HEADER), bytes.substring(HEADER))
    }
    val channel = WriteScriptedChannel(incoming = incoming, writes = listOf(IpcWriteResult.Written))
    return IpcConnection(channel, MAX_FRAME).framed(framing)
}

class DiscordHandshakeTest : FunSpec({
    context("greeting Discord") {
        test("introduces the application and is ready once Discord names its user") {
            runTest {
                val (client, discord) = framedPair()
                discord.message(readyMessage)

                handshake.perform(client) shouldBe ready

                val hello = discord.next()
                hello.opcode shouldBe DiscordOpcode.Handshake
                hello.payload.decodeToString() shouldBe """{"client_id":"123456789012345678","v":1}"""
            }
        }

        test("answers pings and passes over everything that is no announcement") {
            runTest {
                val (client, discord) = framedPair()
                discord.send(DiscordOpcode.Ping, "beat")
                discord.send(DiscordOpcode.Pong, "late")
                discord.send(DiscordOpcode.Handshake, "{}")
                discord.send(DiscordOpcode.Frame, "{")
                discord.message(dispatched(DiscordProtocol.ACTIVITY_JOIN))
                discord.message(messageOf(cmd = DiscordProtocol.SET_ACTIVITY, evt = DiscordProtocol.READY))
                discord.message(readyMessage)

                handshake.perform(client) shouldBe ready

                discord.next().opcode shouldBe DiscordOpcode.Handshake
                discord.next() shouldBe DiscordFrame(opcode = DiscordOpcode.Pong, payload = "beat".encodeToByteString())
            }
        }

        test("is refused by what Discord closes with") {
            runTest {
                val (client, discord) = framedPair()
                discord.send(DiscordOpcode.Close, """{"code":4000,"message":"Invalid Client ID"}""")

                handshake.perform(client) shouldBe HandshakeOutcome.Refused(
                    DiscordFailure.Rejected(code = INVALID_CLIENT, message = "Invalid Client ID"),
                )
            }
        }

        test("is refused by an announcement without a readable user") {
            runTest {
                val (client, discord) = framedPair()
                discord.message(dispatched(DiscordProtocol.READY))

                val refused = handshake.perform(client).shouldBeInstanceOf<HandshakeOutcome.Refused>()

                refused.failure.shouldBeInstanceOf<DiscordFailure.ProtocolViolation>()
            }
        }

        test("gives up when Discord stays silent") {
            runTest {
                val (client, _) = framedPair()

                handshake.perform(client) shouldBe HandshakeOutcome.Refused(DiscordFailure.TimedOut)
            }
        }

        test("loses a connection that ends, that it cannot greet or that it cannot answer") {
            runTest {
                @OptIn(DavilsInternal::class)
                val silent = IpcConnection(WriteScriptedChannel(emptyList(), emptyList()), MAX_FRAME)
                val ping = DiscordFrame(opcode = DiscordOpcode.Ping, payload = "beat".encodeToByteString())

                handshake.perform(scripted()) shouldBe lost
                handshake.perform(silent.framed(framing)) shouldBe lost
                handshake.perform(scripted(ping)) shouldBe lost
            }
        }
    }
})
