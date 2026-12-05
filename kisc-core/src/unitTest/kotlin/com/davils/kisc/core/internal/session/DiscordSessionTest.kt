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

package com.davils.kisc.core.internal.session

import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.fixture.dispatched
import com.davils.kisc.core.fixture.elementOf
import com.davils.kisc.core.fixture.messageOf
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.internal.protocol.DiscordFrame
import com.davils.kisc.core.internal.protocol.DiscordOpcode
import com.davils.kisc.core.internal.protocol.DiscordProtocol
import com.davils.kisc.core.internal.session.fixture.SessionHarness
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.core.user.DiscordUserId
import com.davils.kisc.testing.FakeDiscord
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.io.bytestring.encodeToByteString

private const val DELIVERED: Int = 3
private const val FAILED_CODE: Int = 5000
private const val JOIN_REQUEST: String =
    """{"user":{"id":"100000000000000002","username":"friend","global_name":"Friend"}}"""

class DiscordSessionTest : FunSpec({
    context("commands") {
        test("set the activity and succeed when Discord answers") {
            runTest {
                val harness = SessionHarness()
                val listening = backgroundScope.async { harness.session.listen() }
                val response = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    harness.session.setActivity(processId = 42, activity = null)
                }

                val command = harness.discord.command()
                command.cmd shouldBe DiscordProtocol.SET_ACTIVITY
                harness.discord.answer(command)

                response.await() shouldBe CommandResponse.Succeeded
                harness.session.close()
                listening.await() shouldBe DiscordFailure.ConnectionLost
            }
        }

        test("subscribe and reply and fail with the error Discord answers") {
            runTest {
                val harness = SessionHarness()
                backgroundScope.async { harness.session.listen() }
                val subscribed = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    harness.session.subscribe(DiscordProtocol.ACTIVITY_JOIN)
                }
                val subscription = harness.discord.command()
                subscription.evt shouldBe DiscordProtocol.ACTIVITY_JOIN
                harness.discord.answer(subscription)
                subscribed.await() shouldBe CommandResponse.Succeeded

                val replied = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    harness.session.reply(DiscordProtocol.SEND_ACTIVITY_JOIN_INVITE, DiscordUserId("7"))
                }
                val reply = harness.discord.command()
                reply.args?.toString().orEmpty() shouldContain """"user_id":"7""""
                val failure = elementOf("""{"code":5000,"message":"no"}""")
                harness.discord.answer(reply, evt = DiscordProtocol.ERROR, data = failure)

                replied.await() shouldBe CommandResponse.Failed(DiscordError(code = FAILED_CODE, message = "no"))
            }
        }

        test("are lost when Discord never answers or the connection ends") {
            runTest {
                val harness = SessionHarness()
                backgroundScope.async { harness.session.listen() }
                val waiting = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    harness.session.setActivity(processId = 42, activity = null)
                }
                harness.discord.command()

                waiting.await() shouldBe CommandResponse.Lost
                harness.session.setActivity(processId = 42, activity = null) shouldBe CommandResponse.Lost
            }
        }

        test("are lost when the session is closed while they wait") {
            runTest {
                val harness = SessionHarness()
                val waiting = backgroundScope.async(start = CoroutineStart.UNDISPATCHED) {
                    harness.session.subscribe(DiscordProtocol.ACTIVITY_JOIN)
                }
                harness.discord.command()

                harness.session.close()

                waiting.await() shouldBe CommandResponse.Lost
            }
        }
    }

    context("listening") {
        test("answers pings, ignores noise and ends with what Discord closes with") {
            runTest {
                val harness = SessionHarness()
                val listening = backgroundScope.async { harness.session.listen() }

                harness.discord.send(DiscordOpcode.Ping, "beat")
                harness.discord.send(DiscordOpcode.Pong, "late")
                harness.discord.send(DiscordOpcode.Handshake, "{}")
                harness.discord.send(DiscordOpcode.Frame, "{")
                harness.discord.message(messageOf(nonce = "unknown"))
                harness.discord.send(DiscordOpcode.Close, """{"code":4002,"message":"slow down"}""")

                val pong = DiscordFrame(opcode = DiscordOpcode.Pong, payload = "beat".encodeToByteString())
                harness.discord.next() shouldBe pong
                listening.await() shouldBe DiscordFailure.Rejected(code = 4002, message = "slow down")
            }
        }

        test("ends when Discord drops the connection") {
            runTest {
                val harness = SessionHarness()
                val listening = backgroundScope.async { harness.session.listen() }

                harness.discord.close()

                listening.await() shouldBe DiscordFailure.ConnectionLost
                harness.session.toString() shouldBe
                    "DiscordSession(user=${FakeDiscord.DEFAULT_USER}, endpoint=${FakeDiscord.DEFAULT_ENDPOINT})"
            }
        }

        test("delivers interactions and drops broken ones") {
            runTest {
                val harness = SessionHarness()
                val listening = backgroundScope.async { harness.session.listen() }

                harness.discord.message(dispatched(DiscordProtocol.ACTIVITY_JOIN, elementOf("""{"secret":"j"}""")))
                harness.discord.message(dispatched(DiscordProtocol.ACTIVITY_SPECTATE, elementOf("""{"secret":"s"}""")))
                harness.discord.message(dispatched(DiscordProtocol.ACTIVITY_JOIN_REQUEST, elementOf(JOIN_REQUEST)))
                harness.discord.message(dispatched(DiscordProtocol.ACTIVITY_JOIN))
                harness.discord.message(dispatched(DiscordProtocol.ACTIVITY_SPECTATE, elementOf("[]")))
                harness.discord.message(dispatched(DiscordProtocol.ACTIVITY_JOIN_REQUEST, elementOf("{}")))
                val misplaced = messageOf(cmd = DiscordProtocol.SET_ACTIVITY, evt = DiscordProtocol.ACTIVITY_JOIN)
                harness.discord.message(misplaced)
                harness.discord.message(dispatched(DiscordProtocol.READY))
                harness.discord.close()
                listening.await()

                harness.interactions.size shouldBe DELIVERED
                val invitations = harness.interactions.take(2)
                invitations shouldContainExactly listOf(Interaction.Join("j"), Interaction.Spectate("s"))
                val request = harness.interactions.last().shouldBeInstanceOf<Interaction.JoinRequest>()
                request.user.globalName shouldBe "Friend"
            }
        }
    }
})
