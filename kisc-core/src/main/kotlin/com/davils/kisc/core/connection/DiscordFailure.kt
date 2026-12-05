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

import com.davils.konnect.ipc.core.access.IpcPeer
import com.davils.konnect.ipc.core.connection.IpcSystemError
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

private const val HASH_FACTOR: Int = 31

/**
 * Why a presence could not reach Discord or lost it.
 *
 * A failure that is [permanent][isPermanent] will not go away by trying again, such as an application id Discord
 * does not know; the default reconnect policy stops on it.
 *
 * @since 1.0.0
 */
public sealed interface DiscordFailure {
    /**
     * Whether trying again cannot help.
     *
     * @since 1.0.0
     */
    public val isPermanent: Boolean

    /**
     * No endpoint answered: Discord does not run, or runs as another user.
     *
     * @since 1.0.0
     */
    public data object NotRunning : DiscordFailure {
        override val isPermanent: Boolean get() = false
    }

    /**
     * The operating system denied access to the endpoint.
     *
     * @since 1.0.0
     */
    public data object AccessDenied : DiscordFailure {
        override val isPermanent: Boolean get() = false
    }

    /**
     * The process at the endpoint is not trusted: it runs as another user than the trust of the presence allows.
     *
     * @property peer the process at the endpoint.
     * @since 1.0.0
     */
    public class Untrusted(public val peer: IpcPeer) : DiscordFailure {
        override val isPermanent: Boolean get() = false

        /**
         * Compares the peer.
         *
         * @param other the other value.
         * @return true if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Untrusted && peer == other.peer

        /**
         * Hashes the peer.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = peer.hashCode()

        /**
         * Shows the peer.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Untrusted($peer)"
    }

    /**
     * Discord did not answer in time.
     *
     * @since 1.0.0
     */
    public data object TimedOut : DiscordFailure {
        override val isPermanent: Boolean get() = false
    }

    /**
     * Local connections are not available on this platform.
     *
     * @property reason why.
     * @since 1.0.0
     */
    @OptIn(DavilsInternal::class)
    public class Unavailable(public val reason: String) : DiscordFailure {
        override val isPermanent: Boolean get() = true

        /**
         * Compares the reason.
         *
         * @param other the other value.
         * @return true if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Unavailable && reason == other.reason

        /**
         * Hashes the reason.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = reason.hashCode()

        /**
         * Shows the escaped reason.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Unavailable(${SafeText.quoted(reason)})"
    }

    /**
     * The operating system reported [error].
     *
     * @property error the error of the system.
     * @since 1.0.0
     */
    public class Failed(public val error: IpcSystemError) : DiscordFailure {
        override val isPermanent: Boolean get() = false

        /**
         * Compares the error.
         *
         * @param other the other value.
         * @return true if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Failed && error == other.error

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
        override fun toString(): String = "Failed($error)"
    }

    /**
     * Discord closed the connection with [code]; the codes in [PERMANENT_CODES] are permanent.
     *
     * @property code the close code of Discord.
     * @property message the message of Discord; [toString] escapes it.
     * @since 1.0.0
     */
    @OptIn(DavilsInternal::class)
    public class Rejected(public val code: Int, public val message: String) : DiscordFailure {
        override val isPermanent: Boolean get() = code in PERMANENT_CODES

        /**
         * Compares the code and the message.
         *
         * @param other the other value.
         * @return true if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Rejected && code == other.code && message == other.message

        /**
         * Hashes the code and the message.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = HASH_FACTOR * code + message.hashCode()

        /**
         * Shows the code and the escaped message.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Rejected(code=$code, message=${SafeText.quoted(message)})"

        /**
         * The close codes of Discord.
         *
         * @since 1.0.0
         */
        public companion object {
            /**
             * The application id is unknown.
             *
             * @since 1.0.0
             */
            public const val INVALID_CLIENT_ID: Int = 4000

            /**
             * The origin is not allowed.
             *
             * @since 1.0.0
             */
            public const val INVALID_ORIGIN: Int = 4001

            /**
             * Too many connections in a short time.
             *
             * @since 1.0.0
             */
            public const val RATE_LIMITED: Int = 4002

            /**
             * The token was revoked.
             *
             * @since 1.0.0
             */
            public const val TOKEN_REVOKED: Int = 4003

            /**
             * The protocol version is not supported.
             *
             * @since 1.0.0
             */
            public const val INVALID_VERSION: Int = 4004

            /**
             * The encoding is not supported.
             *
             * @since 1.0.0
             */
            public const val INVALID_ENCODING: Int = 4005

            /**
             * The codes that trying again cannot cure.
             *
             * @since 1.0.0
             */
            public val PERMANENT_CODES: Set<Int> = setOf(
                INVALID_CLIENT_ID,
                INVALID_ORIGIN,
                TOKEN_REVOKED,
                INVALID_VERSION,
                INVALID_ENCODING,
            )
        }
    }

    /**
     * Discord broke the protocol: it sent a frame that cannot be read or is larger than allowed.
     *
     * @property reason what went wrong.
     * @since 1.0.0
     */
    @OptIn(DavilsInternal::class)
    public class ProtocolViolation(public val reason: String) : DiscordFailure {
        override val isPermanent: Boolean get() = false

        /**
         * Compares the reason.
         *
         * @param other the other value.
         * @return true if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is ProtocolViolation && reason == other.reason

        /**
         * Hashes the reason.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = reason.hashCode()

        /**
         * Shows the escaped reason.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "ProtocolViolation(${SafeText.quoted(reason)})"
    }

    /**
     * The connection ended.
     *
     * @since 1.0.0
     */
    public data object ConnectionLost : DiscordFailure {
        override val isPermanent: Boolean get() = false
    }
}
