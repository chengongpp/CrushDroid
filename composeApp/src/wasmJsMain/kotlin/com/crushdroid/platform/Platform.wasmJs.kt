package com.crushdroid.platform

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.get
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.files.FileReader
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random

@JsFun("() => Date.now()")
private external fun jsDateNow(): Double

@JsFun("(text) => { try { if (navigator.clipboard && navigator.clipboard.writeText) { navigator.clipboard.writeText(text); return true; } } catch (e) {} return false; }")
private external fun jsCopyClipboardAsync(text: String): Boolean

@JsFun("() => { try { return document.execCommand('copy'); } catch (e) { return false; } }")
private external fun jsExecCommandCopy(): Boolean

@JsFun("(url) => { window.open(url, '_blank', 'noopener,noreferrer'); }")
private external fun jsOpenExternalUrl(url: String)

actual fun createPlatformHttpClient(
    trustAllCerts: Boolean,
    isStreaming: Boolean,
): HttpClient = HttpClient(Js) {
    expectSuccess = false
}

actual fun generateUuidV4(): String {
    val bytes = Random.Default.nextBytes(16)
    bytes[6] = ((bytes[6].toInt() and 0x0f) or 0x40).toByte()
    bytes[8] = ((bytes[8].toInt() and 0x3f) or 0x80).toByte()
    val hex = "0123456789abcdef"
    val sb = StringBuilder(36)
    for (i in 0 until 16) {
        if (i == 4 || i == 6 || i == 8 || i == 10) sb.append('-')
        val v = bytes[i].toInt() and 0xff
        sb.append(hex[v ushr 4])
        sb.append(hex[v and 0x0f])
    }
    return sb.toString()
}

actual fun currentTimeMillis(): Long = jsDateNow().toLong()

@OptIn(ExperimentalEncodingApi::class)
actual fun encodeBase64(bytes: ByteArray): String = Base64.Default.encode(bytes)

@OptIn(ExperimentalEncodingApi::class)
actual fun decodeBase64(base64: String): ByteArray = Base64.Default.decode(base64.trim())

actual fun createSettingsStorage(): SettingsStorage {
    val memoryFallback = LinkedHashMap<String, String>()
    return object : SettingsStorage {
        override fun getString(key: String): String? =
            runCatching { window.localStorage.getItem(key) }.getOrElse { memoryFallback[key] }

        override fun putString(key: String, value: String) {
            memoryFallback[key] = value
            runCatching { window.localStorage.setItem(key, value) }
        }

        override fun remove(key: String) {
            memoryFallback.remove(key)
            runCatching { window.localStorage.removeItem(key) }
        }
    }
}

actual fun openExternalUrl(url: String) {
    if (url.isBlank()) return
    runCatching { jsOpenExternalUrl(url) }
}

actual fun copyToClipboard(text: String) {
    if (runCatching { jsCopyClipboardAsync(text) }.getOrDefault(false)) return
    // Fallback for non-HTTPS LAN origins where navigator.clipboard is restricted
    runCatching {
        val ta = document.createElement("textarea") as HTMLTextAreaElement
        ta.value = text
        ta.style.position = "fixed"
        ta.style.opacity = "0"
        document.body?.appendChild(ta)
        ta.focus()
        ta.select()
        jsExecCommandCopy()
        document.body?.removeChild(ta)
    }
}

actual fun pickFiles(onResult: (List<PickedFile>) -> Unit) {
    val input = document.createElement("input") as HTMLInputElement
    input.type = "file"
    input.multiple = true
    input.style.display = "none"
    document.body?.appendChild(input)

    input.onchange = {
        val fileList = input.files
        val count = fileList?.length ?: 0
        if (count == 0) {
            document.body?.removeChild(input)
        } else {
            val results = mutableListOf<PickedFile>()
            var remaining = count
            for (i in 0 until count) {
                val file = fileList?.item(i)
                if (file == null) {
                    remaining--
                    if (remaining == 0) {
                        document.body?.removeChild(input)
                        onResult(results)
                    }
                    continue
                }
                val reader = FileReader()
                reader.onload = {
                    val buf = reader.result?.unsafeCast<ArrayBuffer>()
                    if (buf != null) {
                        val int8 = Int8Array(buf)
                        val bytes = ByteArray(int8.length) { idx -> int8[idx] }
                        results.add(
                            PickedFile(
                                fileName = file.name,
                                filePath = file.name,
                                mimeType = file.type.ifBlank { "application/octet-stream" },
                                bytes = bytes,
                            ),
                        )
                    }
                    remaining--
                    if (remaining == 0) {
                        document.body?.removeChild(input)
                        onResult(results)
                    }
                }
                reader.onerror = {
                    remaining--
                    if (remaining == 0) {
                        document.body?.removeChild(input)
                        onResult(results)
                    }
                }
                reader.readAsArrayBuffer(file)
            }
        }
    }

    input.click()
}

actual val platformName: String = "Web"

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.Default

actual fun detectDefaultLanguageCode(): String =
    runCatching { window.navigator.language }.getOrNull().orEmpty().ifBlank { "en" }

actual val isEmbeddedWebClient: Boolean = true

actual fun embeddedServerBaseUrl(): String? =
    runCatching { window.location.origin }.getOrNull()?.takeIf { it.isNotBlank() && it != "null" }

actual inline fun <T> platformSynchronized(lock: Any, block: () -> T): T = block()
