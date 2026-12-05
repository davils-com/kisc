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

import com.davils.kisc.core.internal.protocol.mapper.ActivityMapper
import com.davils.kisc.core.internal.session.CommandResponse
import com.davils.kisc.core.internal.session.DiscordSession
import com.davils.kisc.core.internal.telemetry.PresenceTelemetry
import com.davils.kisc.core.outcome.UpdateResult
import com.davils.kontinuity.ratelimiter.RateLimiter
import kotlinx.coroutines.flow.StateFlow

internal class PresenceSynchronizer(
    private val desired: StateFlow<DesiredActivity>,
    private val tickets: UpdateTickets,
    private val limiter: RateLimiter,
    private val processId: Long,
    private val telemetry: PresenceTelemetry,
) {
    suspend fun synchronize(session: DiscordSession) {
        var sent = DesiredActivity.NONE.version
        desired.collect { target ->
            val isFresh = sent == DesiredActivity.NONE.version
            if (target.version != sent) sent = delivered(session, target, isFresh)
        }
    }

    private suspend fun delivered(session: DiscordSession, target: DesiredActivity, isFresh: Boolean): Long {
        if (isFresh && target.activity == null) return settled(target)
        return transmitted(session)
    }

    private fun settled(target: DesiredActivity): Long {
        tickets.supersedeBefore(target.version)
        tickets.resolve(target.version, UpdateResult.Applied)
        return target.version
    }

    private suspend fun transmitted(session: DiscordSession): Long {
        awaitPermit()
        val latest = desired.value
        tickets.supersedeBefore(latest.version)
        val activity = latest.activity?.let { present -> ActivityMapper.toJson(present) }
        val response = telemetry.updating { session.setActivity(processId, activity) }
        tickets.resolve(latest.version, resultOf(response))
        return latest.version
    }

    private suspend fun awaitPermit() {
        limiter.acquire()
    }

    private fun resultOf(response: CommandResponse): UpdateResult = when (response) {
        is CommandResponse.Succeeded -> UpdateResult.Applied
        is CommandResponse.Failed -> UpdateResult.Rejected(response.error)
        is CommandResponse.Lost -> UpdateResult.Deferred
    }
}
