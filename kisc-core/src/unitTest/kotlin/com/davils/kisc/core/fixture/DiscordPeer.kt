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

package com.davils.kisc.core.fixture

import com.davils.kisc.core.internal.protocol.DiscordCodec
import com.davils.kisc.core.internal.protocol.DiscordFrame
import com.davils.kisc.core.internal.protocol.DiscordFraming
import com.davils.kisc.core.internal.protocol.DiscordOpcode
import com.davils.kisc.core.internal.protocol.dto.MessageDto
import com.davils.konnect.ipc.core.connection.IpcConnection
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.serializer

internal const val MAX_FRAME: Int = 1024 * 1024

internal class DiscordPeer(connection: IpcConnection) {
    private val framed = connection.framed(DiscordFraming(MAX_FRAME))

    suspend fun next(): DiscordFrame {
        val result = framed.receive()
        check(result is IpcFrameResult.Received) { "expected a frame, but got $result" }
        return result.frame
    }

    suspend fun nextText(): String = next().payload.decodeToString()

    suspend fun command(): MessageDto {
        val frame = next()
        return checkNotNull(DiscordCodec.decode(serializer<MessageDto>(), frame.payload)) { "unreadable $frame" }
    }

    suspend fun answer(command: MessageDto, evt: String? = null, data: JsonElement? = null) {
        message(messageOf(cmd = command.cmd, evt = evt, nonce = command.nonce, data = data))
    }

    suspend fun message(message: MessageDto) {
        val payload = DiscordCodec.encode(serializer<MessageDto>(), message)
        framed.send(DiscordFrame(opcode = DiscordOpcode.Frame, payload = payload))
    }

    suspend fun send(opcode: DiscordOpcode, payload: String) {
        framed.send(DiscordFrame(opcode = opcode, payload = payload.encodeToByteString()))
    }

    fun close() {
        framed.close()
    }
}
