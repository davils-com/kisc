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

package com.davils.kisc.core.connection

import com.davils.kisc.core.user.DiscordUser
import com.davils.konnect.ipc.core.address.IpcAddress
import kotlin.time.Duration

private const val HASH_FACTOR: Int = 31

/**
 * Where the connection of a presence to Discord stands, the value of
 * [DiscordPresence.state][com.davils.kisc.core.DiscordPresence.state].
 *
 * @since 1.0.0
 */
public sealed interface ConnectionState {
    /**
     * The phase of the state.
     *
     * @since 1.0.0
     */
    public val phase: ConnectionPhase

    /**
     * The presence was not started yet.
     *
     * @since 1.0.0
     */
    public data object Idle : ConnectionState {
        override val phase: ConnectionPhase get() = ConnectionPhase.Idle
    }

    /**
     * The presence looks for Discord, for the [attempt]th time in a row.
     *
     * @property attempt the attempt, from 1 on.
     * @since 1.0.0
     */
    public class Connecting(public val attempt: Int) : ConnectionState {
        override val phase: ConnectionPhase get() = ConnectionPhase.Connecting

        /**
         * Compares the attempt.
         *
         * @param other the other value.
         * @return true if [other] is the same state.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Connecting && attempt == other.attempt

        /**
         * Hashes the attempt.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = attempt

        /**
         * Shows the attempt.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Connecting(attempt=$attempt)"
    }

    /**
     * Discord is connected at [endpoint], logged in as [user].
     *
     * @property user the user Discord is logged in as.
     * @property endpoint where Discord was found.
     * @since 1.0.0
     */
    public class Connected(public val user: DiscordUser, public val endpoint: IpcAddress) : ConnectionState {
        override val phase: ConnectionPhase get() = ConnectionPhase.Connected

        /**
         * Compares the user and the endpoint.
         *
         * @param other the other value.
         * @return true if [other] is the same state.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean =
            other is Connected && user == other.user && endpoint == other.endpoint

        /**
         * Hashes the user and the endpoint.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = HASH_FACTOR * user.hashCode() + endpoint.hashCode()

        /**
         * Shows the user and the endpoint.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Connected(user=$user, endpoint=$endpoint)"
    }

    /**
     * The presence waits [retryIn] before attempt [attempt], after [failure].
     *
     * @property attempt the attempt that comes next.
     * @property retryIn how long the presence waits.
     * @property failure why the last attempt or connection ended.
     * @since 1.0.0
     */
    public class Waiting(
        public val attempt: Int,
        public val retryIn: Duration,
        public val failure: DiscordFailure,
    ) : ConnectionState {
        override val phase: ConnectionPhase get() = ConnectionPhase.Waiting

        /**
         * Compares every value.
         *
         * @param other the other value.
         * @return true if [other] is the same state.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean =
            other is Waiting && attempt == other.attempt && retryIn == other.retryIn && failure == other.failure

        /**
         * Hashes every value.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = HASH_FACTOR * (HASH_FACTOR * attempt + retryIn.hashCode()) + failure.hashCode()

        /**
         * Shows every value.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Waiting(attempt=$attempt, retryIn=$retryIn, failure=$failure)"
    }

    /**
     * The presence gave up after [failure]: the failure was permanent, or the reconnect policy allows no more
     * attempts.
     *
     * @property failure why the presence gave up.
     * @since 1.0.0
     */
    public class Stopped(public val failure: DiscordFailure) : ConnectionState {
        override val phase: ConnectionPhase get() = ConnectionPhase.Stopped

        /**
         * Compares the failure.
         *
         * @param other the other value.
         * @return true if [other] is the same state.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Stopped && failure == other.failure

        /**
         * Hashes the failure.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = failure.hashCode()

        /**
         * Shows the failure.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Stopped($failure)"
    }

    /**
     * The presence is closed.
     *
     * @since 1.0.0
     */
    public data object Closed : ConnectionState {
        override val phase: ConnectionPhase get() = ConnectionPhase.Closed
    }
}
