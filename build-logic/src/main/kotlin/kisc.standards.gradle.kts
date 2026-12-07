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

import java.time.Duration

plugins {
    id("kisc.base")
}

kreate {
    assurance {
        standards {
            enabled = true
            reviewEvery = Duration.ofDays(365)

            inventory {
                includes.set(setOf("*.md", "kisc-*/src/**"))
            }

            github("discord/discord-api-docs") {
                note = "The local RPC of the Discord client: the frame header, the opcodes, the handshake, the " +
                    "SET_ACTIVITY, SUBSCRIBE and join reply commands and the activity limits that kisc enforces."
            }
            rfc(8259) {
                note = "JSON: the payloads of every frame that kisc writes and reads."
            }
            rfc(3986) {
                note = "URIs: the http and https URLs of activity buttons and images."
            }
            rfc(9562) {
                note = "UUID version 7: the nonces that pair each command with its response."
            }
            unicode {
                note = "Control, format and bidirectional characters of user names, activity texts and error " +
                    "messages are escaped through Kore wherever they are shown."
            }
        }
    }
}
