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

import com.davils.kisc.core.activity.Party
import com.davils.kisc.core.activity.PartySize
import com.davils.kore.core.annotation.DavilsDsl

/**
 * Configures a [Party], in the block of [ActivityBuilder.party].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class PartyBuilder internal constructor() {
    /**
     * The id of the party, or `null`.
     *
     * @since 1.0.0
     */
    public var id: String? = null

    /**
     * The size of the party, or `null`.
     *
     * @since 1.0.0
     */
    public var size: PartySize? = null

    /**
     * Sets [size].
     *
     * @param current the members of the party now.
     * @param max the most members the party can take.
     * @since 1.0.0
     */
    public fun size(current: Int, max: Int) {
        size = PartySize(current = current, max = max)
    }

    internal fun build(): Party = Party(id = id, size = size)
}
