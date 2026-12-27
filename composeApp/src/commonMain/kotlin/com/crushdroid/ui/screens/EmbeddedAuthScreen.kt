package com.crushdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.platform.embeddedServerBaseUrl
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.ui.components.ThemePickerDialog
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette

/**
 * Embedded Web UI authentication screen.
 *
 * Unlike [ConnectScreen] (Android/Desktop), the embedded Web UI is served directly by
 * `crush server` / `crush bot` on the same origin: there is NO server selector or URL input.
 * Instead, it either connects automatically when no token is configured, or prompts for
 * Crush server's native API Key (`CRUSH_SERVER_AUTH_TOKEN` -> `Authorization: Bearer <token>`).
 */
@Composable
fun EmbeddedAuthScreen(
    state: CrushUiState,
    store: CrushStore,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    var apiKey by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var rememberKey by remember { mutableStateOf(true) }
    var showThemePicker by remember { mutableStateOf(false) }

    val origin = remember { embeddedServerBaseUrl().orEmpty() }
    val hostDisplay = remember(origin) {
        origin.removePrefix("http://").removePrefix("https://").ifBlank { "localhost" }
    }
    val isHttps = remember(origin) { origin.startsWith("https://", ignoreCase = true) }

    val submit: () -> Unit = {
        if (!state.isConnecting) {
            if (state.embeddedAuthRequired) {
                if (apiKey.isNotBlank()) {
                    store.connectEmbeddedWeb(apiKey = apiKey, rememberKey = rememberKey, isAutoProbe = false)
                }
            } else {
                store.connectEmbeddedWeb(apiKey = "", rememberKey = false, isAutoProbe = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Compact Banner Header with Theme + Language Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            palette.primary.copy(alpha = 0.24f),
                            palette.secondary.copy(alpha = 0.14f),
                            palette.bgBase,
                        ),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "CRUSH",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = fonts.mono,
                    letterSpacing = 2.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.secondary,
                modifier = Modifier.weight(1f),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.bgLeastVisible,
                    modifier = Modifier
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .clickable { showThemePicker = true },
                ) {
                    Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
                        Icon(
                            Icons.Outlined.Palette,
                            contentDescription = s.themeLabel,
                            tint = palette.secondary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.bgLeastVisible,
                    modifier = Modifier
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .clickable { store.toggleLanguage() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Outlined.Translate, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                        Text(state.language.label, style = MaterialTheme.typography.labelSmall, color = palette.fgBase)
                    }
                }
            }
        }

        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        // Centered Auth / Probe Panel
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (state.embeddedProbing) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = palette.primary,
                    )
                    Text(
                        text = s.embeddedProbingServer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.fgSubtle,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (state.embeddedAuthRequired) Icons.Outlined.Key else Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = if (state.embeddedAuthRequired) palette.secondary else palette.warning,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = s.embeddedAuthTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.fgBase,
                        )
                    }

                    // Read-only current server origin pill (no server selection)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bgBase, RoundedCornerShape(4.dp))
                            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isHttps) Icons.Outlined.Lock else Icons.Outlined.Dns,
                            contentDescription = null,
                            tint = if (isHttps) palette.success else palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.embeddedCurrentHostLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.fgMoreSubtle,
                            )
                            Text(
                                text = hostDisplay,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = fonts.mono),
                                color = palette.fgBase,
                            )
                        }
                    }

                    if (state.embeddedAuthRequired) {
                        Text(
                            text = s.embeddedAuthDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.fgSubtle,
                        )

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text(s.embeddedApiKeyLabel) },
                            placeholder = { Text(s.embeddedApiKeyPlaceholder) },
                            singleLine = true,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = null,
                                        tint = palette.fgSubtle,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown &&
                                        (event.key == Key.Enter || event.key == Key.NumPadEnter)
                                    ) {
                                        submit()
                                        true
                                    } else {
                                        false
                                    }
                                },
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { rememberKey = !rememberKey },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Checkbox(
                                checked = rememberKey,
                                onCheckedChange = { rememberKey = it },
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = s.embeddedRememberKey,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.fgSubtle,
                            )
                        }
                    }

                    state.embeddedAuthError?.let { err ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.error.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                                .border(1.dp, palette.error.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = palette.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.fgBase,
                            )
                        }
                    }

                    Button(
                        onClick = submit,
                        enabled = !state.isConnecting && (!state.embeddedAuthRequired || apiKey.isNotBlank()),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                    ) {
                        if (state.isConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = palette.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(s.connecting)
                        } else if (state.embeddedAuthRequired) {
                            Icon(Icons.Outlined.LockOpen, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.embeddedUnlockAction)
                        } else {
                            Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.retry)
                        }
                    }
                }
            }
        }
    }

    if (showThemePicker) {
        ThemePickerDialog(
            selectedThemeId = state.selectedThemeId,
            language = state.language,
            canSyncToServer = false,
            onSelect = { store.setThemePreset(it) },
            onSyncToServer = {},
            onDismiss = { showThemePicker = false },
        )
    }
}
