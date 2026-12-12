package com.crushdroid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.crushdroid.i18n.AppLanguage
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.ui.theme.CrushThemes
import com.crushdroid.ui.theme.LocalCrushPalette
import com.crushdroid.ui.theme.ThemePreset

@Composable
fun ThemeSwatchRow(
    preset: ThemePreset,
    selected: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCrushPalette.current
    val p = preset.palette
    val label = if (language == AppLanguage.ZH_CN) preset.nameZh else preset.name

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (selected) palette.primary.copy(alpha = 0.14f) else palette.bgBase,
                RoundedCornerShape(4.dp),
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.primary else palette.separator,
                shape = RoundedCornerShape(4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Mini 4-color swatch bar showing theme's bg / primary / secondary / accent
        Row(
            modifier = Modifier
                .border(1.dp, palette.separator, RoundedCornerShape(3.dp))
                .background(p.bgBase, RoundedCornerShape(3.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(Modifier.size(10.dp).background(p.primary, RoundedCornerShape(2.dp)))
            Box(Modifier.size(10.dp).background(p.secondary, RoundedCornerShape(2.dp)))
            Box(Modifier.size(10.dp).background(p.accent, RoundedCornerShape(2.dp)))
        }

        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.fgBase,
            modifier = Modifier.weight(1f),
        )

        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun ThemePickerDialog(
    selectedThemeId: String,
    language: AppLanguage,
    canSyncToServer: Boolean,
    onSelect: (String) -> Unit,
    onSyncToServer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = { Text(s.selectThemeTitle) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(CrushThemes.all, key = { it.id }) { preset ->
                    ThemeSwatchRow(
                        preset = preset,
                        selected = preset.id == selectedThemeId,
                        language = language,
                        onClick = { onSelect(preset.id) },
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canSyncToServer) {
                    OutlinedButton(onClick = onSyncToServer, shape = RoundedCornerShape(4.dp)) {
                        Text(s.syncThemeToServer)
                    }
                }
                Button(onClick = onDismiss, shape = RoundedCornerShape(4.dp)) {
                    Text(s.close)
                }
            }
        },
    )
}
