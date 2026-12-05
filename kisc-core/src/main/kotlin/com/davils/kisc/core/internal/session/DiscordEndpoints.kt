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

import com.davils.kisc.core.discovery.Discovery
import com.davils.knot.platform.OperatingSystem
import com.davils.konnect.ipc.core.address.IpcAddress
import java.nio.file.InvalidPathException
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.div

private const val ENDPOINT_PREFIX: String = "discord-ipc-"
private const val RUNTIME_VARIABLE: String = "XDG_RUNTIME_DIR"
private const val FALLBACK_DIRECTORY: String = "/tmp"
private const val FLATPAK_DIRECTORY: String = "app/com.discordapp.Discord"
private const val SNAP_DIRECTORY: String = "snap.discord"
private val temporaryVariables: List<String> = listOf("TMPDIR", "TMP", "TEMP")

internal class DiscordEndpoints(private val discovery: Discovery) {
    fun candidates(): List<IpcAddress> = (discovery.endpoints + standard()).distinct()

    private fun standard(): List<IpcAddress> {
        val system = discovery.operatingSystem?.takeIf { discovery.isStandardEnabled } ?: return emptyList()
        return when (system) {
            OperatingSystem.Windows -> pipes()
            OperatingSystem.Linux, OperatingSystem.MacOs -> sockets()
            OperatingSystem.Wasm -> emptyList()
        }
    }

    private fun pipes(): List<IpcAddress> = discovery.indices.map { index ->
        IpcAddress.WindowsPipe(ENDPOINT_PREFIX + index)
    }

    private fun sockets(): List<IpcAddress> = directories().flatMap { directory ->
        discovery.indices.mapNotNull { index -> socketIn(directory, index) }
    }

    private fun directories(): List<Path> {
        val runtime = listOfNotNull(directoryOf(RUNTIME_VARIABLE))
        val sandboxes = runtime.flatMap { directory -> sandboxesIn(directory) }
        val temporary = temporaryVariables.mapNotNull { variable -> directoryOf(variable) }
        return runtime + sandboxes + temporary + listOf(Path(FALLBACK_DIRECTORY))
    }

    private fun sandboxesIn(directory: Path): List<Path> = listOfNotNull(
        (directory / FLATPAK_DIRECTORY).takeIf { discovery.isFlatpakEnabled },
        (directory / SNAP_DIRECTORY).takeIf { discovery.isSnapEnabled },
    )

    private fun directoryOf(variable: String): Path? {
        val value = discovery.environment.variable(variable)?.takeIf { declared -> declared.isNotBlank() }
        return value?.let { declared -> pathOf(declared) }
    }

    private fun pathOf(value: String): Path? = try {
        Path(value)
    } catch (expected: InvalidPathException) {
        null
    }

    private fun socketIn(directory: Path, index: Int): IpcAddress? {
        val path = directory / (ENDPOINT_PREFIX + index)
        if (!IpcAddress.UnixSocket.isValid(path)) return null
        return IpcAddress.UnixSocket(path)
    }
}
