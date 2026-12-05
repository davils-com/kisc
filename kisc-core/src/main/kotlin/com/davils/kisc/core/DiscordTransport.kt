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

import com.davils.konnect.ipc.client.IpcConnector
import com.davils.konnect.ipc.core.address.IpcAddress

/**
 * Opens local connections for a presence; by default a Konnect IPC client per endpoint.
 *
 * Set your own with [PresenceBuilder.transport] to reach Discord through another channel or to test without it,
 * as the fake Discord of `kisc-testing` does.
 *
 * @since 1.0.0
 */
public fun interface DiscordTransport {
    /**
     * Returns a connector for [address]; it is called once per attempt and endpoint.
     *
     * @param address the endpoint.
     * @return the connector.
     * @since 1.0.0
     */
    public fun connector(address: IpcAddress): IpcConnector
}
