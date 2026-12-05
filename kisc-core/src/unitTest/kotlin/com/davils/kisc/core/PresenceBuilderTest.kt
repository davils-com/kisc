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

package com.davils.kisc.core

import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.fixture.APPLICATION
import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kore.core.validation.report.ValidationException
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.kore.testing.HostileFragments
import com.davils.kore.testing.isSafeToShow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val ATTEMPTS: Int = 3
private const val BEYOND: Int = 10
private val dispatcher = StandardTestDispatcher()

private fun builderOf(block: PresenceBuilder.() -> Unit): PresenceBuilder {
    val builder = PresenceBuilder()
    builder.application = ApplicationId(APPLICATION)
    builder.block()
    return builder
}

private fun codesOf(block: PresenceBuilder.() -> Unit): List<ViolationCode> {
    val report = builderOf(block).validate()
    return report.errors.map { violation -> violation.code }
}

class PresenceBuilderTest : FunSpec({
    context("defaults") {
        test("suit a desktop application") {
            val configuration = builderOf { }.build()

            configuration.application shouldBe ApplicationId(APPLICATION)
            configuration.name shouldBe PresenceBuilder.DEFAULT_NAME
            configuration.processId shouldBe ProcessHandle.current().pid()
            configuration.connectTimeout shouldBe PresenceBuilder.DEFAULT_CONNECT_TIMEOUT
            configuration.handshakeTimeout shouldBe PresenceBuilder.DEFAULT_HANDSHAKE_TIMEOUT
            configuration.responseTimeout shouldBe PresenceBuilder.DEFAULT_RESPONSE_TIMEOUT
            configuration.updateLimit shouldBe PresenceBuilder.DEFAULT_UPDATE_LIMIT
            configuration.updatePeriod shouldBe PresenceBuilder.DEFAULT_UPDATE_PERIOD
            configuration.maxFrameSize shouldBe Limits.DEFAULT_MAX_FRAME_SIZE
            configuration.isClearedOnClose shouldBe true
            configuration.interactions shouldBe emptySet()
            configuration.interactionCapacity shouldBe PresenceBuilder.DEFAULT_INTERACTION_CAPACITY
            configuration.rejectionThreshold shouldBe PresenceBuilder.DEFAULT_REJECTION_THRESHOLD
            configuration.transport shouldBe null
            configuration.meters shouldBe null
            configuration.events shouldBe null
        }

        test("keep what is set") {
            val configuration = builderOf {
                name = "editor.main"
                interactions = setOf(InteractionKind.Join)
                isClearedOnClose = false
                discovery { indices = 0..1 }
                reconnect { maxAttempts = ATTEMPTS }
            }.build()

            configuration.name shouldBe "editor.main"
            configuration.interactions shouldBe setOf(InteractionKind.Join)
            configuration.isClearedOnClose shouldBe false
            configuration.discovery.indices shouldBe 0..1
            configuration.reconnect.maxAttempts shouldBe ATTEMPTS
            configuration.toString() shouldContain "application=$APPLICATION"
        }
    }

    context("validation") {
        test("requires a valid application") {
            val missing = PresenceBuilder()
            missing.validate().errors.map { violation -> violation.code } shouldContain ViolationCode.REQUIRED
            missing.validate().isValid shouldBe false
            val built = builderOf { }.build()
            built.toString() shouldContain "application=$APPLICATION"
            codesOf { application = ApplicationId("42") } shouldContain PresenceViolationCodes.INVALID_APPLICATION
        }

        test("refuses names that are no plain names") {
            val tooLong = "x".repeat(Limits.MAX_NAME_LENGTH + 1)
            val invalidNames = listOf("", "with space", tooLong, "evil${HostileFragments.ESCAPE}")
            invalidNames.forEach { invalid ->
                codesOf { name = invalid } shouldContain PresenceViolationCodes.INVALID_NAME
            }
        }

        test("refuses timeouts that are not positive and finite") {
            listOf(Duration.ZERO, (-1).seconds, Duration.INFINITE).forEach { invalid ->
                codesOf { connectTimeout = invalid } shouldContain PresenceViolationCodes.INVALID_TIMEOUT
                codesOf { handshakeTimeout = invalid } shouldContain PresenceViolationCodes.INVALID_TIMEOUT
                codesOf { responseTimeout = invalid } shouldContain PresenceViolationCodes.INVALID_TIMEOUT
                codesOf { updatePeriod = invalid } shouldContain PresenceViolationCodes.INVALID_UPDATE_LIMIT
            }
        }

        test("refuses limits out of their bounds") {
            codesOf { updateLimit = 0 } shouldContain PresenceViolationCodes.INVALID_UPDATE_LIMIT
            codesOf { updatePeriod = Limits.MAX_UPDATE_PERIOD + 1.seconds } shouldContain
                PresenceViolationCodes.INVALID_UPDATE_LIMIT
            codesOf { maxFrameSize = Limits.MIN_FRAME_SIZE - 1 } shouldContain PresenceViolationCodes.INVALID_FRAME_SIZE
            codesOf { maxFrameSize = Limits.MAX_FRAME_SIZE + 1 } shouldContain PresenceViolationCodes.INVALID_FRAME_SIZE
            codesOf { interactionCapacity = 0 } shouldContain PresenceViolationCodes.INVALID_CAPACITY
            codesOf { interactionCapacity = Limits.MAX_INTERACTION_CAPACITY + 1 } shouldContain
                PresenceViolationCodes.INVALID_CAPACITY
            codesOf { rejectionThreshold = 0 } shouldContain PresenceViolationCodes.INVALID_CAPACITY
            codesOf { processId = 0 } shouldContain PresenceViolationCodes.INVALID_PROCESS_ID
        }

        test("reports invalid nested parts and declared twice ones") {
            codesOf { discovery { indices = 0..BEYOND } } shouldContain PresenceViolationCodes.INVALID_INDICES
            codesOf { reconnect { maxAttempts = 0 } } shouldContain PresenceViolationCodes.INVALID_ATTEMPTS
            codesOf {
                discovery { indices = 0..1 }
                discovery { indices = 0..2 }
            } shouldContain ViolationCode.DUPLICATE
        }

        test("escapes what it shows of invalid input") {
            val shown = codesOf { application = ApplicationId("1${HostileFragments.ESCAPE}") }

            shown shouldContain PresenceViolationCodes.INVALID_APPLICATION
            val report = builderOf {
                application = ApplicationId("1${HostileFragments.ESCAPE}")
                name = "x${HostileFragments.RIGHT_TO_LEFT_OVERRIDE}"
            }.validate()
            report.errors.forEach { violation -> isSafeToShow(violation.message) shouldBe true }
        }
    }

    context("creation") {
        test("refuses an invalid configuration with every violation") {
            val failure = shouldThrow<ValidationException> {
                discordPresence(TestScope(), dispatcher) { updateLimit = 0 }
            }

            failure.report.errors.map { violation -> violation.code } shouldContain ViolationCode.REQUIRED
            failure.report.errors.map { violation -> violation.code } shouldContain
                PresenceViolationCodes.INVALID_UPDATE_LIMIT
        }

        test("creates a presence that is idle until it is started") {
            val presence = discordPresence(TestScope(), dispatcher) {
                application = ApplicationId(APPLICATION)
            }

            presence.state.value shouldBe ConnectionState.Idle
            presence.toString() shouldBe "DiscordPresence(default, Idle)"
        }
    }
})
