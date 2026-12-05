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

package com.davils.kisc.core.connection

/**
 * The phase of a [ConnectionState], without its details; the label of the meter of the phase.
 *
 * @since 1.0.0
 */
public enum class ConnectionPhase {
    /**
     * The presence was not started yet.
     *
     * @since 1.0.0
     */
    Idle,

    /**
     * The presence looks for Discord and greets it.
     *
     * @since 1.0.0
     */
    Connecting,

    /**
     * Discord is connected.
     *
     * @since 1.0.0
     */
    Connected,

    /**
     * The presence waits before it tries again.
     *
     * @since 1.0.0
     */
    Waiting,

    /**
     * The presence gave up; only a new presence tries again.
     *
     * @since 1.0.0
     */
    Stopped,

    /**
     * The presence is closed.
     *
     * @since 1.0.0
     */
    Closed,
}
