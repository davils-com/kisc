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
import com.davils.kore.core.text.SafeText
import kotlin.jvm.JvmInline

/**
 * The id of a Discord user, a snowflake of decimal digits.
 *
 * The id comes from Discord and is not checked; [toString] escapes it.
 *
 * @property value the id.
 * @since 1.0.0
 */
@JvmInline
@OptIn(DavilsInternal::class)
public value class DiscordUserId(public val value: String) {
    /**
     * Shows the id, escaped.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = SafeText.text(value)
}
