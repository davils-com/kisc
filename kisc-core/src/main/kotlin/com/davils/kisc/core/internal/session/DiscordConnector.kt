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

import com.davils.kisc.core.DiscordTransport
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.internal.protocol.DiscordFrame
import com.davils.kisc.core.internal.protocol.DiscordFraming
import com.davils.kisc.core.internal.protocol.mapper.FailureMapper
import com.davils.konnect.ipc.client.IpcConnectResult
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.konnect.ipc.core.connection.IpcConnection
import com.davils.konnect.ipc.core.framing.IpcFramedConnection

private const val NO_ENDPOINTS: String = "there is no place to look for Discord on this platform"

internal class DiscordConnector(
    private val transport: DiscordTransport,
    private val endpoints: DiscordEndpoints,
    private val handshake: DiscordHandshake,
    private val framing: DiscordFraming,
) {
    suspend fun connect(): ConnectAttempt {
        val candidates = endpoints.candidates()
        if (candidates.isEmpty()) return ConnectAttempt.Failed(DiscordFailure.Unavailable(NO_ENDPOINTS))
        return firstReachable(candidates)
    }

    private suspend fun firstReachable(candidates: List<IpcAddress>): ConnectAttempt {
        var failure: DiscordFailure = DiscordFailure.NotRunning
        for (address in candidates) {
            val result = transport.connector(address).connect()
            if (result is IpcConnectResult.Connected) return established(result.connection, address)
            val isFirst = failure == DiscordFailure.NotRunning
            failure = FailureMapper.refused(result).takeIf { isFirst } ?: failure
        }
        return ConnectAttempt.Failed(failure)
    }

    private suspend fun established(connection: IpcConnection, address: IpcAddress): ConnectAttempt {
        val framed = connection.framed(framing)
        return when (val outcome = handshake.perform(framed)) {
            is HandshakeOutcome.Ready -> ConnectAttempt.Established(framed, outcome.user, address)
            is HandshakeOutcome.Refused -> refused(framed, outcome.failure)
        }
    }

    private fun refused(connection: IpcFramedConnection<DiscordFrame>, failure: DiscordFailure): ConnectAttempt {
        connection.close()
        return ConnectAttempt.Failed(failure)
    }
}
