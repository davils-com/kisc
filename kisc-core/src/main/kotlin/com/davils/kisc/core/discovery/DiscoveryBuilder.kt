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
import com.davils.knot.environment.Environment
import com.davils.knot.platform.Host
import com.davils.knot.platform.OperatingSystem
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder

/**
 * Configures where a presence looks for Discord, in the block of
 * [PresenceBuilder.discovery][com.davils.kisc.core.PresenceBuilder.discovery].
 *
 * Discord listens on `discord-ipc-0` to `discord-ipc-9`: a named pipe on Windows, a Unix domain socket on Linux and
 * macOS in `$XDG_RUNTIME_DIR`, its Flatpak and Snap folders, `$TMPDIR`, `$TMP`, `$TEMP` and `/tmp`. The endpoints
 * declared with [endpoint] are tried first, then the standard ones in that order.
 *
 * Not thread safe: a builder is configured by one caller and then evaluated once.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class DiscoveryBuilder internal constructor() : ValidatingBuilder<Discovery>() {
    private val declared = mutableListOf<IpcAddress>()

    override val subject: String get() = SUBJECT

    /**
     * The indices of the standard endpoints that are tried; a part of `0..9`, all of them by default.
     *
     * @since 1.0.0
     */
    public var indices: IntRange = DEFAULT_INDICES

    /**
     * Whether the standard locations are searched; true by default.
     *
     * @since 1.0.0
     */
    public var isStandardEnabled: Boolean = true

    /**
     * Whether the folder of the Flatpak of Discord is searched; true by default.
     *
     * @since 1.0.0
     */
    public var isFlatpakEnabled: Boolean = true

    /**
     * Whether the folder of the Snap of Discord is searched; true by default.
     *
     * @since 1.0.0
     */
    public var isSnapEnabled: Boolean = true

    /**
     * The environment variables the folders are read from; the variables of the process by default.
     *
     * @since 1.0.0
     */
    public var environment: Environment = Environment.SYSTEM

    /**
     * The operating system that decides between named pipes and sockets; the one the process runs on by default,
     * `null` if it is unknown, which leaves only the declared endpoints.
     *
     * @since 1.0.0
     */
    public var operatingSystem: OperatingSystem? = Host.current.system.operatingSystem

    internal val endpoints: List<IpcAddress> get() = declared.toList()

    /**
     * Adds an endpoint that is tried before the standard ones; at most [Limits.MAX_ENDPOINTS].
     *
     * @param address the endpoint.
     * @since 1.0.0
     */
    public fun endpoint(address: IpcAddress) {
        checkOpen()
        declared += address
    }

    override fun assemble(): Discovery = Discovery(this)

    /**
     * The defaults of a discovery.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The default of [indices]: every index Discord uses.
         *
         * @since 1.0.0
         */
        public val DEFAULT_INDICES: IntRange = 0..Limits.MAX_ENDPOINT_INDEX

        private const val SUBJECT: String = "discovery"
    }
}
