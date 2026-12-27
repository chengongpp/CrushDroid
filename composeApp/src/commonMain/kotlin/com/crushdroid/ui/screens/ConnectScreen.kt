package com.crushdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.crushdroid.state.ConnectionProfile
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.ui.components.ThemePickerDialog
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette

@Composable
fun ConnectScreen(
    state: CrushUiState,
    store: CrushStore,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current
    var quickUrl by remember { mutableStateOf(state.profiles.firstOrNull()?.baseUrl ?: "http://10.0.2.2:8080") }
    var quickApiKey by remember { mutableStateOf(state.profiles.firstOrNull()?.apiKey.orEmpty()) }
    var showQuickApiKey by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<ConnectionProfile?>(null) }
    var isNewProfile by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }

    val quickConnectAction: () -> Unit = {
        if (!state.isConnecting && quickUrl.isNotBlank()) {
            store.connectToServer(
                ConnectionProfile(
                    id = "quick-${quickUrl.hashCode()}",
                    name = quickUrl.removePrefix("http://").removePrefix("https://"),
                    baseUrl = quickUrl.trim(),
                    apiKey = quickApiKey.trim(),
                ),
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Compact Banner Header with Language Switcher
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
                .padding(horizontal = 14.dp, vertical = 14.dp),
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

            // Instant Theme + EN / 简体中文 switcher
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.bgLeastVisible,
                    modifier = Modifier
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .clickable { showThemePicker = true },
                ) {
                    Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
                        Icon(Icons.Outlined.Palette, contentDescription = s.themeLabel, tint = palette.secondary, modifier = Modifier.size(15.dp))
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

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Quick Connect Block
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(s.quickConnect, style = MaterialTheme.typography.titleMedium, color = palette.fgBase)
                    OutlinedTextField(
                        value = quickUrl,
                        onValueChange = { quickUrl = it },
                        label = { Text(s.serverUrlLabel) },
                        placeholder = { Text(s.serverUrlPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = quickApiKey,
                        onValueChange = { quickApiKey = it },
                        label = { Text(s.apiKeyOptionalLabel) },
                        placeholder = { Text(s.embeddedApiKeyPlaceholder) },
                        singleLine = true,
                        visualTransformation = if (showQuickApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showQuickApiKey = !showQuickApiKey }) {
                                Icon(
                                    imageVector = if (showQuickApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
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
                                    quickConnectAction()
                                    true
                                } else {
                                    false
                                }
                            },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = quickConnectAction,
                            enabled = !state.isConnecting && quickUrl.isNotBlank(),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (state.isConnecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.onPrimary,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(s.connecting)
                            } else {
                                Icon(Icons.Outlined.Bolt, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.connect)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                isNewProfile = true
                                editingProfile = ConnectionProfile(
                                    name = "",
                                    baseUrl = quickUrl.trim(),
                                    apiKey = quickApiKey.trim(),
                                )
                            },
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.save)
                        }
                    }
                }
            }

            // Saved Servers Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(s.savedServers, style = MaterialTheme.typography.titleMedium, color = palette.fgBase)
                    TextButton(
                        onClick = {
                            isNewProfile = true
                            editingProfile = ConnectionProfile(name = "", baseUrl = "http://192.168.1.10:8080")
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(s.newProfile)
                    }
                }
            }

            items(state.profiles, key = { it.id }) { profile ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .clickable(enabled = !state.isConnecting) { store.connectToServer(profile) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val isHttps = profile.baseUrl.startsWith("https://", true)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(
                                if (isHttps) palette.success.copy(alpha = 0.14f) else palette.primary.copy(alpha = 0.18f),
                                RoundedCornerShape(4.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isHttps) Icons.Outlined.Lock else Icons.Outlined.Dns,
                            contentDescription = null,
                            tint = if (isHttps) palette.success else palette.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name.ifBlank { profile.baseUrl },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.fgBase,
                        )
                        Text(
                            text = profile.baseUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.fgSubtle,
                        )
                        val badges = buildList {
                            if (profile.apiKey.isNotBlank()) add(s.apiKeyBadge)
                            if (profile.authHeaderValue.isNotBlank()) add(s.authHeaderBadge)
                            if (profile.trustAllCerts) add(s.selfSignedBadge)
                        }
                        if (badges.isNotEmpty()) {
                            Text(badges.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        }
                    }
                    IconButton(
                        onClick = {
                            isNewProfile = false
                            editingProfile = profile
                        },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = s.edit, tint = palette.fgSubtle, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = { store.deleteProfile(profile.id) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = palette.destructive, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }

    editingProfile?.let { initial ->
        ProfileEditDialog(
            initial = initial,
            isNew = isNewProfile,
            onDismiss = { editingProfile = null },
            onSave = { saved ->
                store.saveProfile(saved)
                editingProfile = null
            },
        )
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

@Composable
private fun ProfileEditDialog(
    initial: ConnectionProfile,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ConnectionProfile) -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current
    var name by remember { mutableStateOf(initial.name) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var authHeaderName by remember { mutableStateOf(initial.authHeaderName.ifBlank { "Authorization" }) }
    var authHeaderValue by remember { mutableStateOf(initial.authHeaderValue) }
    var trustAllCerts by remember { mutableStateOf(initial.trustAllCerts) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = { Text(if (isNew) s.newProfile else s.editProfile) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.displayName) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text(s.baseUrlLabel) },
                    placeholder = { Text("https://crush.my-tailnet.ts.net") },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(s.apiKeyOptionalLabel) },
                    placeholder = { Text(s.embeddedApiKeyPlaceholder) },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = palette.fgSubtle,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = authHeaderName,
                    onValueChange = { authHeaderName = it },
                    label = { Text(s.proxyHeaderName) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = authHeaderValue,
                    onValueChange = { authHeaderValue = it },
                    label = { Text(s.proxyHeaderValue) },
                    placeholder = { Text(s.proxyHeaderPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.trustSelfSignedTls, style = MaterialTheme.typography.bodySmall)
                        Text(s.trustSelfSignedTlsDesc, style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                    }
                    Switch(checked = trustAllCerts, onCheckedChange = { trustAllCerts = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim().ifBlank { baseUrl.trim() },
                            baseUrl = baseUrl.trim(),
                            apiKey = apiKey.trim(),
                            authHeaderName = authHeaderName.trim(),
                            authHeaderValue = authHeaderValue.trim(),
                            trustAllCerts = trustAllCerts,
                        ),
                    )
                },
                enabled = baseUrl.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}
