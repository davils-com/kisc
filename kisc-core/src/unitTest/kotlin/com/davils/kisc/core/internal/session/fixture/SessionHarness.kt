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

package com.davils.kisc.core.internal.session.fixture

import com.davils.kisc.core.fixture.DiscordPeer
import com.davils.kisc.core.fixture.MAX_FRAME
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.internal.protocol.DiscordFraming
import com.davils.kisc.core.internal.session.DiscordSession
import com.davils.kisc.core.outcome.ReplyResult
import com.davils.kisc.testing.FakeDiscord
import com.davils.konnect.testing.ipc.TestIpc
import com.davils.kore.testing.SequentialUuidV7Generator
import kotlin.time.Duration.Companion.seconds

internal class SessionHarness {
    private val pair = TestIpc.connections()

    val interactions: MutableList<Interaction> = mutableListOf()

    val discord: DiscordPeer = DiscordPeer(pair.server)

    val session: DiscordSession = DiscordSession(
        connection = pair.client.framed(DiscordFraming(MAX_FRAME)),
        user = FakeDiscord.DEFAULT_USER,
        endpoint = FakeDiscord.DEFAULT_ENDPOINT,
        nonces = SequentialUuidV7Generator(),
        responseTimeout = 5.seconds,
        responder = { _, _ -> ReplyResult.Sent },
        onInteraction = { interaction -> interactions += interaction },
    )
}
