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
 * An image of an [Activity]: the key of an asset uploaded to the application, or an `https` address.
 *
 * @property key the asset key or the address of the image; 1 to 256 characters.
 * @property text the tooltip shown on hover, 2 to 128 characters, or `null`.
 * @property url the address opened when the image is clicked, or `null`.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class Image(public val key: String, public val text: String? = null, public val url: String? = null) {
    /**
     * Compares the key, the text and the address.
     *
     * @param other the other value.
     * @return true if [other] is an image with the same values.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean =
        other is Image && key == other.key && text == other.text && url == other.url

    /**
     * Hashes the key, the text and the address.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = HASH_FACTOR * (HASH_FACTOR * key.hashCode() + text.hashCode()) + url.hashCode()

    /**
     * Shows the image with its values escaped.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String {
        val shownText = text?.let { present -> SafeText.quoted(present) } ?: NONE
        val shownUrl = url?.let { present -> SafeText.quoted(present) } ?: NONE
        return "Image(key=${SafeText.quoted(key)}, text=$shownText, url=$shownUrl)"
    }
}
