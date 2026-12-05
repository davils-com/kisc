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
import com.davils.kisc.core.internal.protocol.DiscordCodec
import com.davils.kisc.core.internal.protocol.DiscordFrame
import com.davils.kisc.core.internal.protocol.DiscordOpcode
import com.davils.kisc.core.internal.protocol.DiscordProtocol
import com.davils.kisc.core.internal.protocol.dto.CloseDto
import com.davils.kisc.core.internal.protocol.dto.HandshakeDto
import com.davils.kisc.core.internal.protocol.dto.MessageDto
import com.davils.kisc.core.internal.protocol.dto.ReadyDto
import com.davils.kisc.core.internal.protocol.mapper.FailureMapper
import com.davils.kisc.core.internal.protocol.mapper.UserMapper
import com.davils.konnect.ipc.core.connection.IpcWriteResult
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.ipc.core.framing.IpcFramedConnection
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.serializer
import kotlin.time.Duration

private const val MALFORMED_READY: String = "Discord announced readiness without a readable user"

internal class DiscordHandshake(private val application: ApplicationId, private val timeout: Duration) {
    suspend fun perform(connection: IpcFramedConnection<DiscordFrame>): HandshakeOutcome {
        val greeting = HandshakeDto(clientId = application.value, v = DiscordProtocol.VERSION)
        val hello = DiscordCodec.encode(serializer<HandshakeDto>(), greeting)
        if (connection.send(DiscordFrame(DiscordOpcode.Handshake, hello)) != IpcWriteResult.Written) {
            return HandshakeOutcome.Refused(DiscordFailure.ConnectionLost)
        }
        val outcome = withTimeoutOrNull(timeout) { awaitReady(connection) }
        return outcome ?: HandshakeOutcome.Refused(DiscordFailure.TimedOut)
    }

    private suspend fun awaitReady(connection: IpcFramedConnection<DiscordFrame>): HandshakeOutcome {
        var outcome: HandshakeOutcome? = null
        while (outcome == null) outcome = judged(connection, connection.receive())
        return outcome
    }

    private suspend fun judged(
        connection: IpcFramedConnection<DiscordFrame>,
        result: IpcFrameResult<DiscordFrame>,
    ): HandshakeOutcome? {
        val frame = (result as? IpcFrameResult.Received)?.frame
            ?: return HandshakeOutcome.Refused(FailureMapper.ended(result))
        return when (frame.opcode) {
            DiscordOpcode.Frame -> readyIn(DiscordCodec.decode(serializer<MessageDto>(), frame.payload))
            DiscordOpcode.Close -> refusedBy(frame)
            DiscordOpcode.Ping -> ponged(connection, frame)
            DiscordOpcode.Handshake, DiscordOpcode.Pong -> null
        }
    }

    private fun refusedBy(close: DiscordFrame): HandshakeOutcome {
        val reason = DiscordCodec.decode(serializer<CloseDto>(), close.payload)
        return HandshakeOutcome.Refused(FailureMapper.closed(reason))
    }

    private suspend fun ponged(connection: IpcFramedConnection<DiscordFrame>, ping: DiscordFrame): HandshakeOutcome? {
        val written = connection.send(DiscordFrame(DiscordOpcode.Pong, ping.payload))
        if (written == IpcWriteResult.Written) return null
        return HandshakeOutcome.Refused(DiscordFailure.ConnectionLost)
    }

    private fun readyIn(message: MessageDto?): HandshakeOutcome? {
        val ready = message?.takeIf { declared -> isReady(declared) } ?: return null
        val dto = DiscordCodec.decode(serializer<ReadyDto>(), ready.data)
        val user = dto?.let { declared -> UserMapper.toDomain(declared.user) }
        return user?.let { present -> HandshakeOutcome.Ready(present) }
            ?: HandshakeOutcome.Refused(DiscordFailure.ProtocolViolation(MALFORMED_READY))
    }

    private fun isReady(message: MessageDto): Boolean =
        message.cmd == DiscordProtocol.DISPATCH && message.evt == DiscordProtocol.READY
}
