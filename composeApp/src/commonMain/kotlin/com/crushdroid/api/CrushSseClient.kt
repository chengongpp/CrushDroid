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
}

/**
 * Resilient SSE client for `GET /v1/workspaces/{id}/events?client_id=<uuid>`.
 *
 * Parses Crush's single-line `data: <json>` frames, supports automatic
 * exponential backoff reconnection (250ms..10s), and emits [SseStreamSignal.WorkspaceNotFound]
 * when HTTP 404 indicates the workspace was reaped or the server restarted.
 */
class CrushSseClient(
    private val config: ServerConnectionConfig,
    private val clientId: String,
) {
    fun streamWorkspaceEvents(
        workspaceId: String,
        terminalHost: Boolean = false,
    ): Flow<SseStreamSignal> = flow {
        val client = createPlatformHttpClient(
            trustAllCerts = config.trustAllCerts,
            isStreaming = true,
        )
        var backoffMs = 250L
        try {
            while (currentCoroutineContext().isActive) {
                emit(SseStreamSignal.Connecting)
                try {
                    val url = "${config.normalizedBaseUrl}/v1/workspaces/$workspaceId/events"
                    val statement = client.prepareGet(url) {
                        parameter("client_id", clientId)
                        if (terminalHost) {
                            parameter("terminal_host", "1")
                        }
                        header(HttpHeaders.Accept, "text/event-stream")
                        header(HttpHeaders.CacheControl, "no-cache")
                        header(HttpHeaders.Connection, "keep-alive")
                        config.customHeaders.forEach { (k, v) ->
                            if (k.isNotBlank() && !k.equals("Origin", ignoreCase = true) &&
                                !k.equals("Sec-Fetch-Site", ignoreCase = true)
                            ) {
                                header(k.trim(), v.trim())
                            }
                        }
                    }

                    var shouldStop = false
                    statement.execute { response ->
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
                        backoffMs = 250L
                        emit(SseStreamSignal.Connected)

                        val channel = response.bodyAsChannel()
                        val dataBuffer = StringBuilder()
                        while (!channel.isClosedForRead && currentCoroutineContext().isActive) {
                            val line = channel.readUTF8Line() ?: break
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
                                        parseSseEventLine(json)?.let { evt ->
                                            emit(SseStreamSignal.Event(evt))
                                        }
                                    }
                                }
                                // Ignore comments (:) or unknown SSE fields
                            }
                        }
                        // Flush any trailing data frame if stream closed without trailing blank line
                        if (dataBuffer.isNotEmpty()) {
                            parseSseEventLine(dataBuffer.toString())?.let { evt ->
                                emit(SseStreamSignal.Event(evt))
                            }
                        }
                    }

                    if (shouldStop) break

                    emit(SseStreamSignal.Disconnected("Stream closed by server", backoffMs))
                    delay(backoffMs)
                    backoffMs = min(backoffMs * 2, 10_000L)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    emit(SseStreamSignal.Disconnected(e.message ?: "Connection lost", backoffMs))
                    delay(backoffMs)
                    backoffMs = min(backoffMs * 2, 10_000L)
                }
            }
        } finally {
            client.close()
        }
    }
}
