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

package com.davils.kisc.core.interaction

import com.davils.kisc.core.outcome.ReplyResult
import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.test.runTest

private const val SECRET: String = "s3cret"
private val user = DiscordUser(id = DiscordUserId("100000000000000002"), username = "friend")

class InteractionTest : FunSpec({
    context("kinds") {
        test("name the kind of every interaction") {
            Interaction.Join(SECRET).kind shouldBe InteractionKind.Join
            Interaction.Spectate(SECRET).kind shouldBe InteractionKind.Spectate
            Interaction.JoinRequest(user) { _, _ -> ReplyResult.Sent }.kind shouldBe InteractionKind.JoinRequest
        }
    }

    context("secrets") {
        test("are compared but never shown") {
            Interaction.Join(SECRET) shouldBe Interaction.Join(SECRET)
            Interaction.Join(SECRET).hashCode() shouldBe SECRET.hashCode()
            Interaction.Join(SECRET) shouldNotBe Interaction.Join("other")
            Interaction.Join(SECRET) shouldNotBe Interaction.Spectate(SECRET)
            Interaction.Spectate(SECRET) shouldNotBe Interaction.Spectate("other")
            Interaction.Join(SECRET).toString() shouldNotContain SECRET
            Interaction.Spectate(SECRET) shouldBe Interaction.Spectate(SECRET)
            Interaction.Spectate(SECRET).hashCode() shouldBe SECRET.hashCode()
            Interaction.Spectate(SECRET) shouldNotBe Interaction.Join(SECRET)
            Interaction.Spectate(SECRET).toString() shouldBe "Spectate(secret=****)"
        }
    }

    context("join requests") {
        test("send the answer through their responder") {
            runTest {
                val answers = mutableListOf<Pair<DiscordUserId, JoinAnswer>>()
                val request = Interaction.JoinRequest(user) { id, answer ->
                    answers += id to answer
                    ReplyResult.Sent
                }

                request.accept() shouldBe ReplyResult.Sent
                request.reject() shouldBe ReplyResult.Sent

                answers shouldContainExactly listOf(user.id to JoinAnswer.Accept, user.id to JoinAnswer.Reject)
            }
        }

        test("compare by the user who asks") {
            val request = Interaction.JoinRequest(user) { _, _ -> ReplyResult.Sent }

            request shouldBe Interaction.JoinRequest(user) { _, _ -> ReplyResult.Closed }
            request.hashCode() shouldBe user.hashCode()
            request shouldNotBe Interaction.Join(SECRET)
            request.toString() shouldBe "JoinRequest(user=$user)"
        }
    }
})
