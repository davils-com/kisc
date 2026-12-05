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

package com.davils.kisc.core.activity

import com.davils.kisc.core.activity.builder.ActivityBuilder

/**
 * Builds an [Activity].
 *
 * ```kotlin
 * val coding = activity {
 *     details = "Editing Main.kt"
 *     state = "Workspace: kisc"
 *     timestamps { start = Clock.System.now() }
 *     largeImage("logo") { text = "kisc" }
 *     button("Repository", "https://github.com/davils-com/kisc")
 * }
 * ```
 *
 * @param block sets the values of the activity.
 * @return the activity.
 * @throws com.davils.kore.core.validation.report.ValidationException if the activity is invalid; the exception
 *   holds every violation.
 * @since 1.0.0
 */
public fun activity(block: ActivityBuilder.() -> Unit): Activity {
    val builder = ActivityBuilder()
    builder.block()
    return builder.build()
}
