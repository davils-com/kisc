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

package com.davils.kisc.core.activity.builder

import com.davils.kisc.core.activity.Image
import com.davils.kore.core.annotation.DavilsDsl

/**
 * Configures an [Image], in the block of [ActivityBuilder.largeImage] or [ActivityBuilder.smallImage].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ImageBuilder internal constructor(private val key: String) {
    /**
     * The tooltip shown on hover, or `null`.
     *
     * @since 1.0.0
     */
    public var text: String? = null

    /**
     * The address opened when the image is clicked, or `null`.
     *
     * @since 1.0.0
     */
    public var url: String? = null

    internal fun build(): Image = Image(key = key, text = text, url = url)
}
