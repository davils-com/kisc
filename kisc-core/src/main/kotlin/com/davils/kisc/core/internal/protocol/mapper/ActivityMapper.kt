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

package com.davils.kisc.core.internal.protocol.mapper

import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.activity.Image
import com.davils.kisc.core.activity.Party
import com.davils.kisc.core.activity.PartySize
import com.davils.kisc.core.activity.Secrets
import com.davils.kisc.core.activity.Timestamps
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val TYPE: String = "type"
private const val DETAILS: String = "details"
private const val DETAILS_URL: String = "details_url"
private const val STATE: String = "state"
private const val STATE_URL: String = "state_url"
private const val STATUS_DISPLAY: String = "status_display_type"
private const val TIMESTAMPS: String = "timestamps"
private const val START: String = "start"
private const val END: String = "end"
private const val ASSETS: String = "assets"
private const val LARGE: String = "large"
private const val SMALL: String = "small"
private const val PARTY: String = "party"
private const val ID: String = "id"
private const val SIZE: String = "size"
private const val SECRETS: String = "secrets"
private const val JOIN: String = "join"
private const val SPECTATE: String = "spectate"
private const val MATCH: String = "match"
private const val BUTTONS: String = "buttons"
private const val LABEL: String = "label"
private const val URL: String = "url"
private const val INSTANCE: String = "instance"

internal object ActivityMapper {
    fun toJson(domain: Activity): JsonObject = buildJsonObject {
        put(key = TYPE, value = ActivityCodes.codeOf(domain.type))
        texts(
            DETAILS to domain.details,
            DETAILS_URL to domain.detailsUrl,
            STATE to domain.state,
            STATE_URL to domain.stateUrl,
        )
        domain.statusDisplay?.let { display -> put(key = STATUS_DISPLAY, value = ActivityCodes.codeOf(display)) }
        domain.timestamps?.let { timestamps -> put(key = TIMESTAMPS, element = timestampsOf(timestamps)) }
        val assets = assetsOf(large = domain.largeImage, small = domain.smallImage)
        assets?.let { present -> put(key = ASSETS, element = present) }
        domain.party?.let { party -> put(key = PARTY, element = partyOf(party)) }
        domain.secrets?.let { secrets -> put(key = SECRETS, element = secretsOf(secrets)) }
        buttonsOf(domain)?.let { buttons -> put(key = BUTTONS, element = buttons) }
        put(key = INSTANCE, value = domain.isInstance)
    }

    private fun timestampsOf(timestamps: Timestamps): JsonObject = buildJsonObject {
        timestamps.start?.let { start -> put(key = START, value = start.toEpochMilliseconds()) }
        timestamps.end?.let { end -> put(key = END, value = end.toEpochMilliseconds()) }
    }

    private fun assetsOf(large: Image?, small: Image?): JsonObject? {
        if (large == null && small == null) return null
        return buildJsonObject {
            large?.let { image -> image(prefix = LARGE, image = image) }
            small?.let { image -> image(prefix = SMALL, image = image) }
        }
    }

    private fun partyOf(party: Party): JsonObject = buildJsonObject {
        texts(ID to party.id)
        party.size?.let { size -> put(key = SIZE, element = sizeOf(size)) }
    }

    private fun sizeOf(size: PartySize): JsonArray {
        val fields = listOf(JsonPrimitive(size.current), JsonPrimitive(size.max))
        return JsonArray(fields)
    }

    private fun secretsOf(secrets: Secrets): JsonObject = buildJsonObject {
        texts(JOIN to secrets.join, SPECTATE to secrets.spectate, MATCH to secrets.match)
    }

    private fun buttonsOf(domain: Activity): JsonArray? {
        if (domain.buttons.isEmpty()) return null
        return buildJsonArray {
            domain.buttons.forEach { button ->
                add(
                    buildJsonObject {
                        put(key = LABEL, value = button.label)
                        put(key = URL, value = button.url)
                    },
                )
            }
        }
    }

    private fun JsonObjectBuilder.image(prefix: String, image: Image) {
        put(key = "${prefix}_image", value = image.key)
        texts("${prefix}_text" to image.text, "${prefix}_url" to image.url)
    }

    private fun JsonObjectBuilder.texts(vararg entries: Pair<String, String?>) {
        entries.forEach { (key, value) -> value?.let { present -> put(key = key, value = present) } }
    }
}
