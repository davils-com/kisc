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

import com.davils.kore.core.validation.violation.ViolationCode

/**
 * The codes of the violations an [Activity] reports when it is built.
 *
 * @since 1.0.0
 */
public object ActivityViolationCodes {
    /**
     * A text such as [Activity.details] or [Activity.state] is shorter than 2 or longer than 128 characters.
     *
     * @since 1.0.0
     */
    public val INVALID_TEXT: ViolationCode = ViolationCode("kisc.activity.invalid-text")

    /**
     * An address is no `http` or `https` address or is too long.
     *
     * @since 1.0.0
     */
    public val INVALID_URL: ViolationCode = ViolationCode("kisc.activity.invalid-url")

    /**
     * The key of an [Image] is blank or longer than 256 characters.
     *
     * @since 1.0.0
     */
    public val INVALID_IMAGE_KEY: ViolationCode = ViolationCode("kisc.activity.invalid-image-key")

    /**
     * The end of the [Timestamps] does not lie after their start.
     *
     * @since 1.0.0
     */
    public val INVALID_TIMESTAMPS: ViolationCode = ViolationCode("kisc.activity.invalid-timestamps")

    /**
     * The id of a [Party] is blank or longer than 128 characters.
     *
     * @since 1.0.0
     */
    public val INVALID_PARTY_ID: ViolationCode = ViolationCode("kisc.activity.invalid-party-id")

    /**
     * A [PartySize] has fewer than one member or more members than its maximum.
     *
     * @since 1.0.0
     */
    public val INVALID_PARTY_SIZE: ViolationCode = ViolationCode("kisc.activity.invalid-party-size")

    /**
     * A secret of [Secrets] is blank or longer than 128 characters.
     *
     * @since 1.0.0
     */
    public val INVALID_SECRET: ViolationCode = ViolationCode("kisc.activity.invalid-secret")

    /**
     * The activity holds more than two buttons.
     *
     * @since 1.0.0
     */
    public val TOO_MANY_BUTTONS: ViolationCode = ViolationCode("kisc.activity.too-many-buttons")

    /**
     * The label of a [Button] is blank or longer than 32 characters.
     *
     * @since 1.0.0
     */
    public val INVALID_BUTTON_LABEL: ViolationCode = ViolationCode("kisc.activity.invalid-button-label")

    /**
     * A warning: Discord hides the buttons while the activity offers to join or spectate.
     *
     * @since 1.0.0
     */
    public val BUTTONS_WITH_SECRETS: ViolationCode = ViolationCode("kisc.activity.buttons-with-secrets")
}
