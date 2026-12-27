package com.crushdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crushdroid.api.BotMessage
import com.crushdroid.api.BotSearchHit
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.platform.pickFiles
import com.crushdroid.state.BotTab
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.state.SseStatus
import com.crushdroid.ui.components.CodeBlockView
import com.crushdroid.ui.components.MarkdownText
import com.crushdroid.ui.components.StructuredToolOutputView
import com.crushdroid.ui.components.ThemePickerDialog
import com.crushdroid.ui.theme.EditorialMaxProseWidth
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette
import com.crushdroid.util.BotTimelineHelper
import com.crushdroid.util.BotTimelineItem
import com.crushdroid.util.BotToolInvocation
import com.crushdroid.util.ToolResultParser

private data class BotSlashCommand(
    val name: String,
    val aliases: List<String>,
    val description: String,
    val icon: ImageVector,
    val action: () -> Unit,
)

@Composable
fun BotChatScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    val listState = rememberLazyListState()
    var showSearchBar by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }

    val isBusy = state.botStatus?.busy == true

    val slashCommands = remember(isBusy, s) {
        buildList {
            add(BotSlashCommand("compact", listOf("summarize"), s.botCmdCompactDesc, Icons.Outlined.Compress) {
                store.compactBotNow()
            })
            add(BotSlashCommand("new-bot", listOf("reset"), s.botCmdResetDesc, Icons.Outlined.RestartAlt) {
                store.resetBotContext()
            })
            add(BotSlashCommand("backup", emptyList(), s.botCmdBackupDesc, Icons.Outlined.Backup) {
                store.createBotBackup()
            })
            add(BotSlashCommand("search", listOf("recall"), s.botCmdSearchDesc, Icons.Outlined.Search) {
                showSearchBar = true
            })
            add(BotSlashCommand("inbox", listOf("mail"), s.botCmdInboxDesc, Icons.Outlined.Inbox) {
                store.selectBotTab(BotTab.INBOX)
            })
            add(BotSlashCommand("spaces", listOf("tasks"), s.botCmdSpacesDesc, Icons.Outlined.AccountTree) {
                store.selectBotTab(BotTab.SPACES_TASKS)
            })
            add(BotSlashCommand("ledger", listOf("memory"), s.botCmdLedgerDesc, Icons.AutoMirrored.Outlined.Rule) {
                store.selectBotTab(BotTab.LEDGER_MEMORY)
            })
            add(BotSlashCommand("status", listOf("budget"), s.botCmdStatusDesc, Icons.Outlined.Analytics) {
                store.selectBotTab(BotTab.STATUS)
            })
            if (isBusy) {
                add(BotSlashCommand("cancel", listOf("stop"), s.botCmdCancelDesc, Icons.Outlined.Stop) {
                    store.cancelBotTurn()
                })
            }
            add(BotSlashCommand("theme", listOf("themes"), s.cmdThemeDesc, Icons.Outlined.Palette) {
                showThemePicker = true
            })
        }
    }

    val draft = state.botComposerDraft
    val slashQuery: String? = remember(draft) {
        if (draft.startsWith("/") && !draft.contains('\n') && !draft.contains(' ')) {
            draft.removePrefix("/")
        } else null
    }
    val matchedSlashCommands = remember(slashQuery, slashCommands) {
        if (slashQuery == null) emptyList()
        else if (slashQuery.isEmpty()) slashCommands
        else {
            val q = slashQuery.lowercase()
            slashCommands.filter { cmd ->
                cmd.name.lowercase().contains(q) ||
                    cmd.aliases.any { it.lowercase().contains(q) } ||
                    cmd.description.lowercase().contains(q)
            }
        }
    }

    val timeline = remember(state.botMessages) {
        BotTimelineHelper.buildTimeline(state.botMessages)
    }

    // Auto-scroll when new timeline blocks arrive
    LaunchedEffect(timeline.size) {
        if (timeline.isNotEmpty()) {
            listState.animateScrollToItem(timeline.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .then(if (showBackToTree) Modifier.statusBarsPadding() else Modifier),
    ) {
        // Compact Bot Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(palette.bgLeastVisible)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showBackToTree) {
                IconButton(onClick = { store.showMobileTree() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            Icon(
                imageVector = Icons.Outlined.SmartToy,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(17.dp),
            )

            Text(
                text = s.botCoordinatorTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.fgBase,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            // Token budget pill (Estimated / SoftLine)
            state.botStatus?.let { st ->
                val soft = st.budget.softLine
                if (soft > 0) {
                    val ratio = (st.estimatedTokens.toFloat() / soft.toFloat()).coerceIn(0f, 1.5f)
                    val tokColor = when {
                        ratio >= 1.0f -> palette.warning
                        ratio >= 0.8f -> palette.accent
                        else -> palette.fgMoreSubtle
                    }
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = palette.bgBase,
                        modifier = Modifier
                            .border(1.dp, palette.separator, RoundedCornerShape(3.dp))
                            .clickable { store.selectBotTab(BotTab.STATUS) },
                    ) {
                        Text(
                            text = "${st.estimatedTokens / 1000}k/${soft / 1000}k",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                            color = tokColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Live SSE dot
            val sseColor = when (state.botSseStatus) {
                SseStatus.CONNECTED -> palette.success
                SseStatus.CONNECTING -> palette.warning
                SseStatus.DISCONNECTED -> palette.error
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(sseColor)
                    .clickable {
                        if (state.botSseStatus == SseStatus.DISCONNECTED) store.reconnectBotSseNow()
                    },
            )

            IconButton(
                onClick = {
                    showSearchBar = !showSearchBar
                    if (!showSearchBar) store.clearBotSearch()
                },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = s.botCmdSearchDesc,
                    tint = if (showSearchBar) palette.accent else palette.fgSubtle,
                    modifier = Modifier.size(18.dp),
                )
            }

            Box {
                IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = null, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(s.botCompactSegment) },
                        leadingIcon = { Icon(Icons.Outlined.Compress, null) },
                        onClick = {
                            showOverflowMenu = false
                            store.compactBotNow()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(s.botResetContext) },
                        leadingIcon = { Icon(Icons.Outlined.RestartAlt, null) },
                        onClick = {
                            showOverflowMenu = false
                            store.resetBotContext()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(s.botCreateBackup) },
                        leadingIcon = { Icon(Icons.Outlined.Backup, null) },
                        onClick = {
                            showOverflowMenu = false
                            store.createBotBackup()
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(s.refresh) },
                        leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                        onClick = {
                            showOverflowMenu = false
                            store.refreshBotOverview()
                        },
                    )
                }
            }
        }

        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        // SSE Disconnected Bar
        if (state.botSseStatus == SseStatus.DISCONNECTED) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.warning.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.WifiOff, null, tint = palette.warning, modifier = Modifier.size(15.dp))
                Text(
                    text = s.sseDisconnectedBanner(state.botSseDetail.ifBlank { "offline" }),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.fgBase,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { store.reconnectBotSseNow() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(26.dp),
                ) {
                    Text(s.reconnectNow, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                }
            }
            HorizontalDivider(color = palette.separator, thickness = 1.dp)
        }

        // Inline Full-History Recall Search Bar & Hits Panel
        if (showSearchBar) {
            BotSearchPanel(
                query = state.botSearchQuery,
                hits = state.botSearchHits,
                isSearching = state.botIsSearching,
                onQueryChange = { store.searchBotHistory(it) },
                onClose = {
                    showSearchBar = false
                    store.clearBotSearch()
                },
            )
            HorizontalDivider(color = palette.separator, thickness = 1.dp)
        }

        // Main Message Stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (timeline.isEmpty() && !isBusy) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.widthIn(max = 460.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SmartToy,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = s.botReadyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.fgBase,
                        )
                        Text(
                            text = s.botReadyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.fgSubtle,
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = EditorialMaxProseWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(timeline, key = { "bot-tl:${it.stableKey}" }) { item ->
                        when (item) {
                            is BotTimelineItem.UserMessage -> BotMessageBlock(msg = item.message)
                            is BotTimelineItem.TaskReport -> BotMessageBlock(msg = item.message)
                            is BotTimelineItem.BotTurn -> BotTurnBlock(turn = item)
                        }
                    }
                    if (isBusy) {
                        item(key = "bot-working-indicator") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.accent,
                                )
                                val wakeSuffix = state.botActiveWakeReasons
                                    .takeIf { it.isNotEmpty() }
                                    ?.joinToString(", ")
                                    ?.let { " ($it)" }
                                    .orEmpty()
                                Text(
                                    text = "${s.botWorkingLabel}$wakeSuffix",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.fgSubtle,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Slash Command Palette
        if (matchedSlashCommands.isNotEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = palette.bgLeastVisible,
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                    modifier = Modifier
                        .widthIn(max = EditorialMaxProseWidth)
                        .fillMaxWidth()
                        .border(1.dp, palette.separator, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        matchedSlashCommands.forEach { cmd ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        store.updateBotComposerDraft("")
                                        cmd.action()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(cmd.icon, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "/${cmd.name}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = fonts.mono,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = palette.fgBase,
                                )
                                Text(
                                    text = cmd.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.fgSubtle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        // Pending Attachment Chips
        if (state.botPendingAttachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.botPendingAttachments.forEach { att ->
                    InputChip(
                        selected = false,
                        onClick = { store.removeBotAttachment(att.id) },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text(att.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = { Icon(Icons.Outlined.Close, null, modifier = Modifier.size(14.dp)) },
                    )
                }
            }
        }

        // Flush 40dp Composer Bar (aligned identically with ChatScreen)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgLeastVisible)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = EditorialMaxProseWidth)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Attach file button
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.bgBase,
                    modifier = Modifier
                        .size(40.dp)
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .clickable {
                            pickFiles { picked ->
                                if (picked.isNotEmpty()) store.addBotPickedAttachments(picked)
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = null,
                            tint = palette.fgSubtle,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                val canSend = draft.isNotBlank()
                val submitBotComposer: () -> Unit = {
                    if (canSend) {
                        val trimmed = draft.trim()
                        val matchedSlash = if (trimmed.startsWith("/") && !trimmed.contains(' ') && !trimmed.contains('\n')) {
                            val key = trimmed.removePrefix("/")
                            slashCommands.firstOrNull {
                                it.name.equals(key, ignoreCase = true) ||
                                    it.aliases.any { a -> a.equals(key, ignoreCase = true) }
                            }
                        } else null
                        if (matchedSlash != null) {
                            store.updateBotComposerDraft("")
                            matchedSlash.action()
                        } else {
                            store.sendBotPrompt()
                        }
                    }
                }

                // Input Field
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp, max = 140.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.bgBase)
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = if (isBusy) s.botSteerPlaceholder else s.botAskPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.fgMoreSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { store.updateBotComposerDraft(it) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.fgBase),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyDown &&
                                    (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) &&
                                    keyEvent.isCtrlPressed
                                ) {
                                    submitBotComposer()
                                    true
                                } else {
                                    false
                                }
                            },
                    )
                }

                // Cancel button when busy
                if (isBusy) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = palette.destructive.copy(alpha = 0.16f),
                        modifier = Modifier
                            .size(40.dp)
                            .border(1.dp, palette.destructive.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .clickable { store.cancelBotTurn() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Stop,
                                contentDescription = s.stop,
                                tint = palette.destructive,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                // Send / Steer button
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (canSend) palette.primary else palette.bgLessVisible,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(enabled = canSend) { submitBotComposer() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = s.send,
                            tint = if (canSend) palette.onPrimary else palette.fgMoreSubtle,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    if (showThemePicker) {
        ThemePickerDialog(
            selectedThemeId = state.selectedThemeId,
            language = state.language,
            canSyncToServer = state.activeWorkspace != null,
            onSelect = { store.setThemePreset(it) },
            onSyncToServer = { store.syncCurrentThemeToServer() },
            onDismiss = { showThemePicker = false },
        )
    }
}

@Composable
private fun BotTurnBlock(turn: BotTimelineItem.BotTurn) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    var thinkingExpanded by remember(turn.stableKey) { mutableStateOf(false) }
    var toolsExpanded by remember(turn.stableKey) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bgBase)
            .padding(vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .heightIn(min = 24.dp)
                .background(palette.accent.copy(alpha = 0.55f)),
        )
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.SmartToy,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Bot",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accent,
                )
            }

            // Expandable Thinking Block
            if (turn.thinkingBlocks.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.bgLeastVisible)
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { thinkingExpanded = !thinkingExpanded }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TipsAndUpdates,
                            contentDescription = null,
                            tint = palette.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = s.botThinkingCount(turn.thinkingBlocks.size),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.fgSubtle,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (thinkingExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.fgMoreSubtle,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (thinkingExpanded) {
                        HorizontalDivider(color = palette.separator, thickness = 1.dp)
                        Column(
                            modifier = Modifier.padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            turn.thinkingBlocks.forEachIndexed { idx, block ->
                                if (idx > 0) {
                                    HorizontalDivider(color = palette.separator.copy(alpha = 0.5f), thickness = 1.dp)
                                }
                                MarkdownText(
                                    markdown = block,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Tool Calls Block
            if (turn.toolCalls.isNotEmpty()) {
                val hasError = turn.toolCalls.any { it.isError }
                val toolNamesPreview = remember(turn.toolCalls) {
                    turn.toolCalls.map { it.name }.distinct().take(3).joinToString(", ") +
                        if (turn.toolCalls.map { it.name }.distinct().size > 3) "…" else ""
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.bgLeastVisible)
                        .border(
                            1.dp,
                            if (hasError) palette.error.copy(alpha = 0.45f) else palette.separator,
                            RoundedCornerShape(4.dp),
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toolsExpanded = !toolsExpanded }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Build,
                            contentDescription = null,
                            tint = if (hasError) palette.error else palette.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = s.botToolCallsCount(turn.toolCalls.size),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.fgSubtle,
                        )
                        Text(
                            text = toolNamesPreview,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                            color = palette.fgMoreSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (toolsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.fgMoreSubtle,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (toolsExpanded) {
                        HorizontalDivider(color = palette.separator, thickness = 1.dp)
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            turn.toolCalls.forEach { call ->
                                BotToolInvocationCard(call = call)
                            }
                        }
                    }
                }
            }

            if (turn.quoteQuestion.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.bgLeastVisible)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${s.botQuotePrefix}${turn.quoteQuestion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.fgSubtle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            turn.replyBubbles.forEach { bubble ->
                MarkdownText(
                    markdown = bubble,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun BotToolInvocationCard(call: BotToolInvocation) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current
    var detailExpanded by remember(call.callId) { mutableStateOf(false) }

    val statusColor = when {
        call.isError -> palette.error
        call.hasResult -> palette.success
        else -> palette.warning
    }
    val statusText = when {
        call.isError -> s.errorTag
        call.hasResult -> s.okTag
        else -> s.runningTag
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgBase)
            .border(1.dp, palette.separator, RoundedCornerShape(4.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { detailExpanded = !detailExpanded }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = call.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = fonts.mono,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.fgBase,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = statusColor.copy(alpha = 0.14f),
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            Icon(
                imageVector = if (detailExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = palette.fgMoreSubtle,
                modifier = Modifier.size(15.dp),
            )
        }
        if (detailExpanded) {
            HorizontalDivider(color = palette.separator, thickness = 1.dp)
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val formattedInput = remember(call.input) { BotTimelineHelper.formatJsonIfPossible(call.input) }
                if (formattedInput.isNotBlank() && formattedInput != "{}") {
                    CodeBlockView(
                        code = formattedInput,
                        language = "json",
                        headerTitle = s.botToolInputLabel,
                    )
                }
                if (call.output.isNotBlank()) {
                    val parsedPayload = remember(call.callId, call.output, call.isError) {
                        ToolResultParser.parse(
                            toolName = call.name,
                            inputJson = call.input,
                            resultContent = call.output,
                            resultMetadata = null,
                            isError = call.isError,
                        )
                    }
                    StructuredToolOutputView(payload = parsedPayload)
                }
            }
        }
    }
}

@Composable
private fun BotMessageBlock(msg: BotMessage) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    val body = msg.displayBody().trim()
    if (body.isEmpty() && msg.attachments.isEmpty()) return

    val isReport = msg.userKind == "report"
    val isUser = msg.role == "user" && !isReport

    if (isReport) {
        var expanded by remember(msg.id) { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(palette.bgLeastVisible)
                .border(1.dp, palette.separator, RoundedCornerShape(4.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.AssignmentTurnedIn, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Text(
                    text = s.botTaskReportBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accent,
                )
                if (msg.taskId.isNotBlank()) {
                    Text(
                        text = msg.taskId.take(12),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                        color = palette.fgMoreSubtle,
                    )
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = palette.fgMoreSubtle,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (expanded) {
                HorizontalDivider(color = palette.separator, thickness = 1.dp)
                Box(modifier = Modifier.padding(10.dp)) {
                    MarkdownText(markdown = body, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        return
    }

    // Crush CLI Block Style (no large bubbles — sharp 3dp rail on user messages, clean prose for assistant)
    val railColor = if (isUser) palette.primary else palette.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isUser) palette.bgLeastVisible.copy(alpha = 0.7f) else palette.bgBase)
            .padding(vertical = if (isUser) 8.dp else 4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(if (isUser) 3.dp else 2.dp)
                .heightIn(min = 24.dp)
                .background(railColor.copy(alpha = if (isUser) 1f else 0.55f)),
        )
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (isUser) Icons.Outlined.Person else Icons.Outlined.SmartToy,
                    contentDescription = null,
                    tint = railColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (isUser) "You" else "Bot",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = railColor,
                )
            }

            if (msg.quoteQuestion.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.bgLeastVisible)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${s.botQuotePrefix}${msg.quoteQuestion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.fgSubtle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (body.isNotEmpty()) {
                MarkdownText(
                    markdown = body,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (msg.attachments.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    msg.attachments.forEach { att ->
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = palette.bgLessVisible,
                            modifier = Modifier.border(1.dp, palette.separator, RoundedCornerShape(3.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Outlined.AttachFile, null, tint = palette.fgSubtle, modifier = Modifier.size(12.dp))
                                Text(
                                    text = att.name.ifBlank { att.assetId },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.fgSubtle,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotSearchPanel(
    query: String,
    hits: List<BotSearchHit>,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bgLeastVisible)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(s.botSearchPlaceholder, style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(4.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
            }
        }
        if (isSearching) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.primary)
        } else if (query.isNotBlank()) {
            if (hits.isEmpty()) {
                Text(s.botSearchNoHits, style = MaterialTheme.typography.bodySmall, color = palette.fgMoreSubtle)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(hits.distinctBy { it.messageId }, key = { "bot-hit:${it.messageId}" }) { hit ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.bgBase)
                                .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = hit.role.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (hit.role == "user") palette.primary else palette.accent,
                                )
                                Text(
                                    text = hit.messageId.take(14),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                                    color = palette.fgMoreSubtle,
                                )
                            }
                            Text(
                                text = hit.body.replace('\n', ' '),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.fgBase,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
