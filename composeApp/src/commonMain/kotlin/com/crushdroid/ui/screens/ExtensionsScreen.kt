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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.crushdroid.api.*
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.platform.openExternalUrl
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.state.WorkspaceTab
import com.crushdroid.ui.components.CodeBlockView
import com.crushdroid.ui.components.MarkdownText
import com.crushdroid.ui.theme.LocalCrushPalette

private enum class ExtSubTab {
    MCP,
    LSP,
    SKILLS,
}

@Composable
fun ExtensionsScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var subTab by remember { mutableStateOf(ExtSubTab.MCP) }
    var runningPrompt by remember { mutableStateOf<MCPPrompt?>(null) }
    var showReadResourceDialog by remember { mutableStateOf(false) }
    var resourceOutput by remember { mutableStateOf<List<MCPResourceContents>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgLeastVisible)
                .then(if (showBackToTree) Modifier.statusBarsPadding() else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBackToTree) {
                IconButton(onClick = { store.showMobileTree() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.workspacesAndSessions, tint = palette.fgBase, modifier = Modifier.size(19.dp))
                }
            }
            TabRow(
                selectedTabIndex = subTab.ordinal,
                containerColor = palette.bgLeastVisible,
                contentColor = palette.accent,
                divider = {},
                modifier = Modifier.weight(1f),
            ) {
                ExtSubTab.entries.forEach { tab ->
                    val (label, count) = when (tab) {
                        ExtSubTab.MCP -> s.mcpTab to state.mcpStates.size
                        ExtSubTab.LSP -> s.lspTab to state.lspStates.size
                        ExtSubTab.SKILLS -> s.skillsTab to state.skills.size
                    }
                    val selected = subTab == tab
                    Tab(
                        selected = selected,
                        onClick = { subTab = tab },
                        text = {
                            Text(
                                text = "$label ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.accent else palette.fgSubtle,
                            )
                        },
                    )
                }
            }
            IconButton(onClick = { store.refreshExtensions() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(17.dp))
            }
        }
        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        when (subTab) {
            ExtSubTab.MCP -> McpSubScreen(
                state = state,
                store = store,
                onRunPrompt = { runningPrompt = it },
                onOpenResourceReader = { showReadResourceDialog = true },
            )
            ExtSubTab.LSP -> LspSubScreen(state = state, store = store)
            ExtSubTab.SKILLS -> SkillsSubScreen(state = state, store = store)
        }
    }

    runningPrompt?.let { prompt ->
        val argValues = remember(prompt.id) { mutableStateMapOf<String, String>() }
        AlertDialog(
            onDismissRequest = { runningPrompt = null },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(prompt.title.ifBlank { prompt.promptId }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (prompt.description.isNotBlank()) {
                        Text(prompt.description, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                    }
                    if (prompt.arguments.isEmpty()) {
                        Text(s.noArgsRequired, style = MaterialTheme.typography.bodySmall, color = palette.fgMoreSubtle)
                    } else {
                        prompt.arguments.forEach { arg ->
                            OutlinedTextField(
                                value = argValues[arg.id].orEmpty(),
                                onValueChange = { argValues[arg.id] = it },
                                label = { Text("${arg.title.ifBlank { arg.id }}${if (arg.required) " *" else ""}") },
                                singleLine = true,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.fetchAndInsertMcpPrompt(prompt, argValues.toMap())
                        runningPrompt = null
                    },
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.insertIntoChat) }
            },
            dismissButton = { TextButton(onClick = { runningPrompt = null }) { Text(s.cancel) } },
        )
    }

    if (showReadResourceDialog) {
        var serverName by remember { mutableStateOf(state.mcpStates.keys.firstOrNull().orEmpty()) }
        var uri by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReadResourceDialog = false },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.readMcpResource) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = serverName,
                        onValueChange = { serverName = it },
                        label = { Text(s.mcpServerName) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uri,
                        onValueChange = { uri = it },
                        label = { Text(s.resourceUri) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.readMcpResource(serverName.trim(), uri.trim()) { contents ->
                            resourceOutput = contents
                        }
                        showReadResourceDialog = false
                    },
                    enabled = serverName.isNotBlank() && uri.isNotBlank(),
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.readAction) }
            },
            dismissButton = { TextButton(onClick = { showReadResourceDialog = false }) { Text(s.cancel) } },
        )
    }

    resourceOutput?.let { items ->
        AlertDialog(
            onDismissRequest = { resourceOutput = null },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.mcpResourceContents) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items.forEach { res ->
                        Text("${res.uri} (${res.mimeType})", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        CodeBlockView(code = res.text.ifBlank { res.blob.take(500) }, language = res.mimeType)
                    }
                }
            },
            confirmButton = { Button(onClick = { resourceOutput = null }, shape = RoundedCornerShape(4.dp)) { Text(s.close) } },
        )
    }

    if (state.skillPreviewContent != null) {
        AlertDialog(
            onDismissRequest = { store.closeSkillPreview() },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(state.skillPreviewTitle.orEmpty()) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    MarkdownText(markdown = state.skillPreviewContent)
                }
            },
            confirmButton = { Button(onClick = { store.closeSkillPreview() }, shape = RoundedCornerShape(4.dp)) { Text(s.close) } },
        )
    }
}

@Composable
private fun McpSubScreen(
    state: CrushUiState,
    store: CrushStore,
    onRunPrompt: (MCPPrompt) -> Unit,
    onOpenResourceReader: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { store.toggleDockerMcp(true) }, shape = RoundedCornerShape(4.dp), modifier = Modifier.weight(1f)) {
                    Text(s.enableDockerMcp, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = { store.toggleDockerMcp(false) }, shape = RoundedCornerShape(4.dp), modifier = Modifier.weight(1f)) {
                    Text(s.disableDocker, style = MaterialTheme.typography.labelSmall)
                }
                FilledTonalButton(onClick = onOpenResourceReader, shape = RoundedCornerShape(4.dp)) {
                    Text(s.readUri, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (state.mcpPendingAuth.isNotEmpty()) {
            item { Text(s.pendingMcpAuth, style = MaterialTheme.typography.titleMedium, color = palette.warning) }
            items(state.mcpPendingAuth.distinctBy { it.name }, key = { "pending:${it.name}" }) { pending ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.warning.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                        .border(1.dp, palette.warning, RoundedCornerShape(4.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pending.name, style = MaterialTheme.typography.bodyMedium)
                        Text(pending.url, style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                    }
                    Button(
                        onClick = { store.fetchMcpAuthUrl(pending.name) { url -> openExternalUrl(url) } },
                        shape = RoundedCornerShape(4.dp),
                    ) { Text(s.authorize) }
                }
            }
        }

        item { Text(s.mcpServersCount(state.mcpStates.size), style = MaterialTheme.typography.titleMedium) }
        if (state.mcpStates.isEmpty()) {
            item { Text(s.noMcpConfigured, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle) }
        } else {
            items(state.mcpStates.values.sortedBy { it.name }.distinctBy { it.name }, key = { "mcp:${it.name}" }) { mcp ->
                val isDisabled = mcp.state == "disabled" || mcp.name in state.mcpDisabled
                val badgeColor = when (mcp.state) {
                    "connected" -> palette.success
                    "starting" -> palette.busy
                    "error" -> palette.destructive
                    "needs auth" -> palette.warning
                    else -> palette.fgMoreSubtle
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mcp.name, style = MaterialTheme.typography.bodyMedium, color = palette.fgBase)
                            Text(
                                text = "${mcp.state.uppercase()} · ${mcp.toolCount} tools · ${mcp.promptCount} prompts · ${mcp.resourceCount} res",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                            )
                        }
                        Switch(
                            checked = !isDisabled,
                            onCheckedChange = { enabled -> store.toggleMcpDisabled(mcp.name, disabled = !enabled) },
                        )
                    }
                    if (mcp.error.isNotBlank()) {
                        Text(mcp.error, style = MaterialTheme.typography.bodySmall, color = palette.destructive)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { store.startMcp(mcp.name) }, shape = RoundedCornerShape(4.dp)) { Text(s.start) }
                        OutlinedButton(onClick = { store.refreshMcp(mcp.name) }, shape = RoundedCornerShape(4.dp)) { Text(s.refresh) }
                        if (mcp.state == "needs auth") {
                            Button(
                                onClick = { store.fetchMcpAuthUrl(mcp.name) { url -> openExternalUrl(url) } },
                                shape = RoundedCornerShape(4.dp),
                            ) { Text(s.authorize) }
                        }
                    }
                }
            }
        }

        if (state.mcpPrompts.isNotEmpty()) {
            item { Text(s.mcpPromptsCount(state.mcpPrompts.size), style = MaterialTheme.typography.titleMedium) }
            items(state.mcpPrompts.distinctBy { "${it.clientId}:${it.promptId}" }, key = { "prompt:${it.clientId}:${it.promptId}" }) { p ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .clickable { onRunPrompt(p) }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(p.title.ifBlank { p.promptId }, style = MaterialTheme.typography.bodyMedium, color = palette.accent)
                    if (p.description.isNotBlank()) {
                        Text(p.description, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                    }
                    Text("${p.clientId} · ${p.arguments.size} args", style = MaterialTheme.typography.labelSmall, color = palette.fgMoreSubtle)
                }
            }
        }
    }
}

@Composable
private fun LspSubScreen(
    state: CrushUiState,
    store: CrushStore,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var startPath by remember { mutableStateOf("") }
    var expandedLsp by remember { mutableStateOf<String?>(null) }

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
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = startPath,
                        onValueChange = { startPath = it },
                        label = { Text(s.startLspPathLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            store.startLspForPath(startPath)
                            startPath = ""
                        },
                        enabled = startPath.isNotBlank(),
                        shape = RoundedCornerShape(4.dp),
                    ) { Text(s.start) }
                }
                OutlinedButton(
                    onClick = { store.stopAllLsps() },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.destructive),
                ) { Text(s.stopAllLsps) }
            }
        }

        if (state.lspStates.isEmpty()) {
            item { Text(s.noLspActive, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle) }
        } else {
            items(state.lspStates.values.sortedBy { it.name }, key = { it.name }) { lsp ->
                val counts = state.lspDiagnosticCounts[lsp.name]
                val isExpanded = expandedLsp == lsp.name
                val diagsByFile = state.lspDiagnostics[lsp.name].orEmpty()
                val stateColor = when (lsp.state) {
                    LspState.READY -> palette.success
                    LspState.STARTING -> palette.busy
                    LspState.ERROR -> palette.destructive
                    else -> palette.fgSubtle
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedLsp = if (isExpanded) null else {
                                    store.loadLspDiagnostics(lsp.name)
                                    lsp.name
                                }
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lsp.name, style = MaterialTheme.typography.bodyMedium, color = palette.fgBase)
                            Text(
                                text = "${LspState.label(lsp.state)} · ${lsp.diagnosticCount}" +
                                    (counts?.let { " (E:${it.error} W:${it.warning} I:${it.information} H:${it.hint})" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = stateColor,
                            )
                            if (lsp.error.isNotBlank()) {
                                Text(lsp.error, style = MaterialTheme.typography.bodySmall, color = palette.destructive)
                            }
                        }
                        Icon(if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = palette.fgSubtle)
                    }

                    if (isExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (diagsByFile.isEmpty()) {
                                Text(s.noDiagnostics, style = MaterialTheme.typography.bodySmall, color = palette.fgMoreSubtle)
                            } else {
                                diagsByFile.forEach { (uri, diags) ->
                                    Text(uri.removePrefix("file://"), style = MaterialTheme.typography.labelSmall, color = palette.info)
                                    diags.take(30).forEach { d ->
                                        val sevColor = when (d.severity) {
                                            1 -> palette.destructive
                                            2 -> palette.warning
                                            else -> palette.fgSubtle
                                        }
                                        Text(
                                            text = "L${d.range.start.line + 1}:${d.range.start.character + 1} ${d.message}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = sevColor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillsSubScreen(
    state: CrushUiState,
    store: CrushStore,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.skills.isEmpty()) {
            item { Text(s.noSkillsDiscovered, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle) }
        } else {
            items(state.skills.distinctBy { it.id.ifBlank { it.name } }, key = { "skill:${it.id.ifBlank { it.name }}" }) { skill ->
                val isDisabled = skill.name in state.disabledSkills
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(skill.label.ifBlank { skill.name }, style = MaterialTheme.typography.bodyMedium, color = palette.fgBase)
                            Text(skill.source, style = MaterialTheme.typography.labelSmall, color = palette.fgMoreSubtle)
                        }
                        Switch(
                            checked = !isDisabled,
                            onCheckedChange = { enabled -> store.toggleSkillDisabled(skill.name, disabled = !enabled) },
                        )
                    }
                    if (skill.description.isNotBlank()) {
                        Text(skill.description, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { store.previewSkill(skill) }, shape = RoundedCornerShape(4.dp)) { Text(s.viewSkillMd) }
                        if (skill.userInvocable) {
                            FilledTonalButton(
                                onClick = {
                                    store.updateComposerDraft("Use the '${skill.name}' skill: ")
                                    store.selectTab(WorkspaceTab.CHAT)
                                },
                                shape = RoundedCornerShape(4.dp),
                            ) { Text(s.invokeSkill) }
                        }
                    }
                }
            }
        }

        val errored = state.skillStates.filter { it.state != 0 || it.error.isNotBlank() }
        if (errored.isNotEmpty()) {
            item { Text(s.skillDiscoveryErrors, style = MaterialTheme.typography.titleMedium, color = palette.destructive) }
            items(errored.distinctBy { "${it.name}:${it.path}" }, key = { "skill-err:${it.name}:${it.path}" }) { st ->
                Text("${st.name} (${st.path}): ${st.error}", style = MaterialTheme.typography.bodySmall, color = palette.destructive)
            }
        }
    }
}
