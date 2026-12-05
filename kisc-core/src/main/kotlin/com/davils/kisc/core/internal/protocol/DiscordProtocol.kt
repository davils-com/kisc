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

package com.davils.kisc.core.internal.protocol

import com.davils.kisc.core.interaction.InteractionKind

internal object DiscordProtocol {
    const val VERSION: Int = 1

    const val DISPATCH: String = "DISPATCH"

    const val SET_ACTIVITY: String = "SET_ACTIVITY"

    const val SUBSCRIBE: String = "SUBSCRIBE"

    const val SEND_ACTIVITY_JOIN_INVITE: String = "SEND_ACTIVITY_JOIN_INVITE"

    const val CLOSE_ACTIVITY_REQUEST: String = "CLOSE_ACTIVITY_REQUEST"

    const val READY: String = "READY"

    const val ERROR: String = "ERROR"

    const val ACTIVITY_JOIN: String = "ACTIVITY_JOIN"

    const val ACTIVITY_SPECTATE: String = "ACTIVITY_SPECTATE"

    const val ACTIVITY_JOIN_REQUEST: String = "ACTIVITY_JOIN_REQUEST"

    fun eventOf(kind: InteractionKind): String = when (kind) {
        InteractionKind.Join -> ACTIVITY_JOIN
        InteractionKind.Spectate -> ACTIVITY_SPECTATE
        InteractionKind.JoinRequest -> ACTIVITY_JOIN_REQUEST
    }

    fun kindOf(event: String?): InteractionKind? =
        InteractionKind.entries.firstOrNull { kind -> eventOf(kind) == event }
}
