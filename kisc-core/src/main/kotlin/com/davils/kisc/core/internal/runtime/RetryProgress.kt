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

package com.davils.kisc.core.internal.runtime

import kotlin.time.Duration

internal class RetryProgress(val failures: Int, val previousDelay: Duration) {
    val nextAttempt: Int get() = failures + 1

    fun failed(): RetryProgress = RetryProgress(failures = failures + 1, previousDelay = previousDelay)

    fun waited(delay: Duration): RetryProgress = RetryProgress(failures = failures, previousDelay = delay)

    companion object {
        val FRESH: RetryProgress = RetryProgress(failures = 0, previousDelay = Duration.ZERO)
    }
}
