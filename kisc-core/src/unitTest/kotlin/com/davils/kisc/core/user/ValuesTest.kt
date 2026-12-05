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

package com.davils.kisc.core.user

import com.davils.kore.testing.HostileFragments
import com.davils.kore.testing.isSafeToShow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private const val NAME: String = "kisc"
private const val GLOBAL: String = "Kisc"
private const val AVATAR: String = "hash"
private val id = DiscordUserId("100000000000000001")
private val hostile: String = "evil${HostileFragments.ESCAPE}[2J${HostileFragments.LINE_SEPARATOR}"
private val user = DiscordUser(id = id, username = NAME, globalName = GLOBAL, avatar = AVATAR)

class ValuesTest : FunSpec({
    context("user") {
        test("compares every value") {
            val same = DiscordUser(id = id, username = NAME, globalName = GLOBAL, avatar = AVATAR)

            user shouldBe same
            user.hashCode() shouldBe same.hashCode()
            user shouldNotBe DiscordUser(id = DiscordUserId("2"), username = NAME, globalName = GLOBAL, avatar = AVATAR)
            user shouldNotBe DiscordUser(id = id, username = "other", globalName = GLOBAL, avatar = AVATAR)
            user shouldNotBe DiscordUser(id = id, username = NAME, globalName = "Other", avatar = AVATAR)
            user shouldNotBe DiscordUser(id = id, username = NAME, globalName = GLOBAL)
            user shouldNotBe NAME
        }

        test("escapes what it shows") {
            val hostileUser = DiscordUser(id = DiscordUserId(hostile), username = hostile, globalName = hostile)

            DiscordUser(id = id, username = NAME).toString() shouldBe
                "DiscordUser(id=100000000000000001, username=\"kisc\", globalName=none)"
            isSafeToShow(hostileUser.toString()) shouldBe true
            user.toString() shouldBe """DiscordUser(id=100000000000000001, username="kisc", globalName="Kisc")"""
        }
    }

    context("id") {
        test("shows its value escaped") {
            id.toString() shouldBe "100000000000000001"
            isSafeToShow(DiscordUserId(hostile).toString()) shouldBe true
        }
    }
})
