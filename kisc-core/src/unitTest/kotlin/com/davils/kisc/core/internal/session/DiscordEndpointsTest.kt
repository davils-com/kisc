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

import com.davils.kisc.core.discovery.DiscoveryBuilder
import com.davils.kisc.core.internal.session.fixture.MapEnvironment
import com.davils.kisc.core.internal.session.fixture.isWindowsHost
import com.davils.knot.platform.OperatingSystem
import com.davils.konnect.ipc.core.address.IpcAddress
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.io.path.Path

private const val RUNTIME: String = "XDG_RUNTIME_DIR"
private val root: String = "C:".takeIf { isWindowsHost }.orEmpty()
private val runtimeDir: String = "$root/run/user/1000"
private const val TEMPORARY: String = "TMPDIR"
private const val FALLBACK: String = "/tmp/discord-ipc-0"

private fun endpointsOf(
    system: OperatingSystem?,
    variables: Map<String, String> = emptyMap(),
    block: DiscoveryBuilder.() -> Unit = {},
): List<IpcAddress> {
    val builder = DiscoveryBuilder()
    builder.operatingSystem = system
    builder.environment = MapEnvironment(variables)
    builder.indices = 0..1
    builder.block()
    return DiscordEndpoints(builder.build()).candidates()
}

private fun socketAt(path: String): IpcAddress? {
    val candidate = Path(path)
    if (!IpcAddress.UnixSocket.isValid(candidate)) return null
    return IpcAddress.UnixSocket(candidate)
}

private fun sockets(vararg paths: String): List<IpcAddress> = paths.mapNotNull { path -> socketAt(path) }

class DiscordEndpointsTest : FunSpec({
    context("windows") {
        test("tries the named pipes of every index") {
            endpointsOf(OperatingSystem.Windows) shouldContainExactly listOf(
                IpcAddress.WindowsPipe("discord-ipc-0"),
                IpcAddress.WindowsPipe("discord-ipc-1"),
            )
        }
    }

    context("unix") {
        test("tries the runtime folder, its sandboxes, the temporary folders and /tmp") {
            val variables = mapOf(RUNTIME to runtimeDir, TEMPORARY to "$root/var/tmp")

            endpointsOf(OperatingSystem.Linux, variables) { indices = 0..0 } shouldContainExactly sockets(
                "$runtimeDir/discord-ipc-0",
                "$runtimeDir/app/com.discordapp.Discord/discord-ipc-0",
                "$runtimeDir/snap.discord/discord-ipc-0",
                "$root/var/tmp/discord-ipc-0",
                FALLBACK,
            )
        }

        test("leaves out the sandboxes that are switched off") {
            val variables = mapOf(RUNTIME to runtimeDir)

            endpointsOf(OperatingSystem.MacOs, variables) {
                indices = 0..0
                isFlatpakEnabled = false
                isSnapEnabled = false
            } shouldContainExactly sockets("$runtimeDir/discord-ipc-0", FALLBACK)
        }

        test("skips blank, relative and unreadable folders and duplicates") {
            val variables = mapOf(
                RUNTIME to " ",
                TEMPORARY to "relative/dir",
                "TMP" to "/tmp",
                "TEMP" to "/bad\u0000path",
            )

            endpointsOf(OperatingSystem.Linux, variables) { indices = 0..0 } shouldContainExactly
                sockets(FALLBACK)
        }

        test("skips a socket path that is too long") {
            val variables = mapOf(TEMPORARY to root + "/" + "d".repeat(200))

            endpointsOf(OperatingSystem.Linux, variables) { indices = 0..0 } shouldContainExactly
                sockets(FALLBACK)
        }
    }

    context("declared endpoints") {
        test("come first and stand alone without the standard locations") {
            val pipe = IpcAddress.WindowsPipe("custom")

            endpointsOf(OperatingSystem.Windows) { endpoint(pipe) }.first() shouldBe pipe
            endpointsOf(OperatingSystem.Windows) {
                isStandardEnabled = false
                endpoint(pipe)
            } shouldContainExactly listOf(pipe)
        }

        test("are all there is on an unknown system or on wasm") {
            endpointsOf(null) shouldBe emptyList()
            endpointsOf(OperatingSystem.Wasm) shouldBe emptyList()
        }
    }
})
