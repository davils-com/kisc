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

import kotlinx.io.bytestring.ByteString

internal class WireFrame(val opcode: Int, val payload: ByteString) {
    override fun toString(): String = "WireFrame(opcode=$opcode, size=${payload.size})"

    companion object {
        const val HANDSHAKE: Int = 0
        const val FRAME: Int = 1
        const val CLOSE: Int = 2
        const val PING: Int = 3
        const val PONG: Int = 4
    }
}
