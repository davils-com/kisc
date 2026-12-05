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

package com.davils.kisc.core.internal.session.fixture

import com.davils.konnect.ipc.core.connection.IpcWriteResult
import com.davils.konnect.ipc.core.transport.IpcChannel
import com.davils.konnect.ipc.core.transport.IpcChannelRead
import com.davils.konnect.testing.ipc.ScriptedChannel
import com.davils.kore.core.annotation.DavilsInternal
import kotlinx.io.bytestring.ByteString

@OptIn(DavilsInternal::class)
internal class WriteScriptedChannel(
    incoming: List<ByteString>,
    private val writes: List<IpcWriteResult>,
) : IpcChannel by ScriptedChannel(
    reads = incoming.map { bytes -> IpcChannelRead.Read(bytes.size) } + IpcChannelRead.Ended,
    data = incoming.fold(ByteArray(0)) { joined, bytes -> joined + bytes.toByteArray() },
) {
    private var written = 0

    override suspend fun write(source: ByteArray, offset: Int, length: Int): IpcWriteResult {
        val result = writes.getOrElse(written) { IpcWriteResult.Closed }
        written += 1
        return result
    }
}
