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

package com.davils.kisc.core.internal.protocol.dto

import com.davils.kisc.core.internal.protocol.DiscordCodec
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.serializer

private const val PID: Long = 42
private const val CODE: Int = 4000
private const val JOIN: String = "ACTIVITY_JOIN"
private const val EMPTY: String = "{}"

private fun <T> roundTrip(serializer: KSerializer<T>, value: T): String {
    val text = DiscordCodec.encode(serializer, value).decodeToString()
    val decoded = DiscordCodec.decode(serializer, text.encodeToByteString()) ?: error("unreadable $text")
    return DiscordCodec.encode(serializer, decoded).decodeToString()
}

private fun <T> decodesEmpty(serializer: KSerializer<T>): Boolean =
    DiscordCodec.decode(serializer, EMPTY.encodeToByteString()) != null

private val user = UserDto(id = "1", username = "u", globalName = "G", avatar = "a")
private val activity: JsonObject = buildJsonObject { put(key = "type", value = 0) }

class DtoTest : FunSpec({
    context("round trips") {
        test("keep every value of what kisc sends") {
            val setActivity = SetActivityCommandDto(
                nonce = "n",
                args = SetActivityArgsDto(pid = PID, activity = activity),
                cmd = "SET_ACTIVITY",
            )
            val subscribe = SubscribeCommandDto(nonce = "n", evt = JOIN, args = EmptyArgsDto, cmd = "SUBSCRIBE")
            val reply = JoinReplyCommandDto(nonce = "n", cmd = "SEND", args = JoinReplyArgsDto(userId = "7"))
            val hello = HandshakeDto(clientId = "1", v = 1)

            roundTrip(serializer(), setActivity) shouldBe
                """{"nonce":"n","args":{"pid":42,"activity":{"type":0}},"cmd":"SET_ACTIVITY"}"""
            roundTrip(serializer(), subscribe) shouldBe
                """{"nonce":"n","evt":"ACTIVITY_JOIN","args":{},"cmd":"SUBSCRIBE"}"""
            roundTrip(serializer(), reply) shouldBe """{"nonce":"n","cmd":"SEND","args":{"user_id":"7"}}"""
            roundTrip(serializer(), hello) shouldBe """{"client_id":"1","v":1}"""
        }

        test("keep every value of what Discord sends") {
            val message = MessageDto(
                cmd = "c",
                evt = "e",
                nonce = "n",
                args = JsonPrimitive(1),
                data = JsonPrimitive(2),
            )

            roundTrip(serializer(), message) shouldBe """{"cmd":"c","evt":"e","nonce":"n","args":1,"data":2}"""
            roundTrip(serializer(), ReadyDto(user = user, v = 1)) shouldBe
                """{"user":{"id":"1","username":"u","global_name":"G","avatar":"a"},"v":1}"""
            roundTrip(serializer(), JoinRequestDto(user = user)) shouldBe
                """{"user":{"id":"1","username":"u","global_name":"G","avatar":"a"}}"""
            roundTrip(serializer(), ErrorDto(code = CODE, message = "m")) shouldBe """{"code":4000,"message":"m"}"""
            roundTrip(serializer(), CloseDto(code = CODE, message = null)) shouldBe """{"code":4000}"""
            roundTrip(serializer(), SecretDto(secret = "s")) shouldBe """{"secret":"s"}"""
        }
    }

    context("missing fields") {
        test("are refused where Discord must send them") {
            decodesEmpty(serializer<ErrorDto>()) shouldBe false
            decodesEmpty(serializer<CloseDto>()) shouldBe false
            decodesEmpty(serializer<SecretDto>()) shouldBe false
            decodesEmpty(serializer<ReadyDto>()) shouldBe false
            decodesEmpty(serializer<JoinRequestDto>()) shouldBe false
            decodesEmpty(serializer<UserDto>()) shouldBe false
            decodesEmpty(serializer<HandshakeDto>()) shouldBe false
            decodesEmpty(serializer<JoinReplyArgsDto>()) shouldBe false
            decodesEmpty(serializer<JoinReplyCommandDto>()) shouldBe false
            decodesEmpty(serializer<SetActivityArgsDto>()) shouldBe false
            decodesEmpty(serializer<SetActivityCommandDto>()) shouldBe false
            decodesEmpty(serializer<SubscribeCommandDto>()) shouldBe false
        }

        test("are null where they may be left out") {
            decodesEmpty(serializer<MessageDto>()) shouldBe true
            decodesEmpty(serializer<EmptyArgsDto>()) shouldBe true
        }
    }
})
