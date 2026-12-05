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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlin.jvm.JvmInline

/**
 * The id of a Discord application, as the Discord Developer Portal shows it: 17 to 20 decimal digits.
 *
 * A presence refuses an id that is not [valid][isValid] when it is built; [toString] escapes the value, which may
 * come from a configuration file.
 *
 * @property value the id.
 * @since 1.0.0
 */
@JvmInline
@OptIn(DavilsInternal::class)
public value class ApplicationId(public val value: String) {
    /**
     * Whether the id holds [MIN_DIGITS] to [MAX_DIGITS] decimal digits and nothing else.
     *
     * @since 1.0.0
     */
    public val isValid: Boolean
        get() = value.length in MIN_DIGITS..MAX_DIGITS && value.all { digit -> digit in '0'..'9' }

    /**
     * Shows the id, escaped.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = SafeText.text(value)

    /**
     * The bounds of an application id.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The fewest digits of an id.
         *
         * @since 1.0.0
         */
        public const val MIN_DIGITS: Int = 17

        /**
         * The most digits of an id.
         *
         * @since 1.0.0
         */
        public const val MAX_DIGITS: Int = 20
    }
}
