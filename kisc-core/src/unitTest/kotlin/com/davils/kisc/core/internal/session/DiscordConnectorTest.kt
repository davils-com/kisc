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

package com.davils.kisc.core.internal.session

import com.davils.kisc.core.ApplicationId
import com.davils.kisc.core.DiscordTransport
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.discovery.DiscoveryBuilder
import com.davils.kisc.core.fixture.APPLICATION
import com.davils.kisc.core.fixture.MAX_FRAME
import com.davils.kisc.core.internal.protocol.DiscordFraming
import com.davils.kisc.testing.FakeDiscord
import com.davils.konnect.ipc.client.IpcConnectResult
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.konnect.testing.ipc.ScriptedConnector
import com.davils.konnect.testing.ipc.TestIpc
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.seconds

private val first = IpcAddress.WindowsPipe("first")
private val second = IpcAddress.WindowsPipe("second")

private fun connectorOf(
    transport: DiscordTransport,
    endpoints: List<IpcAddress>,
    isStandardEnabled: Boolean = false,
): DiscordConnector {
    val discovery = DiscoveryBuilder()
    discovery.isStandardEnabled = isStandardEnabled
    discovery.operatingSystem = null
    endpoints.forEach { address -> discovery.endpoint(address) }
    return DiscordConnector(
        transport = transport,
        endpoints = DiscordEndpoints(discovery.build()),
        handshake = DiscordHandshake(ApplicationId(APPLICATION), timeout = 1.seconds),
        framing = DiscordFraming(MAX_FRAME),
    )
}

private fun TestScope.scripted(vararg results: Pair<IpcAddress, IpcConnectResult>): DiscordTransport {
    val connectors = results.associate { (address, result) -> address to ScriptedConnector(listOf(result)) }
    return DiscordTransport { address -> connectors.getValue(address) }
}

class DiscordConnectorTest : FunSpec({
    context("connecting") {
        test("reports that there is no place to look") {
            runTest {
                val connector = connectorOf(FakeDiscord(backgroundScope), emptyList(), isStandardEnabled = true)

                connector.connect() shouldBe ConnectAttempt.Failed(
                    DiscordFailure.Unavailable("there is no place to look for Discord on this platform"),
                )
            }
        }

        test("goes on to the next endpoint and greets Discord there") {
            runTest {
                val discord = FakeDiscord(backgroundScope, endpoint = second)
                val connector = connectorOf(discord, listOf(first, second))

                val established = connector.connect().shouldBeInstanceOf<ConnectAttempt.Established>()

                established.endpoint shouldBe second
                established.user shouldBe discord.user
                established.connection.close()
            }
        }

        test("reports the first failure that says more than that Discord is not running") {
            runTest {
                val transport = scripted(first to IpcConnectResult.NotFound, second to IpcConnectResult.AccessDenied)

                connectorOf(transport, listOf(first, second)).connect() shouldBe
                    ConnectAttempt.Failed(DiscordFailure.AccessDenied)
            }
        }

        test("keeps the first telling failure") {
            runTest {
                val transport = scripted(first to IpcConnectResult.TimedOut, second to IpcConnectResult.AccessDenied)

                connectorOf(transport, listOf(first, second)).connect() shouldBe
                    ConnectAttempt.Failed(DiscordFailure.TimedOut)
            }
        }

        test("closes a connection whose handshake failed") {
            runTest {
                val pair = TestIpc.connections()
                pair.server.close()
                val transport = scripted(first to IpcConnectResult.Connected(pair.client))

                val attempt = connectorOf(transport, listOf(first)).connect()
                attempt shouldBe ConnectAttempt.Failed(DiscordFailure.ConnectionLost)
                pair.client.isOpen shouldBe false
            }
        }
    }
})
