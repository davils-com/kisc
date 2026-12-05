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
import com.davils.kisc.core.interaction.InteractionKind
import com.davils.kisc.core.reconnect.Reconnect
import com.davils.kollect.core.MeterRegistry
import com.davils.kollect.core.trace.Tracer
import com.davils.konfetti.core.EventBus
import com.davils.kontinuity.core.InstanceName
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableSet
import com.davils.kore.core.identity.Uuid
import com.davils.kore.core.identity.generator.UuidGenerator
import com.davils.kore.core.random.Entropy
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.core.validation.violation.ViolationCode
import kotlin.reflect.KProperty
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * The configuration of a [DiscordPresence], built by a [PresenceBuilder]; every value is documented there.
 *
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class PresenceConfiguration internal constructor(builder: PresenceBuilder) : Validatable {
    private val declaredApplication: ApplicationId? = builder.application

    /**
     * The id of the Discord application.
     *
     * @since 1.0.0
     */
    public val application: ApplicationId = declaredApplication ?: MISSING_APPLICATION

    /**
     * The name of the presence.
     *
     * @since 1.0.0
     */
    public val name: String = builder.name

    /**
     * The id of the process the activity belongs to.
     *
     * @since 1.0.0
     */
    public val processId: Long = builder.processId

    /**
     * How long a connection to one endpoint may take.
     *
     * @since 1.0.0
     */
    public val connectTimeout: Duration = builder.connectTimeout

    /**
     * How long Discord may take to greet the presence.
     *
     * @since 1.0.0
     */
    public val handshakeTimeout: Duration = builder.handshakeTimeout

    /**
     * How long Discord may take to answer a command.
     *
     * @since 1.0.0
     */
    public val responseTimeout: Duration = builder.responseTimeout

    /**
     * How many updates are sent per [updatePeriod] at most.
     *
     * @since 1.0.0
     */
    public val updateLimit: Int = builder.updateLimit

    /**
     * The sliding period of [updateLimit].
     *
     * @since 1.0.0
     */
    public val updatePeriod: Duration = builder.updatePeriod

    /**
     * The largest frame Discord may send.
     *
     * @since 1.0.0
     */
    public val maxFrameSize: Int = builder.maxFrameSize

    /**
     * Whether closing clears the activity.
     *
     * @since 1.0.0
     */
    public val isClearedOnClose: Boolean = builder.isClearedOnClose

    /**
     * The kinds of interactions the presence subscribes to.
     *
     * @since 1.0.0
     */
    public val interactions: Set<InteractionKind> = builder.interactions.immutableSet()

    /**
     * How many interactions are buffered.
     *
     * @since 1.0.0
     */
    public val interactionCapacity: Int = builder.interactionCapacity

    /**
     * After how many rejected updates in a row the presence is degraded.
     *
     * @since 1.0.0
     */
    public val rejectionThreshold: Int = builder.rejectionThreshold

    /**
     * How the presence tries again.
     *
     * @since 1.0.0
     */
    public val reconnect: Reconnect = builder.reconnect

    /**
     * Where the presence looks for Discord.
     *
     * @since 1.0.0
     */
    public val discovery: Discovery = builder.discovery

    /**
     * The transport, or `null` for the default.
     *
     * @since 1.0.0
     */
    public val transport: DiscordTransport? = builder.transport

    /**
     * Where the nonces of commands come from.
     *
     * @since 1.0.0
     */
    public val nonces: UuidGenerator<Uuid> = builder.nonces

    /**
     * Where the jitter of the backoff comes from.
     *
     * @since 1.0.0
     */
    public val entropy: Entropy = builder.entropy

    /**
     * The kollect registry of the meters, or `null`.
     *
     * @since 1.0.0
     */
    public val meters: MeterRegistry? = builder.meters

    /**
     * The konfetti bus of the events, or `null`.
     *
     * @since 1.0.0
     */
    public val events: EventBus? = builder.events

    /**
     * The kollect tracer.
     *
     * @since 1.0.0
     */
    public val tracer: Tracer = builder.tracer

    /**
     * The kheck logger.
     *
     * @since 1.0.0
     */
    public val logger: Logger = builder.logger

    /**
     * The monotonic time source.
     *
     * @since 1.0.0
     */
    public val timeSource: TimeSource.WithComparableMarks = builder.timeSource

    /**
     * Checks every value against its bounds.
     *
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        checkApplication()
        checkName()
        checkDuration(::connectTimeout, connectTimeout, PresenceViolationCodes.INVALID_TIMEOUT)
        checkDuration(::handshakeTimeout, handshakeTimeout, PresenceViolationCodes.INVALID_TIMEOUT)
        checkDuration(::responseTimeout, responseTimeout, PresenceViolationCodes.INVALID_TIMEOUT)
        checkDuration(::updatePeriod, updatePeriod, PresenceViolationCodes.INVALID_UPDATE_LIMIT)
        if (updatePeriod > Limits.MAX_UPDATE_PERIOD) {
            fail(
                property = ::updatePeriod,
                message = "must be at most ${Limits.MAX_UPDATE_PERIOD}, but was $updatePeriod",
                code = PresenceViolationCodes.INVALID_UPDATE_LIMIT,
            )
        }
        checkRange(
            property = ::updateLimit,
            value = updateLimit,
            range = 1..Int.MAX_VALUE,
            code = PresenceViolationCodes.INVALID_UPDATE_LIMIT,
        )
        checkRange(
            property = ::maxFrameSize,
            value = maxFrameSize,
            range = FRAME_SIZES,
            code = PresenceViolationCodes.INVALID_FRAME_SIZE,
        )
        checkRange(
            property = ::interactionCapacity,
            value = interactionCapacity,
            range = CAPACITIES,
            code = PresenceViolationCodes.INVALID_CAPACITY,
        )
        checkRange(
            property = ::rejectionThreshold,
            value = rejectionThreshold,
            range = 1..Int.MAX_VALUE,
            code = PresenceViolationCodes.INVALID_CAPACITY,
        )
        if (processId > 0) return
        fail(::processId, "must be positive, but was $processId", PresenceViolationCodes.INVALID_PROCESS_ID)
    }

    /**
     * Shows the settings that matter for support; the hooks for telemetry are left out.
     *
     * @return the text.
     * @since 1.0.0
     */
    override fun toString(): String = "PresenceConfiguration(" +
        "application=$application, name=${SafeText.quoted(name)}, " +
        "processId=$processId, updateLimit=$updateLimit, updatePeriod=$updatePeriod, " +
        "interactions=$interactions, reconnect=$reconnect, discovery=$discovery)"

    private fun ValidationScope.checkApplication() {
        val declared = declaredApplication
        if (declared == null) {
            fail(::application, "is required", ViolationCode.REQUIRED)
            return
        }
        if (declared.isValid) return
        fail(
            property = ::application,
            message = "must hold ${ApplicationId.MIN_DIGITS}..${ApplicationId.MAX_DIGITS} digits, but was " +
                SafeText.quoted(declared.value),
            code = PresenceViolationCodes.INVALID_APPLICATION,
        )
    }

    private fun ValidationScope.checkName() {
        if (name.length <= Limits.MAX_NAME_LENGTH && InstanceName.isValid(LIMITER_PREFIX + name)) return
        fail(
            property = ::name,
            message = "must be at most ${Limits.MAX_NAME_LENGTH} letters, digits, '-', '_' and '.', but was " +
                SafeText.quoted(name),
            code = PresenceViolationCodes.INVALID_NAME,
        )
    }

    private fun ValidationScope.checkDuration(property: KProperty<*>, duration: Duration, code: ViolationCode) {
        if (duration.isPositive() && duration.isFinite()) return
        fail(property, "must be positive and finite, but was $duration", code)
    }

    private fun ValidationScope.checkRange(property: KProperty<*>, value: Int, range: IntRange, code: ViolationCode) {
        if (value in range) return
        fail(property, "must be in $range, but was $value", code)
    }

    internal companion object {
        const val LIMITER_PREFIX: String = "kisc.presence."

        private val MISSING_APPLICATION: ApplicationId = ApplicationId("")

        private val FRAME_SIZES: IntRange = Limits.MIN_FRAME_SIZE..Limits.MAX_FRAME_SIZE

        private val CAPACITIES: IntRange = 1..Limits.MAX_INTERACTION_CAPACITY
    }
}
