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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

private const val HASH_FACTOR: Int = 31
private const val NONE: String = "none"

/**
 * The party of the user in an [Activity], which Discord shows as `(current of max)` and uses for invitations.
 *
 * @property id the id of the party, 1 to 128 characters, or `null`.
 * @property size the size of the party, or `null`.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class Party(public val id: String? = null, public val size: PartySize? = null) {
    /**
     * Compares the id and the size.
     *
     * @param other the other value.
     * @return true if [other] is a party with the same id and size.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is Party && id == other.id && size == other.size

    /**
     * Hashes the id and the size.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = HASH_FACTOR * id.hashCode() + size.hashCode()

    /**
     * Shows the party with its id escaped.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String {
        val shownId = id?.let { present -> SafeText.quoted(present) } ?: NONE
        return "Party(id=$shownId, size=${size ?: NONE})"
    }
}
