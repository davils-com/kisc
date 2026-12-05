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

import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.activity.ActivityType
import com.davils.kisc.core.activity.Button
import com.davils.kisc.core.activity.Image
import com.davils.kisc.core.activity.Party
import com.davils.kisc.core.activity.PartySize
import com.davils.kisc.core.activity.Secrets
import com.davils.kisc.core.activity.StatusDisplay
import com.davils.kisc.core.activity.Timestamps
import com.davils.kisc.core.activity.activity
import com.davils.kisc.core.user.DiscordUser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.time.Instant

private const val PLAYING: Int = 0
private const val LISTENING: Int = 2
private const val WATCHING: Int = 3
private const val COMPETING: Int = 5
private const val SIZE_FIELDS: Int = 2

internal object WireJson {
    private val types: Map<Int, ActivityType> = mapOf(
        PLAYING to ActivityType.Playing,
        LISTENING to ActivityType.Listening,
        WATCHING to ActivityType.Watching,
        COMPETING to ActivityType.Competing,
    )

    fun parse(text: String): JsonObject? = try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (expected: IllegalArgumentException) {
        null
    }

    fun text(element: JsonElement?, key: String): String? {
        val primitive = (element as? JsonObject)?.get(key) as? JsonPrimitive
        return primitive?.takeIf { value -> value.isString }?.contentOrNull
    }

    fun user(user: DiscordUser): JsonObject = buildJsonObject {
        put(key = "id", value = user.id.value)
        put(key = "username", value = user.username)
        user.globalName?.let { name -> put(key = "global_name", value = name) }
        user.avatar?.let { avatar -> put(key = "avatar", value = avatar) }
    }

    fun activity(element: JsonElement?): Activity? {
        val source = element as? JsonObject ?: return null
        return activity {
            type = types[int(source, "type")] ?: ActivityType.Playing
            details = text(source, "details")
            detailsUrl = text(source, "details_url")
            state = text(source, "state")
            stateUrl = text(source, "state_url")
            statusDisplay = int(source, "status_display_type")?.let { code -> StatusDisplay.entries.getOrNull(code) }
            timestamps = timestamps(source["timestamps"])
            largeImage = image(source["assets"], prefix = "large")
            smallImage = image(source["assets"], prefix = "small")
            party = party(source["party"])
            secrets = secrets(source["secrets"])
            buttons = buttons(source["buttons"])
            isInstance = (source["instance"] as? JsonPrimitive)?.booleanOrNull == true
        }
    }

    private fun int(source: JsonObject, key: String): Int? = (source[key] as? JsonPrimitive)?.intOrNull

    private fun timestamps(element: JsonElement?): Timestamps? {
        val source = element as? JsonObject ?: return null
        return Timestamps(start = instant(source, "start"), end = instant(source, "end"))
    }

    private fun instant(source: JsonObject, key: String): Instant? {
        val milliseconds = (source[key] as? JsonPrimitive)?.longOrNull
        return milliseconds?.let { value -> Instant.fromEpochMilliseconds(value) }
    }

    private fun image(element: JsonElement?, prefix: String): Image? {
        val key = text(element, "${prefix}_image") ?: return null
        return Image(key = key, text = text(element, "${prefix}_text"), url = text(element, "${prefix}_url"))
    }

    private fun party(element: JsonElement?): Party? {
        val source = element as? JsonObject ?: return null
        val size = (source["size"] as? JsonArray)?.mapNotNull { value -> (value as? JsonPrimitive)?.intOrNull }
        val fields = size?.takeIf { declared -> declared.size == SIZE_FIELDS }
        val partySize = fields?.let { declared -> PartySize(current = declared.first(), max = declared.last()) }
        return Party(id = text(source, "id"), size = partySize)
    }

    private fun secrets(element: JsonElement?): Secrets? {
        val source = element as? JsonObject ?: return null
        return Secrets(join = text(source, "join"), spectate = text(source, "spectate"), match = text(source, "match"))
    }

    private fun buttons(element: JsonElement?): List<Button> {
        val source = element as? JsonArray ?: return emptyList()
        return source.mapNotNull { button -> buttonOf(button) }
    }

    private fun buttonOf(element: JsonElement): Button? {
        val label = text(element, "label") ?: return null
        return text(element, "url")?.let { url -> Button(label = label, url = url) }
    }
}
