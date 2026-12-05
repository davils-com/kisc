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

@file:OptIn(DavilsInternal::class)

package com.davils.kisc.core.internal.protocol

import com.davils.kisc.core.fixture.MAX_FRAME
import com.davils.konnect.ipc.core.connection.IpcConnection
import com.davils.konnect.ipc.core.connection.IpcSystemError
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.ipc.core.transport.IpcChannelRead
import com.davils.konnect.testing.ipc.ScriptedChannel
import com.davils.konnect.testing.ipc.TestIpc
import com.davils.kore.core.annotation.DavilsInternal
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.property.Arb
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.byteArray
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val SMALL_FRAME: Int = 64
private const val HEADER: Int = 8
private const val MAX_WORD: Long = 0xFFFF_FFFFL
private const val UNKNOWN_OPCODE: Int = 9
private val broken = IpcSystemError(code = null, description = "broken")
private val framing = DiscordFraming(SMALL_FRAME)

private fun frameOf(opcode: DiscordOpcode, payload: String): DiscordFrame =
    DiscordFrame(opcode = opcode, payload = payload.encodeToByteString())

private fun header(opcode: Long, size: Long): ByteString {
    val bytes = ByteArray(HEADER)
    for (index in 0 until Int.SIZE_BYTES) {
        bytes[index] = (opcode shr index * Byte.SIZE_BITS).toByte()
        bytes[index + Int.SIZE_BYTES] = (size shr index * Byte.SIZE_BITS).toByte()
    }
    return ByteString(bytes)
}

private fun scripted(reads: List<IpcChannelRead>, data: ByteArray = ByteArray(0)): IpcConnection =
    IpcConnection(ScriptedChannel(reads = reads, data = data), bufferSize = MAX_FRAME)

class DiscordFramingTest : FunSpec({
    context("writing a frame") {
        test("puts the opcode and the length in little endian before the payload") {
            val bytes = framing.encode(frameOf(DiscordOpcode.Frame, "{}")).toByteArray()

            bytes.toList() shouldBe listOf<Byte>(1, 0, 0, 0, 2, 0, 0, 0, '{'.code.toByte(), '}'.code.toByte())
        }

        test("refuses a payload above the limit") {
            val oversized = frameOf(DiscordOpcode.Frame, "x".repeat(SMALL_FRAME + 1))

            shouldThrow<IllegalArgumentException> { framing.encode(oversized) }
            framing.toString() shouldContain "64"
        }
    }

    context("reading a frame") {
        test("gives back every frame it wrote") {
            runTest {
                checkAll(Arb.enum<DiscordOpcode>(), Arb.byteArray(Arb.int(0..SMALL_FRAME), Arb.byte())) {
                        opcode,
                        bytes,
                    ->
                    val pair = TestIpc.connections()
                    val frame = DiscordFrame(opcode = opcode, payload = ByteString(bytes))
                    pair.server.write(framing.encode(frame))

                    framing.receive(pair.client) shouldBe IpcFrameResult.Received(frame)
                }
            }
        }

        test("refuses every header beyond the limit or with an unknown opcode and closes the connection") {
            runTest {
                checkAll(genA = Arb.long(0L..MAX_WORD), genB = Arb.long(SMALL_FRAME + 1L..MAX_WORD)) { opcode, size ->
                    val pair = TestIpc.connections()
                    pair.server.write(header(opcode = opcode, size = size))

                    val result = framing.receive(pair.client)

                    val isKnown = DiscordOpcode.of(opcode) != null
                    val expected = IpcFrameResult.TooLarge(size = size, maxFrameSize = SMALL_FRAME)
                    if (isKnown) result shouldBe expected
                    pair.client.isOpen shouldBe false
                }
            }
        }

        test("refuses an unknown opcode with a constant reason") {
            runTest {
                val pair = TestIpc.connections()
                pair.server.write(header(opcode = UNKNOWN_OPCODE.toLong(), size = 0))

                framing.receive(pair.client) shouldBe IpcFrameResult.Failed(
                    IpcSystemError(code = null, description = "Discord sent a frame with an unknown opcode"),
                )
                pair.client.isOpen shouldBe false
            }
        }

        test("ends with the connection, also inside a frame") {
            runTest {
                val before = TestIpc.connections()
                before.server.close()
                val inside = TestIpc.connections()
                inside.server.write(header(opcode = 1, size = 10))
                inside.server.close()

                framing.receive(before.client) shouldBe IpcFrameResult.Closed
                framing.receive(inside.client) shouldBe IpcFrameResult.Closed
            }
        }

        test("passes on a read that failed in the header or in the payload") {
            runTest {
                val inHeader = scripted(reads = listOf(IpcChannelRead.Failed(broken)))
                val inPayload = scripted(
                    reads = listOf(IpcChannelRead.Read(HEADER), IpcChannelRead.Failed(broken)),
                    data = header(opcode = 1, size = 4).toByteArray(),
                )

                framing.receive(inHeader) shouldBe IpcFrameResult.Failed(broken)
                framing.receive(inPayload) shouldBe IpcFrameResult.Failed(broken)
            }
        }
    }
})
