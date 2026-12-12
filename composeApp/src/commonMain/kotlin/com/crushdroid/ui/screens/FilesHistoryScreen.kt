package com.crushdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.crushdroid.api.FileVersion
import com.crushdroid.api.HostContext
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.ui.components.CodeBlockView
import com.crushdroid.ui.components.SyntaxHighlighter
import com.crushdroid.ui.components.UnifiedDiffView
import com.crushdroid.ui.theme.LocalCrushPalette
import com.crushdroid.util.DiffUtil

@Composable
fun FilesHistoryScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    val grouped = remember(state.fileHistory) {
        state.fileHistory.groupBy { it.path }.mapValues { (_, versions) ->
            versions.sortedBy { it.version }
        }
    }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var showHostContextDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase),
    ) {
        if (showBackToTree) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { store.showMobileTree() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.workspacesAndSessions, tint = palette.fgBase, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { store.refreshFileHistory() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
                }
            }
            HorizontalDivider(color = palette.separator, thickness = 1.dp)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "host-context") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .clickable { showHostContextDialog = true }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.hostEditorContext, style = MaterialTheme.typography.titleMedium, color = palette.fgBase)
                        Text(
                            text = if (state.hostContext.activeFile.isNotBlank())
                                "${state.hostContext.activeFile}:${state.hostContext.line} (${state.hostContext.openFiles.size})"
                            else s.noHostContextHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.fgSubtle,
                        )
                    }
                    Icon(Icons.Outlined.Edit, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                }
            }

            item(key = "changes-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(s.sessionFileChanges(grouped.size), style = MaterialTheme.typography.titleMedium, color = palette.fgBase)
                    if (!showBackToTree) {
                        IconButton(onClick = { store.refreshFileHistory() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item(key = "no-file-changes") {
                    Text(s.noFileChanges, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                }
            } else {
                items(grouped.entries.toList(), key = { "hist:${it.key}" }) { (path, versions) ->
                    val isExpanded = selectedPath == path
                    FileHistoryCard(
                        path = path,
                        versions = versions,
                        expanded = isExpanded,
                        onToggle = { selectedPath = if (isExpanded) null else path },
                    )
                }
            }

            val uniqueTracked = state.trackedFiles.distinct()
            item(key = "tracked-header") {
                Text(s.trackedReadFiles(uniqueTracked.size), style = MaterialTheme.typography.titleMedium, color = palette.fgBase)
            }
            if (uniqueTracked.isEmpty()) {
                item(key = "no-tracked-files") {
                    Text(s.noTrackedFiles, style = MaterialTheme.typography.bodySmall, color = palette.fgMoreSubtle)
                }
            } else {
                items(uniqueTracked, key = { "tracked:$it" }) { filePath ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Description, null, tint = palette.info, modifier = Modifier.size(15.dp))
                        Text(filePath, style = MaterialTheme.typography.labelSmall, color = palette.fgBase)
                    }
                }
            }
        }
    }

    if (showHostContextDialog) {
        var activeFile by remember { mutableStateOf(state.hostContext.activeFile) }
        var lineStr by remember { mutableStateOf(if (state.hostContext.line > 0) state.hostContext.line.toString() else "") }
        var openFilesStr by remember { mutableStateOf(state.hostContext.openFiles.joinToString("\n")) }

        AlertDialog(
            onDismissRequest = { showHostContextDialog = false },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.syncHostContextTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = activeFile,
                        onValueChange = { activeFile = it },
                        label = { Text(s.activeFilePath) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = lineStr,
                        onValueChange = { lineStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text(s.lineNumberLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = openFilesStr,
                        onValueChange = { openFilesStr = it },
                        label = { Text(s.openFilesLabel) },
                        minLines = 3,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.updateHostContext(
                            HostContext(
                                activeFile = activeFile.trim(),
                                line = lineStr.toIntOrNull() ?: 0,
                                openFiles = openFilesStr.lines().map { it.trim() }.filter { it.isNotEmpty() },
                            ),
                        )
                        showHostContextDialog = false
                    },
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.sync) }
            },
            dismissButton = { TextButton(onClick = { showHostContextDialog = false }) { Text(s.cancel) } },
        )
    }
}

@Composable
private fun FileHistoryCard(
    path: String,
    versions: List<FileVersion>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var showRaw by remember(path) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
            .border(1.dp, if (expanded) palette.primary else palette.separator, RoundedCornerShape(4.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Difference, null, tint = palette.accent, modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = path.substringAfterLast('/').substringAfterLast('\\').ifBlank { path },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.fgBase,
                )
                Text(
                    text = "$path · ${s.versionsCount(versions.size)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.fgSubtle,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = palette.fgSubtle,
                modifier = Modifier.size(18.dp),
            )
        }

        if (expanded && versions.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showRaw,
                        onClick = { showRaw = false },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text(s.diffVersionsLabel(versions.first().version, versions.last().version)) },
                    )
                    FilterChip(
                        selected = showRaw,
                        onClick = { showRaw = true },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text(s.latestFullFile) },
                    )
                }

                if (showRaw || versions.size == 1) {
                    CodeBlockView(
                        code = versions.last().content.take(24_000),
                        language = SyntaxHighlighter.languageFromFilePath(path).ifBlank { path.substringAfterLast('.', "txt") },
                    )
                } else {
                    val diffLines = remember(versions) {
                        DiffUtil.compute(versions.first().content, versions.last().content)
                    }
                    UnifiedDiffView(lines = diffLines)
                }
            }
        }
    }
}
