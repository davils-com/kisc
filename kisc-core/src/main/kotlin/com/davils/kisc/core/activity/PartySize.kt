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

private const val HASH_FACTOR: Int = 31

/**
 * How many members a [Party] has and how many it can take.
 *
 * Checked when the activity is built: [current] is at least 1 and [max] at least [current].
 *
 * @property current the members of the party now.
 * @property max the most members the party can take.
 * @since 1.0.0
 */
public class PartySize(public val current: Int, public val max: Int) {
    /**
     * Compares both numbers.
     *
     * @param other the other value.
     * @return true if [other] is a size with the same numbers.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is PartySize && current == other.current && max == other.max

    /**
     * Hashes both numbers.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = HASH_FACTOR * current + max

    /**
     * Shows the size as `current of max`.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "PartySize($current of $max)"
}
