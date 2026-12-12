package com.crushdroid.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.i18n.stringsFor
import com.crushdroid.state.AppScreen
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.state.WorkspaceTab
import com.crushdroid.ui.components.PermissionRequestDialog
import com.crushdroid.ui.components.PinentryPromptDialog
import com.crushdroid.ui.components.QuestionBatchDialog
import com.crushdroid.ui.components.SshPromptDialog
import com.crushdroid.ui.screens.*
import com.crushdroid.ui.theme.CrushTheme
import com.crushdroid.ui.theme.LocalCrushPalette

@Composable
fun CrushApp(
    store: CrushStore = remember { CrushStore() },
) {
    val state by store.state.collectAsState()
    val strings = remember(state.language) { stringsFor(state.language) }

    CompositionLocalProvider(LocalStrings provides strings) {
        CrushTheme(
            themeId = state.selectedThemeId,
            language = state.language,
            hostTheme = state.hostTheme,
        ) {
            val palette = LocalCrushPalette.current

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bgBase),
            ) {
                when (state.screen) {
                    AppScreen.CONNECT -> ConnectScreen(state = state, store = store)
                    AppScreen.MAIN -> MainResponsiveShell(state = state, store = store)
                }

                // Compact Auto-Dismissing Toast Banner
                AnimatedVisibility(
                    visible = state.bannerMessage != null,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    state.bannerMessage?.let { msg ->
                        val bg = if (state.bannerIsError) palette.error else palette.primary
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(4.dp),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .clickable { store.clearBanner() },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onPrimary,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.close,
                                    tint = palette.onPrimary.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }

                // Global Interactive Modals triggered by SSE
                val permReq = state.pendingPermissions.firstOrNull()
                val questionReq = state.pendingQuestions.firstOrNull()
                val pinentryReq = state.pendingPinentries.firstOrNull()
                val sshReq = state.pendingSshPrompts.firstOrNull()

                when {
                    permReq != null -> {
                        PermissionRequestDialog(
                            request = permReq,
                            queueCount = state.pendingPermissions.size,
                            onAllow = { store.grantPermission(permReq, "allow") },
                            onAllowSession = { store.grantPermission(permReq, "allow_session") },
                            onDeny = { store.grantPermission(permReq, "deny") },
                        )
                    }
                    questionReq != null -> {
                        QuestionBatchDialog(
                            request = questionReq,
                            onSubmit = { answer -> store.answerQuestion(answer) },
                            onCancel = { store.cancelQuestion(questionReq.id) },
                        )
                    }
                    pinentryReq != null -> {
                        PinentryPromptDialog(
                            request = pinentryReq,
                            onSubmit = { secret -> store.answerPinentry(pinentryReq.id, secret) },
                            onCancel = { store.cancelPinentry(pinentryReq.id) },
                        )
                    }
                    sshReq != null -> {
                        SshPromptDialog(
                            request = sshReq,
                            onSubmit = { secret -> store.answerSsh(sshReq.id, secret) },
                            onCancel = { store.cancelSsh(sshReq.id) },
                        )
                    }
                }
            }
        }
    }
}

private data class TabSpec(
    val tab: WorkspaceTab,
    val label: String,
    val icon: ImageVector,
)

/**
 * Responsive shell supporting:
 * - Portrait Phones (< 600dp): shows unified Workspace-Session collapsible tree first;
 *   clicking a session transitions into the Session pane with a compact 44dp tab strip.
 * - Wide Foldables / Tablets / Desktop (>= 600dp): permanently docks the collapsible
 *   Workspace-Session tree on the left (250-296dp) alongside the active Session pane!
 */
@Composable
private fun MainResponsiveShell(
    state: CrushUiState,
    store: CrushStore,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current

    val tabs = listOf(
        TabSpec(WorkspaceTab.CHAT, s.tabChat, Icons.AutoMirrored.Outlined.Chat),
        TabSpec(WorkspaceTab.FILES, s.tabFiles, Icons.Outlined.Difference),
        TabSpec(WorkspaceTab.EXTENSIONS, s.tabTools, Icons.Outlined.Extension),
        TabSpec(WorkspaceTab.SETTINGS, s.tabConfig, Icons.Outlined.Tune),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // 600dp captures unfolded wide foldables (e.g. Pura X / Z Fold inner display) as well as tablets & desktop!
        val isSplitLayout = maxWidth >= 600.dp

        if (isSplitLayout) {
            val sidebarWidth = when {
                maxWidth >= 960.dp -> 296.dp
                maxWidth >= 720.dp -> 264.dp
                else -> 236.dp
            }
            Row(modifier = Modifier.fillMaxSize().imePadding()) {
                AnimatedVisibility(
                    visible = !state.sidebarCollapsed,
                    enter = expandHorizontally(),
                    exit = shrinkHorizontally(),
                ) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        WorkspaceSessionTree(
                            state = state,
                            store = store,
                            isSidebar = true,
                            modifier = Modifier.width(sidebarWidth).fillMaxHeight(),
                        )
                        VerticalDivider(color = palette.separator, thickness = 1.dp)
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight().statusBarsPadding()) {
                    if (state.activeWorkspace == null) {
                        if (state.sidebarCollapsed) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(palette.bgLeastVisible)
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { store.toggleSidebarCollapsed() }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Outlined.Menu, contentDescription = s.expandSidebar, tint = palette.fgBase)
                                }
                            }
                            HorizontalDivider(color = palette.separator, thickness = 1.dp)
                        }
                        EmptySessionPlaceholder()
                    } else {
                        // Ultra-compact top tab strip with left sidebar collapse/expand toggle
                        CompactWorkspaceTabBar(
                            tabs = tabs,
                            selected = state.workspaceTab,
                            onSelect = { store.selectTab(it) },
                            sidebarToggle = {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable { store.toggleSidebarCollapsed() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (state.sidebarCollapsed) Icons.Outlined.Menu
                                        else Icons.AutoMirrored.Outlined.MenuOpen,
                                        contentDescription = if (state.sidebarCollapsed) s.expandSidebar else s.collapseSidebar,
                                        tint = if (state.sidebarCollapsed) palette.accent else palette.fgSubtle,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                VerticalDivider(color = palette.separator, thickness = 1.dp)
                            },
                        )
                        HorizontalDivider(color = palette.separator, thickness = 1.dp)
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            WorkspaceTabContent(state = state, store = store, showBackToTree = false)
                        }
                    }
                }
            }
        } else {
            // Compact Portrait Phone Layout
            if (!state.mobileShowingDetail || state.activeWorkspace == null) {
                WorkspaceSessionTree(
                    state = state,
                    store = store,
                    isSidebar = false,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bgBase)
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        WorkspaceTabContent(state = state, store = store, showBackToTree = true)
                    }
                    HorizontalDivider(color = palette.separator, thickness = 1.dp)
                    CompactWorkspaceTabBar(
                        tabs = tabs,
                        selected = state.workspaceTab,
                        onSelect = { store.selectTab(it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySessionPlaceholder() {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    Box(
        modifier = Modifier.fillMaxSize().background(palette.bgBase).padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Chat,
                contentDescription = null,
                tint = palette.fgMoreSubtle,
                modifier = Modifier.size(24.dp),
            )
            Text(s.selectSessionHint, style = MaterialTheme.typography.titleMedium, color = palette.fgSubtle)
        }
    }
}

@Composable
private fun CompactWorkspaceTabBar(
    tabs: List<TabSpec>,
    selected: WorkspaceTab,
    onSelect: (WorkspaceTab) -> Unit,
    sidebarToggle: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = LocalCrushPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(palette.bgLeastVisible),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        sidebarToggle?.invoke(this)
        tabs.forEach { item ->
            val isSelected = selected == item.tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (isSelected) palette.primary.copy(alpha = 0.14f) else palette.bgLeastVisible)
                    .clickable { onSelect(item.tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (isSelected) palette.accent else palette.fgMoreSubtle,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) palette.fgBase else palette.fgMoreSubtle,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceTabContent(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    when (state.workspaceTab) {
        WorkspaceTab.CHAT -> ChatScreen(state, store, showBackToTree = showBackToTree)
        WorkspaceTab.FILES -> FilesHistoryScreen(state, store, showBackToTree = showBackToTree)
        WorkspaceTab.EXTENSIONS -> ExtensionsScreen(state, store, showBackToTree = showBackToTree)
        WorkspaceTab.SETTINGS -> SettingsScreen(state, store, showBackToTree = showBackToTree)
    }
}
