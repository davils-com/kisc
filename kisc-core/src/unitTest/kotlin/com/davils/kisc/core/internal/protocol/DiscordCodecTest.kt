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

import com.davils.kisc.core.internal.protocol.dto.CloseDto
import com.davils.kisc.core.internal.protocol.dto.MessageDto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.byteArray
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.serialization.serializer

private const val MAX_BYTES: Int = 256
private const val MAX_TEXT: Int = 64
private const val MAX_FRAGMENTS: Int = 24

private val fragments = listOf(
    "{", "}", "[", "]", ",", ":", "\"", "\\", "\\u", "\\u0000", "\u0000", "\u202E", "null", "true",
    "-0", "1e999", "\"code\"", "\"message\"", "\"cmd\"", "\"evt\"", "\"nonce\"", "\"args\"", "\"data\"",
    "\"type\":", "{\"a\":", "[[[[", "]]]]", " ", "\n",
)

private val adversarialText = Arb.choice(
    Arb.string(minSize = 0, maxSize = MAX_TEXT),
    Arb.list(Arb.element(fragments), range = 0..MAX_FRAGMENTS).map { parts -> parts.joinToString(separator = "") },
)

class DiscordCodecTest : FunSpec({
    test("reads every byte sequence without throwing") {
        checkAll(Arb.byteArray(Arb.int(0..MAX_BYTES), Arb.byte())) { bytes ->
            val payload = ByteString(bytes)

            DiscordCodec.decode(serializer<MessageDto>(), payload)
            DiscordCodec.decode(serializer<CloseDto>(), payload)
        }
    }

    test("reads every adversarial text without throwing") {
        checkAll(adversarialText) { text ->
            val payload = text.encodeToByteString()

            DiscordCodec.decode(serializer<MessageDto>(), payload)
            DiscordCodec.decode(serializer<CloseDto>(), payload)
        }
    }

    test("gives back every value it wrote, hostile text included") {
        checkAll(Arb.int(), adversarialText.orNull()) { code, message ->
            val payload = DiscordCodec.encode(serializer<CloseDto>(), CloseDto(code = code, message = message))

            val decoded = DiscordCodec.decode(serializer<CloseDto>(), payload)

            decoded?.code shouldBe code
            decoded?.message shouldBe message
        }
    }
})
