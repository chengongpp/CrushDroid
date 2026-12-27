package com.crushdroid.platform

import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineDispatcher

data class PickedFile(
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val bytes: ByteArray,
)

interface SettingsStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

expect fun createPlatformHttpClient(
    trustAllCerts: Boolean,
    isStreaming: Boolean,
): HttpClient

expect fun generateUuidV4(): String

expect fun currentTimeMillis(): Long

expect fun encodeBase64(bytes: ByteArray): String

expect fun decodeBase64(base64: String): ByteArray

expect fun createSettingsStorage(): SettingsStorage

expect fun openExternalUrl(url: String)

expect fun copyToClipboard(text: String)

expect fun pickFiles(onResult: (List<PickedFile>) -> Unit)

expect val platformName: String

expect val ioDispatcher: CoroutineDispatcher

expect fun detectDefaultLanguageCode(): String

/** True when compiled as the Web UI embedded directly inside `crush server` / `crush bot`. */
expect val isEmbeddedWebClient: Boolean

/** Returns the same-origin server base URL (e.g. `window.location.origin`) on embedded Web, or null elsewhere. */
expect fun embeddedServerBaseUrl(): String?

/** Cross-platform critical section helper (JVM `synchronized`, no-op on single-threaded WasmJs). */
expect inline fun <T> platformSynchronized(lock: Any, block: () -> T): T
