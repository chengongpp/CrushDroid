package com.crushdroid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.crushdroid.api.HostTheme
import com.crushdroid.i18n.AppLanguage

data class CrushPalette(
    val isLight: Boolean = false,
    val primary: Color = Color(0xFF6B50FF),          // Charple
    val secondary: Color = Color(0xFFFF60FF),        // Dolly
    val accent: Color = Color(0xFF68FFD6),           // Bok
    val keyword: Color = Color(0xFFFF84FF),          // Blush
    val bgBase: Color = Color(0xFF1A1921),           // Pepper
    val bgLeastVisible: Color = Color(0xFF23222B),   // BBQ
    val bgLessVisible: Color = Color(0xFF2E2D38),    // Char
    val bgMostVisible: Color = Color(0xFF3E3D4A),    // Iron
    val fgBase: Color = Color(0xFFECE9EE),           // Sash
    val fgSubtle: Color = Color(0xFFB5B2BE),         // Smoke
    val fgMoreSubtle: Color = Color(0xFF8A8696),     // Squid
    val fgMostSubtle: Color = Color(0xFF625F6E),     // Oyster
    val onPrimary: Color = Color(0xFFFFFAF0),        // Butter
    val separator: Color = Color(0xFF34333F),
    val destructive: Color = Color(0xFFFF577D),      // Coral
    val error: Color = Color(0xFFEB4268),            // Sriracha
    val warning: Color = Color(0xFFF5EF34),          // Mustard
    val attention: Color = Color(0xFFFF985A),        // Tang
    val busy: Color = Color(0xFFE8FF27),             // Citron
    val info: Color = Color(0xFF00A4FF),             // Malibu
    val success: Color = Color(0xFF00FFB2),          // Julep
    val yolo: Color = Color(0xFFE8FE96),             // Zest
    val plan: Color = Color(0xFF8B75FF),             // Hazy/Charple
    val diffInsertFg: Color = Color(0xFF7BC86C),
    val diffInsertBg: Color = Color(0xFF1E3222),
    val diffDeleteFg: Color = Color(0xFFE07470),
    val diffDeleteBg: Color = Color(0xFF361F22),
)

data class ThemePreset(
    val id: String,
    val name: String,
    val nameZh: String,
    val palette: CrushPalette,
)

object CrushThemes {
    const val DEFAULT_ID = "charmtone-pantera"

    val all: List<ThemePreset> = listOf(
        // 1. Official Crush default: Charmtone Pantera
        ThemePreset(
            id = "charmtone-pantera",
            name = "Charmtone Pantera",
            nameZh = "Charmtone 暗紫（默认）",
            palette = CrushPalette(),
        ),
        // 2. Official Crush built-in: Gruvbox Dark
        ThemePreset(
            id = "gruvbox-dark",
            name = "Gruvbox Dark",
            nameZh = "Gruvbox 暖暗",
            palette = CrushPalette(
                primary = Color(0xFFFABD2F),
                secondary = Color(0xFFD3869B),
                accent = Color(0xFFB8BB26),
                keyword = Color(0xFFFE8019),
                fgBase = Color(0xFFEBDBB2),
                fgSubtle = Color(0xFFBDAE93),
                fgMoreSubtle = Color(0xFFA89984),
                fgMostSubtle = Color(0xFF928374),
                onPrimary = Color(0xFF282828),
                bgBase = Color(0xFF282828),
                bgLeastVisible = Color(0xFF3C3836),
                bgLessVisible = Color(0xFF504945),
                bgMostVisible = Color(0xFF665C54),
                separator = Color(0xFF504945),
                destructive = Color(0xFFFB4934),
                error = Color(0xFFCC241D),
                warning = Color(0xFFD79921),
                attention = Color(0xFFFE8019),
                busy = Color(0xFFFABD2F),
                info = Color(0xFF83A598),
                success = Color(0xFFB8BB26),
                yolo = Color(0xFFFABD2F),
                plan = Color(0xFFD3869B),
                diffInsertFg = Color(0xFFB8BB26),
                diffInsertBg = Color(0xFF32361A),
                diffDeleteFg = Color(0xFFFB4934),
                diffDeleteBg = Color(0xFF3C201E),
            ),
        ),
        // 3. Official Crush built-in: Rosé Pine
        ThemePreset(
            id = "rose-pine",
            name = "Rosé Pine",
            nameZh = "Rosé Pine 玫瑰松",
            palette = CrushPalette(
                primary = Color(0xFFC4A7E7),
                secondary = Color(0xFFEBBCBA),
                accent = Color(0xFF9CCFD8),
                keyword = Color(0xFFEB6F92),
                fgBase = Color(0xFFE0DEF4),
                fgSubtle = Color(0xFF908CAA),
                fgMoreSubtle = Color(0xFF6E6A86),
                fgMostSubtle = Color(0xFF524F67),
                onPrimary = Color(0xFF1D1923),
                bgBase = Color(0xFF191724),
                bgLeastVisible = Color(0xFF23212E),
                bgLessVisible = Color(0xFF2F2D3B),
                bgMostVisible = Color(0xFF3F3D4C),
                separator = Color(0xFF2F2D3B),
                destructive = Color(0xFFEB6F92),
                error = Color(0xFFEB6F92),
                warning = Color(0xFFF6C177),
                attention = Color(0xFFF6C177),
                busy = Color(0xFFF6C177),
                info = Color(0xFF31748F),
                success = Color(0xFF9CCFD8),
                yolo = Color(0xFFF6C177),
                plan = Color(0xFFC4A7E7),
                diffInsertFg = Color(0xFF9CCFD8),
                diffInsertBg = Color(0xFF1F2D36),
                diffDeleteFg = Color(0xFFEB6F92),
                diffDeleteBg = Color(0xFF381E2B),
            ),
        ),
        // 4. Official Crush built-in: Rosé Pine Moon
        ThemePreset(
            id = "rose-pine-moon",
            name = "Rosé Pine Moon",
            nameZh = "Rosé Pine 月夜",
            palette = CrushPalette(
                primary = Color(0xFFC4A7E7),
                secondary = Color(0xFFEA9A97),
                accent = Color(0xFF9CCFD8),
                keyword = Color(0xFFEB6F92),
                fgBase = Color(0xFFE0DEF4),
                fgSubtle = Color(0xFF908CAA),
                fgMoreSubtle = Color(0xFF6E6A86),
                fgMostSubtle = Color(0xFF56526E),
                onPrimary = Color(0xFF1D1923),
                bgBase = Color(0xFF232136),
                bgLeastVisible = Color(0xFF2C2A40),
                bgLessVisible = Color(0xFF38364B),
                bgMostVisible = Color(0xFF47455A),
                separator = Color(0xFF38364B),
                destructive = Color(0xFFEB6F92),
                error = Color(0xFFEB6F92),
                warning = Color(0xFFF6C177),
                attention = Color(0xFFF6C177),
                busy = Color(0xFFF6C177),
                info = Color(0xFF3E8FB0),
                success = Color(0xFF9CCFD8),
                yolo = Color(0xFFF6C177),
                plan = Color(0xFFC4A7E7),
                diffInsertFg = Color(0xFF9CCFD8),
                diffInsertBg = Color(0xFF263544),
                diffDeleteFg = Color(0xFFEB6F92),
                diffDeleteBg = Color(0xFF3F2337),
            ),
        ),
        // 5. Official Crush built-in: Rosé Pine Dawn (Light)
        ThemePreset(
            id = "rose-pine-dawn",
            name = "Rosé Pine Dawn (Light)",
            nameZh = "Rosé Pine 晨曦（浅色）",
            palette = CrushPalette(
                isLight = true,
                primary = Color(0xFF907AA9),
                secondary = Color(0xFFD7827E),
                accent = Color(0xFF56949F),
                keyword = Color(0xFFB4637A),
                fgBase = Color(0xFF464261),
                fgSubtle = Color(0xFF575279),
                fgMoreSubtle = Color(0xFF797593),
                fgMostSubtle = Color(0xFF9893A5),
                onPrimary = Color(0xFFFAF4ED),
                bgBase = Color(0xFFFAF4ED),
                bgLeastVisible = Color(0xFFF2E9E1),
                bgLessVisible = Color(0xFFDFDAD9),
                bgMostVisible = Color(0xFFCECACD),
                separator = Color(0xFFCECACD),
                destructive = Color(0xFFB4637A),
                error = Color(0xFFB4637A),
                warning = Color(0xFFEA9D34),
                attention = Color(0xFF9C6A2B),
                busy = Color(0xFFEA9D34),
                info = Color(0xFF286983),
                success = Color(0xFF286983),
                yolo = Color(0xFF9C6A2B),
                plan = Color(0xFF907AA9),
                diffInsertFg = Color(0xFF286983),
                diffInsertBg = Color(0xFFDCEAE8),
                diffDeleteFg = Color(0xFFB4637A),
                diffDeleteBg = Color(0xFFF2DCE0),
            ),
        ),
        // 6. Official Crush built-in: Keanu (Matrix)
        ThemePreset(
            id = "keanu",
            name = "Keanu (Matrix)",
            nameZh = "Keanu 黑客帝国绿",
            palette = CrushPalette(
                primary = Color(0xFF00FF41),
                secondary = Color(0xFF7DFFA6),
                accent = Color(0xFF00D78F),
                keyword = Color(0xFFC8FF4D),
                fgBase = Color(0xFF00FF41),
                fgSubtle = Color(0xFF00D447),
                fgMoreSubtle = Color(0xFF00A838),
                fgMostSubtle = Color(0xFF008A30),
                onPrimary = Color(0xFF001507),
                bgBase = Color(0xFF000000),
                bgLeastVisible = Color(0xFF0E2415),
                bgLessVisible = Color(0xFF183C22),
                bgMostVisible = Color(0xFF24572F),
                separator = Color(0xFF183C22),
                destructive = Color(0xFFFF5252),
                error = Color(0xFFD43D3D),
                warning = Color(0xFFB8D43D),
                attention = Color(0xFFFF9F43),
                busy = Color(0xFFC8FF4D),
                info = Color(0xFF00D9C3),
                success = Color(0xFF00FF41),
                yolo = Color(0xFFC8FF4D),
                plan = Color(0xFF4DFFB8),
                diffInsertFg = Color(0xFF00FF41),
                diffInsertBg = Color(0xFF0B2E16),
                diffDeleteFg = Color(0xFFFF5252),
                diffDeleteBg = Color(0xFF331111),
            ),
        ),
        // 7. Official Crush built-in: KITT
        ThemePreset(
            id = "kitt",
            name = "KITT",
            nameZh = "KITT 霓虹绯红",
            palette = CrushPalette(
                primary = Color(0xFFFF3535),
                secondary = Color(0xFFFFBF47),
                accent = Color(0xFFFF8A38),
                keyword = Color(0xFFFF6969),
                fgBase = Color(0xFFF7F4F2),
                fgSubtle = Color(0xFFD0C2C2),
                fgMoreSubtle = Color(0xFFA18989),
                fgMostSubtle = Color(0xFF806565),
                onPrimary = Color(0xFF160000),
                bgBase = Color(0xFF080609),
                bgLeastVisible = Color(0xFF1E1015),
                bgLessVisible = Color(0xFF35151C),
                bgMostVisible = Color(0xFF592028),
                separator = Color(0xFF7A2933),
                destructive = Color(0xFFFF4545),
                error = Color(0xFFFF6565),
                warning = Color(0xFFFFC247),
                attention = Color(0xFFFF8A38),
                busy = Color(0xFFFFC247),
                info = Color(0xFFFFBF47),
                success = Color(0xFF6EE5A4),
                yolo = Color(0xFFDF932B),
                plan = Color(0xFF6EE5A4),
                diffInsertFg = Color(0xFF8AEFB4),
                diffInsertBg = Color(0xFF10291D),
                diffDeleteFg = Color(0xFFFF7777),
                diffDeleteBg = Color(0xFF391319),
            ),
        ),
        // 8. Tokyo Night
        ThemePreset(
            id = "tokyo-night",
            name = "Tokyo Night",
            nameZh = "Tokyo Night 东京夜",
            palette = CrushPalette(
                primary = Color(0xFF7AA2F7),
                secondary = Color(0xFFBB9AF7),
                accent = Color(0xFF7DCFFF),
                keyword = Color(0xFFFF757F),
                fgBase = Color(0xFFC0CAF5),
                fgSubtle = Color(0xFFA9B1D6),
                fgMoreSubtle = Color(0xFF787C99),
                fgMostSubtle = Color(0xFF565F89),
                onPrimary = Color(0xFF1A1B26),
                bgBase = Color(0xFF1A1B26),
                bgLeastVisible = Color(0xFF24283B),
                bgLessVisible = Color(0xFF2F3549),
                bgMostVisible = Color(0xFF414868),
                separator = Color(0xFF2F3549),
                destructive = Color(0xFFF7768E),
                error = Color(0xFFF7768E),
                warning = Color(0xFFE0AF68),
                attention = Color(0xFFFF9E64),
                busy = Color(0xFFE0AF68),
                info = Color(0xFF7DCFFF),
                success = Color(0xFF9ECE6A),
                yolo = Color(0xFFE0AF68),
                plan = Color(0xFFBB9AF7),
                diffInsertFg = Color(0xFF9ECE6A),
                diffInsertBg = Color(0xFF20303B),
                diffDeleteFg = Color(0xFFF7768E),
                diffDeleteBg = Color(0xFF37222C),
            ),
        ),
        // 9. Catppuccin Mocha
        ThemePreset(
            id = "catppuccin-mocha",
            name = "Catppuccin Mocha",
            nameZh = "Catppuccin 摩卡",
            palette = CrushPalette(
                primary = Color(0xFFCBA6F7),
                secondary = Color(0xFFF5C2E7),
                accent = Color(0xFF94E2D5),
                keyword = Color(0xFFF38BA8),
                fgBase = Color(0xFFCDD6F4),
                fgSubtle = Color(0xFFBAC2DE),
                fgMoreSubtle = Color(0xFF9399B2),
                fgMostSubtle = Color(0xFF6C7086),
                onPrimary = Color(0xFF1E1E2E),
                bgBase = Color(0xFF1E1E2E),
                bgLeastVisible = Color(0xFF28283C),
                bgLessVisible = Color(0xFF313244),
                bgMostVisible = Color(0xFF45475A),
                separator = Color(0xFF313244),
                destructive = Color(0xFFF38BA8),
                error = Color(0xFFF38BA8),
                warning = Color(0xFFF9E2AF),
                attention = Color(0xFFFAB387),
                busy = Color(0xFFF9E2AF),
                info = Color(0xFF89B4FA),
                success = Color(0xFFA6E3A1),
                yolo = Color(0xFFF9E2AF),
                plan = Color(0xFFCBA6F7),
                diffInsertFg = Color(0xFFA6E3A1),
                diffInsertBg = Color(0xFF24352B),
                diffDeleteFg = Color(0xFFF38BA8),
                diffDeleteBg = Color(0xFF3C232D),
            ),
        ),
        // 10. Nord
        ThemePreset(
            id = "nord",
            name = "Nord",
            nameZh = "Nord 北欧冷灰",
            palette = CrushPalette(
                primary = Color(0xFF88C0D0),
                secondary = Color(0xFFB48EAD),
                accent = Color(0xFFA3BE8C),
                keyword = Color(0xFF81A1C1),
                fgBase = Color(0xFFECEFF4),
                fgSubtle = Color(0xFFD8DEE9),
                fgMoreSubtle = Color(0xFF9AA7B8),
                fgMostSubtle = Color(0xFF6B778D),
                onPrimary = Color(0xFF2E3440),
                bgBase = Color(0xFF2E3440),
                bgLeastVisible = Color(0xFF3B4252),
                bgLessVisible = Color(0xFF434C5E),
                bgMostVisible = Color(0xFF4C566A),
                separator = Color(0xFF434C5E),
                destructive = Color(0xFFBF616A),
                error = Color(0xFFBF616A),
                warning = Color(0xFFEBCB8B),
                attention = Color(0xFFD08770),
                busy = Color(0xFFEBCB8B),
                info = Color(0xFF81A1C1),
                success = Color(0xFFA3BE8C),
                yolo = Color(0xFFEBCB8B),
                plan = Color(0xFFB48EAD),
                diffInsertFg = Color(0xFFA3BE8C),
                diffInsertBg = Color(0xFF344139),
                diffDeleteFg = Color(0xFFBF616A),
                diffDeleteBg = Color(0xFF443138),
            ),
        ),
    )

    fun byId(id: String?): ThemePreset =
        all.firstOrNull { it.id == id } ?: all.first()

    fun toHostTheme(preset: ThemePreset): HostTheme {
        val p = preset.palette
        fun Color.toHex(): String {
            val r = (red * 255).toInt().coerceIn(0, 255)
            val g = (green * 255).toInt().coerceIn(0, 255)
            val b = (blue * 255).toInt().coerceIn(0, 255)
            return "#" + r.toString(16).padStart(2, '0') +
                g.toString(16).padStart(2, '0') +
                b.toString(16).padStart(2, '0')
        }
        return HostTheme(
            name = preset.name,
            source = "CrushDroid",
            palette = mapOf(
                "primary" to p.primary.toHex(),
                "secondary" to p.secondary.toHex(),
                "accent" to p.accent.toHex(),
                "bg_base" to p.bgBase.toHex(),
                "bg_least_visible" to p.bgLeastVisible.toHex(),
                "bg_less_visible" to p.bgLessVisible.toHex(),
                "bg_most_visible" to p.bgMostVisible.toHex(),
                "fg_base" to p.fgBase.toHex(),
                "fg_subtle" to p.fgSubtle.toHex(),
                "separator" to p.separator.toHex(),
                "error" to p.error.toHex(),
                "success" to p.success.toHex(),
                "warning" to p.warning.toHex(),
                "info" to p.info.toHex(),
                "yolo" to p.yolo.toHex(),
                "plan" to p.plan.toHex(),
            ),
        )
    }
}

val LocalCrushPalette = staticCompositionLocalOf { CrushPalette() }

fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val cleaned = hex.trim().removePrefix("#")
    val value = cleaned.toLongOrNull(16) ?: return null
    return when (cleaned.length) {
        6 -> Color((0xFF000000L or value))
        8 -> Color(value)
        else -> null
    }
}

fun CrushPalette.applyHostTheme(hostTheme: HostTheme?): CrushPalette {
    val p = hostTheme?.palette ?: return this
    return copy(
        primary = parseHexColorOrNull(p["primary"]) ?: primary,
        secondary = parseHexColorOrNull(p["secondary"]) ?: secondary,
        accent = parseHexColorOrNull(p["accent"]) ?: accent,
        bgBase = parseHexColorOrNull(p["bg_base"]) ?: bgBase,
        bgLeastVisible = parseHexColorOrNull(p["bg_least_visible"]) ?: bgLeastVisible,
        bgLessVisible = parseHexColorOrNull(p["bg_less_visible"]) ?: bgLessVisible,
        bgMostVisible = parseHexColorOrNull(p["bg_most_visible"]) ?: bgMostVisible,
        fgBase = parseHexColorOrNull(p["fg_base"]) ?: fgBase,
        fgSubtle = parseHexColorOrNull(p["fg_subtle"]) ?: fgSubtle,
        separator = parseHexColorOrNull(p["separator"]) ?: separator,
        error = parseHexColorOrNull(p["error"]) ?: error,
        success = parseHexColorOrNull(p["success"]) ?: success,
        warning = parseHexColorOrNull(p["warning"]) ?: warning,
        info = parseHexColorOrNull(p["info"]) ?: info,
        yolo = parseHexColorOrNull(p["yolo"]) ?: yolo,
        plan = parseHexColorOrNull(p["plan"]) ?: plan,
    )
}

@Composable
fun CrushTheme(
    themeId: String = CrushThemes.DEFAULT_ID,
    language: AppLanguage = AppLanguage.EN,
    hostTheme: HostTheme? = null,
    content: @Composable () -> Unit,
) {
    val preset = CrushThemes.byId(themeId)
    val palette = preset.palette.applyHostTheme(hostTheme)
    val fonts = rememberSarasaFontFamilies()
    val typography = remember(fonts, language) { buildCrushTypography(fonts, language) }
    val textStyles = remember(fonts, language) { buildCrushTextStyles(fonts, language) }

    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primary.copy(alpha = 0.16f),
            onPrimaryContainer = palette.fgBase,
            secondary = palette.secondary,
            onSecondary = palette.onPrimary,
            secondaryContainer = palette.secondary.copy(alpha = 0.16f),
            onSecondaryContainer = palette.fgBase,
            tertiary = palette.accent,
            onTertiary = palette.onPrimary,
            background = palette.bgBase,
            onBackground = palette.fgBase,
            surface = palette.bgLeastVisible,
            onSurface = palette.fgBase,
            surfaceVariant = palette.bgLessVisible,
            onSurfaceVariant = palette.fgSubtle,
            surfaceContainerLowest = palette.bgBase,
            surfaceContainerLow = palette.bgLeastVisible,
            surfaceContainer = palette.bgLessVisible,
            surfaceContainerHigh = palette.bgMostVisible,
            outline = palette.separator,
            outlineVariant = palette.separator.copy(alpha = 0.6f),
            error = palette.error,
            onError = palette.onPrimary,
            errorContainer = palette.error.copy(alpha = 0.16f),
            onErrorContainer = palette.fgBase,
        )
    } else {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primary.copy(alpha = 0.22f),
            onPrimaryContainer = palette.fgBase,
            secondary = palette.secondary,
            onSecondary = palette.bgBase,
            secondaryContainer = palette.secondary.copy(alpha = 0.18f),
            onSecondaryContainer = palette.fgBase,
            tertiary = palette.accent,
            onTertiary = palette.bgBase,
            background = palette.bgBase,
            onBackground = palette.fgBase,
            surface = palette.bgLeastVisible,
            onSurface = palette.fgBase,
            surfaceVariant = palette.bgLessVisible,
            onSurfaceVariant = palette.fgSubtle,
            surfaceContainerLowest = palette.bgBase,
            surfaceContainerLow = palette.bgLeastVisible,
            surfaceContainer = palette.bgLessVisible,
            surfaceContainerHigh = palette.bgMostVisible,
            outline = palette.separator,
            outlineVariant = palette.separator.copy(alpha = 0.6f),
            error = palette.error,
            onError = palette.onPrimary,
            errorContainer = palette.error.copy(alpha = 0.2f),
            onErrorContainer = palette.fgBase,
        )
    }

    CompositionLocalProvider(
        LocalCrushPalette provides palette,
        LocalCrushFonts provides fonts,
        LocalCrushTextStyles provides textStyles,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
