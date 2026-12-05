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

import com.davils.kisc.core.activity.activity
import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.outcome.UpdateResult
import com.davils.kisc.testing.FakeDiscord
import com.davils.knot.platform.Host
import com.davils.knot.platform.OperatingSystem
import com.davils.konnect.ipc.core.address.IpcAddress
import com.davils.konnect.ipc.server.ipcServer
import com.davils.konnect.ipc.server.outcome.IpcAcceptResult
import com.davils.konnect.ipc.server.outcome.IpcBindResult
import com.davils.kore.core.identity.generator.UuidV7Generator
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.concurrent.Executors
import kotlin.io.path.Path
import kotlin.time.Duration.Companion.seconds

private val system: OperatingSystem? = Host.current.system.operatingSystem
private val isUnix: Boolean = system?.isUnix == true

private val shown = activity {
    details = "Editing core-switch-01.cfg"
    state = "Project datacenter-fra"
    largeImage("kisc") { text = "kisc" }
}

class UnixPresenceTest : FunSpec({
    context("a presence on a unix domain socket").config(enabledIf = { isUnix }) {
        test("reaches Discord, shows the activity and clears it when closing") {
            val pool = Executors.newCachedThreadPool()
            pool.asCoroutineDispatcher().use { threads -> served(threads) }
        }
    }
})

private suspend fun served(threads: CoroutineDispatcher) {
    val directory = System.getProperty("java.io.tmpdir")
    val address = IpcAddress.UnixSocket(Path(directory, "kisc-${UuidV7Generator.next()}-discord-ipc-0"))
    val server = ipcServer(threads) { this.address = address }
    server.bind() shouldBe IpcBindResult.Bound
    coroutineScope {
        val discord = FakeDiscord(this, endpoint = address)
        val serving = launch(threads) {
            val accepted = server.accept() as? IpcAcceptResult.Accepted
            accepted?.let { result -> discord.serve(result.connection) }
        }
        val presence = discordPresence(this, threads) {
            application = ApplicationId("123456789012345678")
            discovery {
                isStandardEnabled = false
                endpoint(address)
            }
        }

        withTimeout(10.seconds) {
            presence.start()
            presence.state.first { state -> state is ConnectionState.Connected }
            presence.show(shown) shouldBe UpdateResult.Applied
            presence.close()
        }

        discord.updates.value shouldContainExactly listOf(shown, null)
        serving.cancel()
        server.close()
    }
}
