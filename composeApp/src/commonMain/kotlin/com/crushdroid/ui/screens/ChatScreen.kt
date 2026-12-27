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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.crushdroid.api.*
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.platform.pickFiles
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.state.SseStatus
import com.crushdroid.state.WorkspaceTab
import com.crushdroid.ui.components.CodeBlockView
import com.crushdroid.ui.components.MarkdownText
import com.crushdroid.ui.components.StructuredToolOutputView
import com.crushdroid.ui.components.SyntaxHighlighter
import com.crushdroid.ui.components.ThemePickerDialog
import com.crushdroid.ui.components.UnifiedDiffView
import com.crushdroid.ui.theme.EditorialMaxProseWidth
import com.crushdroid.ui.theme.LocalCrushPalette
import com.crushdroid.ui.theme.LocalCrushTextStyles
import com.crushdroid.util.DiffUtil
import com.crushdroid.util.ToolResultParser
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

@Composable
fun ChatScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    val s = LocalStrings.current
    val listState = rememberLazyListState()
    var shellMode by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showCompactDialog by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showPermMenu by remember { mutableStateOf(false) }
    var todosExpanded by remember { mutableStateOf(false) }
    var runningMcpPrompt by remember { mutableStateOf<MCPPrompt?>(null) }

    val slashCommands = remember(
        state.activeMainAgent,
        state.permissionMode,
        state.isSessionBusy,
        state.queuedPrompts.size,
        state.skills,
        state.mcpPrompts,
        s,
    ) {
        buildList {
            add(SlashCommandEntry("new", listOf("session"), s.cmdNewDesc, s.cmdSystemBadge, Icons.Outlined.AddComment) {
                store.createSession()
            })
            add(SlashCommandEntry("model", listOf("models"), s.cmdModelDesc, s.cmdSystemBadge, Icons.Outlined.Memory) {
                store.selectTab(WorkspaceTab.SETTINGS)
            })
            add(SlashCommandEntry("compact", listOf("summarize"), s.cmdCompactDesc, s.cmdSystemBadge, Icons.Outlined.Compress) {
                showCompactDialog = true
            })
            add(SlashCommandEntry("compact-preview", listOf("preview"), s.cmdCompactPreviewDesc, s.cmdSystemBadge, Icons.Outlined.Visibility) {
                store.previewSummarize()
            })
            add(SlashCommandEntry("restore", listOf("uncompact", "undo"), s.cmdRestoreDesc, s.cmdSystemBadge, Icons.AutoMirrored.Outlined.Undo) {
                store.undoSummarize()
            })
            add(SlashCommandEntry("plan", listOf("coder", "mode"), s.cmdPlanDesc, s.cmdSystemBadge, Icons.Outlined.Architecture) {
                store.setMainAgent(if (state.activeMainAgent == "plan") "coder" else "plan")
            })
            add(SlashCommandEntry("yolo", listOf("perm"), s.cmdYoloDesc, s.cmdSystemBadge, Icons.Outlined.Bolt) {
                store.setPermissionMode(if (state.permissionMode == PermissionMode.YOLO) PermissionMode.NORMAL else PermissionMode.YOLO)
            })
            add(SlashCommandEntry("sysadmin", emptyList(), s.cmdSysadminDesc, s.cmdSystemBadge, Icons.Outlined.AdminPanelSettings) {
                store.setPermissionMode(if (state.permissionMode == PermissionMode.SYSADMIN) PermissionMode.NORMAL else PermissionMode.SYSADMIN)
            })
            add(SlashCommandEntry("auto-approve", listOf("approve"), s.cmdAutoApproveDesc, s.cmdSystemBadge, Icons.Outlined.VerifiedUser) {
                store.autoApproveActiveSession()
            })
            add(SlashCommandEntry("note", emptyList(), s.cmdNoteDesc, s.cmdSystemBadge, Icons.AutoMirrored.Outlined.StickyNote2) {
                showNoteDialog = true
            })
            add(SlashCommandEntry("init", emptyList(), s.cmdInitDesc, s.cmdSystemBadge, Icons.Outlined.PlayArrow) {
                store.runProjectInitPrompt()
            })
            add(SlashCommandEntry("theme", listOf("themes"), s.cmdThemeDesc, s.cmdSystemBadge, Icons.Outlined.Palette) {
                showThemePicker = true
            })
            add(SlashCommandEntry("files", listOf("diff"), s.cmdFilesDesc, s.cmdSystemBadge, Icons.Outlined.Difference) {
                store.selectTab(WorkspaceTab.FILES)
            })
            add(SlashCommandEntry("mcp", emptyList(), s.cmdMcpDesc, s.cmdSystemBadge, Icons.Outlined.Extension) {
                store.selectTab(WorkspaceTab.EXTENSIONS)
            })
            add(SlashCommandEntry("lsp", listOf("diagnostics"), s.cmdLspDesc, s.cmdSystemBadge, Icons.Outlined.Code) {
                store.selectTab(WorkspaceTab.EXTENSIONS)
            })
            add(SlashCommandEntry("skills", emptyList(), s.cmdSkillsDesc, s.cmdSystemBadge, Icons.Outlined.AutoFixHigh) {
                store.selectTab(WorkspaceTab.EXTENSIONS)
            })
            if (state.queuedPrompts.isNotEmpty()) {
                add(SlashCommandEntry("clear", listOf("clear-queue"), s.cmdClearQueueDesc, s.cmdSystemBadge, Icons.Outlined.ClearAll) {
                    store.clearQueuedPrompts()
                })
            }
            if (state.isSessionBusy) {
                add(SlashCommandEntry("cancel", listOf("stop"), s.cmdCancelDesc, s.cmdSystemBadge, Icons.Outlined.Stop) {
                    store.cancelActiveRun()
                })
            }
            add(SlashCommandEntry("reload", listOf("update-agent"), s.cmdReloadDesc, s.cmdSystemBadge, Icons.Outlined.Refresh) {
                store.updateAgent()
            })

            state.skills.filter { it.userInvocable }.forEach { skill ->
                add(
                    SlashCommandEntry(
                        name = "skill:${skill.name}",
                        aliases = listOf(skill.name),
                        description = skill.description.ifBlank { skill.label.ifBlank { skill.name } },
                        badge = s.cmdSkillBadge,
                        icon = Icons.Outlined.AutoFixHigh,
                    ) {
                        store.updateComposerDraft("Use the '${skill.name}' skill: ")
                    },
                )
            }

            state.mcpPrompts.forEach { prompt ->
                add(
                    SlashCommandEntry(
                        name = "mcp:${prompt.promptId}",
                        aliases = listOf(prompt.promptId, prompt.clientId),
                        description = prompt.description.ifBlank { prompt.title.ifBlank { prompt.promptId } },
                        badge = s.cmdMcpPromptBadge,
                        icon = Icons.Outlined.Extension,
                    ) {
                        if (prompt.arguments.isEmpty()) {
                            store.fetchAndInsertMcpPrompt(prompt, emptyMap())
                        } else {
                            runningMcpPrompt = prompt
                        }
                    },
                )
            }
        }
    }

    val slashQuery: String? = remember(state.composerDraft, shellMode) {
        val raw = state.composerDraft
        if (!shellMode && raw.startsWith("/") && !raw.contains('\n') && !raw.contains(' ')) {
            raw.removePrefix("/").trim()
        } else null
    }

    val filteredSlashCommands = remember(slashQuery, slashCommands) {
        val q = slashQuery ?: return@remember emptyList()
        if (q.isEmpty()) slashCommands
        else slashCommands.filter { cmd ->
            cmd.name.contains(q, ignoreCase = true) ||
                cmd.aliases.any { it.contains(q, ignoreCase = true) } ||
                cmd.description.contains(q, ignoreCase = true)
        }
    }

    // Cache parsed ContentParts per message snapshot to avoid O(N) JSON re-decoding on every streaming token
    val parsedPartsCache = remember { mutableMapOf<String, Pair<String, List<ContentPart>>>() }
    val partsByMessageId = remember(state.messages) {
        val activeIds = state.messages.map { it.id }.toSet()
        parsedPartsCache.keys.retainAll(activeIds)
        buildMap<String, List<ContentPart>>(state.messages.size) {
            state.messages.forEach { msg ->
                val fingerprint = "${msg.updatedAt}:${msg.parts.size}:${msg.parts.lastOrNull()?.data?.toString()?.length ?: 0}"
                val cached = parsedPartsCache[msg.id]
                val parts = if (cached != null && cached.first == fingerprint) {
                    cached.second
                } else {
                    msg.typedParts().also { parsedPartsCache[msg.id] = fingerprint to it }
                }
                put(msg.id, parts)
            }
        }
    }

    val toolResultsByCallId = remember(partsByMessageId) {
        buildMap<String, ContentPart.ToolResult> {
            partsByMessageId.values.forEach { parts ->
                parts.forEach { part ->
                    if (part is ContentPart.ToolResult && part.toolCallId.isNotBlank()) {
                        put(part.toolCallId, part)
                    }
                }
            }
        }
    }

    val visibleMessages = remember(state.messages, partsByMessageId) {
        state.messages.filter { msg ->
            if (msg.role == "tool") {
                partsByMessageId[msg.id].orEmpty().any { it !is ContentPart.ToolResult }
            } else true
        }
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase),
    ) {
        // Compact Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgLeastVisible)
                .then(if (showBackToTree) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (showBackToTree) {
                    IconButton(onClick = { store.showMobileTree() }, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = s.workspacesAndSessions,
                            tint = palette.fgBase,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                val dotColor = when (state.sseStatus) {
                    SseStatus.CONNECTED -> palette.success
                    SseStatus.CONNECTING -> palette.warning
                    SseStatus.DISCONNECTED -> palette.destructive
                }
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { store.reconnectSseNow() },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = state.activeSession?.title?.ifBlank { s.untitledSession } ?: s.newSession,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.fgBase,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val wsName = state.activeWorkspace?.path
                            ?.substringAfterLast('/')?.substringAfterLast('\\')
                            .orEmpty()
                        Text(
                            text = wsName,
                            style = styles.tabularStat,
                            color = palette.fgMoreSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.gitBranch.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Outlined.AccountTree,
                                contentDescription = null,
                                tint = palette.fgMoreSubtle,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = state.gitBranch,
                                style = styles.tabularStat,
                                color = palette.fgMoreSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val cost = state.activeSession?.cost ?: 0.0
                        if (cost > 0) {
                            Text(
                                text = "$${((cost * 10000).toInt() / 10000.0)}",
                                style = styles.tabularStat,
                                color = palette.fgMoreSubtle,
                            )
                        }
                    }
                }

                IconButton(onClick = { store.createSession() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.AddComment, contentDescription = s.newSession, tint = palette.accent, modifier = Modifier.size(18.dp))
                }

                Box {
                    IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(s.autoApproveSession) },
                            leadingIcon = { Icon(Icons.Outlined.VerifiedUser, null) },
                            onClick = {
                                showOverflowMenu = false
                                store.autoApproveActiveSession()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(s.addSessionNote) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.StickyNote2, null) },
                            onClick = {
                                showOverflowMenu = false
                                showNoteDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(s.compactContext) },
                            leadingIcon = { Icon(Icons.Outlined.Compress, null) },
                            onClick = {
                                showOverflowMenu = false
                                showCompactDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(s.undoCompaction) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Undo, null) },
                            onClick = {
                                showOverflowMenu = false
                                store.undoSummarize()
                            },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(s.reloadAgentConfig) },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                            onClick = {
                                showOverflowMenu = false
                                store.updateAgent()
                            },
                        )
                    }
                }
            }

            // Crisp Tag Strip with Vector Icons
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val activeModelName = state.activeAgentSession?.modelCfg?.model
                    ?: state.agentInfo?.modelCfg?.model
                    ?: state.agentInfo?.model?.name
                    ?: s.selectModel
                CompactTag(
                    icon = Icons.Outlined.Memory,
                    label = activeModelName,
                    color = palette.primary,
                    onClick = { store.selectTab(WorkspaceTab.SETTINGS) },
                )

                val isPlan = state.activeMainAgent == "plan"
                CompactTag(
                    icon = if (isPlan) Icons.Outlined.Architecture else Icons.Outlined.Code,
                    label = if (isPlan) s.agentPlan else s.agentCoder,
                    color = if (isPlan) palette.plan else palette.accent,
                    onClick = {
                        if (!state.isSessionBusy) store.setMainAgent(if (isPlan) "coder" else "plan")
                    },
                )

                Box {
                    val permColor = when (state.permissionMode) {
                        PermissionMode.YOLO -> palette.yolo
                        PermissionMode.SYSADMIN -> palette.destructive
                        else -> palette.fgSubtle
                    }
                    CompactTag(
                        icon = Icons.Outlined.Security,
                        label = state.permissionMode.uppercase(),
                        color = permColor,
                        onClick = { showPermMenu = true },
                    )
                    DropdownMenu(expanded = showPermMenu, onDismissRequest = { showPermMenu = false }) {
                        PermissionMode.all.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.uppercase()) },
                                onClick = {
                                    showPermMenu = false
                                    store.setPermissionMode(m)
                                },
                            )
                        }
                    }
                }

                val todos = state.activeSession?.todos.orEmpty()
                if (todos.isNotEmpty()) {
                    val done = todos.count { it.status == "completed" }
                    CompactTag(
                        icon = Icons.Outlined.Checklist,
                        label = "${s.todosLabel} $done/${todos.size}",
                        color = palette.success,
                        onClick = { todosExpanded = !todosExpanded },
                    )
                }

                if (state.runningJobsCount > 0) {
                    CompactTag(
                        icon = Icons.Outlined.PlayCircleOutline,
                        label = "${s.jobsLabel} ${state.runningJobsCount}",
                        color = palette.busy,
                        onClick = {},
                    )
                }

                val totalTokens = (state.activeSession?.promptTokens ?: 0L) +
                    (state.activeSession?.completionTokens ?: 0L)
                if (totalTokens > 0) {
                    val formattedTokens = if (totalTokens >= 1000) "${totalTokens / 1000}k" else "$totalTokens"
                    CompactTag(
                        icon = Icons.Outlined.DataUsage,
                        label = formattedTokens,
                        color = palette.fgMoreSubtle,
                        onClick = {},
                    )
                }
            }
        }

        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        // Slim SSE Disconnected / Reconnect Banner (one-tap manual reconnect, never crashes)
        if (state.sseStatus == SseStatus.DISCONNECTED && state.activeWorkspace != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.destructive.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.WifiOff, contentDescription = null, tint = palette.destructive, modifier = Modifier.size(14.dp))
                Text(
                    text = s.sseDisconnectedBanner(state.sseStatusDetail.ifBlank { "..." }),
                    style = styles.metaFooter,
                    color = palette.fgBase,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = palette.primary,
                    modifier = Modifier.clickable { store.reconnectSseNow() },
                ) {
                    Text(
                        text = s.reconnectNow,
                        style = styles.badge,
                        color = palette.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            HorizontalDivider(color = palette.destructive.copy(alpha = 0.4f), thickness = 1.dp)
        }

        // Inline Expandable Todos Strip (Vector Icons only!)
        val activeTodos = state.activeSession?.todos.orEmpty()
        if (todosExpanded && activeTodos.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = s.activeSessionTodos(activeTodos.count { it.status == "completed" }, activeTodos.size),
                    style = styles.badge,
                    color = palette.success,
                )
                activeTodos.forEach { todo ->
                    val (icon, tint) = when (todo.status) {
                        "completed" -> Icons.Outlined.CheckCircle to palette.success
                        "in_progress" -> Icons.Outlined.Pending to palette.busy
                        else -> Icons.Outlined.RadioButtonUnchecked to palette.fgMoreSubtle
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (todo.status == "in_progress" && todo.activeForm.isNotBlank()) todo.activeForm else todo.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (todo.status == "completed") palette.fgSubtle else palette.fgBase,
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.separator, thickness = 1.dp)
        }

        // Compaction Progress / Preview Strip
        if (state.isSummarizing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.secondary)
            Text(
                text = state.summarizeProgress.ifBlank { s.compactContext },
                style = styles.metaFooter,
                color = palette.secondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        state.summarizePreview?.let { preview ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLessVisible)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = s.compactionPreviewTitle(preview.replaced, preview.kept, preview.promptTokens),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.secondary,
                )
                Text(
                    text = preview.text.take(500),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.fgSubtle,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { store.discardSummarizePreview() }, shape = RoundedCornerShape(4.dp)) {
                        Text(s.discard)
                    }
                    Button(onClick = { store.acceptSummarizePreview() }, shape = RoundedCornerShape(4.dp)) {
                        Text(s.acceptCompaction)
                    }
                }
            }
            HorizontalDivider(color = palette.secondary.copy(alpha = 0.5f), thickness = 1.dp)
        }

        // SOTA Editorial Message Stream
        if (visibleMessages.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(s.readyToCrush, style = MaterialTheme.typography.titleLarge, color = palette.fgBase)
                    if (state.agentInfo?.isReady == false) {
                        Spacer(Modifier.height(4.dp))
                        FilledTonalButton(
                            onClick = { store.selectTab(WorkspaceTab.SETTINGS) },
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(s.configureProviderModel)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(visibleMessages, key = { it.id }) { msg ->
                    CrushMessageStreamBlock(
                        message = msg,
                        parts = partsByMessageId[msg.id].orEmpty(),
                        toolResultsByCallId = toolResultsByCallId,
                        toolProgressByCallId = state.toolProgressByCallId,
                    )
                }

                if (state.isSessionBusy || state.isShellRunning) {
                    item(key = "busy-indicator") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.75.dp,
                                color = palette.busy,
                            )
                            Text(
                                text = if (state.isShellRunning) s.runningShell else s.crushWorking,
                                style = styles.metaFooter,
                                color = palette.busy,
                            )
                        }
                    }
                }
            }
        }

        // Queued Prompts Strip
        if (state.queuedPrompts.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLessVisible)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${s.queuedPrefix(state.queuedPrompts.size)} ${state.queuedPrompts.first().take(48)}",
                    style = styles.metaFooter,
                    color = palette.warning,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(
                    onClick = { store.clearQueuedPrompts() },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                    Text(s.clear, style = styles.metaFooter, color = palette.destructive)
                }
            }
        }

        // Pending Attachments Strip
        if (state.pendingAttachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.pendingAttachments.forEach { att ->
                    InputChip(
                        selected = true,
                        shape = RoundedCornerShape(3.dp),
                        onClick = { store.removeAttachment(att.id) },
                        leadingIcon = { Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(13.dp)) },
                        label = { Text("${att.fileName} (${att.sizeBytes / 1024}KB)", style = styles.tabularStat) },
                        trailingIcon = { Icon(Icons.Outlined.Close, null, modifier = Modifier.size(13.dp)) },
                    )
                }
            }
        }

        // Slash Command Autocomplete Popup (Vector Icons + Sarasa Mono)
        if (slashQuery != null && filteredSlashCommands.isNotEmpty()) {
            HorizontalDivider(color = palette.primary.copy(alpha = 0.55f), thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible)
                    .heightIn(max = 236.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLessVisible.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${s.slashCommandsTitle}  /$slashQuery",
                        style = styles.badge,
                        color = palette.accent,
                    )
                    Text(
                        text = "${filteredSlashCommands.size}",
                        style = styles.tabularStat,
                        color = palette.fgMoreSubtle,
                    )
                }
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(filteredSlashCommands, key = { "${it.badge}:${it.name}" }) { cmd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    store.updateComposerDraft("")
                                    cmd.action()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = cmd.icon,
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "/${cmd.name}",
                                style = styles.toolHeader,
                                color = palette.accent,
                                maxLines = 1,
                            )
                            Text(
                                text = cmd.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.fgSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .background(palette.primary.copy(alpha = 0.16f), RoundedCornerShape(2.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text(cmd.badge, style = styles.badge, color = palette.fgSubtle)
                            }
                        }
                        HorizontalDivider(color = palette.separator.copy(alpha = 0.45f), thickness = 0.5.dp)
                    }
                }
            }
        }

        // Flush-aligned 40dp Composer Bar
        HorizontalDivider(color = palette.separator, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgLeastVisible)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (shellMode) palette.warning.copy(alpha = 0.18f) else palette.bgBase)
                    .border(1.dp, if (shellMode) palette.warning else palette.separator, RoundedCornerShape(4.dp))
                    .clickable { shellMode = !shellMode },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Terminal,
                    contentDescription = "Shell",
                    tint = if (shellMode) palette.warning else palette.fgSubtle,
                    modifier = Modifier.size(19.dp),
                )
            }

            if (!shellMode) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.bgBase)
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .clickable { pickFiles { files -> store.addPickedAttachments(files) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = palette.fgSubtle, modifier = Modifier.size(19.dp))
                }
            }

            val canSend = state.composerDraft.isNotBlank() || state.pendingAttachments.isNotEmpty()
            val submitComposer: () -> Unit = {
                if (canSend) {
                    val text = state.composerDraft
                    val trimmed = text.trim()
                    val matchedSlash = if (!shellMode && trimmed.startsWith("/") && !trimmed.contains(' ') && !trimmed.contains('\n')) {
                        val key = trimmed.removePrefix("/")
                        slashCommands.firstOrNull {
                            it.name.equals(key, ignoreCase = true) ||
                                it.aliases.any { a -> a.equals(key, ignoreCase = true) }
                        }
                    } else null

                    if (matchedSlash != null) {
                        store.updateComposerDraft("")
                        matchedSlash.action()
                    } else if (shellMode || text.trimStart().startsWith("!")) {
                        val cmd = text.trimStart().removePrefix("!").trim()
                        store.runBangShellCommand(cmd)
                    } else {
                        store.sendPrompt(text)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp, max = 128.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.bgBase)
                    .border(
                        1.dp,
                        if (shellMode) palette.warning.copy(alpha = 0.7f)
                        else if (slashQuery != null) palette.primary
                        else palette.separator,
                        RoundedCornerShape(4.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.composerDraft.isEmpty()) {
                    Text(
                        text = if (shellMode) s.shellModePlaceholder
                        else if (state.isSessionBusy) s.queueFollowUpPlaceholder
                        else s.askCrushPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.fgMostSubtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = state.composerDraft,
                    onValueChange = { store.updateComposerDraft(it) },
                    textStyle = (if (shellMode) styles.codeBlock else MaterialTheme.typography.bodyMedium).copy(color = palette.fgBase),
                    cursorBrush = SolidColor(palette.accent),
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown &&
                                (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) &&
                                keyEvent.isCtrlPressed
                            ) {
                                submitComposer()
                                true
                            } else {
                                false
                            }
                        },
                )
            }

            if (state.isSessionBusy) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.destructive)
                        .clickable { store.cancelActiveRun() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Stop, contentDescription = s.stop, tint = palette.onPrimary, modifier = Modifier.size(19.dp))
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        when {
                            !canSend -> palette.bgLessVisible
                            shellMode -> palette.warning
                            else -> palette.primary
                        },
                    )
                    .clickable(enabled = canSend) { submitComposer() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = s.send,
                    tint = when {
                        !canSend -> palette.fgMostSubtle
                        shellMode -> palette.bgBase
                        else -> palette.onPrimary
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (showNoteDialog) {
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.addSessionNote) },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(s.sessionNoteLabel) },
                    minLines = 3,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.addSessionNote(noteText)
                        showNoteDialog = false
                    },
                    enabled = noteText.isNotBlank(),
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.injectNote) }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text(s.cancel) } },
        )
    }

    if (showCompactDialog) {
        var instructions by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCompactDialog = false },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.compactDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.compactDialogDesc, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text(s.compactInstructionsLabel) },
                        minLines = 2,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            store.previewSummarize(instructions)
                            showCompactDialog = false
                        },
                        shape = RoundedCornerShape(4.dp),
                    ) { Text(s.preview) }
                    Button(
                        onClick = {
                            store.summarizeSession(instructions)
                            showCompactDialog = false
                        },
                        shape = RoundedCornerShape(4.dp),
                    ) { Text(s.compactNow) }
                }
            },
            dismissButton = { TextButton(onClick = { showCompactDialog = false }) { Text(s.cancel) } },
        )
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

    runningMcpPrompt?.let { prompt ->
        val argValues = remember(prompt.id) { mutableStateMapOf<String, String>() }
        AlertDialog(
            onDismissRequest = { runningMcpPrompt = null },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(prompt.title.ifBlank { prompt.promptId }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (prompt.description.isNotBlank()) {
                        Text(prompt.description, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                    }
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.fetchAndInsertMcpPrompt(prompt, argValues.toMap())
                        runningMcpPrompt = null
                    },
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.insertIntoChat) }
            },
            dismissButton = { TextButton(onClick = { runningMcpPrompt = null }) { Text(s.cancel) } },
        )
    }
}

private data class SlashCommandEntry(
    val name: String,
    val aliases: List<String>,
    val description: String,
    val badge: String,
    val icon: ImageVector,
    val action: () -> Unit,
)

@Composable
private fun CompactTag(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    val fg = if (color == palette.fgSubtle || color == palette.fgMoreSubtle) palette.fgBase else color
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(color.copy(alpha = 0.13f))
            .border(1.dp, color.copy(alpha = 0.38f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            style = styles.badge,
            color = fg,
            maxLines = 1,
        )
    }
}

/**
 * SOTA editorial Crush CLI message stream block:
 * - Capped max reading measure (`720dp`) on wide screens, full width on phones
 * - Crisp vector icons before every block/tool/thinking/shell/footer — zero Unicode emojis!
 * - Sarasa UI SC prose + Sarasa Mono SC code/metadata with optical kerning & tabular numerals
 */
@Composable
private fun CrushMessageStreamBlock(
    message: Message,
    parts: List<ContentPart>,
    toolResultsByCallId: Map<String, ContentPart.ToolResult>,
    toolProgressByCallId: Map<String, String>,
) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    val s = LocalStrings.current
    val isUser = message.role == "user"

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = EditorialMaxProseWidth)
                .fillMaxWidth(),
        ) {
            if (message.isSummaryMessage) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = palette.secondary.copy(alpha = 0.4f))
                    Icon(Icons.Outlined.Compress, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(13.dp))
                    Text(s.compactedSummary, style = styles.badge, color = palette.secondary)
                    HorizontalDivider(modifier = Modifier.weight(1f), color = palette.secondary.copy(alpha = 0.4f))
                }
            }

            if (isUser) {
                // User Block: full-measure crisp 3dp left vertical bar + leading Person icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgLeastVisible.copy(alpha = 0.85f))
                        .height(IntrinsicSize.Min),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(palette.primary),
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.padding(top = 4.dp).size(15.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            parts.forEach { part ->
                                RenderMessagePart(
                                    part = part,
                                    toolResultsByCallId = toolResultsByCallId,
                                    toolProgressByCallId = toolProgressByCallId,
                                )
                            }
                        }
                    }
                }
            } else {
                // Assistant Block: open editorial stream filling measure cleanly and centered on ultra-wide
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    parts.forEach { part ->
                        RenderMessagePart(
                            part = part,
                            toolResultsByCallId = toolResultsByCallId,
                            toolProgressByCallId = toolProgressByCallId,
                        )
                    }

                    val modelLabel = message.modelName.ifBlank { message.model }
                    if (modelLabel.isNotBlank() || message.provider.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = listOfNotNull(
                                    modelLabel.takeIf { it.isNotBlank() },
                                    message.provider.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = styles.metaFooter,
                                color = palette.fgMostSubtle,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderMessagePart(
    part: ContentPart,
    toolResultsByCallId: Map<String, ContentPart.ToolResult>,
    toolProgressByCallId: Map<String, String>,
) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    val s = LocalStrings.current

    when (part) {
        is ContentPart.Text -> {
            if (!part.hidden && part.text.isNotBlank()) {
                MarkdownText(markdown = part.text)
            }
        }

        is ContentPart.Reasoning -> {
            if (part.thinking.isNotBlank()) {
                val title = if (part.startedAt > 0 && part.finishedAt >= part.startedAt) {
                    s.thoughtForSeconds(part.finishedAt - part.startedAt)
                } else s.thinkingLabel
                CliLeftRailCollapsible(
                    leadingIcon = {
                        Icon(Icons.Outlined.TipsAndUpdates, contentDescription = null, tint = palette.plan, modifier = Modifier.size(15.dp))
                    },
                    title = title,
                    subtitle = "",
                    accentColor = palette.plan,
                    initiallyExpanded = false,
                ) {
                    Text(
                        text = part.thinking,
                        style = styles.proseSmall,
                        color = palette.fgSubtle,
                    )
                }
            }
        }

        is ContentPart.ToolCall -> {
            val result = toolResultsByCallId[part.id]
            val liveOutput = toolProgressByCallId[part.id]
            CliToolCallBlock(call = part, result = result, liveOutput = liveOutput)
        }

        is ContentPart.ToolResult -> {
            val color = if (part.isError) palette.destructive else palette.success
            val parsed = remember(part.name, part.content, part.metadata, part.isError) {
                ToolResultParser.parse(
                    toolName = part.name,
                    inputJson = null,
                    resultContent = part.content,
                    resultMetadata = part.metadata,
                    isError = part.isError,
                )
            }
            CliLeftRailCollapsible(
                leadingIcon = {
                    Icon(
                        imageVector = if (part.isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(14.dp),
                    )
                },
                title = part.name.ifBlank { part.toolCallId.take(8) },
                subtitle = "",
                accentColor = color,
                initiallyExpanded = false,
            ) {
                StructuredToolOutputView(payload = parsed)
            }
        }

        is ContentPart.ShellCommand -> {
            val highlightedCmd = remember(part.command, palette) {
                SyntaxHighlighter.highlight(part.command, "bash", palette)
            }
            val cleanOut = remember(part.output) { ToolResultParser.stripAnsi(part.output).trimEnd() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgLeastVisible)
                    .height(IntrinsicSize.Min),
            ) {
                Box(modifier = Modifier.width(2.5.dp).fillMaxHeight().background(palette.warning))
                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.Terminal, contentDescription = null, tint = palette.warning, modifier = Modifier.size(14.dp))
                        Text(
                            text = highlightedCmd,
                            style = styles.toolHeader,
                            color = palette.warning,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val exitColor = if (part.exitCode == 0) palette.success else palette.destructive
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (part.exitCode == 0) Icons.Outlined.Check else Icons.Outlined.Close,
                                contentDescription = null,
                                tint = exitColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = s.exitCodeLabel(part.exitCode),
                                style = styles.tabularStat,
                                color = exitColor,
                            )
                        }
                    }
                    if (cleanOut.isNotBlank()) {
                        CodeBlockView(code = cleanOut, language = "stdout", showLineNumbers = false)
                    }
                }
            }
        }

        is ContentPart.SubAgentReport -> {
            val accent = if (part.failed) palette.destructive else palette.info
            CliLeftRailCollapsible(
                leadingIcon = {
                    Icon(
                        imageVector = if (part.failed) Icons.Outlined.ErrorOutline else Icons.Outlined.Hub,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp),
                    )
                },
                title = "${s.subAgentLabel}: ${part.label}",
                subtitle = if (part.failed) s.failedTag else s.doneTag,
                accentColor = accent,
                initiallyExpanded = false,
            ) {
                MarkdownText(markdown = part.output)
            }
        }

        is ContentPart.Binary -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .background(palette.bgLessVisible.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = palette.info, modifier = Modifier.size(13.dp))
                Text(
                    text = "${part.path.ifBlank { "attachment" }} (${part.mimeType})",
                    style = styles.metaFooter,
                    color = palette.info,
                )
            }
        }

        is ContentPart.ImageUrl -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null, tint = palette.info, modifier = Modifier.size(14.dp))
                Text(text = part.url, style = styles.metaFooter, color = palette.info)
            }
        }

        is ContentPart.Finish -> {
            if (part.reason == "error" || part.reason == "canceled" || part.reason == "content_filter") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = palette.destructive, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${part.reason.uppercase()}: ${part.message.ifBlank { part.details }}",
                        style = styles.metaFooter,
                        color = palette.destructive,
                    )
                }
            }
        }

        is ContentPart.Unknown -> Unit
    }
}

@Composable
private fun CliToolCallBlock(
    call: ContentPart.ToolCall,
    result: ContentPart.ToolResult?,
    liveOutput: String?,
) {
    val palette = LocalCrushPalette.current
    val normalizedTool = remember(call.name) { call.name.trim().lowercase() }
    val inputObj = remember(call.input) {
        runCatching { CrushJson.parseToJsonElement(call.input) as? JsonObject }.getOrNull()
    }
    val summary = remember(normalizedTool, inputObj) {
        val desc = (inputObj?.get("description") as? JsonPrimitive)?.contentOrNull
        val cmd = (inputObj?.get("command") as? JsonPrimitive)?.contentOrNull
        val filePath = (inputObj?.get("file_path") as? JsonPrimitive)?.contentOrNull
            ?: (inputObj?.get("path") as? JsonPrimitive)?.contentOrNull
        val offset = (inputObj?.get("offset") as? JsonPrimitive)?.intOrNull
        val limit = (inputObj?.get("limit") as? JsonPrimitive)?.intOrNull
        val pattern = (inputObj?.get("pattern") as? JsonPrimitive)?.contentOrNull
        val url = (inputObj?.get("url") as? JsonPrimitive)?.contentOrNull
        when {
            normalizedTool == "bash" && !desc.isNullOrBlank() -> desc.take(64)
            !cmd.isNullOrBlank() -> cmd.lineSequence().firstOrNull().orEmpty().trim().take(68)
            !filePath.isNullOrBlank() -> {
                val base = filePath.substringAfterLast('/').substringAfterLast('\\')
                if (normalizedTool == "view" && offset != null && offset > 0) {
                    val start = offset + 1
                    val end = if (limit != null && limit > 0) start + limit - 1 else null
                    if (end != null) "$base:$start-$end" else "$base:$start+"
                } else base
            }
            !pattern.isNullOrBlank() -> pattern.take(48)
            !url.isNullOrBlank() -> url.take(48)
            else -> ""
        }
    }

    val parsedPayload = remember(call.name, call.input, result?.content, result?.metadata, result?.isError) {
        if (result == null) null
        else ToolResultParser.parse(
            toolName = call.name,
            inputJson = call.input,
            resultContent = result.content,
            resultMetadata = result.metadata,
            isError = result.isError,
        )
    }

    val isRunning = result == null && !call.finished
    val statusColor = when {
        isRunning -> palette.busy
        result?.isError == true || result?.outcome == "denied" -> palette.destructive
        result?.outcome == "cancelled" || result?.outcome == "interrupted" -> palette.warning
        else -> palette.success
    }

    CliLeftRailCollapsible(
        leadingIcon = {
            when {
                isRunning -> CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.6.dp,
                    color = statusColor,
                )
                result?.isError == true || result?.outcome == "denied" -> Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(14.dp),
                )
                result?.outcome == "cancelled" || result?.outcome == "interrupted" -> Icon(
                    Icons.Outlined.Block,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(14.dp),
                )
                else -> Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(14.dp),
                )
            }
        },
        title = call.name,
        subtitle = summary,
        accentColor = statusColor,
        initiallyExpanded = liveOutput != null && result == null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val isBuiltinStructuredTool = normalizedTool in setOf(
                "view", "bash", "edit", "multiedit", "write", "grep", "glob", "ls", "lsp_diagnostics", "diagnostics", "terminal",
            )

            // When still running (no result yet), preview edit diff or bash command cleanly
            if (result == null) {
                val oldStr = (inputObj?.get("old_string") as? JsonPrimitive)?.contentOrNull
                    ?: (inputObj?.get("old_content") as? JsonPrimitive)?.contentOrNull
                val newStr = (inputObj?.get("new_string") as? JsonPrimitive)?.contentOrNull
                    ?: (inputObj?.get("new_content") as? JsonPrimitive)?.contentOrNull
                val cmd = (inputObj?.get("command") as? JsonPrimitive)?.contentOrNull

                when {
                    oldStr != null && newStr != null -> {
                        val diff = remember(oldStr, newStr) { DiffUtil.compute(oldStr, newStr) }
                        UnifiedDiffView(lines = diff, maxLines = 80)
                    }
                    normalizedTool == "bash" && !cmd.isNullOrBlank() -> {
                        CodeBlockView(code = cmd, language = "bash", showLineNumbers = false)
                    }
                    call.input.isNotBlank() && !isBuiltinStructuredTool -> {
                        CodeBlockView(code = call.input.take(2000), language = "json", showLineNumbers = false)
                    }
                }
            } else if (!isBuiltinStructuredTool && call.input.isNotBlank() && call.input.trim() != "{}") {
                // For MCP / custom tools, show syntax-highlighted JSON parameters alongside structured result
                CodeBlockView(code = call.input.take(2000), language = "json", showLineNumbers = false)
            }

            if (!liveOutput.isNullOrBlank() && result == null) {
                val cleanLive = remember(liveOutput) { ToolResultParser.stripAnsi(liveOutput.takeLast(3000)) }
                CodeBlockView(code = cleanLive, language = "live", showLineNumbers = false)
            }

            if (parsedPayload != null) {
                StructuredToolOutputView(payload = parsedPayload)
            }
        }
    }
}

@Composable
private fun CliLeftRailCollapsible(
    leadingIcon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    accentColor: Color,
    initiallyExpanded: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                leadingIcon()
            }
            Text(
                text = title,
                style = styles.toolHeader,
                color = palette.fgBase,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = styles.toolArg,
                    color = palette.fgSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.KeyboardArrowDown else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.fgMostSubtle,
                modifier = Modifier.size(16.dp),
            )
        }

        if (expanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 7.dp, top = 3.dp, bottom = 4.dp)
                    .height(IntrinsicSize.Min),
            ) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(accentColor.copy(alpha = 0.45f)),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                ) {
                    content()
                }
            }
        }
    }
}
