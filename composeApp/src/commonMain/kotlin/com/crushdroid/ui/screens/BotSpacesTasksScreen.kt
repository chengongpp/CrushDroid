package com.crushdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crushdroid.api.BotAssignmentTask
import com.crushdroid.api.BotSpaceContextDocument
import com.crushdroid.api.BotTaskSpace
import com.crushdroid.api.BotTaskStatus
import com.crushdroid.api.CrushApiException
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.ui.components.MarkdownText
import com.crushdroid.ui.theme.EditorialMaxProseWidth
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette

@Composable
fun BotSpacesTasksScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current

    var subTab by remember { mutableStateOf(0) } // 0 = Spaces, 1 = Tasks
    var taskStatusFilter by remember { mutableStateOf(0) } // 0 = All, 1 = Open, 2 = Closed
    var selectedSpaceFilter by remember { mutableStateOf<String?>(null) }

    var showCreateSpaceDialog by remember { mutableStateOf(false) }
    var editingSpace by remember { mutableStateOf<BotTaskSpace?>(null) }
    var editingContextSpace by remember { mutableStateOf<BotTaskSpace?>(null) }

    val openTasksCount = remember(state.botTasks) { state.botTasks.count { it.isOpen } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .then(if (showBackToTree) Modifier.statusBarsPadding() else Modifier),
    ) {
        // Compact Sub-Tab Header Row (no redundant title row)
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
            SubTabChip(
                label = "${s.botSpacesSubtab} (${state.botSpaces.size})",
                selected = subTab == 0,
                onClick = { subTab = 0 },
                modifier = Modifier.weight(1f),
            )
            SubTabChip(
                label = "${s.botTasksSubtab} ($openTasksCount/${state.botTasks.size})",
                selected = subTab == 1,
                onClick = { subTab = 1 },
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showCreateSpaceDialog = true }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = s.botNewSpace, tint = palette.accent, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { store.refreshBotSpacesAndTasks() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (subTab == 0) {
                val spaces = remember(state.botSpaces) { state.botSpaces.distinctBy { it.id } }
                if (spaces.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(s.botNoSpaces, style = MaterialTheme.typography.bodyMedium, color = palette.fgSubtle)
                            Button(onClick = { showCreateSpaceDialog = true }, shape = RoundedCornerShape(4.dp)) {
                                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.botNewSpace)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = EditorialMaxProseWidth)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(spaces, key = { "bot-space:${it.id}" }) { sp ->
                            val spaceTasks = state.botTasks.filter { it.spaceId == sp.id }
                            val spaceOpen = spaceTasks.count { it.isOpen }
                            SpaceCard(
                                space = sp,
                                openCount = spaceOpen,
                                totalCount = spaceTasks.size,
                                onEdit = { editingSpace = sp },
                                onOpenContext = {
                                    editingContextSpace = sp
                                    store.loadBotSpaceContext(sp.id)
                                },
                                onViewTasks = {
                                    selectedSpaceFilter = sp.id
                                    subTab = 1
                                },
                            )
                        }
                    }
                }
            } else {
                // Tasks Sub-Tab
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = EditorialMaxProseWidth)
                        .fillMaxWidth(),
                ) {
                    // Filter Chips Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = taskStatusFilter == 0,
                            onClick = { taskStatusFilter = 0 },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(s.botFilterAll) },
                        )
                        FilterChip(
                            selected = taskStatusFilter == 1,
                            onClick = { taskStatusFilter = 1 },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text("${s.botFilterOpen} ($openTasksCount)") },
                        )
                        FilterChip(
                            selected = taskStatusFilter == 2,
                            onClick = { taskStatusFilter = 2 },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(s.botFilterClosed) },
                        )
                        if (selectedSpaceFilter != null) {
                            val spName = state.botSpaces.firstOrNull { it.id == selectedSpaceFilter }?.name
                                ?: selectedSpaceFilter.orEmpty()
                            InputChip(
                                selected = true,
                                onClick = { selectedSpaceFilter = null },
                                shape = RoundedCornerShape(4.dp),
                                label = { Text(spName, maxLines = 1) },
                                trailingIcon = { Icon(Icons.Outlined.Close, null, modifier = Modifier.size(14.dp)) },
                            )
                        }
                    }

                    val filteredTasks = remember(state.botTasks, taskStatusFilter, selectedSpaceFilter) {
                        state.botTasks
                            .distinctBy { it.sessionId }
                            .filter { t ->
                                val statusOk = when (taskStatusFilter) {
                                    1 -> t.isOpen
                                    2 -> !t.isOpen
                                    else -> true
                                }
                                val spaceOk = selectedSpaceFilter == null || t.spaceId == selectedSpaceFilter
                                statusOk && spaceOk
                            }
                    }

                    if (filteredTasks.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(s.botNoTasks, style = MaterialTheme.typography.bodyMedium, color = palette.fgSubtle)
                        }
                    } else {
                        val spaceNamesById = remember(state.botSpaces) {
                            state.botSpaces.associate { it.id to it.name }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(filteredTasks, key = { "bot-task:${it.sessionId}" }) { task ->
                                TaskCard(
                                    task = task,
                                    spaceName = spaceNamesById[task.spaceId],
                                    onMarkComplete = { store.markBotTaskComplete(task.sessionId) },
                                    onInspectSession = { store.openDelegatedTaskSession(task) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSpaceDialog) {
        SpaceFormDialog(
            title = s.botNewSpace,
            initial = null,
            onDismiss = { showCreateSpaceDialog = false },
            onSave = { name, goal, color, projects ->
                store.createBotSpace(name, goal, color, projects)
                showCreateSpaceDialog = false
            },
        )
    }

    editingSpace?.let { sp ->
        SpaceFormDialog(
            title = s.botEditSpace,
            initial = sp,
            onDismiss = { editingSpace = null },
            onSave = { name, goal, color, projects ->
                store.updateBotSpace(sp.id, name, goal, color, projects)
                editingSpace = null
            },
        )
    }

    editingContextSpace?.let { sp ->
        val cachedDoc = state.botSpaceContexts[sp.id]
        SpaceContextEditorDialog(
            space = sp,
            doc = cachedDoc,
            onReload = { store.loadBotSpaceContext(sp.id) },
            onSave = { rev, summary, onResult ->
                store.saveBotSpaceContext(sp.id, rev, summary, onResult)
            },
            onDismiss = { editingContextSpace = null },
        )
    }
}

@Composable
private fun SubTabChip(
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
private fun SpaceCard(
    space: BotTaskSpace,
    openCount: Int,
    totalCount: Int,
    onEdit: () -> Unit,
    onOpenContext: () -> Unit,
    onViewTasks: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(parseOptionalColor(space.color, palette.accent)),
            )
            Text(
                text = space.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.fgBase,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = space.id,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                color = palette.fgMoreSubtle,
            )
        }

        if (space.goal.isNotBlank()) {
            Text(
                text = space.goal,
                style = MaterialTheme.typography.bodySmall,
                color = palette.fgSubtle,
            )
        }

        if (space.projects.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                space.projects.forEach { proj ->
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = palette.bgBase,
                        modifier = Modifier.border(1.dp, palette.separator, RoundedCornerShape(3.dp)),
                    ) {
                        Text(
                            text = proj.substringAfterLast('/').substringAfterLast('\\').ifBlank { proj },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                            color = palette.fgSubtle,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenContext,
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp),
            ) {
                Icon(Icons.Outlined.Description, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("context.md", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onViewTasks,
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp),
            ) {
                Icon(Icons.Outlined.Checklist, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("$openCount/$totalCount", style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = s.edit, tint = palette.fgSubtle, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: BotAssignmentTask,
    spaceName: String?,
    onMarkComplete: () -> Unit,
    onInspectSession: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current
    var expanded by remember(task.sessionId) { mutableStateOf(false) }

    val statusColor = when (task.status) {
        BotTaskStatus.RUNNING -> palette.busy
        BotTaskStatus.COMPLETED -> palette.success
        BotTaskStatus.ERROR -> palette.error
        BotTaskStatus.REVIEWING, BotTaskStatus.WAITING_APPROVAL, BotTaskStatus.WAITING_ANSWER -> palette.warning
        BotTaskStatus.CANCELLED, BotTaskStatus.STOPPED, BotTaskStatus.TAKEN_OVER -> palette.fgMoreSubtle
        else -> palette.accent
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = statusColor.copy(alpha = 0.16f),
                modifier = Modifier.border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
            ) {
                Text(
                    text = task.status.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = task.title.ifBlank { task.sessionId.take(12) },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.fgBase,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = palette.fgMoreSubtle,
                modifier = Modifier.size(18.dp),
            )
        }

        // Metadata chips (space, worktree branch, verdict)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!spaceName.isNullOrBlank()) {
                MetaChip(icon = Icons.Outlined.AccountTree, text = spaceName)
            }
            if (task.worktreeBranch.isNotBlank()) {
                MetaChip(icon = Icons.AutoMirrored.Outlined.CallSplit, text = task.worktreeBranch, mono = true)
            }
            if (task.verdictStatus.isNotBlank()) {
                MetaChip(icon = Icons.Outlined.Verified, text = "verdict:${task.verdictStatus}")
            }
            if (task.workspaceDir.isNotBlank()) {
                MetaChip(
                    icon = Icons.Outlined.FolderOpen,
                    text = task.workspaceDir.substringAfterLast('/').substringAfterLast('\\').ifBlank { task.workspaceDir },
                    mono = true,
                )
            }
        }

        if (task.lastError.isNotBlank()) {
            Text(
                text = task.lastError,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = fonts.mono),
                color = palette.error,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
        } else if (task.conclusion.isNotBlank()) {
            Text(
                text = task.conclusion,
                style = MaterialTheme.typography.bodySmall,
                color = palette.fgSubtle,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (expanded) {
            if (task.content.isNotBlank()) {
                HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
                MarkdownText(markdown = task.content, modifier = Modifier.fillMaxWidth())
            }
            if (task.doneWhen.isNotEmpty()) {
                Text(s.botDoneWhen, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.accent)
                task.doneWhen.forEach { dw ->
                    val label = dw.text.ifBlank { "[${dw.kind}] ${dw.file}" }
                    Text("• $label", style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                }
            }
            if (task.deliverables.isNotEmpty()) {
                Text(s.botDeliverables, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.success)
                task.deliverables.forEach { d ->
                    Text(
                        text = "• ${d.name.ifBlank { d.src }} (${d.src})",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = fonts.mono),
                        color = palette.fgSubtle,
                    )
                }
            }
            if (task.evidence.isNotEmpty()) {
                Text(s.botEvidence, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.secondary)
                task.evidence.forEach { ev ->
                    Text(
                        text = "• ${ev.name.ifBlank { ev.src }} (${ev.src})",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = fonts.mono),
                        color = palette.fgSubtle,
                    )
                }
            }
            if (task.lastReply.isNotBlank() && task.conclusion.isBlank()) {
                HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
                MarkdownText(markdown = task.lastReply, modifier = Modifier.fillMaxWidth())
            }
        }

        HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (task.workspaceId.isNotBlank() || task.workspaceDir.isNotBlank()) {
                OutlinedButton(
                    onClick = onInspectSession,
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.botInspectSession, style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.weight(1f))
            if (task.isOpen) {
                Button(
                    onClick = onMarkComplete,
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp),
                ) {
                    Icon(Icons.Outlined.CheckCircleOutline, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.botMarkComplete, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    mono: Boolean = false,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = palette.bgBase,
        modifier = Modifier.border(1.dp, palette.separator, RoundedCornerShape(3.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, null, tint = palette.fgMoreSubtle, modifier = Modifier.size(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.let { if (mono) it.copy(fontFamily = fonts.mono) else it },
                color = palette.fgSubtle,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SpaceFormDialog(
    title: String,
    initial: BotTaskSpace?,
    onDismiss: () -> Unit,
    onSave: (name: String, goal: String, color: String, projects: List<String>) -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var goal by remember(initial?.id) { mutableStateOf(initial?.goal.orEmpty()) }
    var color by remember(initial?.id) { mutableStateOf(initial?.color.orEmpty()) }
    var projectsText by remember(initial?.id) { mutableStateOf(initial?.projects?.joinToString("\n").orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.botSpaceName) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text(s.botSpaceGoal) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    label = { Text(s.botSpaceColor) },
                    placeholder = { Text("#7B61FF") },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = projectsText,
                    onValueChange = { projectsText = it },
                    label = { Text(s.botSpaceProjects) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val projs = projectsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(name, goal, color, projs)
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}

@Composable
private fun SpaceContextEditorDialog(
    space: BotTaskSpace,
    doc: BotSpaceContextDocument?,
    onReload: () -> Unit,
    onSave: (revision: String, summary: String, onResult: (Result<BotSpaceContextDocument>) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    var summary by remember(space.id, doc?.revision) { mutableStateOf(doc?.summary.orEmpty()) }
    var previewMode by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var hasConflict by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${space.name} · ${s.botSpaceContextTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { previewMode = !previewMode },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                    Text(if (previewMode) s.botEditMode else s.botPreviewMode)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.botSpaceContextHint, style = MaterialTheme.typography.labelSmall, color = palette.fgMoreSubtle)
                if (hasConflict) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.warning.copy(alpha = 0.14f))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = s.botContextConflict,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.warning,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = {
                            hasConflict = false
                            onReload()
                        }) {
                            Text(s.botReloadLatest)
                        }
                    }
                }
                if (doc == null) {
                    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                } else if (previewMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 360.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.bgBase)
                            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                            .padding(10.dp),
                    ) {
                        MarkdownText(markdown = summary.ifBlank { "_empty_" }, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = fonts.mono),
                        minLines = 8,
                        maxLines = 16,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rev = doc?.revision ?: space.contextRevision
                    isSaving = true
                    hasConflict = false
                    onSave(rev, summary) { res ->
                        isSaving = false
                        res.onSuccess { onDismiss() }
                            .onFailure { e ->
                                if (e is CrushApiException && e.statusCode == 409) {
                                    hasConflict = true
                                }
                            }
                    }
                },
                enabled = doc != null && !isSaving,
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}

private fun parseOptionalColor(raw: String, fallback: Color): Color {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return fallback
    val hex = clean.toLongOrNull(16) ?: return fallback
    return if (clean.length == 6) Color((0xFF000000L or hex).toInt()) else Color(hex.toInt())
}
