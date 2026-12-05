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

import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kisc.core.internal.protocol.dto.CloseDto
import com.davils.kisc.core.internal.protocol.dto.MessageDto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer

private const val CLOSE_CODE: Int = 4000

class DiscordProtocolTest : FunSpec({
    context("events") {
        test("name the event of every kind of interaction and back") {
            InteractionKind.entries.forEach { kind ->
                DiscordProtocol.kindOf(DiscordProtocol.eventOf(kind)) shouldBe kind
            }
            DiscordProtocol.kindOf(DiscordProtocol.READY) shouldBe null
            DiscordProtocol.kindOf(null) shouldBe null
        }
    }

    context("opcodes") {
        test("know their codes and nothing else") {
            DiscordOpcode.entries.forEach { opcode -> DiscordOpcode.of(opcode.code.toLong()) shouldBe opcode }
            DiscordOpcode.of(-1) shouldBe null
            DiscordOpcode.of(DiscordOpcode.entries.size.toLong()) shouldBe null
        }
    }

    context("codec") {
        test("writes without nulls and reads what it wrote") {
            val payload = DiscordCodec.encode(serializer<CloseDto>(), CloseDto(code = CLOSE_CODE, message = null))

            payload.decodeToString() shouldBe """{"code":4000}"""
            val decoded = DiscordCodec.decode(serializer<CloseDto>(), payload)
            decoded?.code shouldBe CLOSE_CODE
            decoded?.message shouldBe null
        }

        test("ignores unknown keys") {
            val payload = """{"code":1,"message":"m","extra":[1,2]}""".encodeToByteString()

            val decoded = DiscordCodec.decode(serializer<CloseDto>(), payload)
            decoded?.code shouldBe 1
            decoded?.message shouldBe "m"
        }

        test("reads nothing from broken or missing input") {
            DiscordCodec.decode(serializer<CloseDto>(), "{".encodeToByteString()) shouldBe null
            DiscordCodec.decode(serializer<CloseDto>(), ByteString(0xFF.toByte(), 0xFE.toByte())) shouldBe null
            DiscordCodec.decode(serializer<CloseDto>(), """{"message":"m"}""".encodeToByteString()) shouldBe null
            DiscordCodec.decode(serializer<MessageDto>(), "[]".encodeToByteString()) shouldBe null
            DiscordCodec.decode(serializer<CloseDto>(), element = null) shouldBe null
            DiscordCodec.decode(serializer<CloseDto>(), JsonPrimitive("text")) shouldBe null
        }
    }
})
