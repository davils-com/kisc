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

package com.davils.kisc.core.user

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.architecture.domain.DomainModel
import com.davils.kore.core.text.SafeText

private const val HASH_FACTOR: Int = 31
private const val NONE: String = "none"

/**
 * A Discord user: the one Discord is logged in as, or one who asks to join.
 *
 * Every value comes from Discord and may hold any text; [toString] escapes it.
 *
 * @property id the id of the user.
 * @property username the unique name of the user.
 * @property globalName the display name of the user, or `null`.
 * @property avatar the hash of the avatar of the user, or `null`.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class DiscordUser(
    public val id: DiscordUserId,
    public val username: String,
    public val globalName: String? = null,
    public val avatar: String? = null,
) : DomainModel {
    /**
     * Compares every value.
     *
     * @param other the other value.
     * @return true if [other] is a user with the same values.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is DiscordUser &&
        id == other.id &&
        username == other.username &&
        globalName == other.globalName &&
        avatar == other.avatar

    /**
     * Hashes every value.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        val names = HASH_FACTOR * username.hashCode() + globalName.hashCode()
        return HASH_FACTOR * (HASH_FACTOR * id.hashCode() + names) + avatar.hashCode()
    }

    /**
     * Shows the id and the names, escaped.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String {
        val shownName = globalName?.let { present -> SafeText.quoted(present) } ?: NONE
        return "DiscordUser(id=$id, username=${SafeText.quoted(username)}, globalName=$shownName)"
    }
}
