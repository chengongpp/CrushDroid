package com.crushdroid.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import com.crushdroid.platform.createPlatformHttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import io.ktor.http.isSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

private val webFontsState = MutableStateFlow(CrushFontFamilies())
private var webFontsLoadStarted = false

private suspend fun fetchFontBytes(url: String): ByteArray? {
    val client = createPlatformHttpClient(trustAllCerts = false, isStreaming = false)
    return try {
        val resp = client.get(url)
        if (resp.status.isSuccess()) resp.readRawBytes() else null
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { client.close() }
    }
}

@Composable
actual fun rememberSarasaFontFamilies(): CrushFontFamilies {
    val families by webFontsState.collectAsState()
    LaunchedEffect(Unit) {
        if (webFontsLoadStarted) return@LaunchedEffect
        webFontsLoadStarted = true
        coroutineScope {
            val uiRegDef = async { fetchFontBytes("fonts/sarasa_ui_sc_regular.ttf") }
            val uiSemiDef = async { fetchFontBytes("fonts/sarasa_ui_sc_semibold.ttf") }
            val monoRegDef = async { fetchFontBytes("fonts/sarasa_mono_sc_regular.ttf") }
            val monoSemiDef = async { fetchFontBytes("fonts/sarasa_mono_sc_semibold.ttf") }

            val uiReg = uiRegDef.await()
            val uiSemi = uiSemiDef.await() ?: uiReg
            val monoReg = monoRegDef.await()
            val monoSemi = monoSemiDef.await() ?: monoReg

            val uiFamily = if (uiReg != null && uiSemi != null) {
                FontFamily(
                    Font("sarasa_ui_light", uiReg, FontWeight.Light),
                    Font("sarasa_ui_normal", uiReg, FontWeight.Normal),
                    Font("sarasa_ui_medium", uiSemi, FontWeight.Medium),
                    Font("sarasa_ui_semibold", uiSemi, FontWeight.SemiBold),
                    Font("sarasa_ui_bold", uiSemi, FontWeight.Bold),
                    Font("sarasa_ui_extrabold", uiSemi, FontWeight.ExtraBold),
                )
            } else {
                FontFamily.SansSerif
            }

            val monoFamily = if (monoReg != null && monoSemi != null) {
                FontFamily(
                    Font("sarasa_mono_light", monoReg, FontWeight.Light),
                    Font("sarasa_mono_normal", monoReg, FontWeight.Normal),
                    Font("sarasa_mono_medium", monoSemi, FontWeight.Medium),
                    Font("sarasa_mono_semibold", monoSemi, FontWeight.SemiBold),
                    Font("sarasa_mono_bold", monoSemi, FontWeight.Bold),
                    Font("sarasa_mono_extrabold", monoSemi, FontWeight.ExtraBold),
                )
            } else {
                FontFamily.Monospace
            }

            webFontsState.value = CrushFontFamilies(ui = uiFamily, mono = monoFamily)
        }
    }
    return families
}
