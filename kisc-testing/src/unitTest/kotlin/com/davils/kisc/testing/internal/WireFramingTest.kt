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

package com.davils.kisc.testing.internal

import com.davils.konnect.ipc.core.connection.IpcConnection
import com.davils.konnect.ipc.core.connection.IpcSystemError
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.ipc.core.transport.IpcChannelRead
import com.davils.konnect.testing.ipc.ScriptedChannel
import com.davils.konnect.testing.ipc.TestIpc
import com.davils.kore.core.annotation.DavilsInternal
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.bytestring.ByteString

private const val HEADER: Int = 8
private const val BUFFER: Int = 1024
private const val LIMIT: Int = 16
private val framing = WireFraming(LIMIT)
private val broken = IpcSystemError(code = null, description = "broken")

private fun header(opcode: Int, size: Int): ByteString {
    val bytes = ByteArray(HEADER)
    for (index in 0 until Int.SIZE_BYTES) {
        bytes[index] = (opcode shr index * Byte.SIZE_BITS).toByte()
        bytes[index + Int.SIZE_BYTES] = (size shr index * Byte.SIZE_BITS).toByte()
    }
    return ByteString(bytes)
}

private fun scripted(reads: List<IpcChannelRead>, data: ByteArray = ByteArray(0)): IpcConnection =
    IpcConnection(ScriptedChannel(reads = reads, data = data), bufferSize = BUFFER)

class WireFramingTest : FunSpec({
    context("reading") {
        test("refuses frames beyond the limit and negative sizes") {
            runTest {
                val large = TestIpc.connections()
                large.server.write(header(opcode = 1, size = LIMIT + 1))
                val negative = TestIpc.connections()
                negative.server.write(header(opcode = 1, size = -1))

                framing.receive(large.client).shouldBeInstanceOf<IpcFrameResult.TooLarge>()
                framing.receive(negative.client).shouldBeInstanceOf<IpcFrameResult.TooLarge>()
            }
        }

        test("ends with the connection, also inside a frame") {
            runTest {
                val before = TestIpc.connections()
                before.server.close()
                val inside = TestIpc.connections()
                inside.server.write(header(opcode = 1, size = LIMIT))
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
                    data = header(opcode = 1, size = 2).toByteArray(),
                )

                framing.receive(inHeader) shouldBe IpcFrameResult.Failed(broken)
                framing.receive(inPayload) shouldBe IpcFrameResult.Failed(broken)
            }
        }
    }
})
