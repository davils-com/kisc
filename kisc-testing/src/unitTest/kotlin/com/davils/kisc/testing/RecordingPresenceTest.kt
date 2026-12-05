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

package com.davils.kisc.testing

import com.davils.kisc.core.activity.activity
import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.outcome.ReplyResult
import com.davils.kisc.core.outcome.UpdateResult
import com.davils.kollect.core.health.Health
import com.davils.kollect.core.health.ReasonCode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

private val editing = activity { details = "Editing Main.kt" }

class RecordingPresenceTest : FunSpec({
    context("recording") {
        test("records updates, starts and the state it is told") {
            runTest {
                val presence = RecordingPresence()

                presence.start()
                presence.show(editing) shouldBe UpdateResult.Applied
                presence.clear() shouldBe UpdateResult.Applied
                presence.report(ConnectionState.Connecting(1))

                presence.starts shouldBe 1
                presence.updates.value shouldContainExactly listOf(editing, null)
                presence.activity.value shouldBe null
                presence.state.value shouldBe ConnectionState.Connecting(1)
                presence.check() shouldBe Health.Up
                presence.toString() shouldBe "RecordingPresence(updates=2, closed=false)"
            }
        }

        test("answers what it was told to answer") {
            runTest {
                val degraded = Health.degraded(ReasonCode.Reported)
                val presence = RecordingPresence(
                    updateResult = UpdateResult.Deferred,
                    replyResult = ReplyResult.NotConnected,
                    health = degraded,
                )

                presence.show(editing) shouldBe UpdateResult.Deferred
                presence.check() shouldBe degraded
            }
        }

        test("delivers interactions and records the answers to requests") {
            runTest {
                val presence = RecordingPresence()
                val received = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    presence.interactions.take(4).toList()
                }

                presence.join("j")
                presence.spectate("s")
                presence.requestToJoin(FakeDiscord.DEFAULT_USER)
                presence.requestToJoin(FakeDiscord.DEFAULT_USER)
                val interactions = received.await()

                interactions.take(2) shouldContainExactly listOf(Interaction.Join("j"), Interaction.Spectate("s"))
                interactions[2].shouldBeInstanceOf<Interaction.JoinRequest>().accept() shouldBe ReplyResult.Sent
                val last = interactions.last().shouldBeInstanceOf<Interaction.JoinRequest>()
                last.reject() shouldBe ReplyResult.Sent
                presence.acceptedUsers.value shouldContainExactly listOf(FakeDiscord.DEFAULT_USER.id)
                presence.rejectedUsers.value shouldContainExactly listOf(FakeDiscord.DEFAULT_USER.id)
            }
        }

        test("answers everything as closed after closing") {
            runTest {
                val presence = RecordingPresence()
                val received = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    presence.interactions.take(1).toList()
                }
                presence.requestToJoin(FakeDiscord.DEFAULT_USER)
                val requests = received.await()
                val request = requests.single().shouldBeInstanceOf<Interaction.JoinRequest>()

                presence.close()

                presence.isClosed shouldBe true
                presence.state.value shouldBe ConnectionState.Closed
                presence.show(editing) shouldBe UpdateResult.Closed
                request.accept() shouldBe ReplyResult.Closed
            }
        }
    }
})
