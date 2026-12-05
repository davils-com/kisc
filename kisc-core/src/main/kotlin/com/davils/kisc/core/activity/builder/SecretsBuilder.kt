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

import com.davils.kisc.core.activity.Secrets
import com.davils.kore.core.annotation.DavilsDsl

/**
 * Configures [Secrets], in the block of [ActivityBuilder.secrets].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class SecretsBuilder internal constructor() {
    /**
     * The secret for joining, or `null`.
     *
     * @since 1.0.0
     */
    public var join: String? = null

    /**
     * The secret for spectating, or `null`.
     *
     * @since 1.0.0
     */
    public var spectate: String? = null

    /**
     * The secret of the match, or `null`.
     *
     * @since 1.0.0
     */
    public var match: String? = null

    internal fun build(): Secrets = Secrets(join = join, spectate = spectate, match = match)
}
