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

private const val HANDSHAKE_CODE: Int = 0
private const val FRAME_CODE: Int = 1
private const val CLOSE_CODE: Int = 2
private const val PING_CODE: Int = 3
private const val PONG_CODE: Int = 4

internal enum class DiscordOpcode(val code: Int) {
    Handshake(HANDSHAKE_CODE),
    Frame(FRAME_CODE),
    Close(CLOSE_CODE),
    Ping(PING_CODE),
    Pong(PONG_CODE),
    ;

    companion object {
        fun of(code: Long): DiscordOpcode? = entries.firstOrNull { opcode -> opcode.code.toLong() == code }
    }
}
