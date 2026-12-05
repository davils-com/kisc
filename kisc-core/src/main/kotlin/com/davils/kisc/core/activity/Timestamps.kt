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

import kotlin.time.Instant

private const val HASH_FACTOR: Int = 31
private const val NONE: String = "none"

/**
 * When an [Activity] started or ends; Discord counts up from [start] or down to [end].
 *
 * Checked when the activity is built: [end] lies after [start] if both are set. Discord keeps milliseconds.
 *
 * @property start when the activity started, or `null`.
 * @property end when the activity ends, or `null`.
 * @since 1.0.0
 */
public class Timestamps(public val start: Instant? = null, public val end: Instant? = null) {
    /**
     * Compares both instants.
     *
     * @param other the other value.
     * @return true if [other] holds the same instants.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is Timestamps && start == other.start && end == other.end

    /**
     * Hashes both instants.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = HASH_FACTOR * start.hashCode() + end.hashCode()

    /**
     * Shows both instants.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "Timestamps(start=${start ?: NONE}, end=${end ?: NONE})"
}
