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

/**
 * What a user does in an [Activity], shown by Discord as the verb in front of the name of the application.
 *
 * @since 1.0.0
 */
public enum class ActivityType {
    /**
     * Shown as "Playing".
     *
     * @since 1.0.0
     */
    Playing,

    /**
     * Shown as "Listening to".
     *
     * @since 1.0.0
     */
    Listening,

    /**
     * Shown as "Watching".
     *
     * @since 1.0.0
     */
    Watching,

    /**
     * Shown as "Competing in".
     *
     * @since 1.0.0
     */
    Competing,
}
