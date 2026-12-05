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

import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.fixture.editing
import com.davils.kisc.core.fixture.reviewing
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.core.user.DiscordUser
import com.davils.kisc.core.user.DiscordUserId
import com.davils.kisc.testing.FakeDiscord
import com.davils.konnect.ipc.core.address.IpcAddress
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private const val MAIN: String = "main"
private const val OTHER: String = "other"
private const val CODE: Int = 4000
private val user = FakeDiscord.DEFAULT_USER
private val pipe = FakeDiscord.DEFAULT_ENDPOINT
private val stranger = DiscordUser(id = DiscordUserId("2"), username = OTHER)
private val otherError = DiscordError(code = 1, message = OTHER)
private val error = DiscordError(code = CODE, message = "no")

private fun assertIdentity(first: PresenceEvent, same: PresenceEvent, others: List<PresenceEvent>) {
    first shouldBe same
    first.hashCode() shouldBe same.hashCode()
    others.forEach { other -> first shouldNotBe other }
    first shouldNotBe MAIN
}

class PresenceEventTest : FunSpec({
    context("identity") {
        test("compares a connection by every value") {
            assertIdentity(
                first = PresenceEvent.Connected(presence = MAIN, user = user, endpoint = pipe),
                same = PresenceEvent.Connected(presence = MAIN, user = user, endpoint = pipe),
                others = listOf(
                    PresenceEvent.Connected(presence = OTHER, user = user, endpoint = pipe),
                    PresenceEvent.Connected(presence = MAIN, user = stranger, endpoint = pipe),
                    PresenceEvent.Connected(presence = MAIN, user = user, endpoint = IpcAddress.WindowsPipe(OTHER)),
                ),
            )
        }

        test("compares an ending by the presence and the failure") {
            assertIdentity(
                first = PresenceEvent.Disconnected(presence = MAIN, failure = DiscordFailure.ConnectionLost),
                same = PresenceEvent.Disconnected(presence = MAIN, failure = DiscordFailure.ConnectionLost),
                others = listOf(
                    PresenceEvent.Disconnected(presence = OTHER, failure = DiscordFailure.ConnectionLost),
                    PresenceEvent.Disconnected(presence = MAIN, failure = DiscordFailure.TimedOut),
                    PresenceEvent.Stopped(presence = MAIN, failure = DiscordFailure.ConnectionLost),
                ),
            )
            assertIdentity(
                first = PresenceEvent.Stopped(presence = MAIN, failure = DiscordFailure.ConnectionLost),
                same = PresenceEvent.Stopped(presence = MAIN, failure = DiscordFailure.ConnectionLost),
                others = listOf(
                    PresenceEvent.Stopped(presence = OTHER, failure = DiscordFailure.ConnectionLost),
                    PresenceEvent.Stopped(presence = MAIN, failure = DiscordFailure.TimedOut),
                ),
            )
        }

        test("compares an update by the presence, the activity and the error") {
            assertIdentity(
                first = PresenceEvent.UpdateApplied(presence = MAIN, activity = editing),
                same = PresenceEvent.UpdateApplied(presence = MAIN, activity = editing),
                others = listOf(
                    PresenceEvent.UpdateApplied(presence = OTHER, activity = editing),
                    PresenceEvent.UpdateApplied(presence = MAIN, activity = reviewing),
                    PresenceEvent.UpdateApplied(presence = MAIN, activity = null),
                ),
            )
            assertIdentity(
                first = PresenceEvent.UpdateApplied(presence = MAIN, activity = null),
                same = PresenceEvent.UpdateApplied(presence = MAIN, activity = null),
                others = listOf(PresenceEvent.UpdateApplied(presence = MAIN, activity = editing)),
            )
            assertIdentity(
                first = PresenceEvent.UpdateRejected(presence = MAIN, activity = null, error = error),
                same = PresenceEvent.UpdateRejected(presence = MAIN, activity = null, error = error),
                others = listOf(PresenceEvent.UpdateRejected(presence = MAIN, activity = editing, error = error)),
            )
            assertIdentity(
                first = PresenceEvent.UpdateRejected(presence = MAIN, activity = editing, error = error),
                same = PresenceEvent.UpdateRejected(presence = MAIN, activity = editing, error = error),
                others = listOf(
                    PresenceEvent.UpdateRejected(presence = OTHER, activity = editing, error = error),
                    PresenceEvent.UpdateRejected(presence = MAIN, activity = null, error = error),
                    PresenceEvent.UpdateRejected(presence = MAIN, activity = editing, error = otherError),
                ),
            )
        }

        test("compares an interaction by the presence and the interaction") {
            assertIdentity(
                first = PresenceEvent.InteractionReceived(presence = MAIN, interaction = Interaction.Join(MAIN)),
                same = PresenceEvent.InteractionReceived(presence = MAIN, interaction = Interaction.Join(MAIN)),
                others = listOf(
                    PresenceEvent.InteractionReceived(presence = OTHER, interaction = Interaction.Join(MAIN)),
                    PresenceEvent.InteractionReceived(presence = MAIN, interaction = Interaction.Join(OTHER)),
                ),
            )
        }
    }

    context("display") {
        test("shows every value") {
            PresenceEvent.Disconnected(presence = MAIN, failure = DiscordFailure.ConnectionLost).toString() shouldBe
                "Disconnected(presence=main, failure=ConnectionLost)"
            PresenceEvent.Stopped(presence = MAIN, failure = DiscordFailure.TimedOut).toString() shouldBe
                "Stopped(presence=main, failure=TimedOut)"
            PresenceEvent.UpdateApplied(presence = MAIN, activity = null).toString() shouldBe
                "UpdateApplied(presence=main, activity=none)"
            PresenceEvent.UpdateRejected(presence = MAIN, activity = null, error = error).toString() shouldBe
                "UpdateRejected(presence=main, activity=none, error=$error)"
            PresenceEvent.InteractionReceived(presence = MAIN, interaction = Interaction.Join(MAIN)).toString() shouldBe
                "InteractionReceived(presence=main, interaction=Join(secret=****))"
            PresenceEvent.Connected(presence = MAIN, user = user, endpoint = pipe).toString() shouldBe
                "Connected(presence=main, user=$user, endpoint=$pipe)"
        }
    }
})
