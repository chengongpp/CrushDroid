package com.crushdroid.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crushdroid.i18n.AppLanguage
import crushdroid.composeapp.generated.resources.Res
import crushdroid.composeapp.generated.resources.sarasa_mono_sc_regular
import crushdroid.composeapp.generated.resources.sarasa_mono_sc_semibold
import crushdroid.composeapp.generated.resources.sarasa_ui_sc_regular
import crushdroid.composeapp.generated.resources.sarasa_ui_sc_semibold
import org.jetbrains.compose.resources.Font

@Immutable
data class CrushFontFamilies(
    val ui: FontFamily = FontFamily.SansSerif,
    val mono: FontFamily = FontFamily.Monospace,
)

/**
 * Semantic typography tokens beyond Material3's default scale:
 * - Hinted Sarasa UI SC for UI chrome & editorial prose
 * - Hinted Sarasa Mono SC with OpenType `tnum` (tabular numerals) + `zero` (slashed zero)
 *   for code, diffs, terminal output, paths, counters, and badges
 * - Locale-aware leading, tracking (kerning), and optical vertical trim for Chinese vs English
 */
@Immutable
data class CrushTextStyles(
    val prose: TextStyle,
    val proseSmall: TextStyle,
    val h1: TextStyle,
    val h2: TextStyle,
    val h3: TextStyle,
    val codeBlock: TextStyle,
    val codeInline: TextStyle,
    val diffLine: TextStyle,
    val toolHeader: TextStyle,
    val toolArg: TextStyle,
    val badge: TextStyle,
    val metaFooter: TextStyle,
    val tableHeader: TextStyle,
    val tableCell: TextStyle,
    val tabularStat: TextStyle,
)

val LocalCrushFonts = staticCompositionLocalOf { CrushFontFamilies() }
val LocalCrushTextStyles = staticCompositionLocalOf {
    buildCrushTextStyles(CrushFontFamilies(), AppLanguage.EN)
}

/** Comfortable max editorial reading measure on ultra-wide screens (centered symmetrically). */
val EditorialMaxProseWidth = 880.dp

private const val OT_UI_PROSE = "kern 1, liga 1, calt 1"
private const val OT_UI_TABULAR = "kern 1, tnum 1"
private const val OT_MONO_CODE = "tnum 1, zero 1, calt 1"

private val ProseLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private val CompactLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

@Composable
fun rememberSarasaFontFamilies(): CrushFontFamilies {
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

fun buildCrushTypography(
    fonts: CrushFontFamilies,
    language: AppLanguage,
): Typography {
    val isZh = language == AppLanguage.ZH_CN
    val proseLeading = if (isZh) 23.sp else 21.5.sp
    val proseTracking = if (isZh) 0.25.sp else 0.08.sp
    val smallLeading = if (isZh) 19.sp else 17.5.sp
    val smallTracking = if (isZh) 0.2.sp else 0.1.sp

    return Typography(
        headlineSmall = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = if (isZh) 28.sp else 26.sp,
            letterSpacing = if (isZh) 0.2.sp else (-0.25).sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        titleLarge = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = if (isZh) 24.sp else 23.sp,
            letterSpacing = if (isZh) 0.15.sp else (-0.15).sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        titleMedium = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.5.sp,
            lineHeight = if (isZh) 21.sp else 20.sp,
            letterSpacing = if (isZh) 0.15.sp else 0.sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
        titleSmall = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = if (isZh) 19.sp else 18.sp,
            letterSpacing = if (isZh) 0.15.sp else 0.05.sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
        bodyLarge = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = if (isZh) 24.5.sp else 22.5.sp,
            letterSpacing = proseTracking,
            fontFeatureSettings = OT_UI_PROSE,
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.None,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        bodyMedium = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = proseLeading,
            letterSpacing = proseTracking,
            fontFeatureSettings = OT_UI_PROSE,
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.None,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        bodySmall = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            lineHeight = smallLeading,
            letterSpacing = smallTracking,
            fontFeatureSettings = OT_UI_PROSE,
            lineBreak = LineBreak.Simple,
            hyphens = Hyphens.None,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        labelLarge = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = if (isZh) 0.2.sp else 0.1.sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
        labelMedium = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.5.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
        labelSmall = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.05.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
    )
}

fun buildCrushTextStyles(
    fonts: CrushFontFamilies,
    language: AppLanguage,
): CrushTextStyles {
    val isZh = language == AppLanguage.ZH_CN
    return CrushTextStyles(
        prose = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.Normal,
            fontSize = 14.5.sp,
            lineHeight = if (isZh) 24.sp else 22.sp,
            letterSpacing = if (isZh) 0.25.sp else 0.06.sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.None,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        proseSmall = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = if (isZh) 21.sp else 19.sp,
            letterSpacing = if (isZh) 0.2.sp else 0.06.sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.None,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        h1 = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = if (isZh) 27.sp else 25.sp,
            letterSpacing = if (isZh) 0.15.sp else (-0.25).sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineBreak = LineBreak.Heading,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        h2 = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.5.sp,
            lineHeight = if (isZh) 24.sp else 22.5.sp,
            letterSpacing = if (isZh) 0.15.sp else (-0.15).sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineBreak = LineBreak.Heading,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        h3 = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.5.sp,
            lineHeight = if (isZh) 22.sp else 20.5.sp,
            letterSpacing = if (isZh) 0.15.sp else 0.sp,
            fontFeatureSettings = OT_UI_PROSE,
            lineBreak = LineBreak.Heading,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        codeBlock = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        codeInline = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = OT_MONO_CODE,
        ),
        diffLine = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            lineHeight = 17.5.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        toolHeader = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
        toolArg = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
        badge = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.35.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
        metaFooter = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.1.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
        tableHeader = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            lineHeight = if (isZh) 18.5.sp else 17.sp,
            letterSpacing = if (isZh) 0.15.sp else 0.05.sp,
            fontFeatureSettings = OT_UI_TABULAR,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        tableCell = TextStyle(
            fontFamily = fonts.ui,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            lineHeight = if (isZh) 19.sp else 17.5.sp,
            letterSpacing = if (isZh) 0.15.sp else 0.05.sp,
            fontFeatureSettings = OT_UI_TABULAR,
            lineHeightStyle = ProseLineHeightStyle,
        ),
        tabularStat = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = OT_MONO_CODE,
            lineHeightStyle = CompactLineHeightStyle,
        ),
    )
}

/**
 * Inserts subtle optical hair/thin spacing (`\u2009`) between CJK ideographs and
 * adjacent Latin letters/digits ("盘古之白" micro-typography) for prose readability.
 * Preserves existing spaces, punctuation, and URLs cleanly.
 */
internal fun applyCjkLatinSpacing(text: String): String {
    if (text.length < 2) return text
    // Quick bail-out if there are no CJK chars at all
    var hasCjk = false
    for (ch in text) {
        if (isCjkChar(ch)) {
            hasCjk = true
            break
        }
    }
    if (!hasCjk) return text

    val sb = StringBuilder(text.length + 12)
    for (i in text.indices) {
        val curr = text[i]
        if (i > 0) {
            val prev = text[i - 1]
            val cjkToLatin = isCjkChar(prev) && isLatinOrDigit(curr)
            val latinToCjk = isLatinOrDigit(prev) && isCjkChar(curr)
            if (cjkToLatin || latinToCjk) {
                sb.append('\u2009')
            }
        }
        sb.append(curr)
    }
    return sb.toString()
}

private fun isCjkChar(ch: Char): Boolean {
    val c = ch.code
    return (c in 0x4E00..0x9FFF) || (c in 0x3400..0x4DBF) || (c in 0xF900..0xFAFF)
}

private fun isLatinOrDigit(ch: Char): Boolean =
    (ch in 'A'..'Z') || (ch in 'a'..'z') || (ch in '0'..'9')
