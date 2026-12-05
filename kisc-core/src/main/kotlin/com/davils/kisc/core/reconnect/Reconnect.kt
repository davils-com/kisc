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

package com.davils.kisc.core.reconnect

import com.davils.kisc.core.PresenceViolationCodes
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kontinuity.core.backoff.Backoff
import com.davils.kore.core.failure.isolated
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import kotlin.time.Duration

/**
 * How a presence tries again, configured by a [ReconnectBuilder].
 *
 * @since 1.0.0
 */
public class Reconnect internal constructor(builder: ReconnectBuilder) : Validatable {
    /**
     * How long the presence waits between attempts.
     *
     * @since 1.0.0
     */
    public val backoff: Backoff = builder.backoff

    /**
     * How many attempts in a row the presence makes, or `null` for no limit.
     *
     * @since 1.0.0
     */
    public val maxAttempts: Int? = builder.maxAttempts

    /**
     * How long a connection must have stood to count as stable.
     *
     * @since 1.0.0
     */
    public val stableAfter: Duration = builder.stableAfter

    /**
     * Which failures are tried again.
     *
     * @since 1.0.0
     */
    public val retryOn: (DiscordFailure) -> Boolean = builder.retryOn

    internal fun permits(failures: Int, failure: DiscordFailure): Boolean {
        val isWanted = isolated { retryOn(failure) }.getOrDefault(false)
        val limit = maxAttempts ?: Int.MAX_VALUE
        return isWanted && failures < limit
    }

    /**
     * Checks that a connection can become stable and that at least one attempt is allowed.
     *
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        if (!stableAfter.isPositive() || !stableAfter.isFinite()) {
            fail(
                property = ::stableAfter,
                message = "must be positive and finite, but was $stableAfter",
                code = PresenceViolationCodes.INVALID_STABLE_AFTER,
            )
        }
        val allowed = maxAttempts ?: return
        if (allowed >= 1) return
        fail(
            property = ::maxAttempts,
            message = "must allow at least 1 attempt, but allows $allowed",
            code = PresenceViolationCodes.INVALID_ATTEMPTS,
        )
    }

    /**
     * Shows the settings.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "Reconnect(backoff=$backoff, maxAttempts=${maxAttempts ?: UNLIMITED}, stableAfter=$stableAfter)"

    private companion object {
        const val UNLIMITED: String = "unlimited"
    }
}
