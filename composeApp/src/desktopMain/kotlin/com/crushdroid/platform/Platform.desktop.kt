package com.crushdroid.platform

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Base64
import java.util.Properties
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

actual fun createPlatformHttpClient(
    trustAllCerts: Boolean,
    isStreaming: Boolean,
): HttpClient = HttpClient(OkHttp) {
    expectSuccess = false
    engine {
        config {
            connectTimeout(15, TimeUnit.SECONDS)
            writeTimeout(60, TimeUnit.SECONDS)
            readTimeout(if (isStreaming) 0 else 180, TimeUnit.SECONDS)
            callTimeout(if (isStreaming) 0 else 180, TimeUnit.SECONDS)
            retryOnConnectionFailure(true)
            if (trustAllCerts) {
                val trustAll = object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
                }
                val sslContext = SSLContext.getInstance("TLS").apply {
                    init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
                }
                sslSocketFactory(sslContext.socketFactory, trustAll)
                hostnameVerifier { _, _ -> true }
            }
        }
    }
}

actual fun generateUuidV4(): String = UUID.randomUUID().toString()

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun encodeBase64(bytes: ByteArray): String =
    Base64.getEncoder().encodeToString(bytes)

actual fun decodeBase64(base64: String): ByteArray =
    Base64.getDecoder().decode(base64)

actual fun createSettingsStorage(): SettingsStorage {
    val file = File(System.getProperty("user.home"), ".crushdroid/settings.properties")
    file.parentFile?.mkdirs()
    val props = Properties()
    if (file.exists()) {
        runCatching { file.inputStream().use { props.load(it) } }
    }
    return object : SettingsStorage {
        @Synchronized
        override fun getString(key: String): String? = props.getProperty(key)

        @Synchronized
        override fun putString(key: String, value: String) {
            props.setProperty(key, value)
            runCatching { file.outputStream().use { props.store(it, "CrushDroid") } }
        }

        @Synchronized
        override fun remove(key: String) {
            props.remove(key)
            runCatching { file.outputStream().use { props.store(it, "CrushDroid") } }
        }
    }
}

actual fun openExternalUrl(url: String) {
    if (url.isBlank()) return
    runCatching {
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI(url))
        }
    }
}

actual fun copyToClipboard(text: String) {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}

actual fun pickFiles(onResult: (List<PickedFile>) -> Unit) {
    SwingUtilities.invokeLater {
        val chooser = JFileChooser().apply { isMultiSelectionEnabled = true }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val picked = chooser.selectedFiles.mapNotNull { f ->
                runCatching {
                    PickedFile(
                        fileName = f.name,
                        filePath = f.absolutePath,
                        mimeType = Files.probeContentType(f.toPath()) ?: "application/octet-stream",
                        bytes = f.readBytes(),
                    )
                }.getOrNull()
            }
            onResult(picked)
        }
    }
}

actual val platformName: String = "Desktop"

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

actual fun detectDefaultLanguageCode(): String =
    java.util.Locale.getDefault().language ?: "en"

actual val isEmbeddedWebClient: Boolean = false

actual fun embeddedServerBaseUrl(): String? = null

actual inline fun <T> platformSynchronized(lock: Any, block: () -> T): T =
    kotlin.synchronized(lock, block)
