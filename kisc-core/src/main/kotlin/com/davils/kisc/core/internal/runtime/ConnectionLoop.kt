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

package com.davils.kisc.core.internal.runtime

import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.internal.session.ConnectAttempt
import com.davils.kisc.core.reconnect.Reconnect
import com.davils.kontinuity.core.backoff.delayBefore
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.random.Entropy
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.TimeSource
import com.davils.konfetti.core.bus.Entropy as JitterEntropy

@OptIn(DavilsInternal::class)
internal class ConnectionLoop(
    private val reconnect: Reconnect,
    entropy: Entropy,
    private val timeSource: TimeSource.WithComparableMarks,
    private val connect: suspend () -> ConnectAttempt,
    private val serve: suspend (ConnectAttempt.Established) -> DiscordFailure,
    private val report: (ConnectionState) -> Unit,
) {
    private val jitter: JitterEntropy = JitterEntropy(entropy::nextLong)

    suspend fun run() {
        var progress = RetryProgress.FRESH
        while (true) {
            report(ConnectionState.Connecting(progress.nextAttempt))
            val ending = connectedOnce()
            progress = (RetryProgress.FRESH.takeIf { ending.isStable } ?: progress).failed()
            if (!reconnect.permits(progress.failures, ending.failure)) {
                report(ConnectionState.Stopped(ending.failure))
                return
            }
            progress = progress.waited(delayAfter(progress))
            report(ConnectionState.Waiting(progress.nextAttempt, progress.previousDelay, ending.failure))
            delay(progress.previousDelay)
        }
    }

    private fun delayAfter(progress: RetryProgress): Duration = reconnect.backoff.delayBefore(
        attempt = progress.nextAttempt,
        previous = progress.previousDelay,
        entropy = jitter,
    )

    private suspend fun connectedOnce(): SessionEnding = when (val attempt = connect()) {
        is ConnectAttempt.Failed -> SessionEnding(attempt.failure, isStable = false)
        is ConnectAttempt.Established -> served(attempt)
    }

    private suspend fun served(established: ConnectAttempt.Established): SessionEnding {
        val began = timeSource.markNow()
        val failure = serve(established)
        return SessionEnding(failure, isStable = began.elapsedNow() >= reconnect.stableAfter)
    }
}
