package com.crushdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.crushdroid.api.*
import com.crushdroid.i18n.AppLanguage
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.ui.components.CodeBlockView
import com.crushdroid.ui.components.ThemeSwatchRow
import com.crushdroid.ui.theme.CrushThemes
import com.crushdroid.ui.theme.LocalCrushPalette
import kotlinx.serialization.encodeToString

private val PrettyJson = kotlinx.serialization.json.Json { prettyPrint = true }

private enum class SettingsSection {
    MODELS,
    PROVIDERS,
    CONFIG,
    LOGS,
}

@Composable
fun SettingsScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var section by remember { mutableStateOf(SettingsSection.MODELS) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase),
    ) {
        // Compact Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgLeastVisible)
                .then(if (showBackToTree) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showBackToTree) {
                IconButton(onClick = { store.showMobileTree() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.workspacesAndSessions, modifier = Modifier.size(19.dp))
                }
            }
            Text(s.modelsAndConfig, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { store.refreshProvidersAndConfig() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, modifier = Modifier.size(18.dp))
            }
        }

        TabRow(
            selectedTabIndex = section.ordinal,
            containerColor = palette.bgLeastVisible,
            contentColor = palette.accent,
        ) {
            SettingsSection.entries.forEach { sec ->
                val title = when (sec) {
                    SettingsSection.MODELS -> s.modelsTab
                    SettingsSection.PROVIDERS -> s.providersTab
                    SettingsSection.CONFIG -> s.configTab
                    SettingsSection.LOGS -> s.eventsTab
                }
                Tab(
                    selected = section == sec,
                    onClick = { section = sec },
                    text = { Text(title, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }

        when (section) {
            SettingsSection.MODELS -> ModelsSection(state, store)
            SettingsSection.PROVIDERS -> ProvidersSection(state, store)
            SettingsSection.CONFIG -> ConfigSection(state, store)
            SettingsSection.LOGS -> EventLogSection(state)
        }
    }
}

@Composable
private fun ModelsSection(
    state: CrushUiState,
    store: CrushStore,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var target by remember { mutableStateOf("session") }
    var configScope by remember { mutableStateOf(ConfigScope.WORKSPACE) }
    var search by remember { mutableStateOf("") }
    var configuringPair by remember { mutableStateOf<Pair<CatwalkProvider, CatwalkModel>?>(null) }

    val configuredProviders = state.activeWorkspace?.config?.providers.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(s.currentAssignment, style = MaterialTheme.typography.titleMedium)
                val large = state.activeWorkspace?.config?.models?.get("large")
                val small = state.activeWorkspace?.config?.models?.get("small")
                val sess = state.activeAgentSession?.modelCfg
                Text(
                    "${s.sessionModelLabel}: ${sess?.let { "${it.provider}/${it.model}" } ?: s.inheritsLarge}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                )
                Text(
                    "${s.largeModelLabel}: ${large?.let { "${it.provider}/${it.model}" } ?: s.unsetLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.fgSubtle,
                )
                Text(
                    "${s.smallModelLabel}: ${small?.let { "${it.provider}/${it.model}" } ?: s.unsetLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.fgSubtle,
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = target == "session", onClick = { target = "session" }, shape = RoundedCornerShape(4.dp), label = { Text(s.pinToSession) })
                    FilterChip(selected = target == "large", onClick = { target = "large" }, shape = RoundedCornerShape(4.dp), label = { Text(s.defaultLarge) })
                    FilterChip(selected = target == "small", onClick = { target = "small" }, shape = RoundedCornerShape(4.dp), label = { Text(s.defaultSmall) })
                }
                if (target != "session") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = configScope == ConfigScope.WORKSPACE,
                            onClick = { configScope = ConfigScope.WORKSPACE },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(s.workspaceScope) },
                        )
                        FilterChip(
                            selected = configScope == ConfigScope.GLOBAL,
                            onClick = { configScope = ConfigScope.GLOBAL },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(s.globalScope) },
                        )
                    }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(s.searchModelPlaceholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        val allProviders = if (state.providers.isNotEmpty()) state.providers else {
            configuredProviders.map { (id, cfg) ->
                CatwalkProvider(id = id, name = cfg.name.ifBlank { id }, type = cfg.type, models = cfg.models)
            }
        }

        val matchingPairs = allProviders.flatMap { prov ->
            prov.models.filter { m ->
                search.isBlank() ||
                    m.id.contains(search, ignoreCase = true) ||
                    m.name.contains(search, ignoreCase = true) ||
                    prov.name.contains(search, ignoreCase = true) ||
                    prov.id.contains(search, ignoreCase = true)
            }.map { prov to it }
        }.take(120)

        items(matchingPairs, key = { "${it.first.id}:${it.second.id}" }) { (prov, model) ->
            val hasCred = configuredProviders[prov.id]?.let { it.apiKey.isNotBlank() || it.oauth != null } == true
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                    .clickable { configuringPair = prov to model }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(model.name.ifBlank { model.id }, style = MaterialTheme.typography.bodyMedium, color = palette.fgBase)
                    Text("${prov.name.ifBlank { prov.id }} · ${model.id}", style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                    val meta = buildList {
                        if (model.contextWindow > 0) add("${model.contextWindow / 1000}k ctx")
                        if (model.capabilities?.vision == true) add("vision")
                        if (model.reasoning?.effortLevels?.isNotEmpty() == true) add("reasoning")
                    }
                    if (meta.isNotEmpty() || hasCred) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (hasCred) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.success,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            if (meta.isNotEmpty()) {
                                Text(meta.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = palette.accent)
                            }
                        }
                    }
                }
                Icon(Icons.Outlined.ChevronRight, null, tint = palette.fgMoreSubtle, modifier = Modifier.size(18.dp))
            }
        }
    }

    configuringPair?.let { (prov, model) ->
        var think by remember(model.id) { mutableStateOf(false) }
        var effort by remember(model.id) { mutableStateOf(model.reasoning?.defaultEffortLevel.orEmpty()) }
        var maxTokensStr by remember(model.id) {
            mutableStateOf(model.defaultMaxTokens.takeIf { it > 0 }?.toString().orEmpty())
        }

        AlertDialog(
            onDismissRequest = { configuringPair = null },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.selectModelTitle(model.name.ifBlank { model.id })) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${prov.id} / ${model.id}", style = MaterialTheme.typography.labelSmall, color = palette.accent)

                    val levels = model.reasoning?.effortLevels.orEmpty()
                    if (levels.isNotEmpty()) {
                        Text(s.reasoningEffort, style = MaterialTheme.typography.labelSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            levels.forEach { lvl ->
                                FilterChip(
                                    selected = effort == lvl.value,
                                    onClick = { effort = lvl.value },
                                    shape = RoundedCornerShape(4.dp),
                                    label = { Text(lvl.display.ifBlank { lvl.value }) },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(s.enableThinkingMode, style = MaterialTheme.typography.bodySmall)
                        Switch(checked = think, onCheckedChange = { think = it })
                    }

                    OutlinedTextField(
                        value = maxTokensStr,
                        onValueChange = { maxTokensStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text(s.maxTokensOptional) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val selected = SelectedModel(
                            model = model.id,
                            provider = prov.id,
                            reasoningEffort = effort.takeIf { it.isNotBlank() },
                            think = think.takeIf { it },
                            maxTokens = maxTokensStr.toLongOrNull(),
                        )
                        if (target == "session") store.setSessionModel(selected)
                        else store.setConfigModel(configScope, target, selected)
                        configuringPair = null
                    },
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.apply) }
            },
            dismissButton = { TextButton(onClick = { configuringPair = null }) { Text(s.cancel) } },
        )
    }
}

@Composable
private fun ProvidersSection(
    state: CrushUiState,
    store: CrushStore,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var providerId by remember { mutableStateOf("anthropic") }
    var apiKey by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("") }
    var apiType by remember { mutableStateOf("") }
    var scopeInt by remember { mutableStateOf(ConfigScope.GLOBAL) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(s.setProviderKeyTitle, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = scopeInt == ConfigScope.GLOBAL,
                        onClick = { scopeInt = ConfigScope.GLOBAL },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text(s.globalScope) },
                    )
                    FilterChip(
                        selected = scopeInt == ConfigScope.WORKSPACE,
                        onClick = { scopeInt = ConfigScope.WORKSPACE },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text(s.workspaceScope) },
                    )
                }
                OutlinedTextField(
                    value = providerId,
                    onValueChange = { providerId = it },
                    label = { Text(s.providerIdLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(s.apiKeyLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text(s.customBaseUrlOptional) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = apiType,
                    onValueChange = { apiType = it },
                    label = { Text(s.providerTypeOptional) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            store.saveProviderSettings(
                                scopeInt = scopeInt,
                                providerId = providerId,
                                apiKey = apiKey,
                                baseUrl = baseUrl,
                                apiType = apiType,
                            )
                            apiKey = ""
                        },
                        enabled = providerId.isNotBlank() && (apiKey.isNotBlank() || baseUrl.isNotBlank() || apiType.isNotBlank()),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text(s.saveProviderSettings) }
                    OutlinedButton(
                        onClick = { store.refreshProviderOAuth(scopeInt, providerId.trim()) },
                        shape = RoundedCornerShape(4.dp),
                    ) { Text(s.refreshOAuth) }
                }
                OutlinedButton(
                    onClick = { store.importCopilot() },
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(s.importCopilotBtn) }
            }
        }

        item {
            Text(s.availableProvidersCount(state.providers.size), style = MaterialTheme.typography.titleMedium)
        }
        items(state.providers, key = { it.id }) { prov ->
            val configured = state.activeWorkspace?.config?.providers?.get(prov.id)
            val status = when {
                configured?.oauth != null -> s.statusOAuth
                !configured?.apiKey.isNullOrBlank() -> s.statusApiKeySet
                else -> s.statusNotConfigured
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                    .clickable {
                        providerId = prov.id
                        baseUrl = configured?.baseUrl.orEmpty()
                        apiType = configured?.type.orEmpty()
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(prov.name.ifBlank { prov.id }, style = MaterialTheme.typography.bodyMedium)
                    Text("${prov.id} · ${prov.models.size} models", style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status == s.statusNotConfigured) palette.fgMoreSubtle else palette.success,
                )
            }
        }
    }
}

@Composable
private fun ConfigSection(
    state: CrushUiState,
    store: CrushStore,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var scopeInt by remember { mutableStateOf(ConfigScope.WORKSPACE) }
    var configKey by remember { mutableStateOf("") }
    var configVal by remember { mutableStateOf("") }
    val autoCompactEnabled = state.activeWorkspace?.config?.options?.disableAutoSummarize != true

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // App Language Setting
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(s.appSettings, style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(s.language, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.language == lang,
                                onClick = { store.setLanguage(lang) },
                                shape = RoundedCornerShape(4.dp),
                                label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }
        }

        // Project Init & Agent
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(s.projectInitAndAgent, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (state.projectNeedsInit) s.projectNeedsInitMsg else s.projectInitializedMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.projectNeedsInit) palette.warning else palette.success,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { store.runProjectInitPrompt() }, shape = RoundedCornerShape(4.dp)) { Text(s.runInitPrompt) }
                    OutlinedButton(onClick = { store.markProjectInitialized() }, shape = RoundedCornerShape(4.dp)) { Text(s.markInited) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { store.initAgent() }, shape = RoundedCornerShape(4.dp)) { Text(s.initAgent) }
                    OutlinedButton(onClick = { store.updateAgent() }, shape = RoundedCornerShape(4.dp)) { Text(s.reloadAgent) }
                }
            }
        }

        // Auto-Compaction & Host Theme
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(s.autoCompactionEnabled, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoCompactEnabled, onCheckedChange = { store.setAutoCompact(scopeInt, it) })
                }
                HorizontalDivider(color = palette.separator)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(s.themeLabel, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = { store.syncCurrentThemeToServer() },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        ) { Text(s.syncThemeToServer, style = MaterialTheme.typography.labelSmall) }
                        TextButton(
                            onClick = { store.updateHostTheme(null) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        ) { Text(s.clear, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    CrushThemes.all.forEach { preset ->
                        ThemeSwatchRow(
                            preset = preset,
                            selected = state.selectedThemeId == preset.id,
                            language = state.language,
                            onClick = { store.setThemePreset(preset.id) },
                        )
                    }
                }
            }
        }

        // Generic Config Key Editor
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(s.editConfigKeyTitle, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = scopeInt == ConfigScope.WORKSPACE, onClick = { scopeInt = ConfigScope.WORKSPACE }, shape = RoundedCornerShape(4.dp), label = { Text(s.workspaceScope) })
                    FilterChip(selected = scopeInt == ConfigScope.GLOBAL, onClick = { scopeInt = ConfigScope.GLOBAL }, shape = RoundedCornerShape(4.dp), label = { Text(s.globalScope) })
                }
                OutlinedTextField(
                    value = configKey,
                    onValueChange = { configKey = it },
                    label = { Text(s.configKeyLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = configVal,
                    onValueChange = { configVal = it },
                    label = { Text(s.configValueLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { store.setConfigKey(scopeInt, configKey, configVal) },
                        enabled = configKey.isNotBlank() && configVal.isNotBlank(),
                        shape = RoundedCornerShape(4.dp),
                    ) { Text(s.setKey) }
                    OutlinedButton(
                        onClick = { store.removeConfigKey(scopeInt, configKey) },
                        enabled = configKey.isNotBlank(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.destructive),
                    ) { Text(s.removeKey) }
                }
            }
        }

        state.workspaceConfigRaw?.let { raw ->
            item {
                Text(s.resolvedWorkspaceConfig, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                val pretty = remember(raw) { PrettyJson.encodeToString(raw) }
                CodeBlockView(code = pretty.take(8000), language = "json")
            }
        }
    }
}

@Composable
private fun EventLogSection(state: CrushUiState) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Text(
                text = s.liveSseStreamHeader(state.sseStatus.name, state.eventLog.size),
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
            )
        }
        items(state.eventLog) { entry ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible, RoundedCornerShape(3.dp))
                    .border(1.dp, palette.separator, RoundedCornerShape(3.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text("${entry.type} [${entry.kind}]", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                if (entry.summary.isNotBlank()) {
                    Text(entry.summary, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                }
            }
        }
    }
}
