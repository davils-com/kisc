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

package com.davils.kisc.testing.internal

import com.davils.kisc.testing.FakeDiscord
import com.davils.konnect.ipc.core.framing.IpcFrameResult
import com.davils.konnect.ipc.core.framing.IpcFramedConnection
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val DISPATCH: String = "DISPATCH"
private const val SET_ACTIVITY: String = "SET_ACTIVITY"
private const val SUBSCRIBE: String = "SUBSCRIBE"
private const val SEND_INVITE: String = "SEND_ACTIVITY_JOIN_INVITE"
private const val CLOSE_REQUEST: String = "CLOSE_ACTIVITY_REQUEST"
private const val READY: String = "READY"
private const val ERROR: String = "ERROR"
private const val VERSION: Int = 1
private const val CMD: String = "cmd"
private const val EVT: String = "evt"
private const val NONCE: String = "nonce"
private const val DATA: String = "data"
private const val CODE: String = "code"
private const val MESSAGE: String = "message"
private const val ARGS: String = "args"
private const val USER_ID: String = "user_id"
private const val USER: String = "user"
private const val V: String = "v"

internal class FakeDiscordServer(
    private val connection: IpcFramedConnection<WireFrame>,
    private val discord: FakeDiscord,
) {
    suspend fun run() {
        while (connection.isOpen) handle(connection.receive())
    }

    suspend fun dispatch(event: String, data: JsonElement) {
        val message = buildJsonObject {
            put(key = CMD, value = DISPATCH)
            put(key = EVT, value = event)
            put(key = DATA, element = data)
        }
        send(WireFrame.FRAME, message)
    }

    suspend fun send(opcode: Int, payload: JsonObject) {
        sendRaw(opcode, payload.toString())
    }

    suspend fun sendRaw(opcode: Int, payload: String) {
        connection.send(WireFrame(opcode, payload.encodeToByteString()))
    }

    fun close() {
        connection.close()
    }

    private suspend fun handle(result: IpcFrameResult<WireFrame>) {
        val frame = (result as? IpcFrameResult.Received)?.frame ?: return close()
        val text = frame.payload.decodeToString()
        when (frame.opcode) {
            WireFrame.HANDSHAKE -> greet()
            WireFrame.FRAME -> answer(text)
            WireFrame.PING -> sendRaw(WireFrame.PONG, text)
            WireFrame.PONG -> discord.recordPong()
            WireFrame.CLOSE -> close()
        }
    }

    private suspend fun greet() {
        val refusal = discord.handshakeRefusal()
        if (refusal != null) return refuse(refusal.code, refusal.message)
        if (!discord.isAnsweringHandshakes) return
        val ready = buildJsonObject {
            put(key = V, value = VERSION)
            put(key = USER, element = WireJson.user(discord.user))
        }
        dispatch(READY, ready)
    }

    private suspend fun refuse(code: Int, message: String) {
        val reason = buildJsonObject {
            put(key = CODE, value = code)
            put(key = MESSAGE, value = message)
        }
        send(WireFrame.CLOSE, reason)
        close()
    }

    private suspend fun answer(text: String) {
        val message = WireJson.parse(text)?.takeIf { parsed -> WireJson.text(parsed, CMD) in handled } ?: return
        val rejection = discord.nextRejection()
        if (rejection != null) return failed(message, rejection.code, rejection.message)
        record(WireJson.text(message, CMD), message)
        if (discord.isAnsweringCommands) succeeded(message)
    }

    private fun record(command: String?, message: JsonObject) {
        val args = message[ARGS]
        when (command) {
            SET_ACTIVITY -> discord.recordUpdate(WireJson.activity((args as? JsonObject)?.get("activity")))
            SUBSCRIBE -> discord.recordSubscription(WireJson.text(message, EVT))
            SEND_INVITE -> discord.recordReply(WireJson.text(args, USER_ID), isAccepted = true)
            CLOSE_REQUEST -> discord.recordReply(WireJson.text(args, USER_ID), isAccepted = false)
        }
    }

    private suspend fun succeeded(message: JsonObject) {
        val answer = buildJsonObject {
            put(key = CMD, value = WireJson.text(message, CMD))
            put(key = NONCE, value = WireJson.text(message, NONCE))
        }
        send(WireFrame.FRAME, answer)
    }

    private suspend fun failed(message: JsonObject, code: Int, reason: String) {
        val error = buildJsonObject {
            put(key = CODE, value = code)
            put(key = MESSAGE, value = reason)
        }
        val answer = buildJsonObject {
            put(key = CMD, value = WireJson.text(message, CMD))
            put(key = EVT, value = ERROR)
            put(key = NONCE, value = WireJson.text(message, NONCE))
            put(key = DATA, element = error)
        }
        send(WireFrame.FRAME, answer)
    }

    private companion object {
        val handled: Set<String> = setOf(SET_ACTIVITY, SUBSCRIBE, SEND_INVITE, CLOSE_REQUEST)
    }
}
