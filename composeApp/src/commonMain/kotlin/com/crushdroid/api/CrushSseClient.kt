package com.crushdroid.api

import com.crushdroid.platform.createPlatformHttpClient
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlin.math.min

sealed interface SseStreamSignal {
    data object Connecting : SseStreamSignal
    data object Connected : SseStreamSignal
    data class Event(val event: CrushEvent) : SseStreamSignal
    data class Disconnected(val reason: String, val retryingInMs: Long) : SseStreamSignal
    data object WorkspaceNotFound : SseStreamSignal
    data object Unauthorized : SseStreamSignal
}

sealed interface BotSseSignal {
    data object Connecting : BotSseSignal
    data object Connected : BotSseSignal
    data class Event(val event: BotEvent) : BotSseSignal
    data class Disconnected(val reason: String, val retryingInMs: Long) : BotSseSignal
    data object BotUnavailable : BotSseSignal
    data object Unauthorized : BotSseSignal
}

/**
 * Crash-proof, battery-friendly SSE client for `GET /v1/workspaces/{id}/events?client_id=<uuid>`.
 *
 * - Creates a clean HttpClient per attempt so broken HTTP/2 / TLS sockets never poison retries.
 * - Catches ALL [Throwable]s (except [CancellationException]) so unexpected EOFs, socket resets,
 *   proxy 502/504s, or oversized frames never crash the application.
 * - Uses gentle exponential backoff (500ms -> 30s) to conserve mobile battery when offline.
 */
class CrushSseClient(
    private val config: ServerConnectionConfig,
    private val clientId: String,
) {
    fun streamWorkspaceEvents(
        workspaceId: String,
        terminalHost: Boolean = false,
    ): Flow<SseStreamSignal> = flow {
        var backoffMs = 500L
        while (currentCoroutineContext().isActive) {
            emit(SseStreamSignal.Connecting)
            var client = createPlatformHttpClient(
                trustAllCerts = config.trustAllCerts,
                isStreaming = true,
            )
            var shouldStop = false
            try {
                val url = "${config.normalizedBaseUrl}/v1/workspaces/$workspaceId/events"
                val statement = client.prepareGet(url) {
                    parameter("client_id", clientId)
                    if (terminalHost) {
                        parameter("terminal_host", "1")
                    }
                    header(HttpHeaders.Accept, "text/event-stream")
                    header(HttpHeaders.CacheControl, "no-cache")
                    config.customHeaders.forEach { (k, v) ->
                        if (k.isNotBlank() && !k.equals("Origin", ignoreCase = true) &&
                            !k.equals("Sec-Fetch-Site", ignoreCase = true)
                        ) {
                            header(k.trim(), v.trim())
                        }
                    }
                }

                statement.execute { response ->
                    if (response.status == HttpStatusCode.Unauthorized) {
                        emit(SseStreamSignal.Unauthorized)
                        shouldStop = true
                        return@execute
                    }
                    if (response.status == HttpStatusCode.NotFound) {
                        emit(SseStreamSignal.WorkspaceNotFound)
                        shouldStop = true
                        return@execute
                    }
                    if (!response.status.isSuccess()) {
                        throw CrushApiException(
                            statusCode = response.status.value,
                            message = "SSE HTTP ${response.status.value}",
                            endpoint = "GET /v1/workspaces/$workspaceId/events",
                        )
                    }

                    // Connected! Reset backoff.
                    backoffMs = 500L
                    emit(SseStreamSignal.Connected)

                    val channel = response.bodyAsChannel()
                    val dataBuffer = StringBuilder()
                    while (!channel.isClosedForRead && currentCoroutineContext().isActive) {
                        // Use Int.MAX_VALUE limit so large full-snapshot Message JSON lines never trigger TooLongLineException
                        val line = channel.readUTF8Line(Int.MAX_VALUE) ?: break
                        when {
                            line.startsWith("data:") -> {
                                val payload = line.removePrefix("data:").trimStart()
                                if (dataBuffer.isNotEmpty()) dataBuffer.append('\n')
                                dataBuffer.append(payload)
                            }
                            line.isBlank() -> {
                                if (dataBuffer.isNotEmpty()) {
                                    val json = dataBuffer.toString()
                                    dataBuffer.clear()
                                    runCatching { parseSseEventLine(json) }.getOrNull()?.let { evt ->
                                        emit(SseStreamSignal.Event(evt))
                                    }
                                }
                            }
                        }
                    }
                    if (dataBuffer.isNotEmpty()) {
                        runCatching { parseSseEventLine(dataBuffer.toString()) }.getOrNull()?.let { evt ->
                            emit(SseStreamSignal.Event(evt))
                        }
                    }
                }

                if (shouldStop) break

                emit(SseStreamSignal.Disconnected("Stream closed by server", backoffMs))
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val reason = t.message?.takeIf { it.isNotBlank() } ?: t::class.simpleName ?: "Connection lost"
                emit(SseStreamSignal.Disconnected(reason, backoffMs))
            } finally {
                runCatching { client.close() }
            }

            if (shouldStop || !currentCoroutineContext().isActive) break
            delay(backoffMs)
            backoffMs = min(backoffMs * 2, 30_000L)
        }
    }

    /**
     * Crash-proof, battery-friendly SSE client for `GET /v1/bot/events`.
     * Unlike workspace events, `/v1/bot/events` sends raw [BotEvent] JSON per `data:` frame.
     */
    fun streamBotEvents(): Flow<BotSseSignal> = flow {
        var backoffMs = 500L
        while (currentCoroutineContext().isActive) {
            emit(BotSseSignal.Connecting)
            val client = createPlatformHttpClient(
                trustAllCerts = config.trustAllCerts,
                isStreaming = true,
            )
            var shouldStop = false
            try {
                val url = "${config.normalizedBaseUrl}/v1/bot/events"
                val statement = client.prepareGet(url) {
                    header(HttpHeaders.Accept, "text/event-stream")
                    header(HttpHeaders.CacheControl, "no-cache")
                    config.customHeaders.forEach { (k, v) ->
                        if (k.isNotBlank() && !k.equals("Origin", ignoreCase = true) &&
                            !k.equals("Sec-Fetch-Site", ignoreCase = true)
                        ) {
                            header(k.trim(), v.trim())
                        }
                    }
                }

                statement.execute { response ->
                    if (response.status == HttpStatusCode.Unauthorized) {
                        emit(BotSseSignal.Unauthorized)
                        shouldStop = true
                        return@execute
                    }
                    if (response.status == HttpStatusCode.ServiceUnavailable || response.status == HttpStatusCode.NotFound) {
                        emit(BotSseSignal.BotUnavailable)
                        shouldStop = true
                        return@execute
                    }
                    if (!response.status.isSuccess()) {
                        throw CrushApiException(
                            statusCode = response.status.value,
                            message = "Bot SSE HTTP ${response.status.value}",
                            endpoint = "GET /v1/bot/events",
                        )
                    }

                    backoffMs = 500L
                    emit(BotSseSignal.Connected)

                    val channel = response.bodyAsChannel()
                    val dataBuffer = StringBuilder()
                    while (!channel.isClosedForRead && currentCoroutineContext().isActive) {
                        val line = channel.readUTF8Line(Int.MAX_VALUE) ?: break
                        when {
                            line.startsWith("data:") -> {
                                val payload = line.removePrefix("data:").trimStart()
                                if (dataBuffer.isNotEmpty()) dataBuffer.append('\n')
                                dataBuffer.append(payload)
                            }
                            line.isBlank() -> {
                                if (dataBuffer.isNotEmpty()) {
                                    val json = dataBuffer.toString()
                                    dataBuffer.clear()
                                    parseBotSseEventLine(json)?.let { evt ->
                                        emit(BotSseSignal.Event(evt))
                                    }
                                }
                            }
                        }
                    }
                    if (dataBuffer.isNotEmpty()) {
                        parseBotSseEventLine(dataBuffer.toString())?.let { evt ->
                            emit(BotSseSignal.Event(evt))
                        }
                    }
                }

                if (shouldStop) break

                emit(BotSseSignal.Disconnected("Stream closed by server", backoffMs))
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val reason = t.message?.takeIf { it.isNotBlank() } ?: t::class.simpleName ?: "Connection lost"
                emit(BotSseSignal.Disconnected(reason, backoffMs))
            } finally {
                runCatching { client.close() }
            }

            if (shouldStop || !currentCoroutineContext().isActive) break
            delay(backoffMs)
            backoffMs = min(backoffMs * 2, 30_000L)
        }
    }
}
