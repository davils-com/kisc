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

package com.davils.kisc.core

import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.outcome.DiscordError
import com.davils.kisc.core.user.DiscordUser
import com.davils.konfetti.core.Event
import com.davils.konfetti.core.TopicKey
import com.davils.konnect.ipc.core.address.IpcAddress

private const val HASH_FACTOR: Int = 31
private const val NONE: String = "none"

/**
 * What a presence tells about itself on the topic [TOPIC] of the konfetti bus of its configuration.
 *
 * Every event names the [presence] it comes from. An event is published only while the topic has consumers; one
 * the bus refuses is counted by the meter `kisc.presence.rejected_events`.
 *
 * @property presence the name of the presence.
 * @since 1.0.0
 */
public sealed class PresenceEvent(public val presence: String) : Event {
    /**
     * Discord was found at [endpoint] and greeted the presence as [user].
     *
     * @param presence the name of the presence.
     * @property user the user Discord is logged in as.
     * @property endpoint where Discord was found.
     * @since 1.0.0
     */
    public class Connected(presence: String, public val user: DiscordUser, public val endpoint: IpcAddress) :
        PresenceEvent(presence) {
        /**
         * Compares every value.
         *
         * @param other the other value.
         * @return true if [other] is the same event.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean =
            other is Connected && presence == other.presence && user == other.user && endpoint == other.endpoint

        /**
         * Hashes every value.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int =
            HASH_FACTOR * (HASH_FACTOR * presence.hashCode() + user.hashCode()) + endpoint.hashCode()

        /**
         * Shows every value.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Connected(presence=$presence, user=$user, endpoint=$endpoint)"
    }

    /**
     * The connection to Discord ended with [failure].
     *
     * @param presence the name of the presence.
     * @property failure why.
     * @since 1.0.0
     */
    public class Disconnected(presence: String, public val failure: DiscordFailure) : PresenceEvent(presence) {
        /**
         * Compares every value.
         *
         * @param other the other value.
         * @return true if [other] is the same event.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean =
            other is Disconnected && presence == other.presence && failure == other.failure

        /**
         * Hashes every value.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = HASH_FACTOR * presence.hashCode() + failure.hashCode()

        /**
         * Shows every value.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Disconnected(presence=$presence, failure=$failure)"
    }

    /**
     * The presence gave up after [failure].
     *
     * @param presence the name of the presence.
     * @property failure why.
     * @since 1.0.0
     */
    public class Stopped(presence: String, public val failure: DiscordFailure) : PresenceEvent(presence) {
        /**
         * Compares every value.
         *
         * @param other the other value.
         * @return true if [other] is the same event.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean =
            other is Stopped && presence == other.presence && failure == other.failure

        /**
         * Hashes every value.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = HASH_FACTOR * presence.hashCode() + failure.hashCode()

        /**
         * Shows every value.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "Stopped(presence=$presence, failure=$failure)"
    }

    /**
     * Discord shows [activity], or no activity if it is `null`.
     *
     * @param presence the name of the presence.
     * @property activity the activity.
     * @since 1.0.0
     */
    public class UpdateApplied(presence: String, public val activity: Activity?) : PresenceEvent(presence) {
        /**
         * Compares every value.
         *
         * @param other the other value.
         * @return true if [other] is the same event.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean =
            other is UpdateApplied && presence == other.presence && activity == other.activity

        /**
         * Hashes every value.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = HASH_FACTOR * presence.hashCode() + activity.hashCode()

        /**
         * Shows every value.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "UpdateApplied(presence=$presence, activity=${activity ?: NONE})"
    }

    /**
     * Discord refused [activity] with [error].
     *
     * @param presence the name of the presence.
     * @property activity the activity, or `null` for a clear.
     * @property error the error of Discord.
     * @since 1.0.0
     */
    public class UpdateRejected(presence: String, public val activity: Activity?, public val error: DiscordError) :
        PresenceEvent(presence) {
        /**
         * Compares every value.
         *
         * @param other the other value.
         * @return true if [other] is the same event.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is UpdateRejected &&
            presence == other.presence &&
            activity == other.activity &&
            error == other.error

        /**
         * Hashes every value.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int =
            HASH_FACTOR * (HASH_FACTOR * presence.hashCode() + activity.hashCode()) + error.hashCode()

        /**
         * Shows every value.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String =
            "UpdateRejected(presence=$presence, activity=${activity ?: NONE}, error=$error)"
    }

    /**
     * Discord delivered [interaction].
     *
     * @param presence the name of the presence.
     * @property interaction the interaction.
     * @since 1.0.0
     */
    public class InteractionReceived(presence: String, public val interaction: Interaction) :
        PresenceEvent(presence) {
        /**
         * Compares every value.
         *
         * @param other the other value.
         * @return true if [other] is the same event.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean =
            other is InteractionReceived && presence == other.presence && interaction == other.interaction

        /**
         * Hashes every value.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = HASH_FACTOR * presence.hashCode() + interaction.hashCode()

        /**
         * Shows every value.
         *
         * @return the text.
         * @since 1.0.0
         */
        override fun toString(): String = "InteractionReceived(presence=$presence, interaction=$interaction)"
    }

    /**
     * The topic of the events.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The key of the topic `kisc.presence`, declared on the bus by the first presence that uses it.
         *
         * @since 1.0.0
         */
        public val TOPIC: TopicKey<PresenceEvent> = TopicKey("kisc.presence")
    }
}
