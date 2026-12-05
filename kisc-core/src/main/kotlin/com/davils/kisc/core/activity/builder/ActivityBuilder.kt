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

package com.davils.kisc.core.activity.builder

import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.activity.ActivityType
import com.davils.kisc.core.activity.Button
import com.davils.kisc.core.activity.Image
import com.davils.kisc.core.activity.Party
import com.davils.kisc.core.activity.Secrets
import com.davils.kisc.core.activity.StatusDisplay
import com.davils.kisc.core.activity.Timestamps
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder

/**
 * Configures an [Activity], in the block of [activity][com.davils.kisc.core.activity.activity] or
 * [Activity.edit].
 *
 * Not thread safe: a builder is configured by one caller and then evaluated once.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ActivityBuilder internal constructor() : ValidatingBuilder<Activity>() {
    override val subject: String get() = SUBJECT

    /**
     * What the user does; [ActivityType.Playing] by default.
     *
     * @since 1.0.0
     */
    public var type: ActivityType = ActivityType.Playing

    /**
     * The first line below the name of the application; 2 to 128 characters, or `null`.
     *
     * @since 1.0.0
     */
    public var details: String? = null

    /**
     * The address opened when the details are clicked, or `null`.
     *
     * @since 1.0.0
     */
    public var detailsUrl: String? = null

    /**
     * The second line below the name of the application; 2 to 128 characters, or `null`.
     *
     * @since 1.0.0
     */
    public var state: String? = null

    /**
     * The address opened when the state is clicked, or `null`.
     *
     * @since 1.0.0
     */
    public var stateUrl: String? = null

    /**
     * Which field Discord shows in the status of the user, or `null`.
     *
     * @since 1.0.0
     */
    public var statusDisplay: StatusDisplay? = null

    /**
     * When the activity started or ends, or `null`.
     *
     * @since 1.0.0
     */
    public var timestamps: Timestamps? = null

    /**
     * The large image, or `null`.
     *
     * @since 1.0.0
     */
    public var largeImage: Image? = null

    /**
     * The small image, or `null`.
     *
     * @since 1.0.0
     */
    public var smallImage: Image? = null

    /**
     * The party of the user, or `null`.
     *
     * @since 1.0.0
     */
    public var party: Party? = null

    /**
     * The secrets for joining and spectating, or `null`.
     *
     * @since 1.0.0
     */
    public var secrets: Secrets? = null

    /**
     * The buttons, at most two.
     *
     * @since 1.0.0
     */
    public var buttons: List<Button> = emptyList()

    /**
     * Whether the activity is an instanced game session.
     *
     * @since 1.0.0
     */
    public var isInstance: Boolean = false

    internal constructor(activity: Activity) : this() {
        type = activity.type
        details = activity.details
        detailsUrl = activity.detailsUrl
        state = activity.state
        stateUrl = activity.stateUrl
        statusDisplay = activity.statusDisplay
        timestamps = activity.timestamps
        largeImage = activity.largeImage
        smallImage = activity.smallImage
        party = activity.party
        secrets = activity.secrets
        buttons = activity.buttons
        isInstance = activity.isInstance
    }

    /**
     * Sets [timestamps].
     *
     * @param block sets the start and the end.
     * @since 1.0.0
     */
    public fun timestamps(block: TimestampsBuilder.() -> Unit) {
        val builder = TimestampsBuilder()
        builder.block()
        timestamps = builder.build()
    }

    /**
     * Sets [largeImage].
     *
     * @param key the asset key or the address of the image.
     * @param block sets the tooltip and the address the image opens.
     * @since 1.0.0
     */
    public fun largeImage(key: String, block: ImageBuilder.() -> Unit = {}) {
        largeImage = imageOf(key, block)
    }

    /**
     * Sets [smallImage].
     *
     * @param key the asset key or the address of the image.
     * @param block sets the tooltip and the address the image opens.
     * @since 1.0.0
     */
    public fun smallImage(key: String, block: ImageBuilder.() -> Unit = {}) {
        smallImage = imageOf(key, block)
    }

    /**
     * Sets [party].
     *
     * @param block sets the id and the size.
     * @since 1.0.0
     */
    public fun party(block: PartyBuilder.() -> Unit) {
        val builder = PartyBuilder()
        builder.block()
        party = builder.build()
    }

    /**
     * Sets [secrets].
     *
     * @param block sets the secrets.
     * @since 1.0.0
     */
    public fun secrets(block: SecretsBuilder.() -> Unit) {
        val builder = SecretsBuilder()
        builder.block()
        secrets = builder.build()
    }

    /**
     * Adds a button to [buttons].
     *
     * @param label the text on the button.
     * @param url the address the button opens.
     * @since 1.0.0
     */
    public fun button(label: String, url: String) {
        buttons = buttons + Button(label = label, url = url)
    }

    override fun assemble(): Activity = Activity(this)

    private fun imageOf(key: String, block: ImageBuilder.() -> Unit): Image {
        val builder = ImageBuilder(key)
        builder.block()
        return builder.build()
    }

    private companion object {
        const val SUBJECT: String = "activity"
    }
}
