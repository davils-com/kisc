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

import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kontinuity.core.backoff.Backoff
import com.davils.kontinuity.core.backoff.Jitter
import com.davils.kontinuity.core.backoff.exponential
import com.davils.kontinuity.core.backoff.jittered
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Configures how a presence tries again after it could not reach Discord or lost it, in the block of
 * [PresenceBuilder.reconnect][com.davils.kisc.core.PresenceBuilder.reconnect].
 *
 * Not thread safe: a builder is configured by one caller and then evaluated once.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ReconnectBuilder internal constructor() : ValidatingBuilder<Reconnect>() {
    override val subject: String get() = SUBJECT

    /**
     * How long the presence waits between attempts; [DEFAULT_BACKOFF] by default.
     *
     * @since 1.0.0
     */
    public var backoff: Backoff = DEFAULT_BACKOFF

    /**
     * How many attempts in a row the presence makes before it stops, at least 1, or `null` for no limit, the
     * default.
     *
     * @since 1.0.0
     */
    public var maxAttempts: Int? = null

    /**
     * How long a connection must have stood to count as stable, which starts the count of attempts and the backoff
     * anew; positive and finite, 30 seconds by default.
     *
     * @since 1.0.0
     */
    public var stableAfter: Duration = DEFAULT_STABLE_AFTER

    /**
     * Which failures are tried again; by default every failure that is not
     * [permanent][DiscordFailure.isPermanent]. A predicate that throws counts as false.
     *
     * @since 1.0.0
     */
    public var retryOn: (DiscordFailure) -> Boolean = DEFAULT_RETRY_ON

    override fun assemble(): Reconnect = Reconnect(this)

    /**
     * The defaults of a reconnect policy.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The default of [stableAfter].
         *
         * @since 1.0.0
         */
        public val DEFAULT_STABLE_AFTER: Duration = 30.seconds

        /**
         * The default of [backoff]: from 1 second, doubling up to 1 minute, with equal jitter.
         *
         * @since 1.0.0
         */
        public val DEFAULT_BACKOFF: Backoff = exponential(initial = 1.seconds, maximum = 1.minutes)
            .jittered(Jitter.Equal)

        /**
         * The default of [retryOn]: every failure that is not permanent.
         *
         * @since 1.0.0
         */
        public val DEFAULT_RETRY_ON: (DiscordFailure) -> Boolean = { failure -> !failure.isPermanent }

        private const val SUBJECT: String = "reconnect"
    }
}
