package com.crushdroid.platform

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

object AndroidPlatformBridge {
    private var appContext: Context? = null
    private var filePicker: (((List<PickedFile>) -> Unit) -> Unit)? = null

    fun init(context: Context, filePickerLauncher: ((List<PickedFile>) -> Unit) -> Unit) {
        appContext = context.applicationContext
        filePicker = filePickerLauncher
    }

    fun requireContext(): Context =
        appContext ?: error("AndroidPlatformBridge not initialized")

    fun launchPicker(onResult: (List<PickedFile>) -> Unit) {
        filePicker?.invoke(onResult)
    }
}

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
                @SuppressLint("CustomX509TrustManager")
                val trustAll = object : X509TrustManager {
                    @SuppressLint("TrustAllX509TrustManager")
                    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                    @SuppressLint("TrustAllX509TrustManager")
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
    Base64.encodeToString(bytes, Base64.NO_WRAP)

actual fun decodeBase64(base64: String): ByteArray =
    Base64.decode(base64, Base64.DEFAULT)

actual fun createSettingsStorage(): SettingsStorage {
    val prefs = AndroidPlatformBridge.requireContext()
        .getSharedPreferences("crushdroid_prefs", Context.MODE_PRIVATE)
    return object : SettingsStorage {
        override fun getString(key: String): String? = prefs.getString(key, null)
        override fun putString(key: String, value: String) {
            prefs.edit().putString(key, value).apply()
        }
        override fun remove(key: String) {
            prefs.edit().remove(key).apply()
        }
    }
}

actual fun openExternalUrl(url: String) {
    if (url.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        AndroidPlatformBridge.requireContext().startActivity(intent)
    }
}

actual fun copyToClipboard(text: String) {
    runCatching {
        val ctx = AndroidPlatformBridge.requireContext()
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Crush", text))
    }
}

actual fun pickFiles(onResult: (List<PickedFile>) -> Unit) {
    AndroidPlatformBridge.launchPicker(onResult)
}

actual val platformName: String = "Android"

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

actual fun detectDefaultLanguageCode(): String =
    java.util.Locale.getDefault().language ?: "en"

actual val isEmbeddedWebClient: Boolean = false

actual fun embeddedServerBaseUrl(): String? = null

actual inline fun <T> platformSynchronized(lock: Any, block: () -> T): T =
    kotlin.synchronized(lock, block)
