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

package com.davils.kisc.core.outcome

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

private const val HASH_FACTOR: Int = 31

/**
 * An error Discord answered a command with.
 *
 * @property code the code of the error, as Discord documents it.
 * @property message the message of the error; it comes from Discord and [toString] escapes it.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class DiscordError(public val code: Int, public val message: String) {
    /**
     * Compares the code and the message.
     *
     * @param other the other value.
     * @return true if [other] is an error with the same code and message.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is DiscordError && code == other.code && message == other.message

    /**
     * Hashes the code and the message.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = HASH_FACTOR * code + message.hashCode()

    /**
     * Shows the code and the escaped message.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "DiscordError(code=$code, message=${SafeText.quoted(message)})"
}
