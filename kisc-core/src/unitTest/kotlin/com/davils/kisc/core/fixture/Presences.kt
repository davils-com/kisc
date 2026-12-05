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

package com.davils.kisc.core.fixture

import com.davils.kisc.core.ApplicationId
import com.davils.kisc.core.DiscordPresence
import com.davils.kisc.core.PresenceBuilder
import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.discordPresence
import com.davils.kisc.core.reconnect.ReconnectBuilder
import com.davils.kisc.testing.FakeDiscord
import com.davils.kontinuity.core.backoff.fixed
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.time.Duration.Companion.seconds

internal const val APPLICATION: String = "123456789012345678"

internal const val PROCESS_ID: Long = 4242L

internal fun TestScope.fakeDiscord(): FakeDiscord = FakeDiscord(backgroundScope)

internal fun TestScope.presenceOf(
    discord: FakeDiscord,
    reconnect: ReconnectBuilder.() -> Unit = {},
    block: PresenceBuilder.() -> Unit = {},
): DiscordPresence = discordPresence(backgroundScope, StandardTestDispatcher(testScheduler)) {
    application = ApplicationId(APPLICATION)
    processId = PROCESS_ID
    transport = discord
    timeSource = testScheduler.timeSource
    discovery {
        isStandardEnabled = false
        endpoint(discord.endpoint)
    }
    reconnect {
        backoff = fixed(1.seconds)
        reconnect()
    }
    block()
}

internal suspend fun DiscordPresence.connected(): ConnectionState.Connected {
    start()
    return reached<ConnectionState.Connected>()
}

internal suspend inline fun <reified S : ConnectionState> DiscordPresence.reached(): S {
    val reached = state.first { current -> current is S }
    return reached as S
}
