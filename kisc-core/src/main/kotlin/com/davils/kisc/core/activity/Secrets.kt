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
 * The secrets of an [Activity] that let other users join or spectate the game of the user.
 *
 * Discord hands a secret to whoever accepts an invitation, as an
 * [Interaction.Join][com.davils.kisc.core.interaction.Interaction.Join] or
 * [Interaction.Spectate][com.davils.kisc.core.interaction.Interaction.Spectate] of their own presence. Each secret
 * holds 1 to 128 characters. A secret is never shown: [toString] tells only whether it is set.
 *
 * @property join the secret for joining, or `null`.
 * @property spectate the secret for spectating, or `null`.
 * @property match the secret of the match, or `null`.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class Secrets(
    public val join: String? = null,
    public val spectate: String? = null,
    public val match: String? = null,
) {
    /**
     * Compares the three secrets.
     *
     * @param other the other value.
     * @return true if [other] holds the same secrets.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean =
        other is Secrets && join == other.join && spectate == other.spectate && match == other.match

    /**
     * Hashes the three secrets.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int =
        HASH_FACTOR * (HASH_FACTOR * join.hashCode() + spectate.hashCode()) + match.hashCode()

    /**
     * Shows which secrets are set, each as [SafeText.REDACTED].
     *
     * @return the text, without any secret.
     * @since 1.0.0
     */
    override fun toString(): String =
        "Secrets(join=${masked(join)}, spectate=${masked(spectate)}, match=${masked(match)})"

    private fun masked(secret: String?): String = secret?.let { SafeText.REDACTED } ?: NONE
}
