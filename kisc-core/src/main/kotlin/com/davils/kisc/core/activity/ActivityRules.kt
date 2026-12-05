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

import com.davils.kisc.core.Limits
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.core.validation.violation.ViolationCode
import kotlin.reflect.KProperty

private const val HTTP: String = "http://"
private const val HTTPS: String = "https://"

internal fun ValidationScope.checkText(property: KProperty<*>, text: String?) {
    if (text == null || text.length in Limits.MIN_TEXT_LENGTH..Limits.MAX_TEXT_LENGTH) return
    fail(
        property = property,
        message = "must hold ${Limits.MIN_TEXT_LENGTH}..${Limits.MAX_TEXT_LENGTH} characters, but holds ${text.length}",
        code = ActivityViolationCodes.INVALID_TEXT,
    )
}

internal fun ValidationScope.checkUrl(property: KProperty<*>, url: String?, maxLength: Int = Limits.MAX_URL_LENGTH) {
    if (url == null || isWebAddress(url, maxLength)) return
    fail(
        property = property,
        message = "must be an http or https address of at most $maxLength characters without spaces",
        code = ActivityViolationCodes.INVALID_URL,
    )
}

internal fun ValidationScope.checkImage(property: KProperty<*>, image: Image) {
    within(property) {
        checkLength(
            property = Image::key,
            value = image.key,
            maxLength = Limits.MAX_IMAGE_KEY_LENGTH,
            code = ActivityViolationCodes.INVALID_IMAGE_KEY,
        )
        checkText(Image::text, image.text)
        checkUrl(Image::url, image.url)
    }
}

internal fun ValidationScope.checkTimestamps(property: KProperty<*>, timestamps: Timestamps?) {
    val start = timestamps?.start
    val end = timestamps?.end
    if (start == null || end == null || end > start) return
    within(property) {
        fail(
            property = Timestamps::end,
            message = "must lie after the start $start, but was $end",
            code = ActivityViolationCodes.INVALID_TIMESTAMPS,
        )
    }
}

internal fun ValidationScope.checkParty(property: KProperty<*>, party: Party) {
    within(property) {
        checkLength(
            property = Party::id,
            value = party.id,
            maxLength = Limits.MAX_IDENTIFIER_LENGTH,
            code = ActivityViolationCodes.INVALID_PARTY_ID,
        )
        checkPartySize(party.size)
    }
}

internal fun ValidationScope.checkSecrets(property: KProperty<*>, secrets: Secrets) {
    within(property) {
        checkSecret(Secrets::join, secrets.join)
        checkSecret(Secrets::spectate, secrets.spectate)
        checkSecret(Secrets::match, secrets.match)
    }
}

internal fun ValidationScope.checkButtons(property: KProperty<*>, buttons: List<Button>) {
    if (buttons.size > Limits.MAX_BUTTONS) {
        fail(
            property = property,
            message = "may hold at most ${Limits.MAX_BUTTONS} buttons, but holds ${buttons.size}",
            code = ActivityViolationCodes.TOO_MANY_BUTTONS,
        )
    }
    each(property, buttons) { button ->
        checkLength(
            property = Button::label,
            value = button.label,
            maxLength = Limits.MAX_BUTTON_LABEL_LENGTH,
            code = ActivityViolationCodes.INVALID_BUTTON_LABEL,
        )
        checkUrl(Button::url, button.url, Limits.MAX_BUTTON_URL_LENGTH)
    }
}

internal fun ValidationScope.checkButtonsBesideSecrets(
    property: KProperty<*>,
    buttons: List<Button>,
    secrets: Secrets?,
) {
    val invitations = listOfNotNull(secrets?.join, secrets?.spectate)
    if (buttons.isEmpty() || invitations.isEmpty()) return
    warn(
        property = property,
        message = "are hidden by Discord while the activity offers to join or spectate",
        code = ActivityViolationCodes.BUTTONS_WITH_SECRETS,
    )
}

internal fun isWebAddress(url: String, maxLength: Int): Boolean {
    val scheme = HTTPS.takeIf { url.startsWith(HTTPS) } ?: HTTP.takeIf { url.startsWith(HTTP) } ?: return false
    val rest = url.substring(scheme.length)
    return url.length <= maxLength && rest.isNotEmpty() && rest.none { character -> isBreaking(character) }
}

private fun isBreaking(character: Char): Boolean = character.isWhitespace() || character.isISOControl()

private fun ValidationScope.checkPartySize(size: PartySize?) {
    if (size == null || isPlausible(size)) return
    fail(
        property = Party::size,
        message = "must hold at least 1 member and no more than its maximum, but was ${size.current} of ${size.max}",
        code = ActivityViolationCodes.INVALID_PARTY_SIZE,
    )
}

private fun ValidationScope.checkSecret(property: KProperty<*>, secret: String?) {
    checkLength(
        property = property,
        value = secret,
        maxLength = Limits.MAX_IDENTIFIER_LENGTH,
        code = ActivityViolationCodes.INVALID_SECRET,
    )
}

private fun ValidationScope.checkLength(property: KProperty<*>, value: String?, maxLength: Int, code: ViolationCode) {
    if (value == null || fits(value, maxLength)) return
    fail(property = property, message = "must hold 1..$maxLength characters and not be blank", code = code)
}

private fun isPlausible(size: PartySize): Boolean = size.current >= 1 && size.max >= size.current

private fun fits(value: String, maxLength: Int): Boolean = value.isNotBlank() && value.length <= maxLength
