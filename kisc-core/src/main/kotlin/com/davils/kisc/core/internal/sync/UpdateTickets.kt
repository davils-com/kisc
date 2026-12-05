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

package com.davils.kisc.core.internal.sync

import com.davils.kisc.core.outcome.UpdateResult
import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.ConcurrentHashMap

internal class UpdateTickets {
    private val waiting = ConcurrentHashMap<Long, CompletableDeferred<UpdateResult>>()

    fun open(version: Long): CompletableDeferred<UpdateResult> {
        val ticket = CompletableDeferred<UpdateResult>()
        waiting[version] = ticket
        return ticket
    }

    fun resolve(version: Long, result: UpdateResult) {
        waiting.remove(version)?.complete(result)
    }

    fun supersedeBefore(version: Long) {
        val older = waiting.keys.filter { waitingVersion -> waitingVersion < version }
        older.forEach { olderVersion -> resolve(olderVersion, UpdateResult.Superseded) }
    }

    fun resolveAll(result: UpdateResult) {
        val open = waiting.keys.toList()
        open.forEach { version -> resolve(version, result) }
    }
}
