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

import com.davils.kisc.core.activity.builder.ActivityBuilder
import com.davils.kore.core.validation.report.ValidationException
import com.davils.kore.core.validation.violation.ViolationCode
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import kotlin.time.Instant

private const val START: Long = 1_700_000_000_000L
private const val LATER: Long = 1_700_000_060_000L
private const val SECRET: String = "s3cret-join"
private const val ADDRESS: String = "https://example.com/kisc"
private const val EDITING: String = "Editing Main.kt"
private const val WORKSPACE: String = "Workspace kisc"
private const val TOO_LONG_TEXT: Int = 129
private const val TOO_LONG_KEY: Int = 257

private fun codesOf(block: () -> Unit): List<ViolationCode> {
    val failure = shouldThrow<ValidationException> { block() }
    return failure.report.violations.map { violation -> violation.code }
}

class ActivityTest : FunSpec({
    context("building") {
        test("keeps every value") {
            val built = activity {
                type = ActivityType.Watching
                details = EDITING
                detailsUrl = ADDRESS
                state = WORKSPACE
                stateUrl = "http://example.com"
                statusDisplay = StatusDisplay.Details
                timestamps {
                    start = Instant.fromEpochMilliseconds(START)
                    end = Instant.fromEpochMilliseconds(LATER)
                }
                largeImage("logo") {
                    text = "The logo"
                    url = ADDRESS
                }
                smallImage("badge")
                party {
                    id = "party-1"
                    size = PartySize(current = 1, max = 4)
                }
                button(label = "Repository", url = ADDRESS)
                isInstance = true
            }

            built.type shouldBe ActivityType.Watching
            built.details shouldBe EDITING
            built.detailsUrl shouldBe ADDRESS
            built.state shouldBe WORKSPACE
            built.stateUrl shouldBe "http://example.com"
            built.statusDisplay shouldBe StatusDisplay.Details
            val expected = Timestamps(
                start = Instant.fromEpochMilliseconds(START),
                end = Instant.fromEpochMilliseconds(LATER),
            )
            built.timestamps shouldBe expected
            built.largeImage shouldBe Image(key = "logo", text = "The logo", url = ADDRESS)
            built.smallImage shouldBe Image(key = "badge")
            built.party shouldBe Party(id = "party-1", size = PartySize(current = 1, max = 4))
            built.buttons shouldContainExactly listOf(Button(label = "Repository", url = ADDRESS))
            built.isInstance shouldBe true
        }

        test("defaults to playing without anything else") {
            val built = activity { }

            built.type shouldBe ActivityType.Playing
            built.details shouldBe null
            built.secrets shouldBe null
            built.buttons shouldBe emptyList()
            built.isInstance shouldBe false
        }

        test("keeps secrets") {
            val built = activity {
                secrets {
                    join = SECRET
                    spectate = "spectate"
                    match = "match"
                }
            }

            built.secrets shouldBe Secrets(join = SECRET, spectate = "spectate", match = "match")
        }
    }

    context("validation") {
        test("refuses texts that are too short or too long") {
            codesOf { activity { details = "x" } } shouldContain ActivityViolationCodes.INVALID_TEXT
            codesOf { activity { state = "y".repeat(TOO_LONG_TEXT) } } shouldContain ActivityViolationCodes.INVALID_TEXT
        }

        test("refuses addresses that are no web addresses") {
            val invalid = listOf(
                "ftp://example.com",
                "https://",
                "http://exa mple.com",
                "https://example.com/\u0007",
                "https://" + "a".repeat(300),
                "example.com",
            )
            invalid.forEach { address ->
                codesOf { activity { detailsUrl = address } } shouldContain ActivityViolationCodes.INVALID_URL
            }
        }

        test("refuses broken images") {
            codesOf { activity { largeImage(" ") } } shouldContain ActivityViolationCodes.INVALID_IMAGE_KEY
            val longKey = codesOf { activity { smallImage("k".repeat(TOO_LONG_KEY)) } }
            longKey shouldContain ActivityViolationCodes.INVALID_IMAGE_KEY
            codesOf { activity { largeImage("logo") { text = "x" } } } shouldContain ActivityViolationCodes.INVALID_TEXT
            val brokenUrl = codesOf { activity { largeImage("logo") { url = "nope" } } }
            brokenUrl shouldContain ActivityViolationCodes.INVALID_URL
        }

        test("refuses an end that does not lie after the start") {
            val codes = codesOf {
                activity {
                    timestamps {
                        start = Instant.fromEpochMilliseconds(LATER)
                        end = Instant.fromEpochMilliseconds(START)
                    }
                }
            }

            codes shouldContain ActivityViolationCodes.INVALID_TIMESTAMPS
        }

        test("accepts timestamps with only a start or an end") {
            activity { timestamps { start = Instant.fromEpochMilliseconds(START) } }.timestamps?.end shouldBe null
            activity { timestamps { end = Instant.fromEpochMilliseconds(START) } }.timestamps?.start shouldBe null
        }

        test("refuses broken parties") {
            codesOf { activity { party { id = "" } } } shouldContain ActivityViolationCodes.INVALID_PARTY_ID
            codesOf { activity { party { size(current = 0, max = 2) } } } shouldContain
                ActivityViolationCodes.INVALID_PARTY_SIZE
            codesOf { activity { party { size(current = 3, max = 2) } } } shouldContain
                ActivityViolationCodes.INVALID_PARTY_SIZE
        }

        test("refuses broken secrets") {
            codesOf { activity { secrets { join = " " } } } shouldContain ActivityViolationCodes.INVALID_SECRET
            codesOf { activity { secrets { spectate = "s".repeat(TOO_LONG_TEXT) } } } shouldContain
                ActivityViolationCodes.INVALID_SECRET
            codesOf { activity { secrets { match = "" } } } shouldContain ActivityViolationCodes.INVALID_SECRET
        }

        test("refuses more than two buttons and broken ones") {
            val tooMany = codesOf {
                activity {
                    button(label = "One", url = ADDRESS)
                    button(label = "Two", url = ADDRESS)
                    button(label = "Three", url = ADDRESS)
                }
            }
            tooMany shouldContain ActivityViolationCodes.TOO_MANY_BUTTONS
            val blankLabel = codesOf { activity { button(label = "", url = ADDRESS) } }
            blankLabel shouldContain ActivityViolationCodes.INVALID_BUTTON_LABEL
            val mail = codesOf { activity { button(label = "Open", url = "mailto:x") } }
            mail shouldContain ActivityViolationCodes.INVALID_URL
        }

        test("warns about buttons that Discord hides beside secrets") {
            val builder = ActivityBuilder()
            builder.button(label = "Open", url = ADDRESS)
            builder.secrets { join = SECRET }

            val report = builder.validate()

            report.isValid shouldBe true
            report.warnings.map { warning -> warning.code } shouldContain ActivityViolationCodes.BUTTONS_WITH_SECRETS
        }
    }

    context("editing") {
        test("changes only what the block changes") {
            val original = activity {
                details = EDITING
                state = WORKSPACE
            }

            val edited = original.edit { state = "Workspace kore" }

            edited.details shouldBe EDITING
            edited.state shouldBe "Workspace kore"
            original.state shouldBe WORKSPACE
        }

        test("checks the edited activity") {
            val original = activity { details = EDITING }

            shouldThrow<ValidationException> { original.edit { details = "x" } }
        }
    }

    context("identity") {
        test("compares and hashes every value") {
            val first = activity { details = EDITING }
            val second = activity { details = EDITING }
            val other = activity { details = "Editing Test.kt" }

            first shouldBe second
            first.hashCode() shouldBe second.hashCode()
            first shouldNotBe other
            first shouldNotBe EDITING
        }

        test("never shows texts or secrets") {
            val shown = activity {
                details = EDITING
                secrets { join = SECRET }
                timestamps { start = Instant.fromEpochMilliseconds(START) }
            }.toString()

            shown shouldNotContain SECRET
            shown shouldNotContain "Main.kt"
            activity { }.toString() shouldBe "Activity(type=Playing, details=false, state=false, timestamps=none, " +
                "party=false, secrets=false, buttons=0)"
        }
    }
})
