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

import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.internal.protocol.dto.CloseDto
import com.davils.kisc.core.internal.protocol.dto.ErrorDto
import com.davils.kisc.core.outcome.DiscordError
import com.davils.konnect.ipc.client.IpcConnectResult
import com.davils.konnect.ipc.core.framing.IpcFrameResult

private const val MALFORMED_CLOSE: String = "Discord closed the connection without a readable reason"
private const val MALFORMED_ERROR: String = "Discord answered with an unreadable error"
private const val UNEXPECTED_FRAME: String = "Discord sent a frame where the connection should have ended"
private const val UNKNOWN_ERROR: Int = 1000

internal object FailureMapper {
    fun refused(result: IpcConnectResult): DiscordFailure = when (result) {
        is IpcConnectResult.Connected -> DiscordFailure.ConnectionLost
        is IpcConnectResult.NotFound -> DiscordFailure.NotRunning
        is IpcConnectResult.AccessDenied -> DiscordFailure.AccessDenied
        is IpcConnectResult.TimedOut -> DiscordFailure.TimedOut
        is IpcConnectResult.ServerRejected -> DiscordFailure.Untrusted(result.peer)
        is IpcConnectResult.Unavailable -> DiscordFailure.Unavailable(result.reason)
        is IpcConnectResult.Failed -> DiscordFailure.Failed(result.error)
    }

    fun closed(close: CloseDto?): DiscordFailure {
        val reason = close ?: return DiscordFailure.ProtocolViolation(MALFORMED_CLOSE)
        return DiscordFailure.Rejected(reason.code, reason.message.orEmpty())
    }

    fun ended(result: IpcFrameResult<*>): DiscordFailure = when (result) {
        is IpcFrameResult.Received -> DiscordFailure.ProtocolViolation(UNEXPECTED_FRAME)
        is IpcFrameResult.Closed -> DiscordFailure.ConnectionLost
        is IpcFrameResult.TooLarge -> DiscordFailure.ProtocolViolation(tooLarge(result))
        is IpcFrameResult.Failed -> DiscordFailure.Failed(result.error)
    }

    fun error(error: ErrorDto?): DiscordError {
        val reason = error ?: return DiscordError(UNKNOWN_ERROR, MALFORMED_ERROR)
        return DiscordError(reason.code, reason.message.orEmpty())
    }

    private fun tooLarge(result: IpcFrameResult.TooLarge): String =
        "a frame of ${result.size} bytes exceeds the limit of ${result.maxFrameSize}"
}
