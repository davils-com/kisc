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

package com.davils.kisc.core.activity

import com.davils.kisc.core.activity.builder.ActivityBuilder
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.architecture.domain.DomainModel
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope

private const val NONE: String = "none"

/**
 * What a presence shows on the profile of the user in Discord, built with [activity] or changed with [edit].
 *
 * An activity is immutable and checked when it is built: its texts hold 2 to 128 characters, its addresses are
 * `http` or `https` addresses, it holds at most two buttons and the end of its timestamps lies after their start;
 * the limits are those of [Limits][com.davils.kisc.core.Limits]. Buttons next to a join or spectate secret are
 * allowed, but reported as a warning, as Discord hides them.
 *
 * Thread safe.
 *
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class Activity internal constructor(builder: ActivityBuilder) :
    Validatable,
    DomainModel {
    /**
     * What the user does; [ActivityType.Playing] by default.
     *
     * @since 1.0.0
     */
    public val type: ActivityType = builder.type

    /**
     * The first line below the name of the application, or `null`.
     *
     * @since 1.0.0
     */
    public val details: String? = builder.details

    /**
     * The address opened when the details are clicked, or `null`.
     *
     * @since 1.0.0
     */
    public val detailsUrl: String? = builder.detailsUrl

    /**
     * The second line below the name of the application, or `null`.
     *
     * @since 1.0.0
     */
    public val state: String? = builder.state

    /**
     * The address opened when the state is clicked, or `null`.
     *
     * @since 1.0.0
     */
    public val stateUrl: String? = builder.stateUrl

    /**
     * Which field Discord shows in the status of the user, or `null` for the name of the application.
     *
     * @since 1.0.0
     */
    public val statusDisplay: StatusDisplay? = builder.statusDisplay

    /**
     * When the activity started or ends, or `null`.
     *
     * @since 1.0.0
     */
    public val timestamps: Timestamps? = builder.timestamps

    /**
     * The large image, or `null`.
     *
     * @since 1.0.0
     */
    public val largeImage: Image? = builder.largeImage

    /**
     * The small image shown in the corner of the large one, or `null`.
     *
     * @since 1.0.0
     */
    public val smallImage: Image? = builder.smallImage

    /**
     * The party of the user, or `null`.
     *
     * @since 1.0.0
     */
    public val party: Party? = builder.party

    /**
     * The secrets for joining and spectating, or `null`.
     *
     * @since 1.0.0
     */
    public val secrets: Secrets? = builder.secrets

    /**
     * The buttons below the activity, at most two.
     *
     * @since 1.0.0
     */
    public val buttons: List<Button> = builder.buttons.immutableList()

    /**
     * Whether the activity is an instanced game session, a hint for Discord.
     *
     * @since 1.0.0
     */
    public val isInstance: Boolean = builder.isInstance

    private val identity: List<Any?>
        get() = listOf(
            type,
            details,
            detailsUrl,
            state,
            stateUrl,
            statusDisplay,
            timestamps,
            largeImage,
            smallImage,
            party,
            secrets,
            buttons,
            isInstance,
        )

    /**
     * Returns a copy of this activity changed by [block].
     *
     * @param block changes the values; it starts from the values of this activity.
     * @return the changed activity.
     * @throws com.davils.kore.core.validation.report.ValidationException if the changed activity is invalid.
     * @since 1.0.0
     */
    public fun edit(block: ActivityBuilder.() -> Unit): Activity {
        val builder = ActivityBuilder(this)
        builder.block()
        return builder.build()
    }

    /**
     * Checks the activity against the limits of Discord.
     *
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        checkText(::details, details)
        checkUrl(::detailsUrl, detailsUrl)
        checkText(::state, state)
        checkUrl(::stateUrl, stateUrl)
        checkTimestamps(::timestamps, timestamps)
        largeImage?.let { image -> checkImage(::largeImage, image) }
        smallImage?.let { image -> checkImage(::smallImage, image) }
        party?.let { declared -> checkParty(::party, declared) }
        secrets?.let { declared -> checkSecrets(::secrets, declared) }
        checkButtons(::buttons, buttons)
        checkButtonsBesideSecrets(::buttons, buttons, secrets)
    }

    /**
     * Compares every value.
     *
     * @param other the other value.
     * @return true if [other] is an activity with the same values.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is Activity && identity == other.identity

    /**
     * Hashes every value.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = identity.hashCode()

    /**
     * Shows the type and which parts are set; texts and secrets are left out.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "Activity(type=$type, details=${details != null}, state=${state != null}, " +
        "timestamps=${timestamps ?: NONE}, party=${party != null}, secrets=${secrets != null}, buttons=${buttons.size})"
}
