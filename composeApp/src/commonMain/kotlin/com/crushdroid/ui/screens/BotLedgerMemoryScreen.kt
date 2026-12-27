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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crushdroid.api.BotLedgerKind
import com.crushdroid.api.BotLedgerStatus
import com.crushdroid.api.BotTaskSpace
import com.crushdroid.api.BotWorkingStateEntry
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.ui.components.MarkdownText
import com.crushdroid.ui.theme.EditorialMaxProseWidth
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette

@Composable
fun BotLedgerMemoryScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    var subTab by remember { mutableStateOf(0) } // 0 = Ledger, 1 = MEMORY.md
    var ledgerFilter by remember { mutableStateOf(0) } // 0 = Active, 1 = Closed, 2 = All

    var showAddLedgerDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<BotWorkingStateEntry?>(null) }
    var closingEntry by remember { mutableStateOf<BotWorkingStateEntry?>(null) }

    val activeLedgerCount = remember(state.botLedger) {
        state.botLedger.count { it.status == BotLedgerStatus.ACTIVE }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .then(if (showBackToTree) Modifier.statusBarsPadding() else Modifier),
    ) {
        // Compact Sub-Tab Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(palette.bgLeastVisible)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showBackToTree) {
                IconButton(onClick = { store.showMobileTree() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            LedgerSubTabChip(
                label = "${s.botLedgerSubtab} ($activeLedgerCount)",
                selected = subTab == 0,
                onClick = { subTab = 0 },
                modifier = Modifier.weight(1f),
            )
            LedgerSubTabChip(
                label = s.botMemorySubtab,
                selected = subTab == 1,
                onClick = { subTab = 1 },
                modifier = Modifier.weight(1f),
            )
            if (subTab == 0) {
                IconButton(onClick = { showAddLedgerDialog = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = s.botAddLedger, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = { store.refreshBotLedgerAndMemory() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (subTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = EditorialMaxProseWidth)
                        .fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = ledgerFilter == 0,
                            onClick = { ledgerFilter = 0 },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text("${s.botLedgerActiveFilter} ($activeLedgerCount)") },
                        )
                        FilterChip(
                            selected = ledgerFilter == 1,
                            onClick = { ledgerFilter = 1 },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(s.botLedgerClosedFilter) },
                        )
                        FilterChip(
                            selected = ledgerFilter == 2,
                            onClick = { ledgerFilter = 2 },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(s.botFilterAll) },
                        )
                    }

                    val filtered = remember(state.botLedger, ledgerFilter) {
                        state.botLedger
                            .distinctBy { it.id }
                            .filter { e ->
                                when (ledgerFilter) {
                                    0 -> e.status == BotLedgerStatus.ACTIVE
                                    1 -> e.status != BotLedgerStatus.ACTIVE
                                    else -> true
                                }
                            }
                    }

                    if (filtered.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(s.botNoLedgerEntries, style = MaterialTheme.typography.bodyMedium, color = palette.fgSubtle)
                                Button(onClick = { showAddLedgerDialog = true }, shape = RoundedCornerShape(4.dp)) {
                                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.botAddLedger)
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(filtered, key = { "bot-ledger:${it.id}" }) { entry ->
                                LedgerEntryCard(
                                    entry = entry,
                                    onEdit = { editingEntry = entry },
                                    onClose = { closingEntry = entry },
                                )
                            }
                        }
                    }
                }
            } else {
                // Isolated MEMORY.md Editor/Viewer
                val mem = state.botMemory
                val enabled = mem?.enabled ?: (state.botStatus?.memoryEnabled == true)
                var content by remember(mem?.content) { mutableStateOf(mem?.content.orEmpty()) }
                var previewMode by remember { mutableStateOf(false) }
                val dirty = content != (mem?.content.orEmpty())

                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = EditorialMaxProseWidth)
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val badgeColor = if (enabled) palette.success else palette.fgMoreSubtle
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = badgeColor.copy(alpha = 0.16f),
                            modifier = Modifier.border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
                        ) {
                            Text(
                                text = if (enabled) s.botMemoryEnabledBadge else s.botMemoryDisabledBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = s.botMemoryEditHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.fgMoreSubtle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { previewMode = !previewMode },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(if (previewMode) s.botEditMode else s.botPreviewMode)
                        }
                    }

                    if (previewMode) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.bgLeastVisible)
                                .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                        ) {
                            MarkdownText(markdown = content.ifBlank { "_empty_" }, modifier = Modifier.fillMaxWidth())
                        }
                    } else {
                        OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            placeholder = { Text(s.botMemoryPlaceholder, style = MaterialTheme.typography.bodySmall) },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = fonts.mono),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = { store.saveBotMemory(content) },
                            enabled = dirty,
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Icon(Icons.Outlined.Save, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.save)
                        }
                    }
                }
            }
        }
    }

    if (showAddLedgerDialog) {
        AddLedgerDialog(
            spaces = state.botSpaces,
            onDismiss = { showAddLedgerDialog = false },
            onAdd = { kind, scopeStr, text, replaces ->
                store.addBotLedgerEntry(kind, scopeStr, text, replaces)
                showAddLedgerDialog = false
            },
        )
    }

    editingEntry?.let { entry ->
        var text by remember(entry.id) { mutableStateOf(entry.text) }
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.botEditLedger) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(s.botLedgerTextLabel) },
                    minLines = 2,
                    maxLines = 6,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.updateBotLedgerEntry(entry.id, text)
                        editingEntry = null
                    },
                    enabled = text.isNotBlank(),
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { editingEntry = null }) { Text(s.cancel) }
            },
        )
    }

    closingEntry?.let { entry ->
        var note by remember(entry.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { closingEntry = null },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.botCloseEntry) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(entry.text, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(s.botCloseNoteOptional) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.closeBotLedgerEntry(entry.id, note)
                        closingEntry = null
                    },
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.botCloseEntry) }
            },
            dismissButton = {
                TextButton(onClick = { closingEntry = null }) { Text(s.cancel) }
            },
        )
    }
}

@Composable
private fun LedgerSubTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCrushPalette.current
    Box(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) palette.primary.copy(alpha = 0.18f) else palette.bgBase)
            .border(1.dp, if (selected) palette.primary else palette.separator, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) palette.fgBase else palette.fgSubtle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LedgerEntryCard(
    entry: BotWorkingStateEntry,
    onEdit: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    val kindColor = when (entry.kind) {
        BotLedgerKind.CORRECTION -> palette.warning
        BotLedgerKind.CONSTRAINT -> palette.accent
        BotLedgerKind.OPEN_QUESTION -> palette.secondary
        BotLedgerKind.CONTEXT_GAP -> palette.primary
        else -> palette.fgSubtle
    }
    val isActive = entry.status == BotLedgerStatus.ACTIVE

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = kindColor.copy(alpha = 0.16f),
                modifier = Modifier.border(1.dp, kindColor.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
            ) {
                Text(
                    text = entry.kind.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = kindColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = entry.scope,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                color = palette.fgMoreSubtle,
            )
            if (entry.updatedBy.isNotBlank()) {
                Text(
                    text = "· ${entry.updatedBy}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.fgMoreSubtle,
                )
            }
            Spacer(Modifier.weight(1f))
            if (isActive) {
                IconButton(onClick = onEdit, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = s.edit, tint = palette.fgSubtle, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Outlined.CheckCircleOutline, contentDescription = s.botCloseEntry, tint = palette.success, modifier = Modifier.size(15.dp))
                }
            } else {
                Text(
                    text = entry.closeReason.ifBlank { entry.status }.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.fgMoreSubtle,
                )
            }
        }

        Text(
            text = entry.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isActive) palette.fgBase else palette.fgSubtle,
        )

        if (entry.replaces.isNotBlank()) {
            Text(
                text = "↳ ${entry.replaces}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.fgMoreSubtle,
            )
        }
        if (entry.closeNote.isNotBlank()) {
            Text(
                text = entry.closeNote,
                style = MaterialTheme.typography.bodySmall,
                color = palette.fgMoreSubtle,
            )
        }
    }
}

@Composable
private fun AddLedgerDialog(
    spaces: List<BotTaskSpace>,
    onDismiss: () -> Unit,
    onAdd: (kind: String, scope: String, text: String, replaces: String) -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current

    var kind by remember { mutableStateOf(BotLedgerKind.CONSTRAINT) }
    var scopeStr by remember { mutableStateOf("global") }
    var text by remember { mutableStateOf("") }
    var replaces by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = { Text(s.botAddLedger) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.botLedgerKindLabel, style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BotLedgerKind.all.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(k) },
                        )
                    }
                }

                if (spaces.isNotEmpty()) {
                    Text(s.botLedgerScopeLabel, style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = scopeStr == "global",
                            onClick = { scopeStr = "global" },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text("global") },
                        )
                        spaces.forEach { sp ->
                            val value = "space:${sp.id}"
                            FilterChip(
                                selected = scopeStr == value,
                                onClick = { scopeStr = value },
                                shape = RoundedCornerShape(4.dp),
                                label = { Text(sp.name, maxLines = 1) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(s.botLedgerTextLabel) },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (kind == BotLedgerKind.CORRECTION) {
                    OutlinedTextField(
                        value = replaces,
                        onValueChange = { replaces = it },
                        label = { Text(s.botLedgerReplacesLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(kind, scopeStr, text, replaces) },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
            ) { Text(s.create) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}
