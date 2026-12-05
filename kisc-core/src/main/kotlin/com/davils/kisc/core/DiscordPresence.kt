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

package com.davils.kisc.core

import com.davils.kisc.core.activity.Activity
import com.davils.kisc.core.connection.ConnectionState
import com.davils.kisc.core.interaction.Interaction
import com.davils.kisc.core.outcome.UpdateResult
import com.davils.kollect.core.health.HealthIndicator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * The Rich Presence of an application in the Discord client of the user, created with [discordPresence].
 *
 * A presence keeps the activity the application wants to show and keeps Discord in step with it: it looks for
 * Discord once [start] was called, greets it with the application id, sends the latest activity, and tries again
 * with the [reconnect policy][PresenceConfiguration.reconnect] when Discord is not running or goes away. An activity
 * shown while Discord is away is kept and sent as soon as Discord is back. Updates are limited to
 * [updateLimit][PresenceConfiguration.updateLimit] per [updatePeriod][PresenceConfiguration.updatePeriod], as
 * Discord asks; an update that waits is replaced by a newer one.
 *
 * The presence is a [HealthIndicator]: down while it is stopped or closed, degraded while Discord rejected
 * [rejectionThreshold][PresenceConfiguration.rejectionThreshold] updates in a row. It registers its meters in the
 * kollect registry, publishes [PresenceEvent]s on the konfetti bus and opens spans with the kollect tracer of its
 * configuration.
 *
 * Thread safe. Call [close] when the application ends; it clears the activity first if
 * [isClearedOnClose][PresenceConfiguration.isClearedOnClose] is set.
 *
 * @since 1.0.0
 */
public interface DiscordPresence : HealthIndicator {
    /**
     * Where the connection to Discord stands.
     *
     * @since 1.0.0
     */
    public val state: StateFlow<ConnectionState>

    /**
     * The activity the application wants to show, or `null` while none is shown.
     *
     * @since 1.0.0
     */
    public val activity: StateFlow<Activity?>

    /**
     * The interactions Discord delivers, of the kinds the presence subscribed to; a slow collector loses the oldest
     * beyond [interactionCapacity][PresenceConfiguration.interactionCapacity].
     *
     * @since 1.0.0
     */
    public val interactions: Flow<Interaction>

    /**
     * Starts to look for Discord; a second call and a call after [close] do nothing.
     *
     * @since 1.0.0
     */
    public fun start()

    /**
     * Shows [activity] and waits until Discord took it, refused it, or it was deferred or superseded.
     *
     * @param activity the activity.
     * @return how Discord took the update.
     * @since 1.0.0
     */
    public suspend fun show(activity: Activity): UpdateResult

    /**
     * Removes the activity and waits like [show].
     *
     * @return how Discord took the update.
     * @since 1.0.0
     */
    public suspend fun clear(): UpdateResult

    /**
     * Clears the activity if configured, ends the connection and stops; updates waiting end as
     * [UpdateResult.Closed]. A second call does nothing.
     *
     * @since 1.0.0
     */
    public suspend fun close()
}
