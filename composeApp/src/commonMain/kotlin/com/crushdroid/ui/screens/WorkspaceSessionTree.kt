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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crushdroid.api.BotAssignmentTask
import com.crushdroid.api.BotTaskStatus
import com.crushdroid.api.PermissionMode
import com.crushdroid.api.Session
import com.crushdroid.api.Workspace
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.platform.openExternalUrl
import com.crushdroid.state.AppMode
import com.crushdroid.state.BotTab
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.state.SseStatus
import com.crushdroid.state.WorkspaceTab
import com.crushdroid.ui.components.ThemePickerDialog
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette
import com.crushdroid.util.RemoteFsHelper
import kotlinx.coroutines.launch

/**
 * Unified collapsible Workspace -> Sessions tree.
 * Shown directly after connecting on portrait phones, and permanently docked
 * on the left sidebar on unfolded foldables / tablets / desktop (>= 600dp).
 */
@Composable
fun WorkspaceSessionTree(
    state: CrushUiState,
    store: CrushStore,
    isSidebar: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    var searchQuery by remember { mutableStateOf("") }
    var showOpenWorkspaceDialog by remember { mutableStateOf(false) }
    var createSessionForWorkspace by remember { mutableStateOf<Workspace?>(null) }
    var renamingPair by remember { mutableStateOf<Pair<String, Session>?>(null) }
    var showServerMenu by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var collapsedSpaceIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgLeastVisible)
            .statusBarsPadding()
            .then(if (!isSidebar) Modifier.navigationBarsPadding() else Modifier),
    ) {
        // Compact Header Bar (aligned to 44dp split tab bar height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(palette.bgBase)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val hostLabel = store.currentApiBaseUrl.removePrefix("http://").removePrefix("https://")
            val headerTitle = state.activeProfile?.name?.ifBlank { hostLabel } ?: hostLabel
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = fonts.mono),
                color = palette.fgBase,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (!state.botAvailable) {
                IconButton(
                    onClick = { showOpenWorkspaceDialog = true },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        Icons.Outlined.CreateNewFolder,
                        contentDescription = s.openWorkspace,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            IconButton(
                onClick = {
                    if (state.botAvailable) {
                        store.refreshBotOverview()
                    } else {
                        store.refreshWorkspaceTree()
                    }
                },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
            }

            Box {
                IconButton(
                    onClick = { showServerMenu = true },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = s.appSettings, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showServerMenu, onDismissRequest = { showServerMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("${s.language}: ${state.language.label}") },
                        leadingIcon = { Icon(Icons.Outlined.Translate, null) },
                        onClick = {
                            showServerMenu = false
                            store.toggleLanguage()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(s.selectThemeTitle) },
                        leadingIcon = { Icon(Icons.Outlined.Palette, null, tint = palette.secondary) },
                        onClick = {
                            showServerMenu = false
                            showThemePicker = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(s.apiDocs) },
                        leadingIcon = { Icon(Icons.Outlined.Description, null) },
                        onClick = {
                            showServerMenu = false
                            openExternalUrl(store.currentDocsUrl)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(s.shutdownIdle) },
                        leadingIcon = { Icon(Icons.Outlined.PowerSettingsNew, null, tint = palette.warning) },
                        onClick = {
                            showServerMenu = false
                            store.shutdownServerIfIdle()
                        },
                    )
                    if (!state.isEmbeddedWeb) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(s.disconnect, color = palette.destructive) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = palette.destructive) },
                            onClick = {
                                showServerMenu = false
                                store.disconnect()
                            },
                        )
                    } else if (state.embeddedAuthRequired) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(s.embeddedSignOut, color = palette.destructive) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = palette.destructive) },
                            onClick = {
                                showServerMenu = false
                                store.signOutEmbeddedWeb()
                            },
                        )
                    }
                }
            }

            if (isSidebar) {
                IconButton(
                    onClick = { store.toggleSidebarCollapsed() },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(Icons.Outlined.KeyboardDoubleArrowLeft, contentDescription = s.collapseSidebar, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
                }
            }
        }

        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        // Pinned Bot Coordinator Entry (shown whenever the server runs `crush bot`)
        if (state.botAvailable) {
            val botSelected = state.appMode == AppMode.BOT
            val botStatus = state.botStatus
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (botSelected) palette.primary.copy(alpha = 0.16f) else palette.bgBase.copy(alpha = 0.7f))
                    .clickable { store.enterBotMode(BotTab.CHAT) }
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(if (botSelected) 3.dp else 0.dp)
                        .height(42.dp)
                        .background(palette.primary),
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (botSelected) 9.dp else 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SmartToy,
                        contentDescription = null,
                        tint = if (botSelected) palette.accent else palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = s.botCoordinatorTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (botSelected) palette.fgBase else palette.fgSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (botStatus?.busy == true) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.busy))
                            }
                        }
                        if (botStatus != null) {
                            val meta = buildList {
                                if (botStatus.unreadInboxCount > 0) add("${botStatus.unreadInboxCount} ${s.botTabInbox}")
                                add("${botStatus.spacesCount} ${s.botTabSpaces}")
                                add("${botStatus.openTasksCount} ${s.botTasksSubtab}")
                                if (botStatus.activeLedgerCount > 0) add("${botStatus.activeLedgerCount} ${s.botTabLedger}")
                            }.joinToString(" · ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.fgMoreSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val dotColor = when (state.botSseStatus) {
                        SseStatus.CONNECTED -> palette.success
                        SseStatus.CONNECTING -> palette.warning
                        SseStatus.DISCONNECTED -> palette.fgMoreSubtle
                    }
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                }
            }
            HorizontalDivider(color = palette.separator, thickness = 1.dp)
        }

        // Compact Search Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgLeastVisible)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        if (state.botAvailable) s.botFilterDelegatedPlaceholder else s.filterSessionsPlaceholder,
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(16.dp)) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Outlined.Close, null, modifier = Modifier.size(14.dp))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(4.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.primary)
        }

        if (state.botAvailable) {
            // Bot Mode: Show Bot-spawned delegated task sessions grouped by Space
            val q = searchQuery.trim()
            val spacesById = remember(state.botSpaces) { state.botSpaces.associateBy { it.id } }
            val uniqueTasks = remember(state.botTasks) {
                state.botTasks
                    .distinctBy { it.sessionId }
                    .sortedWith(
                        compareByDescending<BotAssignmentTask> { BotTaskStatus.isOpen(it.status) }
                            .thenByDescending { it.updatedAtMs },
                    )
            }
            val filteredTasks = remember(uniqueTasks, spacesById, q) {
                if (q.isEmpty()) uniqueTasks else {
                    uniqueTasks.filter { t ->
                        val spName = spacesById[t.spaceId]?.name.orEmpty()
                        t.title.contains(q, ignoreCase = true) ||
                            t.sessionId.contains(q, ignoreCase = true) ||
                            t.status.contains(q, ignoreCase = true) ||
                            t.workspaceDir.contains(q, ignoreCase = true) ||
                            t.worktreeBranch.contains(q, ignoreCase = true) ||
                            spName.contains(q, ignoreCase = true)
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Outlined.AccountTree,
                            contentDescription = null,
                            tint = palette.fgMoreSubtle,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = s.botNoDelegatedSessions,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.fgSubtle,
                        )
                    }
                }
            } else {
                val grouped = remember(filteredTasks) {
                    filteredTasks.groupBy { it.spaceId.ifBlank { "__ungrouped__" } }
                }
                val orderedGroupKeys = remember(grouped, spacesById) {
                    grouped.keys.sortedWith(
                        compareByDescending<String> { key ->
                            grouped[key].orEmpty().any { BotTaskStatus.isOpen(it.status) }
                        }.thenByDescending { key ->
                            grouped[key].orEmpty().maxOfOrNull { it.updatedAtMs } ?: 0L
                        }.thenBy { key ->
                            if (key == "__ungrouped__") "zzzz" else spacesById[key]?.name ?: key
                        },
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    orderedGroupKeys.forEach { groupKey ->
                        val groupTasks = grouped[groupKey].orEmpty()
                        val spaceName = if (groupKey == "__ungrouped__") {
                            s.botUngroupedSpace
                        } else {
                            spacesById[groupKey]?.name?.ifBlank { groupKey } ?: groupKey
                        }
                        val openCount = groupTasks.count { BotTaskStatus.isOpen(it.status) }
                        val isExpanded = groupKey !in collapsedSpaceIds || q.isNotEmpty()

                        item(key = "bot-space-hdr-$groupKey") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.bgBase.copy(alpha = 0.45f))
                                    .clickable {
                                        collapsedSpaceIds = if (groupKey in collapsedSpaceIds) {
                                            collapsedSpaceIds - groupKey
                                        } else {
                                            collapsedSpaceIds + groupKey
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Outlined.KeyboardArrowDown else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = palette.fgMoreSubtle,
                                    modifier = Modifier.size(16.dp),
                                )
                                Icon(
                                    imageVector = Icons.Outlined.AccountTree,
                                    contentDescription = null,
                                    tint = if (openCount > 0) palette.accent else palette.fgSubtle,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = spaceName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.fgBase,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (openCount > 0) "$openCount/${groupTasks.size}" else "${groupTasks.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                                    color = if (openCount > 0) palette.busy else palette.fgMoreSubtle,
                                )
                            }
                        }

                        if (isExpanded) {
                            items(groupTasks, key = { "bot-task-sess-${it.sessionId}" }) { task ->
                                val isSelected = state.appMode == AppMode.WORKSPACE &&
                                    state.activeSessionId == task.sessionId
                                DelegatedTaskSessionRow(
                                    task = task,
                                    isSelected = isSelected,
                                    onClick = { store.openDelegatedTaskSession(task) },
                                )
                            }
                        }

                        item(key = "bot-space-div-$groupKey") {
                            HorizontalDivider(color = palette.separator.copy(alpha = 0.65f), thickness = 1.dp)
                        }
                    }
                }
            }
        } else if (state.workspaces.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(s.noWorkspacesHint, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                    Button(
                        onClick = { showOpenWorkspaceDialog = true },
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Icon(Icons.Outlined.FolderOpen, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openWorkspace)
                    }
                }
            }
        } else {
            val q = searchQuery.trim()
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                state.workspaces.forEach { ws ->
                    val allSessions = state.sessionsByWorkspace[ws.id].orEmpty()
                    val matchingSessions = if (q.isEmpty()) allSessions else {
                        allSessions.filter {
                            it.title.contains(q, ignoreCase = true) ||
                                it.id.contains(q, ignoreCase = true)
                        }
                    }
                    val wsMatches = q.isEmpty() || ws.path.contains(q, ignoreCase = true) || matchingSessions.isNotEmpty()
                    if (!wsMatches) return@forEach

                    val isExpanded = ws.id in state.expandedWorkspaceIds || q.isNotEmpty()
                    val isActiveWs = state.activeWorkspace?.id == ws.id

                    // Collapsible Workspace Header Row
                    item(key = "ws-${ws.id}") {
                        WorkspaceHeaderRow(
                            workspace = ws,
                            sessionCount = allSessions.size,
                            expanded = isExpanded,
                            isActive = isActiveWs,
                            onToggleExpand = { store.toggleWorkspaceExpanded(ws.id) },
                            onNewSession = { createSessionForWorkspace = ws },
                            onOpenConfig = { store.openWorkspaceSettings(ws, WorkspaceTab.SETTINGS) },
                            onCloseWorkspace = { store.deleteWorkspace(ws.id) },
                        )
                    }

                    if (isExpanded) {
                        if (matchingSessions.isEmpty()) {
                            item(key = "ws-empty-${ws.id}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { createSessionForWorkspace = ws }
                                        .padding(start = 28.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = s.noSessionsInWorkspace,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.fgMoreSubtle,
                                    )
                                }
                            }
                        } else {
                            items(matchingSessions, key = { "sess-${ws.id}-${it.id}" }) { session ->
                                val isSelected = state.appMode == AppMode.WORKSPACE && isActiveWs && state.activeSessionId == session.id
                                val liveClients = if (isActiveWs) state.clientSessions.values.count { it == session.id } else 0
                                SessionTreeRow(
                                    session = session,
                                    isSelected = isSelected,
                                    liveClients = liveClients,
                                    onClick = { store.openSessionInWorkspace(ws, session.id) },
                                    onRename = { renamingPair = ws.id to session },
                                    onDelete = { store.deleteSession(ws.id, session.id) },
                                )
                            }
                        }
                    }

                    item(key = "ws-div-${ws.id}") {
                        HorizontalDivider(color = palette.separator.copy(alpha = 0.65f), thickness = 1.dp)
                    }
                }
            }
        }
    }

    // Open / Create Workspace Dialog
    if (showOpenWorkspaceDialog) {
        val anchorPath = state.activeWorkspace?.path ?: state.workspaces.firstOrNull()?.path
        OpenWorkspaceDialog(
            recentPaths = state.activeProfile?.recentPaths.orEmpty(),
            initialBrowsePath = anchorPath?.let { RemoteFsHelper.parentPath(it) }.orEmpty(),
            canBrowseRemote = state.activeWorkspace != null || state.workspaces.isNotEmpty(),
            onListDirs = { target -> store.listRemoteDirectories(target) },
            onCreateFolder = { parent, name -> store.createRemoteDirectory(parent, name) },
            onDismiss = { showOpenWorkspaceDialog = false },
            onOpen = { path, permMode, debug, dataDir ->
                store.openOrCreateWorkspace(
                    path = path,
                    permissionMode = permMode,
                    debug = debug,
                    dataDir = dataDir,
                    enterImmediately = false,
                )
                showOpenWorkspaceDialog = false
            },
        )
    }

    // Create Session Dialog
    createSessionForWorkspace?.let { ws ->
        var title by remember(ws.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createSessionForWorkspace = null },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.newSessionTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = ws.path.substringAfterLast('/').substringAfterLast('\\').ifBlank { ws.path },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(s.sessionTitleOptional) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.createSessionInWorkspace(ws, title)
                        createSessionForWorkspace = null
                    },
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.create) }
            },
            dismissButton = {
                TextButton(onClick = { createSessionForWorkspace = null }) { Text(s.cancel) }
            },
        )
    }

    // Rename Session Dialog
    renamingPair?.let { (wsId, sess) ->
        var newTitle by remember(sess.id) { mutableStateOf(sess.title) }
        AlertDialog(
            onDismissRequest = { renamingPair = null },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.renameSessionTitle) },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text(s.sessionTitleOptional) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.renameSession(wsId, sess, newTitle)
                        renamingPair = null
                    },
                    enabled = newTitle.isNotBlank(),
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { renamingPair = null }) { Text(s.cancel) }
            },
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
}

@Composable
private fun WorkspaceHeaderRow(
    workspace: Workspace,
    sessionCount: Int,
    expanded: Boolean,
    isActive: Boolean,
    onToggleExpand: () -> Unit,
    onNewSession: () -> Unit,
    onOpenConfig: () -> Unit,
    onCloseWorkspace: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current
    val folderName = workspace.path.substringAfterLast('/').substringAfterLast('\\').ifBlank { workspace.path }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isActive) palette.bgLessVisible.copy(alpha = 0.7f) else palette.bgBase.copy(alpha = 0.45f))
            .clickable(onClick = onToggleExpand)
            .padding(start = 6.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = palette.fgSubtle,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = folderName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isActive) palette.accent else palette.fgBase,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = "($sessionCount)",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.fgMoreSubtle,
                )
            }
            val modePrefix = if (workspace.permissionMode != PermissionMode.NORMAL) "${workspace.permissionMode.uppercase()} · " else ""
            Text(
                text = "$modePrefix${workspace.path}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.fgMoreSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onNewSession, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Outlined.Add, contentDescription = s.newSession, tint = palette.accent, modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onOpenConfig, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Outlined.Tune, contentDescription = s.tabConfig, tint = palette.fgSubtle, modifier = Modifier.size(15.dp))
        }
        IconButton(onClick = onCloseWorkspace, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Outlined.Close, contentDescription = s.closeWorkspace, tint = palette.fgMoreSubtle, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun SessionTreeRow(
    session: Session,
    isSelected: Boolean,
    liveClients: Int,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) palette.primary.copy(alpha = 0.16f) else palette.bgLeastVisible)
            .clickable(onClick = onClick)
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left indicator rail (3dp Charple when active, 2dp subtle tree guide otherwise)
        Box(
            modifier = Modifier
                .padding(start = 14.dp, end = 10.dp)
                .width(if (isSelected) 3.dp else 1.5.dp)
                .height(34.dp)
                .background(if (isSelected) palette.primary else palette.separator),
        )

        Column(
            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (session.isBusy) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.busy))
                }
                Text(
                    text = session.title.ifBlank { "${s.untitledSession} (${session.id.take(6)})" },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (isSelected) palette.fgBase else palette.fgSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val metaParts = buildList {
                if (session.messageCount > 0) add("${session.messageCount}")
                val tok = (session.promptTokens + session.completionTokens) / 1000
                if (tok > 0) add("${tok}k")
                if (session.cost > 0) add("$${((session.cost * 10000).toInt() / 10000.0)}")
                val clientCount = maxOf(liveClients, session.attachedClients)
                if (clientCount > 1) add("${clientCount}c")
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.fgMoreSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Box {
            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.MoreHoriz, contentDescription = null, tint = palette.fgMoreSubtle, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(s.rename) },
                    leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                    onClick = {
                        showMenu = false
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text(s.delete, color = palette.destructive) },
                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = palette.destructive) },
                    onClick = {
                        showMenu = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun OpenWorkspaceDialog(
    recentPaths: List<String>,
    initialBrowsePath: String,
    canBrowseRemote: Boolean,
    onListDirs: suspend (String?) -> Result<com.crushdroid.util.RemoteDirListing>,
    onCreateFolder: suspend (String, String) -> Result<String>,
    onDismiss: () -> Unit,
    onOpen: (path: String, permMode: String, debug: Boolean, dataDir: String) -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()

    var path by remember { mutableStateOf(initialBrowsePath.ifBlank { recentPaths.firstOrNull().orEmpty() }) }
    var selectedMode by remember { mutableStateOf(PermissionMode.NORMAL) }
    var dataDir by remember { mutableStateOf("") }
    var debug by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }

    // Remote directory browser state
    var browserDirs by remember { mutableStateOf<List<String>>(emptyList()) }
    var isBrowsing by remember { mutableStateOf(false) }
    var browseError by remember { mutableStateOf<String?>(null) }
    var showHidden by remember { mutableStateOf(false) }
    var creatingFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var isCreatingFolder by remember { mutableStateOf(false) }

    fun navigateTo(target: String?) {
        if (!canBrowseRemote) return
        coroutineScope.launch {
            isBrowsing = true
            browseError = null
            onListDirs(target)
                .onSuccess { listing ->
                    path = listing.currentPath
                    browserDirs = listing.directories
                }
                .onFailure { e ->
                    browseError = e.message ?: "Browse failed"
                }
            isBrowsing = false
        }
    }

    LaunchedEffect(canBrowseRemote) {
        if (canBrowseRemote) {
            navigateTo(initialBrowsePath.ifBlank { null })
        }
    }

    val visibleDirs = remember(browserDirs, showHidden) {
        if (showHidden) browserDirs else browserDirs.filterNot { it.startsWith(".") }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = { Text(s.openWorkspaceTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = path,
                    onValueChange = { path = it },
                    label = { Text(s.serverDirPath) },
                    placeholder = { Text(s.serverDirPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    trailingIcon = if (canBrowseRemote) {
                        {
                            IconButton(
                                onClick = { navigateTo(path.trim().ifBlank { null }) },
                                enabled = !isBrowsing,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = s.browsePathAction,
                                    tint = palette.accent,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (recentPaths.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        recentPaths.forEach { recent ->
                            AssistChip(
                                onClick = {
                                    path = recent
                                    if (canBrowseRemote) navigateTo(recent)
                                },
                                shape = RoundedCornerShape(4.dp),
                                label = { Text(recent.substringAfterLast('/').substringAfterLast('\\').ifBlank { recent }) },
                            )
                        }
                    }
                }

                if (canBrowseRemote) {
                    // Remote Directory Browser Box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.bgBase)
                            .border(1.dp, palette.separator, RoundedCornerShape(4.dp)),
                    ) {
                        // Browser Toolbar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.bgLessVisible.copy(alpha = 0.7f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            IconButton(
                                onClick = { navigateTo(RemoteFsHelper.parentPath(path)) },
                                enabled = !isBrowsing && path.isNotBlank() && !RemoteFsHelper.isRootPath(path),
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.ArrowUpward,
                                    contentDescription = s.parentDirectory,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = { navigateTo("~") },
                                enabled = !isBrowsing,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Home,
                                    contentDescription = s.homeDirectory,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = { showHidden = !showHidden },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    if (showHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    contentDescription = s.showHiddenFolders,
                                    tint = if (showHidden) palette.accent else palette.fgMoreSubtle,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            IconButton(
                                onClick = { navigateTo(path.trim().ifBlank { null }) },
                                enabled = !isBrowsing,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = s.refresh,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = if (creatingFolder) palette.primary.copy(alpha = 0.25f) else palette.bgLeastVisible,
                                modifier = Modifier
                                    .border(1.dp, palette.separator, RoundedCornerShape(3.dp))
                                    .clickable { creatingFolder = !creatingFolder },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.CreateNewFolder,
                                        contentDescription = s.newFolder,
                                        tint = palette.accent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(s.newFolder, style = MaterialTheme.typography.labelSmall, color = palette.fgBase)
                                }
                            }
                        }

                        // Inline New Folder Creator
                        if (creatingFolder) {
                            HorizontalDivider(color = palette.separator, thickness = 1.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.bgLeastVisible)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                OutlinedTextField(
                                    value = newFolderName,
                                    onValueChange = { newFolderName = it },
                                    placeholder = { Text(s.folderNamePlaceholder, style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        val parent = path.trim()
                                        val name = newFolderName.trim()
                                        if (name.isBlank() || isCreatingFolder) return@IconButton
                                        coroutineScope.launch {
                                            isCreatingFolder = true
                                            browseError = null
                                            onCreateFolder(parent, name)
                                                .onSuccess { createdPath ->
                                                    newFolderName = ""
                                                    creatingFolder = false
                                                    navigateTo(createdPath)
                                                }
                                                .onFailure { e ->
                                                    browseError = e.message ?: "Create folder failed"
                                                }
                                            isCreatingFolder = false
                                        }
                                    },
                                    enabled = newFolderName.isNotBlank() && !isCreatingFolder,
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    if (isCreatingFolder) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.8.dp)
                                    } else {
                                        Icon(Icons.Outlined.Check, contentDescription = s.create, tint = palette.success, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        creatingFolder = false
                                        newFolderName = ""
                                    },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = s.cancel, tint = palette.fgMoreSubtle, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        HorizontalDivider(color = palette.separator, thickness = 1.dp)

                        // Subdirectory List
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp, max = 200.dp),
                        ) {
                            when {
                                isBrowsing -> {
                                    Box(modifier = Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.accent)
                                    }
                                }
                                browseError != null -> {
                                    Text(
                                        text = browseError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.destructive,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                                visibleDirs.isEmpty() -> {
                                    Box(modifier = Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                                        Text(s.noSubfolders, style = MaterialTheme.typography.bodySmall, color = palette.fgMoreSubtle)
                                    }
                                }
                                else -> {
                                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                        items(visibleDirs, key = { it }) { dirName ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { navigateTo(RemoteFsHelper.joinPath(path, dirName)) }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Folder,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = dirName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.fgBase,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = palette.fgMostSubtle,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                            HorizontalDivider(color = palette.separator.copy(alpha = 0.45f), thickness = 1.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Cold start (0 workspaces open yet): offer 1-tap open server working directory
                    OutlinedButton(
                        onClick = { onOpen(".", selectedMode, debug, dataDir) },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openServerCwd, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    Text("${s.permissionModeLabel}:", style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                    PermissionMode.all.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(mode.uppercase(), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                TextButton(
                    onClick = { showAdvanced = !showAdvanced },
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text(if (showAdvanced) s.hideAdvanced else s.advancedOptions, style = MaterialTheme.typography.labelSmall)
                }
                if (showAdvanced) {
                    OutlinedTextField(
                        value = dataDir,
                        onValueChange = { dataDir = it },
                        label = { Text(s.customDataDir) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(s.enableWorkspaceDebug, style = MaterialTheme.typography.bodySmall)
                        Switch(checked = debug, onCheckedChange = { debug = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onOpen(path, selectedMode, debug, dataDir) },
                enabled = path.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
            ) { Text(s.openWorkspace) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}

@Composable
private fun DelegatedTaskSessionRow(
    task: BotAssignmentTask,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current

    val statusColor = when (task.status) {
        BotTaskStatus.RUNNING, BotTaskStatus.QUEUED -> palette.busy
        BotTaskStatus.WAITING_APPROVAL, BotTaskStatus.WAITING_ANSWER, BotTaskStatus.REVIEWING -> palette.warning
        BotTaskStatus.COMPLETED -> palette.success
        BotTaskStatus.ERROR, BotTaskStatus.STOPPED, BotTaskStatus.CANCELLED -> palette.error
        else -> palette.fgMoreSubtle
    }
    val statusIcon = when (task.status) {
        BotTaskStatus.RUNNING -> Icons.Outlined.PlayCircle
        BotTaskStatus.QUEUED -> Icons.Outlined.Schedule
        BotTaskStatus.WAITING_APPROVAL, BotTaskStatus.WAITING_ANSWER -> Icons.Outlined.HourglassEmpty
        BotTaskStatus.REVIEWING -> Icons.Outlined.RateReview
        BotTaskStatus.COMPLETED -> Icons.Outlined.CheckCircle
        BotTaskStatus.ERROR, BotTaskStatus.STOPPED -> Icons.Outlined.ErrorOutline
        BotTaskStatus.CANCELLED -> Icons.Outlined.Cancel
        else -> Icons.Outlined.SubdirectoryArrowRight
    }
    val dirLabel = task.worktreeDir.ifBlank { task.workspaceDir }
        .trimEnd('/', '\\')
        .substringAfterLast('/')
        .substringAfterLast('\\')

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) palette.primary.copy(alpha = 0.16f) else palette.bgLeastVisible)
            .clickable(onClick = onClick)
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(if (isSelected) 3.dp else 0.dp)
                .height(42.dp)
                .background(palette.primary),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = if (isSelected) 15.dp else 18.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = task.status,
                tint = statusColor,
                modifier = Modifier.size(15.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = task.title.ifBlank { task.sessionId.take(8) },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (isSelected || BotTaskStatus.isOpen(task.status)) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (isSelected) palette.fgBase else palette.fgSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildList {
                    add(task.status)
                    if (task.worktreeBranch.isNotBlank()) add(task.worktreeBranch)
                    else if (dirLabel.isNotBlank()) add(dirLabel)
                }.joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                    color = palette.fgMoreSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (BotTaskStatus.isOpen(task.status)) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(statusColor))
            }
        }
    }
}
