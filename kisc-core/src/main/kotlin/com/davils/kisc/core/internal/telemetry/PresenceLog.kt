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

package com.davils.kisc.core.internal.telemetry

import com.davils.kheck.api.Logger
import com.davils.kheck.api.debug
import com.davils.kheck.api.info
import com.davils.kheck.api.trace
import com.davils.kisc.core.connection.DiscordFailure
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.outcome.DiscordError
import com.davils.konnect.ipc.core.address.IpcAddress

private const val PRESENCE: String = "presence"
private const val ENDPOINT: String = "endpoint"
private const val REASON: String = "reason"
private const val CODE: String = "code"
private const val KIND: String = "kind"

internal class PresenceLog(private val logger: Logger, private val name: String) {
    fun connected(endpoint: IpcAddress) {
        logger.info {
            field(name = PRESENCE, value = name)
            field(name = ENDPOINT, value = endpoint.toString())
            "connected to Discord"
        }
    }

    fun unreachable(failure: DiscordFailure) {
        logger.debug {
            field(name = PRESENCE, value = name)
            field(name = REASON, value = reasonOf(failure))
            "could not connect to Discord"
        }
    }

    fun disconnected(failure: DiscordFailure) {
        logger.info {
            field(name = PRESENCE, value = name)
            field(name = REASON, value = reasonOf(failure))
            "lost the connection to Discord"
        }
    }

    fun stopped(failure: DiscordFailure) {
        logger.info {
            field(name = PRESENCE, value = name)
            field(name = REASON, value = reasonOf(failure))
            "stopped the presence"
        }
    }

    fun applied() {
        logger.trace {
            field(name = PRESENCE, value = name)
            "Discord took an update of the activity"
        }
    }

    fun rejected(error: DiscordError) {
        logger.debug {
            field(name = PRESENCE, value = name)
            field(name = CODE, value = error.code)
            "Discord rejected an update of the activity"
        }
    }

    fun interacted(interaction: Interaction) {
        logger.debug {
            field(name = PRESENCE, value = name)
            field(name = KIND, value = interaction.kind.name.lowercase())
            "received an interaction from Discord"
        }
    }

    private fun reasonOf(failure: DiscordFailure): String = failure.javaClass.simpleName
}
