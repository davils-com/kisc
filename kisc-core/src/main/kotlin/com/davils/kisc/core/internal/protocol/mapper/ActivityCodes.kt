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

package com.davils.kisc.core.internal.protocol.mapper

import com.davils.kisc.core.activity.ActivityType
import com.davils.kisc.core.activity.StatusDisplay

private const val PLAYING: Int = 0
private const val LISTENING: Int = 2
private const val WATCHING: Int = 3
private const val COMPETING: Int = 5
private const val NAME: Int = 0
private const val STATE: Int = 1
private const val DETAILS: Int = 2

internal object ActivityCodes {
    fun codeOf(type: ActivityType): Int = when (type) {
        ActivityType.Playing -> PLAYING
        ActivityType.Listening -> LISTENING
        ActivityType.Watching -> WATCHING
        ActivityType.Competing -> COMPETING
    }

    fun codeOf(display: StatusDisplay): Int = when (display) {
        StatusDisplay.Name -> NAME
        StatusDisplay.State -> STATE
        StatusDisplay.Details -> DETAILS
    }
}
