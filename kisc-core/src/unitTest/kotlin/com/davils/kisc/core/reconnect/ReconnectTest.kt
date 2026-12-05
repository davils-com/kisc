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

package com.davils.kisc.core.reconnect

import com.davils.kisc.core.PresenceViolationCodes
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kontinuity.core.backoff.fixed
import com.davils.kore.core.validation.violation.ViolationCode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private fun reconnectOf(block: ReconnectBuilder.() -> Unit): ReconnectBuilder {
    val builder = ReconnectBuilder()
    builder.block()
    return builder
}

private fun codesOf(block: ReconnectBuilder.() -> Unit): List<ViolationCode> {
    val report = reconnectOf(block).validate()
    return report.errors.map { violation -> violation.code }
}

class ReconnectTest : FunSpec({
    context("defaults") {
        test("retry every failure that is not permanent without a limit") {
            val reconnect = ReconnectBuilder().build()

            reconnect.backoff shouldBe ReconnectBuilder.DEFAULT_BACKOFF
            reconnect.maxAttempts shouldBe null
            reconnect.stableAfter shouldBe ReconnectBuilder.DEFAULT_STABLE_AFTER
            reconnect.permits(failures = Int.MAX_VALUE - 1, DiscordFailure.NotRunning) shouldBe true
            reconnect.permits(failures = 1, DiscordFailure.Unavailable("none")) shouldBe false
            val expected = "Reconnect(backoff=${reconnect.backoff}, maxAttempts=unlimited, stableAfter=30s)"
            reconnect.toString() shouldBe expected
        }
    }

    context("limits") {
        test("stop after the attempts run out") {
            val reconnect = reconnectOf {
                maxAttempts = 2
                backoff = fixed(1.seconds)
            }.build()

            reconnect.permits(failures = 1, DiscordFailure.NotRunning) shouldBe true
            reconnect.permits(failures = 2, DiscordFailure.NotRunning) shouldBe false
            reconnect.toString() shouldBe "Reconnect(backoff=Fixed(1s), maxAttempts=2, stableAfter=30s)"
        }

        test("follow the predicate and treat a throwing one as no") {
            val selective = reconnectOf { retryOn = { failure -> failure == DiscordFailure.TimedOut } }.build()
            val broken = reconnectOf { retryOn = { error("broken") } }.build()

            selective.permits(failures = 1, DiscordFailure.TimedOut) shouldBe true
            selective.permits(failures = 1, DiscordFailure.NotRunning) shouldBe false
            broken.permits(failures = 1, DiscordFailure.NotRunning) shouldBe false
        }
    }

    context("validation") {
        test("refuses a stable time that is not positive and finite") {
            listOf(Duration.ZERO, (-1).seconds, Duration.INFINITE).forEach { invalid ->
                codesOf { stableAfter = invalid } shouldContain PresenceViolationCodes.INVALID_STABLE_AFTER
            }
        }

        test("refuses a limit without an attempt") {
            codesOf { maxAttempts = 0 } shouldContain PresenceViolationCodes.INVALID_ATTEMPTS
            reconnectOf { maxAttempts = 1 }.validate().isValid shouldBe true
        }
    }
})
