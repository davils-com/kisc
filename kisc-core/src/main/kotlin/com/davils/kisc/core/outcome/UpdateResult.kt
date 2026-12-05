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

package com.davils.kisc.core.outcome

/**
 * How Discord took an update of the activity, the answer of
 * [DiscordPresence.show][com.davils.kisc.core.DiscordPresence.show] and
 * [DiscordPresence.clear][com.davils.kisc.core.DiscordPresence.clear].
 *
 * @since 1.0.0
 */
public sealed interface UpdateResult {
    /**
     * Discord shows the activity.
     *
     * @since 1.0.0
     */
    public data object Applied : UpdateResult

    /**
     * A newer update replaced this one before it was sent; the newer one is shown instead.
     *
     * @since 1.0.0
     */
    public data object Superseded : UpdateResult

    /**
     * Discord is not connected now; the activity is kept and sent as soon as a connection stands.
     *
     * @since 1.0.0
     */
    public data object Deferred : UpdateResult

    /**
     * Discord refused the activity with [error].
     *
     * @property error the error of Discord.
     * @since 1.0.0
     */
    public class Rejected(public val error: DiscordError) : UpdateResult {
        /**
         * Compares the error.
         *
         * @param other the other value.
         * @return true if [other] is a rejection with the same error.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Rejected && error == other.error

        /**
         * Hashes the error.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = error.hashCode()

        /**
         * Shows the error.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Rejected($error)"
    }

    /**
     * The presence is closed; nothing is sent any more.
     *
     * @since 1.0.0
     */
    public data object Closed : UpdateResult
}
