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

package com.davils.kisc.core.discovery

import com.davils.kisc.core.Limits
import com.davils.kisc.core.PresenceViolationCodes
import com.davils.knot.environment.Environment
import com.davils.knot.platform.OperatingSystem
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope

private const val UNKNOWN: String = "unknown"

/**
 * Where a presence looks for Discord, configured by a [DiscoveryBuilder].
 *
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class Discovery internal constructor(builder: DiscoveryBuilder) : Validatable {
    /**
     * The indices of the standard endpoints that are tried.
     *
     * @since 1.0.0
     */
    public val indices: IntRange = builder.indices

    /**
     * Whether the standard locations are searched.
     *
     * @since 1.0.0
     */
    public val isStandardEnabled: Boolean = builder.isStandardEnabled

    /**
     * Whether the folder of the Flatpak of Discord is searched.
     *
     * @since 1.0.0
     */
    public val isFlatpakEnabled: Boolean = builder.isFlatpakEnabled

    /**
     * Whether the folder of the Snap of Discord is searched.
     *
     * @since 1.0.0
     */
    public val isSnapEnabled: Boolean = builder.isSnapEnabled

    /**
     * The environment variables the folders are read from.
     *
     * @since 1.0.0
     */
    public val environment: Environment = builder.environment

    /**
     * The operating system, or `null` if it is unknown.
     *
     * @since 1.0.0
     */
    public val operatingSystem: OperatingSystem? = builder.operatingSystem

    /**
     * The endpoints tried before the standard ones.
     *
     * @since 1.0.0
     */
    public val endpoints: List<IpcAddress> = builder.endpoints.immutableList()

    /**
     * Checks the indices and that there is something to discover.
     *
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        val allowed = DiscoveryBuilder.DEFAULT_INDICES
        if (indices.isEmpty() || indices.first < allowed.first || indices.last > allowed.last) {
            fail(
                property = ::indices,
                message = "must be a non-empty part of $allowed, but was $indices",
                code = PresenceViolationCodes.INVALID_INDICES,
            )
        }
        if (endpoints.size > Limits.MAX_ENDPOINTS) {
            fail(
                property = ::endpoints,
                message = "may hold at most ${Limits.MAX_ENDPOINTS} endpoints, but holds ${endpoints.size}",
                code = PresenceViolationCodes.TOO_MANY_ENDPOINTS,
            )
        }
        if (isStandardEnabled || endpoints.isNotEmpty()) return
        fail(
            property = ::endpoints,
            message = "must name an endpoint while the standard locations are switched off",
            code = PresenceViolationCodes.NOTHING_TO_DISCOVER,
        )
    }

    /**
     * Shows the settings; the environment is left out.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "Discovery(indices=$indices, isStandardEnabled=$isStandardEnabled, " +
        "isFlatpakEnabled=$isFlatpakEnabled, isSnapEnabled=$isSnapEnabled, " +
        "operatingSystem=${operatingSystem ?: UNKNOWN}, " +
        "endpoints=$endpoints)"
}
