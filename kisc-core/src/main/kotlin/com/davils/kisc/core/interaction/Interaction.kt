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

package com.davils.kisc.core.interaction

import com.davils.kisc.core.outcome.ReplyResult
import com.davils.kisc.core.user.DiscordUser
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

/**
 * Something Discord tells a presence about another user, on
 * [DiscordPresence.interactions][com.davils.kisc.core.DiscordPresence.interactions].
 *
 * A presence only receives the kinds it subscribed to with
 * [PresenceBuilder.interactions][com.davils.kisc.core.PresenceBuilder.interactions].
 *
 * @since 1.0.0
 */
public sealed interface Interaction {
    /**
     * The kind of the interaction.
     *
     * @since 1.0.0
     */
    public val kind: InteractionKind

    /**
     * The user accepted an invitation to join; the application joins the game of [secret].
     *
     * @property secret the join secret of the other activity; [toString] never shows it.
     * @since 1.0.0
     */
    @OptIn(DavilsInternal::class)
    public class Join(public val secret: String) : Interaction {
        override val kind: InteractionKind get() = InteractionKind.Join

        /**
         * Compares the secret.
         *
         * @param other the other value.
         * @return true if [other] is the same interaction.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Join && secret == other.secret

        /**
         * Hashes the secret.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = secret.hashCode()

        /**
         * Shows the interaction without its secret.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Join(secret=${SafeText.REDACTED})"
    }

    /**
     * The user accepted an invitation to spectate; the application spectates the game of [secret].
     *
     * @property secret the spectate secret of the other activity; [toString] never shows it.
     * @since 1.0.0
     */
    @OptIn(DavilsInternal::class)
    public class Spectate(public val secret: String) : Interaction {
        override val kind: InteractionKind get() = InteractionKind.Spectate

        /**
         * Compares the secret.
         *
         * @param other the other value.
         * @return true if [other] is the same interaction.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Spectate && secret == other.secret

        /**
         * Hashes the secret.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = secret.hashCode()

        /**
         * Shows the interaction without its secret.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Spectate(secret=${SafeText.REDACTED})"
    }

    /**
     * [user] asks to join; answer with [accept] or [reject] while the presence is connected.
     *
     * A test or another implementation of a presence creates a request with its own [responder].
     *
     * @property user who asks.
     * @param responder sends the answer.
     * @since 1.0.0
     */
    public class JoinRequest(
        public val user: DiscordUser,
        private val responder: JoinResponder,
    ) : Interaction {
        override val kind: InteractionKind get() = InteractionKind.JoinRequest

        /**
         * Invites [user] to join.
         *
         * @return how Discord took the answer.
         * @since 1.0.0
         */
        public suspend fun accept(): ReplyResult = responder.reply(user.id, JoinAnswer.Accept)

        /**
         * Turns [user] down.
         *
         * @return how Discord took the answer.
         * @since 1.0.0
         */
        public suspend fun reject(): ReplyResult = responder.reply(user.id, JoinAnswer.Reject)

        /**
         * Compares the user.
         *
         * @param other the other value.
         * @return true if [other] is a request of the same user.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is JoinRequest && user == other.user

        /**
         * Hashes the user.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = user.hashCode()

        /**
         * Shows the user.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "JoinRequest(user=$user)"
    }
}
