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

package com.davils.kisc.core.discovery

import com.davils.kisc.core.Limits
import com.davils.kisc.core.PresenceViolationCodes
import com.davils.knot.environment.Environment
import com.davils.knot.platform.OperatingSystem
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.kore.core.validation.violation.ViolationCode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

private const val BEYOND: Int = 10
private val pipe = IpcAddress.WindowsPipe("custom-pipe")

private fun discoveryCodes(block: DiscoveryBuilder.() -> Unit): List<ViolationCode> {
    val builder = DiscoveryBuilder()
    builder.block()
    return builder.validate().errors.map { violation -> violation.code }
}

class DiscoveryTest : FunSpec({
    context("defaults") {
        test("search every standard location of the host") {
            val discovery = DiscoveryBuilder().build()

            discovery.indices shouldBe 0..Limits.MAX_ENDPOINT_INDEX
            discovery.isStandardEnabled shouldBe true
            discovery.isFlatpakEnabled shouldBe true
            discovery.isSnapEnabled shouldBe true
            discovery.environment shouldBe Environment.SYSTEM
            discovery.endpoints shouldBe emptyList()
        }
    }

    context("building") {
        test("keeps every value") {
            val builder = DiscoveryBuilder()
            builder.indices = 0..2
            builder.isStandardEnabled = false
            builder.isFlatpakEnabled = false
            builder.isSnapEnabled = false
            builder.environment = Environment.EMPTY
            builder.operatingSystem = null
            builder.endpoint(pipe)

            val discovery = builder.build()

            discovery.indices shouldBe 0..2
            discovery.isStandardEnabled shouldBe false
            discovery.isFlatpakEnabled shouldBe false
            discovery.isSnapEnabled shouldBe false
            discovery.environment shouldBe Environment.EMPTY
            discovery.operatingSystem shouldBe null
            discovery.endpoints shouldContainExactly listOf(pipe)
            discovery.toString() shouldContain "operatingSystem=unknown"
        }

        test("shows its settings") {
            val builder = DiscoveryBuilder()
            builder.operatingSystem = OperatingSystem.Linux

            builder.build().toString() shouldBe "Discovery(indices=0..9, isStandardEnabled=true, " +
                "isFlatpakEnabled=true, isSnapEnabled=true, operatingSystem=Linux, endpoints=[])"
        }
    }

    context("validation") {
        test("refuses indices outside of 0..9 and empty ones") {
            discoveryCodes { indices = 0..BEYOND } shouldContain PresenceViolationCodes.INVALID_INDICES
            discoveryCodes { indices = -1..2 } shouldContain PresenceViolationCodes.INVALID_INDICES
            discoveryCodes { indices = IntRange.EMPTY } shouldContain PresenceViolationCodes.INVALID_INDICES
        }

        test("refuses too many endpoints") {
            val codes = discoveryCodes {
                repeat(Limits.MAX_ENDPOINTS + 1) { index -> endpoint(IpcAddress.WindowsPipe("pipe-$index")) }
            }

            codes shouldContain PresenceViolationCodes.TOO_MANY_ENDPOINTS
        }

        test("refuses a discovery with nothing to discover") {
            discoveryCodes { isStandardEnabled = false } shouldContain PresenceViolationCodes.NOTHING_TO_DISCOVER
            discoveryCodes {
                isStandardEnabled = false
                endpoint(pipe)
            } shouldBe emptyList()
        }
    }
})
