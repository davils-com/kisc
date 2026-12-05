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

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * The limits kisc checks before it does work, so that no input can grow without bound.
 *
 * The limits of activities are the limits Discord itself enforces; an activity beyond them would be rejected by
 * Discord, so kisc refuses it when it is built.
 *
 * @since 1.0.0
 */
public object Limits {
    /**
     * The fewest characters of a text of an activity, such as its details or state.
     *
     * @since 1.0.0
     */
    public const val MIN_TEXT_LENGTH: Int = 2

    /**
     * The most characters of a text of an activity.
     *
     * @since 1.0.0
     */
    public const val MAX_TEXT_LENGTH: Int = 128

    /**
     * The most characters of an address of an activity or an image.
     *
     * @since 1.0.0
     */
    public const val MAX_URL_LENGTH: Int = 256

    /**
     * The most characters of the address of a button.
     *
     * @since 1.0.0
     */
    public const val MAX_BUTTON_URL_LENGTH: Int = 512

    /**
     * The most characters of the label of a button.
     *
     * @since 1.0.0
     */
    public const val MAX_BUTTON_LABEL_LENGTH: Int = 32

    /**
     * The most buttons of an activity.
     *
     * @since 1.0.0
     */
    public const val MAX_BUTTONS: Int = 2

    /**
     * The most characters of the key of an image.
     *
     * @since 1.0.0
     */
    public const val MAX_IMAGE_KEY_LENGTH: Int = 256

    /**
     * The most characters of the id of a party and of a secret.
     *
     * @since 1.0.0
     */
    public const val MAX_IDENTIFIER_LENGTH: Int = 128

    /**
     * The smallest frame limit a presence accepts.
     *
     * @since 1.0.0
     */
    public const val MIN_FRAME_SIZE: Int = 1024

    /**
     * The frame limit of a presence by default: 1 MiB, far above anything Discord sends.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_MAX_FRAME_SIZE: Int = 1024 * 1024

    /**
     * The largest frame limit a presence accepts: 16 MiB.
     *
     * @since 1.0.0
     */
    public const val MAX_FRAME_SIZE: Int = 16 * 1024 * 1024

    /**
     * The highest index of a Discord endpoint, `discord-ipc-9`.
     *
     * @since 1.0.0
     */
    public const val MAX_ENDPOINT_INDEX: Int = 9

    /**
     * The most endpoints a discovery may name besides the standard locations.
     *
     * @since 1.0.0
     */
    public const val MAX_ENDPOINTS: Int = 64

    /**
     * The most interactions a presence buffers for a slow collector.
     *
     * @since 1.0.0
     */
    public const val MAX_INTERACTION_CAPACITY: Int = 4096

    /**
     * The longest period of the update limit: one hour, the longest wait of the rate limiter of kontinuity.
     *
     * @since 1.0.0
     */
    public val MAX_UPDATE_PERIOD: Duration = 1.hours

    /**
     * The most characters of the name of a presence.
     *
     * @since 1.0.0
     */
    public const val MAX_NAME_LENGTH: Int = 64
}
