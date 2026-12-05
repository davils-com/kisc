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

import com.davils.kisc.core.activity.ActivityType
import com.davils.kisc.core.activity.Button
import com.davils.kisc.core.activity.Image
import com.davils.kisc.core.activity.Party
import com.davils.kisc.core.activity.PartySize
import com.davils.kisc.core.activity.Secrets
import com.davils.kisc.core.activity.StatusDisplay
import com.davils.kisc.core.activity.Timestamps
import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant

private const val NO_ACTIVITY: String = "no activity"
private const val START: Long = 1000
private const val END: Long = 2000
private const val FULL: String = """{"type":3,"details":"Editing","details_url":"https://example.com/d",""" +
    """"state":"Workspace","state_url":"https://example.com/s","status_display_type":2,""" +
    """"timestamps":{"start":1000,"end":2000},"assets":{"large_image":"large","large_text":"Large",""" +
    """"large_url":"https://example.com/l","small_image":"small"},"party":{"id":"p","size":[1,2]},""" +
    """"secrets":{"join":"j","spectate":"s","match":"m"},""" +
    """"buttons":[{"label":"Open","url":"https://example.com"},{"label":"Broken"},{"url":"x"}],"instance":true}"""

class WireJsonTest : FunSpec({
    context("activities") {
        test("read every field") {
            val activity = WireJson.activity(WireJson.parse(FULL)) ?: error(NO_ACTIVITY)

            activity.type shouldBe ActivityType.Watching
            activity.details shouldBe "Editing"
            activity.detailsUrl shouldBe "https://example.com/d"
            activity.state shouldBe "Workspace"
            activity.stateUrl shouldBe "https://example.com/s"
            activity.statusDisplay shouldBe StatusDisplay.Details
            val expected = Timestamps(
                start = Instant.fromEpochMilliseconds(START),
                end = Instant.fromEpochMilliseconds(END),
            )
            activity.timestamps shouldBe expected
            activity.largeImage shouldBe Image(key = "large", text = "Large", url = "https://example.com/l")
            activity.smallImage shouldBe Image("small")
            activity.party shouldBe Party(id = "p", size = PartySize(current = 1, max = 2))
            activity.secrets shouldBe Secrets(join = "j", spectate = "s", match = "m")
            activity.buttons shouldContainExactly listOf(Button(label = "Open", url = "https://example.com"))
            activity.isInstance shouldBe true
        }

        test("fall back for what is missing or unknown") {
            val activity = WireJson.activity(WireJson.parse("""{"type":9,"party":{"size":[1]},"buttons":{}}"""))
                ?: error(NO_ACTIVITY)

            activity.type shouldBe ActivityType.Playing
            activity.party shouldBe Party()
            activity.buttons shouldBe emptyList()
            activity.statusDisplay shouldBe null
            val odd = WireJson.parse("""{"timestamps":{"start":"soon"},"party":{"size":["one",2]}}""")
            val partial = WireJson.activity(odd) ?: error(NO_ACTIVITY)
            partial.timestamps shouldBe Timestamps()
            partial.party shouldBe Party()
            WireJson.activity(WireJson.parse("""{"party":{"id":"p"}}"""))?.party shouldBe Party(id = "p")
            WireJson.activity(null) shouldBe null
            WireJson.activity(JsonPrimitive(1)) shouldBe null
        }
    }

    context("text") {
        test("reads only strings of objects") {
            val source = WireJson.parse("""{"a":"x","b":1}""")

            WireJson.text(source, "a") shouldBe "x"
            WireJson.text(source, "b") shouldBe null
            WireJson.text(source, "c") shouldBe null
            WireJson.text(JsonPrimitive("x"), "a") shouldBe null
            WireJson.parse("[1]") shouldBe null
            WireJson.parse("{") shouldBe null
        }
    }

    context("users") {
        test("write every field that is set") {
            val user = DiscordUser(id = DiscordUserId("1"), username = "u", globalName = "G", avatar = "a")
            val full = WireJson.user(user)
            val bare = WireJson.user(DiscordUser(id = DiscordUserId("1"), username = "u"))

            full.toString() shouldBe """{"id":"1","username":"u","global_name":"G","avatar":"a"}"""
            bare.toString() shouldBe """{"id":"1","username":"u"}"""
        }
    }
})
