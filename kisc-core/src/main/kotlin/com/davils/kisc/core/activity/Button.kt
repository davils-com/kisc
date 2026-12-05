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

/**
 * A button below an [Activity] that opens [url] in the browser of whoever clicks it.
 *
 * The values are checked when the activity is built: the label holds 1 to 32 characters, the address is an
 * `http` or `https` address of at most 512 characters.
 *
 * @property label the text on the button.
 * @property url the address the button opens.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class Button(public val label: String, public val url: String) {
    /**
     * Compares the label and the address.
     *
     * @param other the other value.
     * @return true if [other] is a button with the same label and address.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is Button && label == other.label && url == other.url

    /**
     * Hashes the label and the address.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = HASH_FACTOR * label.hashCode() + url.hashCode()

    /**
     * Shows the button with its label and address escaped.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "Button(label=${SafeText.quoted(label)}, url=${SafeText.quoted(url)})"
}
