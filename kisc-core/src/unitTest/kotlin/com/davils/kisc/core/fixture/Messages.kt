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

import com.davils.kisc.core.internal.protocol.DiscordProtocol
import com.davils.kisc.core.internal.protocol.dto.MessageDto
import com.davils.kisc.core.internal.protocol.dto.ReadyDto
import com.davils.kisc.core.internal.protocol.dto.UserDto
import com.davils.kisc.testing.FakeDiscord
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.serializer

internal fun messageOf(
    cmd: String? = null,
    evt: String? = null,
    nonce: String? = null,
    data: JsonElement? = null,
): MessageDto = MessageDto(cmd = cmd, evt = evt, nonce = nonce, args = null, data = data)

internal fun dispatched(event: String, data: JsonElement? = null): MessageDto =
    messageOf(cmd = DiscordProtocol.DISPATCH, evt = event, data = data)

internal fun elementOf(text: String): JsonElement = Json.parseToJsonElement(text)

internal val readyMessage: MessageDto = dispatched(
    event = DiscordProtocol.READY,
    data = Json.encodeToJsonElement(
        serializer<ReadyDto>(),
        ReadyDto(
            user = UserDto(
                id = FakeDiscord.DEFAULT_USER.id.value,
                username = FakeDiscord.DEFAULT_USER.username,
                globalName = FakeDiscord.DEFAULT_USER.globalName,
                avatar = null,
            ),
            v = DiscordProtocol.VERSION,
        ),
    ),
)
