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

package com.davils.kisc.testing.internal

import com.davils.konnect.ipc.core.connection.IpcConnection
import com.davils.konnect.ipc.core.connection.IpcReadResult
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.ipc.core.framing.IpcFraming
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.ByteStringBuilder
import kotlinx.io.bytestring.append
import kotlinx.io.bytestring.buildByteString

private const val WORD_SIZE: Int = 4
private const val HEADER_SIZE: Int = 2 * WORD_SIZE
private const val BYTE_BITS: Int = 8
private const val BYTE_MASK: Int = 0xFF

internal class WireFraming(private val maxFrameSize: Int) : IpcFraming<WireFrame> {
    override suspend fun receive(connection: IpcConnection): IpcFrameResult<WireFrame> =
        when (val header = connection.readExactly(HEADER_SIZE)) {
            is IpcReadResult.Received -> body(connection, header.bytes)
            is IpcReadResult.Closed -> IpcFrameResult.Closed
            is IpcReadResult.Failed -> IpcFrameResult.Failed(header.error)
        }

    override fun encode(frame: WireFrame): ByteString = buildByteString(HEADER_SIZE + frame.payload.size) {
        appendWord(frame.opcode)
        appendWord(frame.payload.size)
        append(frame.payload)
    }

    private suspend fun body(connection: IpcConnection, header: ByteString): IpcFrameResult<WireFrame> {
        val size = wordAt(header, offset = WORD_SIZE)
        if (size !in 0..maxFrameSize) return IpcFrameResult.TooLarge(size = size.toLong(), maxFrameSize = maxFrameSize)
        return when (val body = connection.readExactly(size)) {
            is IpcReadResult.Received -> IpcFrameResult.Received(WireFrame(wordAt(header, offset = 0), body.bytes))
            is IpcReadResult.Closed -> IpcFrameResult.Closed
            is IpcReadResult.Failed -> IpcFrameResult.Failed(body.error)
        }
    }

    private fun wordAt(header: ByteString, offset: Int): Int = (0 until WORD_SIZE).fold(0) { word, index ->
        word or (header[offset + index].toInt() and BYTE_MASK shl index * BYTE_BITS)
    }

    private fun ByteStringBuilder.appendWord(value: Int) {
        for (index in 0 until WORD_SIZE) append((value shr index * BYTE_BITS).toByte())
    }
}
