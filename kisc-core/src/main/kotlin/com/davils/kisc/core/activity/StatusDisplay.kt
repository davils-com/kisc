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
 * Which field of an [Activity] Discord shows in the status of the user in the member list.
 *
 * @since 1.0.0
 */
public enum class StatusDisplay {
    /**
     * The name of the application.
     *
     * @since 1.0.0
     */
    Name,

    /**
     * The [state][Activity.state] of the activity.
     *
     * @since 1.0.0
     */
    State,

    /**
     * The [details][Activity.details] of the activity.
     *
     * @since 1.0.0
     */
    Details,
}
