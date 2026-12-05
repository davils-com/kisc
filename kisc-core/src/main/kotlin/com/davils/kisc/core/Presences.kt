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

import com.davils.kisc.core.internal.protocol.DiscordFraming
import com.davils.kisc.core.internal.runtime.PresenceRuntime
import com.davils.kisc.core.internal.session.DiscordConnector
import com.davils.kisc.core.internal.session.DiscordEndpoints
import com.davils.kisc.core.internal.session.DiscordHandshake
import com.davils.kisc.core.internal.session.IpcDiscordTransport
import com.davils.kontinuity.core.environment
import com.davils.kontinuity.ratelimiter.RateLimiter
import com.davils.kontinuity.ratelimiter.RateLimiterAlgorithm
import com.davils.kontinuity.ratelimiter.RateLimiterConfig
import com.davils.kontinuity.ratelimiter.rateLimiter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope

/**
 * Creates a [DiscordPresence] that runs in [scope]; call [DiscordPresence.start] to connect.
 *
 * ```kotlin
 * val presence = discordPresence(scope, Dispatchers.IO) {
 *     application = ApplicationId("123456789012345678")
 *     interactions = setOf(InteractionKind.JoinRequest)
 *     meters = registry
 * }
 * presence.start()
 * presence.show(activity { details = "In the main menu" })
 * ```
 *
 * The presence connects through a Konnect IPC client on [dispatcher], which must allow blocking calls, such as
 * `Dispatchers.IO`, unless [PresenceBuilder.transport] names another transport. Nothing runs before
 * [DiscordPresence.start].
 *
 * @param scope the scope the connection runs in; cancelling it stops the presence.
 * @param dispatcher the dispatcher of the blocking calls of the IPC client.
 * @param block configures the presence; [PresenceBuilder.application] is required.
 * @return the presence, not started yet.
 * @throws com.davils.kore.core.validation.report.ValidationException if the configuration is invalid; the exception
 *   holds every violation.
 * @since 1.0.0
 */
public fun discordPresence(
    scope: CoroutineScope,
    dispatcher: CoroutineDispatcher,
    block: PresenceBuilder.() -> Unit,
): DiscordPresence {
    val builder = PresenceBuilder()
    builder.block()
    val configuration = builder.build()
    val transport = configuration.transport ?: IpcDiscordTransport(
        dispatcher = dispatcher,
        connectTimeout = configuration.connectTimeout,
        tracer = configuration.tracer,
    )
    val connector = DiscordConnector(
        transport = transport,
        endpoints = DiscordEndpoints(configuration.discovery),
        handshake = DiscordHandshake(configuration.application, configuration.handshakeTimeout),
        framing = DiscordFraming(configuration.maxFrameSize),
    )
    return PresenceRuntime(
        configuration = configuration,
        scope = scope,
        connector = connector,
        limiter = limiterOf(configuration),
    )
}

private fun limiterOf(configuration: PresenceConfiguration): RateLimiter {
    val resilience = environment {
        timeSource = configuration.timeSource
        entropy(configuration.entropy)
        tracer = configuration.tracer
        configuration.meters?.let { registry -> meters(registry) }
        configuration.events?.let { bus -> events(bus) }
    }
    return rateLimiter(PresenceConfiguration.LIMITER_PREFIX + configuration.name, resilience) {
        limitForPeriod = configuration.updateLimit
        limitRefreshPeriod = configuration.updatePeriod
        timeout = RateLimiterConfig.HARD_TIMEOUT
        algorithm = RateLimiterAlgorithm.SlidingWindow
    }
}
