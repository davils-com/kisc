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

package com.davils.kisc.core.activity

import com.davils.kore.testing.HostileFragments
import com.davils.kore.testing.isSafeToShow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import kotlin.time.Instant

private const val ADDRESS: String = "https://example.com"
private const val OTHER_ADDRESS: String = "https://example.org"
private const val SECRET: String = "s3cret"
private const val OPEN: String = "Open"
private const val LOGO: String = "logo"
private const val TEXT: String = "text"
private const val PARTY: String = "p"
private const val ESCAPES: String = "escapes what it shows"
private const val FULL: Int = 3
private val hostile: String = "evil${HostileFragments.ESCAPE}[31m${HostileFragments.RIGHT_TO_LEFT_OVERRIDE}text"
private val pair = PartySize(current = 1, max = 2)

class ValuesTest : FunSpec({
    context("button") {
        test("compares its label and address") {
            val button = Button(label = OPEN, url = ADDRESS)

            button shouldBe Button(label = OPEN, url = ADDRESS)
            button.hashCode() shouldBe Button(label = OPEN, url = ADDRESS).hashCode()
            button shouldNotBe Button(label = "Close", url = ADDRESS)
            button shouldNotBe Button(label = OPEN, url = OTHER_ADDRESS)
            button shouldNotBe ADDRESS
        }

        test(ESCAPES) {
            val shown = Button(label = OPEN, url = ADDRESS).toString()
            shown shouldBe """Button(label="Open", url="https://example.com")"""
            isSafeToShow(Button(label = hostile, url = hostile).toString()) shouldBe true
        }
    }

    context("image") {
        test("compares every value") {
            val image = Image(key = LOGO, text = TEXT, url = ADDRESS)

            image shouldBe Image(key = LOGO, text = TEXT, url = ADDRESS)
            Image(LOGO).hashCode() shouldBe Image(LOGO).hashCode()
            Image(LOGO) shouldNotBe Image("badge")
            Image(key = LOGO, text = TEXT) shouldNotBe Image(LOGO)
            Image(key = LOGO, url = ADDRESS) shouldNotBe Image(LOGO)
            Image(LOGO) shouldNotBe LOGO
            image.hashCode() shouldBe Image(key = LOGO, text = TEXT, url = ADDRESS).hashCode()
            Image(key = LOGO, text = TEXT, url = ADDRESS).toString() shouldBe
                """Image(key="logo", text="text", url="https://example.com")"""
        }

        test(ESCAPES) {
            Image(LOGO).toString() shouldBe """Image(key="logo", text=none, url=none)"""
            isSafeToShow(Image(key = hostile, text = hostile, url = hostile).toString()) shouldBe true
        }
    }

    context("party") {
        test("compares its id and size") {
            Party(id = PARTY, size = pair) shouldBe Party(id = PARTY, size = pair)
            Party(PARTY).hashCode() shouldBe Party(PARTY).hashCode()
            Party(PARTY) shouldNotBe Party("q")
            Party(id = PARTY, size = pair) shouldNotBe Party(id = PARTY, size = PartySize(current = 1, max = FULL))
            Party() shouldNotBe PARTY
            Party(id = PARTY, size = pair).hashCode() shouldBe Party(id = PARTY, size = pair).hashCode()
            Party().hashCode() shouldBe Party().hashCode()
        }

        test(ESCAPES) {
            Party().toString() shouldBe "Party(id=none, size=none)"
            Party(id = PARTY, size = pair).toString() shouldBe """Party(id="p", size=PartySize(1 of 2))"""
            isSafeToShow(Party(hostile).toString()) shouldBe true
        }
    }

    context("party size") {
        test("compares both numbers") {
            pair shouldBe PartySize(current = 1, max = 2)
            pair.hashCode() shouldBe PartySize(current = 1, max = 2).hashCode()
            pair shouldNotBe PartySize(current = 2, max = 2)
            pair shouldNotBe PartySize(current = 1, max = FULL)
            pair shouldNotBe 1
        }
    }

    context("secrets") {
        test("compares the three secrets") {
            Secrets(join = SECRET, spectate = SECRET, match = SECRET) shouldBe
                Secrets(join = SECRET, spectate = SECRET, match = SECRET)
            Secrets(SECRET).hashCode() shouldBe Secrets(SECRET).hashCode()
            Secrets(SECRET) shouldNotBe Secrets()
            Secrets(spectate = SECRET) shouldNotBe Secrets()
            Secrets(match = SECRET) shouldNotBe Secrets()
            Secrets() shouldNotBe SECRET
            Secrets().hashCode() shouldBe Secrets().hashCode()
            Secrets(join = SECRET, spectate = SECRET, match = SECRET).hashCode() shouldBe
                Secrets(join = SECRET, spectate = SECRET, match = SECRET).hashCode()
        }

        test("never shows a secret") {
            val shown = Secrets(join = SECRET, match = SECRET).toString()

            shown shouldNotContain SECRET
            shown shouldBe "Secrets(join=****, spectate=none, match=****)"
        }
    }

    context("timestamps") {
        test("compares both instants") {
            val start = Instant.fromEpochMilliseconds(1)

            Timestamps(start = start, end = start) shouldBe Timestamps(start = start, end = start)
            Timestamps(start).hashCode() shouldBe Timestamps(start).hashCode()
            Timestamps(start) shouldNotBe Timestamps(end = start)
            Timestamps(end = start) shouldNotBe Timestamps()
            Timestamps() shouldNotBe start
            Timestamps().hashCode() shouldBe Timestamps().hashCode()
            Timestamps(start = start, end = start).hashCode() shouldBe Timestamps(start = start, end = start).hashCode()
            Timestamps().toString() shouldBe "Timestamps(start=none, end=none)"
        }
    }
})
