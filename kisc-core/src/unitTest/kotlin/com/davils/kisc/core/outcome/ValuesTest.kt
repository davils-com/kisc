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

package com.davils.kisc.core.outcome

import com.davils.kore.testing.HostileFragments
import com.davils.kore.testing.isSafeToShow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private const val CODE: Int = 4000
private const val OTHER_CODE: Int = 4001
private const val MESSAGE: String = "Invalid Client ID"
private val error = DiscordError(code = CODE, message = MESSAGE)

class ValuesTest : FunSpec({
    context("error") {
        test("compares its code and message") {
            error shouldBe DiscordError(code = CODE, message = MESSAGE)
            error.hashCode() shouldBe DiscordError(code = CODE, message = MESSAGE).hashCode()
            error shouldNotBe DiscordError(code = OTHER_CODE, message = MESSAGE)
            error shouldNotBe DiscordError(code = CODE, message = "other")
            error shouldNotBe CODE
        }

        test("escapes its message") {
            error.toString() shouldBe "DiscordError(code=4000, message=\"Invalid Client ID\")"
            val hostile = DiscordError(code = 1, message = "x${HostileFragments.ESCAPE}]0;title")
            isSafeToShow(hostile.toString()) shouldBe true
        }
    }

    context("update result") {
        test("compares a rejection by its error") {
            UpdateResult.Rejected(error) shouldBe UpdateResult.Rejected(error)
            UpdateResult.Rejected(error).hashCode() shouldBe error.hashCode()
            UpdateResult.Rejected(error) shouldNotBe UpdateResult.Applied
            UpdateResult.Rejected(error).toString() shouldBe "Rejected($error)"
        }
    }

    context("reply result") {
        test("compares a rejection by its error") {
            ReplyResult.Rejected(error) shouldBe ReplyResult.Rejected(error)
            ReplyResult.Rejected(error).hashCode() shouldBe error.hashCode()
            ReplyResult.Rejected(error) shouldNotBe ReplyResult.Sent
            ReplyResult.Rejected(error).toString() shouldBe "Rejected($error)"
        }
    }
})
