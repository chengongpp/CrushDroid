package com.crushdroid.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import crushdroid.composeapp.generated.resources.Res
import crushdroid.composeapp.generated.resources.sarasa_mono_sc_regular
import crushdroid.composeapp.generated.resources.sarasa_mono_sc_semibold
import crushdroid.composeapp.generated.resources.sarasa_ui_sc_regular
import crushdroid.composeapp.generated.resources.sarasa_ui_sc_semibold
import org.jetbrains.compose.resources.Font

@Composable
actual fun rememberSarasaFontFamilies(): CrushFontFamilies {
    val ui = FontFamily(
        Font(Res.font.sarasa_ui_sc_regular, FontWeight.Light),
        Font(Res.font.sarasa_ui_sc_regular, FontWeight.Normal),
        Font(Res.font.sarasa_ui_sc_semibold, FontWeight.Medium),
        Font(Res.font.sarasa_ui_sc_semibold, FontWeight.SemiBold),
        Font(Res.font.sarasa_ui_sc_semibold, FontWeight.Bold),
        Font(Res.font.sarasa_ui_sc_semibold, FontWeight.ExtraBold),
    )
    val mono = FontFamily(
        Font(Res.font.sarasa_mono_sc_regular, FontWeight.Light),
        Font(Res.font.sarasa_mono_sc_regular, FontWeight.Normal),
        Font(Res.font.sarasa_mono_sc_semibold, FontWeight.Medium),
        Font(Res.font.sarasa_mono_sc_semibold, FontWeight.SemiBold),
        Font(Res.font.sarasa_mono_sc_semibold, FontWeight.Bold),
        Font(Res.font.sarasa_mono_sc_semibold, FontWeight.ExtraBold),
    )
    return CrushFontFamilies(ui = ui, mono = mono)
}
