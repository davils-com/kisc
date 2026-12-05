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

package com.davils.kisc.core.interaction

/**
 * The kind of an [Interaction], which a presence subscribes to with
 * [PresenceBuilder.interactions][com.davils.kisc.core.PresenceBuilder.interactions].
 *
 * @since 1.0.0
 */
public enum class InteractionKind {
    /**
     * The user accepted an invitation to join.
     *
     * @since 1.0.0
     */
    Join,

    /**
     * The user accepted an invitation to spectate.
     *
     * @since 1.0.0
     */
    Spectate,

    /**
     * Another user asks to join the user.
     *
     * @since 1.0.0
     */
    JoinRequest,
}
