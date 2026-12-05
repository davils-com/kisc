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
 * How Discord took the answer to a request to join, the result of
 * [JoinRequest.accept][com.davils.kisc.core.interaction.Interaction.JoinRequest.accept] and
 * [JoinRequest.reject][com.davils.kisc.core.interaction.Interaction.JoinRequest.reject].
 *
 * @since 1.0.0
 */
public sealed interface ReplyResult {
    /**
     * Discord took the answer.
     *
     * @since 1.0.0
     */
    public data object Sent : ReplyResult

    /**
     * Discord refused the answer with [error].
     *
     * @property error the error of Discord.
     * @since 1.0.0
     */
    public class Rejected(public val error: DiscordError) : ReplyResult {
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
     * Discord is not connected, or the connection was lost before it answered.
     *
     * @since 1.0.0
     */
    public data object NotConnected : ReplyResult

    /**
     * The presence is closed.
     *
     * @since 1.0.0
     */
    public data object Closed : ReplyResult
}
