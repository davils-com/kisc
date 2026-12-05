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

import com.davils.kheck.api.Logger
import com.davils.kisc.core.discovery.Discovery
import com.davils.kisc.core.discovery.DiscoveryBuilder
import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kisc.core.reconnect.Reconnect
import com.davils.kisc.core.reconnect.ReconnectBuilder
import com.davils.kollect.core.MeterRegistry
import com.davils.kollect.core.trace.Tracer
import com.davils.konfetti.core.EventBus
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kore.core.identity.Uuid
import com.davils.kore.core.identity.generator.UuidGenerator
import com.davils.kore.core.identity.generator.UuidV7Generator
import com.davils.kore.core.random.Entropy
import com.davils.kore.core.random.SecureEntropy
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Configures a [DiscordPresence], in the block of [discordPresence].
 *
 * Only [application] is required; every other value has a default that suits a desktop application.
 *
 * Not thread safe: a builder is configured by one caller and then evaluated once.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class PresenceBuilder internal constructor() : ValidatingBuilder<PresenceConfiguration>() {
    override val subject: String get() = SUBJECT

    /**
     * The id of the Discord application whose name and assets the activity shows; required.
     *
     * @since 1.0.0
     */
    public var application: ApplicationId? = null

    /**
     * The name of the presence: the value of the label `presence` of its meters, the name of its events and of its
     * rate limiter; letters, digits, `-`, `_` and `.`, at most [Limits.MAX_NAME_LENGTH] characters,
     * [DEFAULT_NAME] by default.
     *
     * @since 1.0.0
     */
    public var name: String = DEFAULT_NAME

    /**
     * The id of the process the activity belongs to; Discord removes the activity when the process ends. The id of
     * this process by default.
     *
     * @since 1.0.0
     */
    public var processId: Long = ProcessHandle.current().pid()

    /**
     * How long a connection to one endpoint may take; positive and finite, 2 seconds by default.
     *
     * @since 1.0.0
     */
    public var connectTimeout: Duration = DEFAULT_CONNECT_TIMEOUT

    /**
     * How long Discord may take to greet the presence; positive and finite, 5 seconds by default.
     *
     * @since 1.0.0
     */
    public var handshakeTimeout: Duration = DEFAULT_HANDSHAKE_TIMEOUT

    /**
     * How long Discord may take to answer a command before the connection counts as lost; positive and finite,
     * 10 seconds by default.
     *
     * @since 1.0.0
     */
    public var responseTimeout: Duration = DEFAULT_RESPONSE_TIMEOUT

    /**
     * How many updates are sent per [updatePeriod] at most; positive, 5 by default, as Discord asks.
     *
     * @since 1.0.0
     */
    public var updateLimit: Int = DEFAULT_UPDATE_LIMIT

    /**
     * The sliding period of [updateLimit]; positive and at most [Limits.MAX_UPDATE_PERIOD], 20 seconds by default.
     *
     * @since 1.0.0
     */
    public var updatePeriod: Duration = DEFAULT_UPDATE_PERIOD

    /**
     * The largest frame Discord may send; from [Limits.MIN_FRAME_SIZE] to [Limits.MAX_FRAME_SIZE],
     * [Limits.DEFAULT_MAX_FRAME_SIZE] by default. A larger frame ends the connection.
     *
     * @since 1.0.0
     */
    public var maxFrameSize: Int = Limits.DEFAULT_MAX_FRAME_SIZE

    /**
     * Whether [DiscordPresence.close] clears the activity before it disconnects; true by default.
     *
     * @since 1.0.0
     */
    public var isClearedOnClose: Boolean = true

    /**
     * The kinds of interactions the presence subscribes to; none by default.
     *
     * @since 1.0.0
     */
    public var interactions: Set<InteractionKind> = emptySet()

    /**
     * How many interactions are buffered for a slow collector; from 1 to [Limits.MAX_INTERACTION_CAPACITY], 64 by
     * default.
     *
     * @since 1.0.0
     */
    public var interactionCapacity: Int = DEFAULT_INTERACTION_CAPACITY

    /**
     * After how many updates in a row that Discord rejected the presence is degraded; positive, 3 by default.
     *
     * @since 1.0.0
     */
    public var rejectionThreshold: Int = DEFAULT_REJECTION_THRESHOLD

    /**
     * How the presence tries again; see [ReconnectBuilder].
     *
     * @since 1.0.0
     */
    public var reconnect: Reconnect = ReconnectBuilder().build()

    /**
     * Where the presence looks for Discord; see [DiscoveryBuilder].
     *
     * @since 1.0.0
     */
    public var discovery: Discovery = DiscoveryBuilder().build()

    /**
     * The transport that opens connections, or `null` for a Konnect IPC client per endpoint, the default.
     *
     * @since 1.0.0
     */
    public var transport: DiscordTransport? = null

    /**
     * Where the nonces of commands come from; [UuidV7Generator] by default.
     *
     * @since 1.0.0
     */
    public var nonces: UuidGenerator<Uuid> = UuidV7Generator

    /**
     * Where the jitter of the backoff comes from; [SecureEntropy] by default.
     *
     * @since 1.0.0
     */
    public var entropy: Entropy = SecureEntropy

    /**
     * The kollect registry the meters are registered in, or `null` for none, the default.
     *
     * @since 1.0.0
     */
    public var meters: MeterRegistry? = null

    /**
     * The konfetti bus whose topic [PresenceEvent.TOPIC] receives the events, or `null` for none, the default.
     *
     * @since 1.0.0
     */
    public var events: EventBus? = null

    /**
     * The kollect tracer that opens a span around every connection attempt, update and reply; [Tracer.None] by
     * default.
     *
     * @since 1.0.0
     */
    public var tracer: Tracer = Tracer.None

    /**
     * The kheck logger the presence writes to; [Logger.None] by default.
     *
     * @since 1.0.0
     */
    public var logger: Logger = Logger.None

    /**
     * The monotonic time source of the rate limit, the stability of connections and the meters.
     *
     * @since 1.0.0
     */
    public var timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic

    /**
     * Sets [reconnect].
     *
     * @param block configures the policy.
     * @since 1.0.0
     */
    public fun reconnect(block: ReconnectBuilder.() -> Unit) {
        reconnect = nested(ReconnectBuilder(), ::reconnect, block) ?: return
    }

    /**
     * Sets [discovery].
     *
     * @param block configures the discovery.
     * @since 1.0.0
     */
    public fun discovery(block: DiscoveryBuilder.() -> Unit) {
        discovery = nested(DiscoveryBuilder(), ::discovery, block) ?: return
    }

    override fun assemble(): PresenceConfiguration = PresenceConfiguration(this)

    /**
     * The defaults of a presence.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The default of [name].
         *
         * @since 1.0.0
         */
        public const val DEFAULT_NAME: String = "default"

        /**
         * The default of [updateLimit].
         *
         * @since 1.0.0
         */
        public const val DEFAULT_UPDATE_LIMIT: Int = 5

        /**
         * The default of [interactionCapacity].
         *
         * @since 1.0.0
         */
        public const val DEFAULT_INTERACTION_CAPACITY: Int = 64

        /**
         * The default of [rejectionThreshold].
         *
         * @since 1.0.0
         */
        public const val DEFAULT_REJECTION_THRESHOLD: Int = 3

        /**
         * The default of [connectTimeout].
         *
         * @since 1.0.0
         */
        public val DEFAULT_CONNECT_TIMEOUT: Duration = 2.seconds

        /**
         * The default of [handshakeTimeout].
         *
         * @since 1.0.0
         */
        public val DEFAULT_HANDSHAKE_TIMEOUT: Duration = 5.seconds

        /**
         * The default of [responseTimeout].
         *
         * @since 1.0.0
         */
        public val DEFAULT_RESPONSE_TIMEOUT: Duration = 10.seconds

        /**
         * The default of [updatePeriod].
         *
         * @since 1.0.0
         */
        public val DEFAULT_UPDATE_PERIOD: Duration = 20.seconds

        private const val SUBJECT: String = "presence"
    }
}
