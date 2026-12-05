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

package com.davils.kisc.core.internal.telemetry

import com.davils.kheck.api.LogLevel
import com.davils.kheck.testing.RecordingLogger
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.testing.FakeDiscord
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.string.shouldNotContain

class PresenceLogTest : FunSpec({
    context("records") {
        test("tell what happened at the right level and never a secret") {
            val logger = RecordingLogger()
            val log = PresenceLog(logger, "main")

            log.connected(FakeDiscord.DEFAULT_ENDPOINT)
            log.unreachable(DiscordFailure.NotRunning)
            log.disconnected(DiscordFailure.ConnectionLost)
            log.stopped(DiscordFailure.TimedOut)
            log.applied()
            log.rejected(DiscordError(code = 4000, message = "no"))
            log.interacted(Interaction.Join("s3cret"))

            logger.levels shouldContainExactly listOf(
                LogLevel.Info,
                LogLevel.Debug,
                LogLevel.Info,
                LogLevel.Info,
                LogLevel.Trace,
                LogLevel.Debug,
                LogLevel.Debug,
            )
            logger.events.forEach { event -> event.toString() shouldNotContain "s3cret" }
        }
    }
})
