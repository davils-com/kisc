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

package com.davils.kisc.core.internal.protocol

import com.davils.konnect.ipc.core.connection.IpcConnection
import com.davils.konnect.ipc.core.connection.IpcReadResult
import com.davils.konnect.ipc.core.connection.IpcSystemError
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.ipc.core.framing.IpcFraming
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.ByteStringBuilder
import kotlinx.io.bytestring.append
import kotlinx.io.bytestring.buildByteString

private const val WORD_SIZE: Int = 4
private const val HEADER_SIZE: Int = 2 * WORD_SIZE
private const val BYTE_BITS: Int = 8
private const val BYTE_MASK: Long = 0xFF

internal class DiscordFraming(private val maxFrameSize: Int) : IpcFraming<DiscordFrame> {
    override suspend fun receive(connection: IpcConnection): IpcFrameResult<DiscordFrame> =
        when (val header = connection.readExactly(HEADER_SIZE)) {
            is IpcReadResult.Received -> framed(connection, header.bytes)
            is IpcReadResult.Closed -> IpcFrameResult.Closed
            is IpcReadResult.Failed -> IpcFrameResult.Failed(header.error)
        }

    override fun encode(frame: DiscordFrame): ByteString {
        require(frame.payload.size <= maxFrameSize) {
            "A frame of ${frame.payload.size} bytes exceeds the limit of $maxFrameSize"
        }
        return buildByteString(HEADER_SIZE + frame.payload.size) {
            appendWord(frame.opcode.code)
            appendWord(frame.payload.size)
            append(frame.payload)
        }
    }

    override fun toString(): String = "DiscordFraming(maxFrameSize=$maxFrameSize)"

    private suspend fun framed(connection: IpcConnection, header: ByteString): IpcFrameResult<DiscordFrame> {
        val code = wordAt(header, offset = 0)
        val opcode = DiscordOpcode.of(code)
        val size = wordAt(header, offset = WORD_SIZE)
        if (opcode == null || size > maxFrameSize) return refused(connection, opcode, size)
        return when (val body = connection.readExactly(size.toInt())) {
            is IpcReadResult.Received -> IpcFrameResult.Received(DiscordFrame(opcode, body.bytes))
            is IpcReadResult.Closed -> IpcFrameResult.Closed
            is IpcReadResult.Failed -> IpcFrameResult.Failed(body.error)
        }
    }

    private fun refused(connection: IpcConnection, opcode: DiscordOpcode?, size: Long): IpcFrameResult<DiscordFrame> {
        connection.close()
        if (opcode == null) return IpcFrameResult.Failed(IpcSystemError(code = null, description = UNKNOWN_OPCODE))
        return IpcFrameResult.TooLarge(size = size, maxFrameSize = maxFrameSize)
    }

    private fun wordAt(header: ByteString, offset: Int): Long = (0 until WORD_SIZE).fold(0L) { word, index ->
        word or (header[offset + index].toLong() and BYTE_MASK shl index * BYTE_BITS)
    }

    private fun ByteStringBuilder.appendWord(value: Int) {
        for (index in 0 until WORD_SIZE) append((value shr index * BYTE_BITS).toByte())
    }

    private companion object {
        const val UNKNOWN_OPCODE: String = "Discord sent a frame with an unknown opcode"
    }
}
