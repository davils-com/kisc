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

import com.davils.kore.core.validation.violation.ViolationCode

/**
 * The codes of the violations a presence, its discovery and its reconnect policy report when they are built.
 *
 * @since 1.0.0
 */
public object PresenceViolationCodes {
    /**
     * The application id is not 17 to 20 decimal digits.
     *
     * @since 1.0.0
     */
    public val INVALID_APPLICATION: ViolationCode = ViolationCode("kisc.presence.invalid-application")

    /**
     * A timeout is not positive and finite.
     *
     * @since 1.0.0
     */
    public val INVALID_TIMEOUT: ViolationCode = ViolationCode("kisc.presence.invalid-timeout")

    /**
     * The limit or the period of updates is not positive.
     *
     * @since 1.0.0
     */
    public val INVALID_UPDATE_LIMIT: ViolationCode = ViolationCode("kisc.presence.invalid-update-limit")

    /**
     * The frame limit lies outside of [Limits.MIN_FRAME_SIZE] to [Limits.MAX_FRAME_SIZE].
     *
     * @since 1.0.0
     */
    public val INVALID_FRAME_SIZE: ViolationCode = ViolationCode("kisc.presence.invalid-frame-size")

    /**
     * The process id is not positive.
     *
     * @since 1.0.0
     */
    public val INVALID_PROCESS_ID: ViolationCode = ViolationCode("kisc.presence.invalid-process-id")

    /**
     * The name is blank, too long or holds other characters than letters, digits, `-`, `_` and `.`.
     *
     * @since 1.0.0
     */
    public val INVALID_NAME: ViolationCode = ViolationCode("kisc.presence.invalid-name")

    /**
     * The capacity of interactions or the threshold of rejections is out of its bounds.
     *
     * @since 1.0.0
     */
    public val INVALID_CAPACITY: ViolationCode = ViolationCode("kisc.presence.invalid-capacity")

    /**
     * The time after which a connection counts as stable is not positive and finite.
     *
     * @since 1.0.0
     */
    public val INVALID_STABLE_AFTER: ViolationCode = ViolationCode("kisc.presence.invalid-stable-after")

    /**
     * The reconnect policy allows no attempt.
     *
     * @since 1.0.0
     */
    public val INVALID_ATTEMPTS: ViolationCode = ViolationCode("kisc.presence.invalid-attempts")

    /**
     * The indices of the discovery are empty or lie outside of `0..9`.
     *
     * @since 1.0.0
     */
    public val INVALID_INDICES: ViolationCode = ViolationCode("kisc.presence.invalid-indices")

    /**
     * The discovery names more than [Limits.MAX_ENDPOINTS] endpoints.
     *
     * @since 1.0.0
     */
    public val TOO_MANY_ENDPOINTS: ViolationCode = ViolationCode("kisc.presence.too-many-endpoints")

    /**
     * The discovery searches no standard location and names no endpoint.
     *
     * @since 1.0.0
     */
    public val NOTHING_TO_DISCOVER: ViolationCode = ViolationCode("kisc.presence.nothing-to-discover")
}
