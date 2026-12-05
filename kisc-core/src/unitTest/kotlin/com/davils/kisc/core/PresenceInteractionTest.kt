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
import com.davils.kisc.core.fixture.connected
import com.davils.kisc.core.fixture.fakeDiscord
import com.davils.kisc.core.fixture.presenceOf
import com.davils.kisc.core.fixture.reached
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.core.outcome.ReplyResult
import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.seconds

private const val JOIN_SECRET: String = "join-secret"
private const val SPECTATE_SECRET: String = "spectate-secret"
private val everything: Set<InteractionKind> = InteractionKind.entries.toSet()
private val friend = DiscordUser(id = DiscordUserId("100000000000000002"), username = "friend", globalName = "Friend")
private val rejection = DiscordError(code = 4000, message = "rejected")

class PresenceInteractionTest : FunSpec({
    context("interactions") {
        test("subscribes to the interactions it was asked for") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord) { interactions = everything }
                presence.connected()

                discord.subscriptions.first { subscribed -> subscribed.size == everything.size } shouldBe everything
                presence.close()
            }
        }

        test("delivers joins and spectates") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord) { interactions = everything }
                presence.connected()
                discord.subscriptions.first { subscribed -> subscribed.size == everything.size }
                val received = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    presence.interactions.take(2).toList()
                }

                discord.join(JOIN_SECRET) shouldBe true
                discord.spectate(SPECTATE_SECRET) shouldBe true

                received.await() shouldContainExactly listOf(
                    Interaction.Join(JOIN_SECRET),
                    Interaction.Spectate(SPECTATE_SECRET),
                )
                presence.close()
            }
        }

        test("accepts and rejects requests to join") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord) { interactions = everything }
                presence.connected()
                discord.subscriptions.first { subscribed -> subscribed.size == everything.size }
                val received = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    presence.interactions.first()
                }

                discord.requestToJoin(friend) shouldBe true
                val request = received.await().shouldBeInstanceOf<Interaction.JoinRequest>()

                request.user shouldBe friend
                request.accept() shouldBe ReplyResult.Sent
                request.reject() shouldBe ReplyResult.Sent
                discord.acceptedUsers.value shouldContainExactly listOf(friend.id)
                discord.rejectedUsers.value shouldContainExactly listOf(friend.id)
                presence.close()
            }
        }

        test("cannot answer a request while disconnected or after closing") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord) { interactions = everything }
                presence.connected()
                discord.subscriptions.first { subscribed -> subscribed.size == everything.size }
                val received = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    presence.interactions.first()
                }
                discord.requestToJoin(friend)
                val request = received.await().shouldBeInstanceOf<Interaction.JoinRequest>()

                discord.disconnect()
                presence.reached<ConnectionState.Waiting>()

                request.accept() shouldBe ReplyResult.NotConnected
                presence.close()
                request.reject() shouldBe ReplyResult.Closed
            }
        }

        test("reports an answer Discord rejected or never confirmed") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord) {
                    interactions = everything
                    responseTimeout = 1.seconds
                }
                presence.connected()
                discord.subscriptions.first { subscribed -> subscribed.size == everything.size }
                val received = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    presence.interactions.first()
                }
                discord.requestToJoin(friend)
                val request = received.await().shouldBeInstanceOf<Interaction.JoinRequest>()

                discord.rejectNextCommand(rejection)
                request.accept() shouldBe ReplyResult.Rejected(rejection)
                discord.ignoreCommands()
                request.accept() shouldBe ReplyResult.NotConnected
                presence.close()
            }
        }

        test("hears nothing it did not subscribe to") {
            runTest {
                val discord = fakeDiscord()
                val presence = presenceOf(discord)
                presence.connected()

                discord.join(JOIN_SECRET) shouldBe false
                discord.subscriptions.value shouldBe emptySet()
                presence.close()
            }
        }
    }
})
