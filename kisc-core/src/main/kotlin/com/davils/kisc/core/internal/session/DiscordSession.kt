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

import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kisc.core.interaction.JoinResponder
import com.davils.kisc.core.internal.protocol.DiscordCodec
import com.davils.kisc.core.internal.protocol.DiscordFrame
import com.davils.kisc.core.internal.protocol.DiscordOpcode
import com.davils.kisc.core.internal.protocol.DiscordProtocol
import com.davils.kisc.core.internal.protocol.dto.CloseDto
import com.davils.kisc.core.internal.protocol.dto.EmptyArgsDto
import com.davils.kisc.core.internal.protocol.dto.ErrorDto
import com.davils.kisc.core.internal.protocol.dto.JoinReplyArgsDto
import com.davils.kisc.core.internal.protocol.dto.JoinReplyCommandDto
import com.davils.kisc.core.internal.protocol.dto.JoinRequestDto
import com.davils.kisc.core.internal.protocol.dto.MessageDto
import com.davils.kisc.core.internal.protocol.dto.SecretDto
import com.davils.kisc.core.internal.protocol.dto.SetActivityArgsDto
import com.davils.kisc.core.internal.protocol.dto.SetActivityCommandDto
import com.davils.kisc.core.internal.protocol.dto.SubscribeCommandDto
import com.davils.kisc.core.internal.protocol.mapper.FailureMapper
import com.davils.kisc.core.internal.protocol.mapper.UserMapper
import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.konnect.ipc.core.connection.IpcWriteResult
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.ipc.core.framing.IpcFramedConnection
import com.davils.kore.core.identity.Uuid
import com.davils.kore.core.identity.generator.UuidGenerator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.serializer
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration

internal class DiscordSession(
    private val connection: IpcFramedConnection<DiscordFrame>,
    val user: DiscordUser,
    val endpoint: IpcAddress,
    private val nonces: UuidGenerator<Uuid>,
    private val responseTimeout: Duration,
    private val responder: JoinResponder,
    private val onInteraction: (Interaction) -> Unit,
) {
    private val pending = ConcurrentHashMap<String, CompletableDeferred<CommandResponse>>()

    suspend fun listen(): DiscordFailure {
        var ending: DiscordFailure? = null
        while (ending == null) ending = handled(connection.receive())
        abandon()
        return ending
    }

    suspend fun setActivity(processId: Long, activity: JsonObject?): CommandResponse =
        request(serializer<SetActivityCommandDto>()) { nonce ->
            SetActivityCommandDto(
                nonce = nonce,
                args = SetActivityArgsDto(pid = processId, activity = activity),
                cmd = DiscordProtocol.SET_ACTIVITY,
            )
        }

    suspend fun subscribe(event: String): CommandResponse = request(serializer<SubscribeCommandDto>()) { nonce ->
        SubscribeCommandDto(nonce = nonce, evt = event, args = EmptyArgsDto, cmd = DiscordProtocol.SUBSCRIBE)
    }

    suspend fun reply(command: String, user: DiscordUserId): CommandResponse =
        request(serializer<JoinReplyCommandDto>()) { nonce ->
            JoinReplyCommandDto(nonce = nonce, cmd = command, args = JoinReplyArgsDto(userId = user.value))
        }

    fun close() {
        connection.close()
        abandon()
    }

    override fun toString(): String = "DiscordSession(user=$user, endpoint=$endpoint)"

    private suspend fun <T> request(serializer: SerializationStrategy<T>, command: (String) -> T): CommandResponse {
        val nonce = nonces.next().toString()
        val response = CompletableDeferred<CommandResponse>()
        pending[nonce] = response
        if (!sent(DiscordOpcode.Frame, DiscordCodec.encode(serializer, command(nonce)))) return lost(nonce)
        return withTimeoutOrNull(responseTimeout) { response.await() } ?: lost(nonce)
    }

    private fun lost(nonce: String): CommandResponse {
        pending.remove(nonce)
        connection.close()
        return CommandResponse.Lost
    }

    private suspend fun sent(opcode: DiscordOpcode, payload: ByteString): Boolean =
        connection.send(DiscordFrame(opcode, payload)) == IpcWriteResult.Written

    private suspend fun handled(result: IpcFrameResult<DiscordFrame>): DiscordFailure? {
        val frame = (result as? IpcFrameResult.Received)?.frame ?: return FailureMapper.ended(result)
        return when (frame.opcode) {
            DiscordOpcode.Frame -> dispatched(frame.payload)
            DiscordOpcode.Ping -> ponged(frame.payload)
            DiscordOpcode.Close -> closedBy(frame.payload)
            DiscordOpcode.Handshake, DiscordOpcode.Pong -> null
        }
    }

    private suspend fun ponged(payload: ByteString): DiscordFailure? =
        DiscordFailure.ConnectionLost.takeUnless { sent(DiscordOpcode.Pong, payload) }

    private fun closedBy(payload: ByteString): DiscordFailure {
        val reason = DiscordCodec.decode(serializer<CloseDto>(), payload)
        return FailureMapper.closed(reason)
    }

    private fun dispatched(payload: ByteString): DiscordFailure? {
        val message = DiscordCodec.decode(serializer<MessageDto>(), payload)
        message?.let { decoded -> route(decoded) }
        return null
    }

    private fun route(message: MessageDto) {
        val nonce = message.nonce
        if (nonce == null) {
            interactionOf(message)?.let(onInteraction)
            return
        }
        pending.remove(nonce)?.complete(responseOf(message))
    }

    private fun responseOf(message: MessageDto): CommandResponse {
        if (message.evt != DiscordProtocol.ERROR) return CommandResponse.Succeeded
        val error = DiscordCodec.decode(serializer<ErrorDto>(), message.data)
        return CommandResponse.Failed(FailureMapper.error(error))
    }

    private fun interactionOf(message: MessageDto): Interaction? {
        val announced = DiscordProtocol.kindOf(message.evt)
        val kind = announced?.takeIf { message.cmd == DiscordProtocol.DISPATCH } ?: return null
        val secret = secretOf(message)
        return when (kind) {
            InteractionKind.Join -> secret?.let { declared -> Interaction.Join(declared) }
            InteractionKind.Spectate -> secret?.let { declared -> Interaction.Spectate(declared) }
            InteractionKind.JoinRequest -> requestOf(message)
        }
    }

    private fun secretOf(message: MessageDto): String? {
        val dto = DiscordCodec.decode(serializer<SecretDto>(), message.data)
        return dto?.secret
    }

    private fun requestOf(message: MessageDto): Interaction? {
        val request = DiscordCodec.decode(serializer<JoinRequestDto>(), message.data)
        return request?.let { declared -> Interaction.JoinRequest(UserMapper.toDomain(declared.user), responder) }
    }

    private fun abandon() {
        pending.values.forEach { response -> response.complete(CommandResponse.Lost) }
        pending.clear()
    }
}
