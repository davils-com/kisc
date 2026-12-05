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

import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

internal object DiscordCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    fun <T> encode(serializer: SerializationStrategy<T>, value: T): ByteString {
        val text = json.encodeToString(serializer, value)
        return text.encodeToByteString()
    }

    fun <T> decode(deserializer: DeserializationStrategy<T>, payload: ByteString): T? = try {
        json.decodeFromString(deserializer, payload.decodeToString())
    } catch (expected: IllegalArgumentException) {
        null
    }

    fun <T> decode(deserializer: DeserializationStrategy<T>, element: JsonElement?): T? {
        val present = element ?: return null
        return try {
            json.decodeFromJsonElement(deserializer, present)
        } catch (expected: IllegalArgumentException) {
            null
        }
    }
}
