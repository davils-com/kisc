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

package com.davils.kisc.core.internal.sync

import com.davils.kisc.core.outcome.UpdateResult
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest

private const val THIRD: Long = 3

class UpdateTicketsTest : FunSpec({
    context("tickets") {
        test("resolve once and supersede the older ones") {
            runTest {
                val tickets = UpdateTickets()
                val first = tickets.open(1)
                val second = tickets.open(2)
                val third = tickets.open(THIRD)

                tickets.supersedeBefore(THIRD)
                tickets.resolve(THIRD, UpdateResult.Applied)
                tickets.resolve(THIRD, UpdateResult.Deferred)

                first.await() shouldBe UpdateResult.Superseded
                second.await() shouldBe UpdateResult.Superseded
                third.await() shouldBe UpdateResult.Applied
            }
        }

        test("resolve all that wait") {
            runTest {
                val tickets = UpdateTickets()
                val first = tickets.open(1)
                val second = tickets.open(2)

                tickets.resolveAll(UpdateResult.Closed)

                first.await() shouldBe UpdateResult.Closed
                second.await() shouldBe UpdateResult.Closed
                DesiredActivity.NONE shouldBe DesiredActivity(version = 0, activity = null)
            }
        }
    }
})
