package com.crushdroid.state

import com.crushdroid.api.*
import com.crushdroid.i18n.AppLanguage
import com.crushdroid.i18n.stringsFor
import com.crushdroid.platform.PickedFile
import com.crushdroid.platform.createSettingsStorage
import com.crushdroid.platform.currentTimeMillis
import com.crushdroid.platform.decodeBase64
import com.crushdroid.platform.detectDefaultLanguageCode
import com.crushdroid.platform.encodeBase64
import com.crushdroid.platform.generateUuidV4
import com.crushdroid.platform.ioDispatcher
import com.crushdroid.ui.theme.CrushThemes
import com.crushdroid.util.RemoteDirListing
import com.crushdroid.util.RemoteFsHelper
import com.crushdroid.util.ToolResultParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

enum class AppScreen {
    CONNECT,
    MAIN,
}

enum class WorkspaceTab {
    CHAT,
    FILES,
    EXTENSIONS,
    SETTINGS,
}

enum class SseStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
}

data class EventLogEntry(
    val timestampMs: Long,
    val type: String,
    val kind: String,
    val summary: String,
)

data class PendingAttachment(
    val id: String = generateUuidV4(),
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val base64Content: String,
    val sizeBytes: Int,
) {
    fun toApiAttachment() = Attachment(
        filePath = filePath,
        fileName = fileName,
        mimeType = mimeType,
        content = base64Content,
    )
}

data class CrushUiState(
    val screen: AppScreen = AppScreen.CONNECT,
    val language: AppLanguage = AppLanguage.EN,
    val selectedThemeId: String = CrushThemes.DEFAULT_ID,
    // Compact screens (<600dp): false = Workspace-Session tree, true = Session view
    val mobileShowingDetail: Boolean = false,
    // Wide screens (>=600dp): allows collapsing the left Workspace-Session sidebar
    val sidebarCollapsed: Boolean = false,
    val workspaceTab: WorkspaceTab = WorkspaceTab.CHAT,
    // Connection & Profiles
    val profiles: List<ConnectionProfile> = emptyList(),
    val activeProfile: ConnectionProfile? = null,
    val clientId: String = "",
    val isConnecting: Boolean = false,
    val serverVersion: VersionInfo? = null,
    val serverConfig: CrushConfig? = null,
    val serverConfigRaw: JsonObject? = null,
    // Unified Workspace -> Sessions Tree
    val workspaces: List<Workspace> = emptyList(),
    val sessionsByWorkspace: Map<String, List<Session>> = emptyMap(),
    val expandedWorkspaceIds: Set<String> = emptySet(),
    val activeWorkspace: Workspace? = null,
    val workspaceConfigRaw: JsonObject? = null,
    val gitBranch: String = "",
    val hostTheme: HostTheme? = null,
    val hostContext: HostContext = HostContext(),
    val projectNeedsInit: Boolean = false,
    val updateAvailable: UpdateAvailable? = null,
    // SSE & Presence
    val sseStatus: SseStatus = SseStatus.DISCONNECTED,
    val sseStatusDetail: String = "",
    val ssePausedInBackground: Boolean = false,
    val clientSessions: Map<String, String> = emptyMap(),
    // Active Session & Agent
    val activeSessionId: String? = null,
    val agentInfo: AgentInfo? = null,
    val activeAgentSession: AgentSession? = null,
    val messages: List<Message> = emptyList(),
    val toolProgressByCallId: Map<String, String> = emptyMap(),
    val queuedPrompts: List<String> = emptyList(),
    val runningJobsCount: Int = 0,
    val isShellRunning: Boolean = false,
    val summarizePreview: SummarizePreview? = null,
    val isSummarizing: Boolean = false,
    val summarizeProgress: String = "",
    val pendingAttachments: List<PendingAttachment> = emptyList(),
    val composerDraft: String = "",
    // Interactive Prompt Queues
    val pendingPermissions: List<PermissionRequest> = emptyList(),
    val pendingQuestions: List<QuestionRequest> = emptyList(),
    val pendingPinentries: List<PinentryPromptRequest> = emptyList(),
    val pendingSshPrompts: List<SSHPromptRequest> = emptyList(),
    // Files & History
    val fileHistory: List<FileVersion> = emptyList(),
    val trackedFiles: List<String> = emptyList(),
    // Models & Providers
    val providers: List<CatwalkProvider> = emptyList(),
    // Extensions: MCP, LSP, Skills
    val mcpStates: Map<String, MCPClientInfo> = emptyMap(),
    val mcpPrompts: List<MCPPrompt> = emptyList(),
    val mcpPendingAuth: List<MCPPendingAuthServer> = emptyList(),
    val mcpDisabled: List<String> = emptyList(),
    val mcpEnabled: List<String> = emptyList(),
    val lspStates: Map<String, LSPClientInfo> = emptyMap(),
    val lspDiagnosticCounts: Map<String, LSPDiagnosticCounts> = emptyMap(),
    val lspDiagnostics: Map<String, Map<String, List<LSPDiagnostic>>> = emptyMap(),
    val skills: List<SkillInfo> = emptyList(),
    val skillStates: List<SkillState> = emptyList(),
    val disabledSkills: List<String> = emptyList(),
    val enabledSkills: List<String> = emptyList(),
    val skillPreviewTitle: String? = null,
    val skillPreviewContent: String? = null,
    // Feedback & Logs
    val isLoading: Boolean = false,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false,
    val eventLog: List<EventLogEntry> = emptyList(),
) {
    val sessions: List<Session>
        get() = activeWorkspace?.id?.let { sessionsByWorkspace[it] }.orEmpty()

    val activeSession: Session?
        get() = sessions.firstOrNull { it.id == activeSessionId }

    val isSessionBusy: Boolean
        get() = activeAgentSession?.isBusy == true || activeSession?.isBusy == true

    val activeMainAgent: String
        get() = agentInfo?.mainAgent?.ifBlank { "coder" } ?: "coder"

    val permissionMode: String
        get() = activeWorkspace?.permissionMode?.ifBlank { PermissionMode.NORMAL } ?: PermissionMode.NORMAL
}

class CrushStore {
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable !is CancellationException) {
            val detail = throwable.message?.takeIf { it.isNotBlank() } ?: throwable::class.simpleName ?: "Unknown error"
            appendLog("error", "uncaught", detail)
            showError(detail)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher + exceptionHandler)
    private val profileRepo = ProfileRepository(createSettingsStorage())

    private var api: CrushApiClient? = null
    private var sseClient: CrushSseClient? = null
    private var sseJob: Job? = null
    private var bgPauseJob: Job? = null
    private var bannerAutoDismissJob: Job? = null
    private var isAppInForeground: Boolean = true

    // Coalescing buffers for high-frequency SSE token streaming (~12.5 FPS max UI flush for battery savings)
    private val streamBufferLock = Any()
    private val pendingMsgUpdates = LinkedHashMap<String, Message>()
    private val pendingToolProgress = LinkedHashMap<String, String>()
    private var streamFlushJob: Job? = null

    private val initialLang: AppLanguage = AppLanguage.fromCode(
        profileRepo.getLanguageCode() ?: detectDefaultLanguageCode(),
    )
    private val initialThemeId: String = profileRepo.getThemeId() ?: CrushThemes.DEFAULT_ID

    private val _state = MutableStateFlow(
        CrushUiState(
            language = initialLang,
            selectedThemeId = initialThemeId,
            profiles = profileRepo.loadProfiles(),
        ),
    )
    val state: StateFlow<CrushUiState> = _state.asStateFlow()

    private val str get() = stringsFor(_state.value.language)

    val currentApiBaseUrl: String get() = api?.baseUrl ?: ""
    val currentDocsUrl: String get() = api?.config?.docsUrl ?: ""

    // =========================================================================
    // Lifecycle (Battery Optimization: pause SSE after 15s in background)
    // =========================================================================

    fun onAppBackground() {
        isAppInForeground = false
        bgPauseJob?.cancel()
        val activeWs = _state.value.activeWorkspace ?: return
        bgPauseJob = scope.launch {
            // Grace window so quick switches (file picker / 2FA / notification) keep stream alive
            delay(15_000L)
            if (!isAppInForeground && _state.value.activeWorkspace?.id == activeWs.id) {
                sseJob?.cancel()
                sseJob = null
                _state.update {
                    it.copy(
                        sseStatus = SseStatus.DISCONNECTED,
                        ssePausedInBackground = true,
                        sseStatusDetail = str.ssePausedBackground,
                    )
                }
                appendLog("sse", "paused", "Paused SSE in background to save battery")
            }
        }
    }

    fun onAppForeground() {
        isAppInForeground = true
        bgPauseJob?.cancel()
        bgPauseJob = null
        val ws = _state.value.activeWorkspace ?: return
        val needsResume = _state.value.ssePausedInBackground ||
            sseJob == null ||
            sseJob?.isActive != true ||
            _state.value.sseStatus == SseStatus.DISCONNECTED
        if (needsResume) {
            _state.update { it.copy(ssePausedInBackground = false) }
            startSseLoop(ws.id, ws.path)
        }
    }

    fun reconnectSseNow() {
        val ws = _state.value.activeWorkspace ?: return
        _state.update { it.copy(ssePausedInBackground = false) }
        startSseLoop(ws.id, ws.path)
    }

    // =========================================================================
    // UI Controls & Preferences
    // =========================================================================

    fun setLanguage(lang: AppLanguage) {
        profileRepo.setLanguageCode(lang.code)
        _state.update { it.copy(language = lang) }
    }

    fun toggleLanguage() {
        val next = if (_state.value.language == AppLanguage.ZH_CN) AppLanguage.EN else AppLanguage.ZH_CN
        setLanguage(next)
    }

    fun setThemePreset(themeId: String) {
        profileRepo.setThemeId(themeId)
        _state.update { it.copy(selectedThemeId = themeId, hostTheme = null) }
    }

    fun syncCurrentThemeToServer() {
        val preset = CrushThemes.byId(_state.value.selectedThemeId)
        updateHostTheme(CrushThemes.toHostTheme(preset))
    }

    fun toggleSidebarCollapsed() {
        _state.update { it.copy(sidebarCollapsed = !it.sidebarCollapsed) }
    }

    fun showMobileTree() {
        _state.update { it.copy(mobileShowingDetail = false) }
    }

    fun clearBanner() {
        bannerAutoDismissJob?.cancel()
        bannerAutoDismissJob = null
        _state.update { it.copy(bannerMessage = null) }
    }

    private fun showInfo(msg: String) {
        showBanner(msg = msg, isError = false, durationMs = 2_800L)
    }

    private fun showError(msg: String) {
        showBanner(msg = msg, isError = true, durationMs = 5_000L)
    }

    private fun showBanner(msg: String, isError: Boolean, durationMs: Long) {
        bannerAutoDismissJob?.cancel()
        _state.update { it.copy(bannerMessage = msg, bannerIsError = isError) }
        bannerAutoDismissJob = scope.launch {
            delay(durationMs)
            _state.update { s -> if (s.bannerMessage == msg) s.copy(bannerMessage = null) else s }
        }
    }

    private fun appendLog(type: String, kind: String, summary: String) {
        _state.update { s ->
            val next = (listOf(EventLogEntry(currentTimeMillis(), type, kind, summary)) + s.eventLog).take(200)
            s.copy(eventLog = next)
        }
    }

    fun selectTab(tab: WorkspaceTab) {
        _state.update { it.copy(workspaceTab = tab, mobileShowingDetail = true) }
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId
        when (tab) {
            WorkspaceTab.FILES -> {
                if (sid != null) refreshFileHistory(wsId, sid)
                refreshHostContext(wsId)
            }
            WorkspaceTab.EXTENSIONS -> refreshExtensions(wsId)
            WorkspaceTab.SETTINGS -> {
                refreshProvidersAndConfig(wsId)
                refreshProjectInit(wsId)
            }
            WorkspaceTab.CHAT -> Unit
        }
    }

    fun updateComposerDraft(text: String) {
        _state.update { it.copy(composerDraft = text) }
    }

    fun addPickedAttachments(files: List<PickedFile>) {
        val added = files.map { f ->
            PendingAttachment(
                fileName = f.fileName,
                filePath = f.filePath,
                mimeType = f.mimeType,
                base64Content = encodeBase64(f.bytes),
                sizeBytes = f.bytes.size,
            )
        }
        _state.update { it.copy(pendingAttachments = it.pendingAttachments + added) }
    }

    fun removeAttachment(id: String) {
        _state.update { s -> s.copy(pendingAttachments = s.pendingAttachments.filterNot { it.id == id }) }
    }

    // =========================================================================
    // Profile CRUD
    // =========================================================================

    fun saveProfile(profile: ConnectionProfile) {
        val updated = _state.value.profiles.toMutableList()
        val idx = updated.indexOfFirst { it.id == profile.id }
        if (idx >= 0) updated[idx] = profile else updated.add(0, profile)
        profileRepo.saveProfiles(updated)
        _state.update { it.copy(profiles = updated) }
    }

    fun deleteProfile(profileId: String) {
        val updated = _state.value.profiles.filterNot { it.id == profileId }
        profileRepo.saveProfiles(updated)
        _state.update { it.copy(profiles = updated) }
    }

    private fun rememberWorkspacePath(path: String) {
        val profile = _state.value.activeProfile ?: return
        val nextPaths = (listOf(path) + profile.recentPaths.filterNot { it == path }).take(10)
        val updatedProfile = profile.copy(recentPaths = nextPaths)
        saveProfile(updatedProfile)
        _state.update { it.copy(activeProfile = updatedProfile) }
    }

    // =========================================================================
    // Agent Coordinator Auto-Initialization Helper
    // =========================================================================

    private fun isAgentNotInitializedError(t: Throwable): Boolean {
        val msg = t.message?.lowercase().orEmpty()
        return (t is CrushApiException && t.statusCode == 400 && msg.contains("not initialized")) ||
            msg.contains("agent coordinator not initialized")
    }

    /**
     * Ensures the workspace's interactive AgentCoordinator is initialized on Crush 1.0.0 Server
     * using the server's saved Providers & Models configuration. Safe & idempotent.
     */
    private suspend fun ensureAgentInitialized(client: CrushApiClient, workspaceId: String): Boolean {
        val res = runCatching { client.initAgent(workspaceId, interactive = true) }
        if (res.isSuccess) {
            runCatching { client.getAgentInfo(workspaceId) }.onSuccess { info ->
                _state.update { it.copy(agentInfo = info) }
            }
            return true
        }
        return false
    }

    private suspend fun <T> withAutoAgentInitRetry(
        client: CrushApiClient,
        workspaceId: String,
        block: suspend () -> T,
    ): T {
        return try {
            block()
        } catch (e: Exception) {
            if (isAgentNotInitializedError(e) && ensureAgentInitialized(client, workspaceId)) {
                block()
            } else {
                throw e
            }
        }
    }

    // =========================================================================
    // Server Connection & Unified Workspace-Session Tree Loading
    // =========================================================================

    fun connectToServer(profile: ConnectionProfile) {
        scope.launch {
            _state.update { it.copy(isConnecting = true, bannerMessage = null) }
            disconnectInternal(retire = false)
            try {
                val cfg = profile.toConnectionConfig()
                val newApi = CrushApiClient(cfg)
                val healthy = newApi.health()
                if (!healthy) {
                    newApi.close()
                    throw IllegalStateException("Server health check returned 503")
                }
                val ver = newApi.version()
                val workspaces = newApi.listWorkspaces()
                val srvCfg = runCatching { newApi.serverConfig() }.getOrNull()
                val srvCfgRaw = runCatching { newApi.serverConfigRaw() }.getOrNull()
                val sessionsMap = fetchAllWorkspaceSessions(newApi, workspaces)

                api = newApi
                sseClient = CrushSseClient(cfg, newApi.clientId)
                profileRepo.setLastProfileId(profile.id)

                _state.update {
                    it.copy(
                        isConnecting = false,
                        screen = AppScreen.MAIN,
                        mobileShowingDetail = false,
                        activeProfile = profile,
                        clientId = newApi.clientId,
                        serverVersion = ver,
                        serverConfig = srvCfg,
                        serverConfigRaw = srvCfgRaw,
                        workspaces = workspaces,
                        sessionsByWorkspace = sessionsMap,
                        expandedWorkspaceIds = workspaces.map { w -> w.id }.toSet(),
                    )
                }
                appendLog("system", "connected", "${cfg.normalizedBaseUrl} (${ver.version})")
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _state.update { it.copy(isConnecting = false) }
                showError(str.msgConnectionFailed(t.message ?: t::class.simpleName.orEmpty()))
            }
        }
    }

    private suspend fun fetchAllWorkspaceSessions(
        client: CrushApiClient,
        workspaces: List<Workspace>,
    ): Map<String, List<Session>> = coroutineScope {
        workspaces.map { ws ->
            async {
                val list = runCatching { client.listSessions(ws.id) }
                    .getOrDefault(emptyList())
                    .sortedByDescending { it.updatedAt }
                ws.id to list
            }
        }.awaitAll().toMap()
    }

    fun disconnect() {
        val currentLang = _state.value.language
        val currentTheme = _state.value.selectedThemeId
        scope.launch {
            disconnectInternal(retire = true)
            _state.update {
                CrushUiState(
                    screen = AppScreen.CONNECT,
                    language = currentLang,
                    selectedThemeId = currentTheme,
                    profiles = profileRepo.loadProfiles(),
                )
            }
        }
    }

    private suspend fun disconnectInternal(retire: Boolean) {
        bgPauseJob?.cancel()
        bgPauseJob = null
        streamFlushJob?.cancel()
        streamFlushJob = null
        sseJob?.cancel()
        sseJob = null
        synchronized(streamBufferLock) {
            pendingMsgUpdates.clear()
            pendingToolProgress.clear()
        }
        val oldApi = api
        api = null
        sseClient = null
        if (retire && oldApi != null) {
            runCatching { oldApi.retireClient() }
        }
        runCatching { oldApi?.close() }
    }

    fun refreshWorkspaceTree() {
        val client = api ?: return
        scope.launch {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val workspaces = client.listWorkspaces()
                val sessionsMap = fetchAllWorkspaceSessions(client, workspaces)
                workspaces to sessionsMap
            }.onSuccess { (workspaces, sessionsMap) ->
                _state.update { s ->
                    val expanded = s.expandedWorkspaceIds + workspaces.map { it.id }.filter { it !in s.sessionsByWorkspace }
                    s.copy(
                        workspaces = workspaces,
                        sessionsByWorkspace = sessionsMap,
                        expandedWorkspaceIds = expanded,
                        isLoading = false,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(isLoading = false) }
                showError("Refresh failed: ${e.message}")
            }
        }
    }

    fun toggleWorkspaceExpanded(workspaceId: String) {
        val currentlyExpanded = workspaceId in _state.value.expandedWorkspaceIds
        _state.update { s ->
            val next = if (currentlyExpanded) s.expandedWorkspaceIds - workspaceId else s.expandedWorkspaceIds + workspaceId
            s.copy(expandedWorkspaceIds = next)
        }
        if (!currentlyExpanded) {
            refreshSessionsForWorkspace(workspaceId)
        }
    }

    fun shutdownServerIfIdle() {
        val client = api ?: return
        scope.launch {
            runCatching { client.serverControl("shutdown_if_idle") }
                .onSuccess { showInfo("shutdown_if_idle accepted") }
                .onFailure { e -> showError("Server control failed: ${e.message}") }
        }
    }

    // =========================================================================
    // Workspace Lifecycle & Direct Session Entry
    // =========================================================================

    fun openOrCreateWorkspace(
        path: String,
        permissionMode: String = PermissionMode.NORMAL,
        debug: Boolean = false,
        dataDir: String = "",
        enterImmediately: Boolean = false,
    ) {
        val client = api ?: return
        if (path.isBlank()) return
        scope.launch {
            _state.update { it.copy(isLoading = true, bannerMessage = null) }
            try {
                val ws = client.createWorkspace(
                    CreateWorkspaceRequest(
                        path = path.trim(),
                        clientId = client.clientId,
                        permissionMode = permissionMode,
                        debug = debug.takeIf { it },
                        dataDir = dataDir.trim().takeIf { it.isNotEmpty() },
                    ),
                )
                rememberWorkspacePath(ws.path.ifBlank { path.trim() })
                // Immediately initialize the workspace's interactive AgentCoordinator from saved config!
                ensureAgentInitialized(client, ws.id)

                val sessions = runCatching { client.listSessions(ws.id) }
                    .getOrDefault(emptyList())
                    .sortedByDescending { it.updatedAt }

                _state.update { s ->
                    val wsList = (listOf(ws) + s.workspaces.filterNot { it.id == ws.id })
                    s.copy(
                        workspaces = wsList,
                        sessionsByWorkspace = s.sessionsByWorkspace + (ws.id to sessions),
                        expandedWorkspaceIds = s.expandedWorkspaceIds + ws.id,
                        isLoading = false,
                    )
                }
                showInfo(str.msgWorkspaceOpened)

                if (enterImmediately) {
                    activateWorkspaceAndSession(ws, sessions.firstOrNull()?.id)
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _state.update { it.copy(isLoading = false) }
                showError("Open workspace failed: ${t.message}")
            }
        }
    }

    // =========================================================================
    // Remote Directory Browsing & Folder Creation (via anchor workspace shell)
    // =========================================================================

    suspend fun listRemoteDirectories(targetPath: String?): Result<RemoteDirListing> {
        val client = api ?: return Result.failure(IllegalStateException("Not connected"))
        val anchor = _state.value.activeWorkspace ?: _state.value.workspaces.firstOrNull()
            ?: return Result.failure(IllegalStateException("No open workspace available to browse remote filesystem"))
        return withContext(ioDispatcher) {
            runCatching {
                val cmd = RemoteFsHelper.buildListDirsCommand(targetPath)
                val resp = client.runShellCommand(
                    workspaceId = anchor.id,
                    sessionId = RemoteFsHelper.EPHEMERAL_SHELL_SESSION_ID,
                    command = cmd,
                )
                if (resp.exitCode != 0) {
                    val err = ToolResultParser.stripAnsi(resp.output).trim().ifBlank { "exit ${resp.exitCode}" }
                    error(err)
                }
                RemoteFsHelper.parseListingOutput(
                    rawOutput = resp.output,
                    fallbackPath = targetPath?.takeIf { it.isNotBlank() } ?: anchor.path,
                )
            }
        }
    }

    suspend fun createRemoteDirectory(parentPath: String, folderName: String): Result<String> {
        val client = api ?: return Result.failure(IllegalStateException("Not connected"))
        val anchor = _state.value.activeWorkspace ?: _state.value.workspaces.firstOrNull()
            ?: return Result.failure(IllegalStateException("No open workspace available to create folder"))
        val validName = RemoteFsHelper.validateFolderName(folderName)
            ?: return Result.failure(IllegalArgumentException("Invalid folder name"))
        return withContext(ioDispatcher) {
            runCatching {
                val cmd = RemoteFsHelper.buildMkdirCommand(parentPath, validName)
                val resp = client.runShellCommand(
                    workspaceId = anchor.id,
                    sessionId = RemoteFsHelper.EPHEMERAL_SHELL_SESSION_ID,
                    command = cmd,
                )
                if (resp.exitCode != 0) {
                    val err = ToolResultParser.stripAnsi(resp.output).trim().ifBlank { "exit ${resp.exitCode}" }
                    error(err)
                }
                RemoteFsHelper.parseCreatedPath(resp.output)
                    ?: RemoteFsHelper.joinPath(parentPath, validName)
            }
        }
    }

    fun openSessionInWorkspace(workspace: Workspace, sessionId: String) {
        scope.launch {
            if (_state.value.activeWorkspace?.id == workspace.id) {
                _state.update { it.copy(mobileShowingDetail = true, workspaceTab = WorkspaceTab.CHAT) }
                selectSession(sessionId)
            } else {
                activateWorkspaceAndSession(workspace, sessionId)
            }
        }
    }

    fun openWorkspaceSettings(workspace: Workspace, tab: WorkspaceTab = WorkspaceTab.SETTINGS) {
        scope.launch {
            if (_state.value.activeWorkspace?.id != workspace.id) {
                val sid = _state.value.sessionsByWorkspace[workspace.id]?.firstOrNull()?.id
                activateWorkspaceAndSession(workspace, sid, initialTab = tab)
            } else {
                selectTab(tab)
            }
        }
    }

    fun createSessionInWorkspace(workspace: Workspace, title: String = "") {
        val client = api ?: return
        scope.launch {
            // Ensure agent coordinator is initialized using saved providers/models before or during session creation!
            ensureAgentInitialized(client, workspace.id)
            runCatching { client.createSession(workspace.id, title.trim()) }
                .onSuccess { created ->
                    _state.update { s ->
                        val prev = s.sessionsByWorkspace[workspace.id].orEmpty()
                        val updated = (listOf(created) + prev.filterNot { it.id == created.id })
                            .sortedByDescending { it.updatedAt }
                        s.copy(
                            sessionsByWorkspace = s.sessionsByWorkspace + (workspace.id to updated),
                            expandedWorkspaceIds = s.expandedWorkspaceIds + workspace.id,
                        )
                    }
                    openSessionInWorkspace(workspace, created.id)
                }
                .onFailure { e -> showError("Create session failed: ${e.message}") }
        }
    }

    fun deleteWorkspace(workspaceId: String) {
        val client = api ?: return
        scope.launch {
            runCatching { client.deleteWorkspace(workspaceId) }
                .onSuccess {
                    if (_state.value.activeWorkspace?.id == workspaceId) {
                        sseJob?.cancel()
                        sseJob = null
                        _state.update {
                            it.copy(
                                activeWorkspace = null,
                                activeSessionId = null,
                                mobileShowingDetail = false,
                                messages = emptyList(),
                                toolProgressByCallId = emptyMap(),
                                sseStatus = SseStatus.DISCONNECTED,
                            )
                        }
                    }
                    _state.update { s ->
                        s.copy(
                            workspaces = s.workspaces.filterNot { it.id == workspaceId },
                            sessionsByWorkspace = s.sessionsByWorkspace - workspaceId,
                            expandedWorkspaceIds = s.expandedWorkspaceIds - workspaceId,
                        )
                    }
                    showInfo(str.msgWorkspaceClosed)
                }
                .onFailure { e -> showError("Close workspace failed: ${e.message}") }
        }
    }

    private suspend fun activateWorkspaceAndSession(
        workspace: Workspace,
        targetSessionId: String?,
        initialTab: WorkspaceTab = WorkspaceTab.CHAT,
    ) {
        val client = api ?: return
        _state.update { it.copy(isLoading = true) }

        val attached = runCatching {
            client.createWorkspace(
                CreateWorkspaceRequest(
                    path = workspace.path,
                    clientId = client.clientId,
                    permissionMode = workspace.permissionMode,
                    debug = workspace.debug.takeIf { it },
                    dataDir = workspace.dataDir.takeIf { it.isNotBlank() },
                ),
            )
        }.getOrElse { workspace }

        // CRITICAL: Initialize the interactive AgentCoordinator immediately so saved providers & models take effect!
        ensureAgentInitialized(client, attached.id)

        _state.update { s ->
            s.copy(
                activeWorkspace = attached,
                workspaces = s.workspaces.map { if (it.id == attached.id) attached else it },
                expandedWorkspaceIds = s.expandedWorkspaceIds + attached.id,
                skillStates = attached.skills,
                workspaceTab = initialTab,
                mobileShowingDetail = true,
                isLoading = false,
                messages = emptyList(),
                toolProgressByCallId = emptyMap(),
                pendingPermissions = emptyList(),
                pendingQuestions = emptyList(),
                pendingPinentries = emptyList(),
                pendingSshPrompts = emptyList(),
                summarizePreview = null,
            )
        }

        startSseLoop(attached.id, attached.path)

        scope.launch { refreshWorkspaceMeta(attached.id) }
        scope.launch { refreshProvidersAndConfig(attached.id) }
        scope.launch { refreshExtensions(attached.id) }
        scope.launch { refreshProjectInit(attached.id) }

        val sessions = runCatching { client.listSessions(attached.id) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.updatedAt }
        _state.update { s ->
            s.copy(sessionsByWorkspace = s.sessionsByWorkspace + (attached.id to sessions))
        }

        val sidToSelect = targetSessionId ?: sessions.firstOrNull()?.id
        if (sidToSelect != null) {
            selectSession(sidToSelect)
        } else {
            _state.update { it.copy(activeSessionId = null, messages = emptyList()) }
        }
    }

    // =========================================================================
    // Resilient SSE Subscription & Streaming Event Coalescer
    // =========================================================================

    private fun startSseLoop(workspaceId: String, workspacePath: String) {
        sseJob?.cancel()
        val sse = sseClient ?: return
        sseJob = scope.launch {
            try {
                sse.streamWorkspaceEvents(workspaceId).collect { signal ->
                    when (signal) {
                        SseStreamSignal.Connecting -> {
                            _state.update {
                                it.copy(
                                    sseStatus = SseStatus.CONNECTING,
                                    ssePausedInBackground = false,
                                    sseStatusDetail = "Connecting...",
                                )
                            }
                        }
                        SseStreamSignal.Connected -> {
                            _state.update {
                                it.copy(
                                    sseStatus = SseStatus.CONNECTED,
                                    ssePausedInBackground = false,
                                    sseStatusDetail = "Live",
                                )
                            }
                            appendLog("sse", "connected", "Subscribed to workspace $workspaceId")
                            val sid = _state.value.activeSessionId
                            if (sid != null) {
                                runCatching { api?.setCurrentSession(workspaceId, sid) }
                                refreshMessagesAndSession(workspaceId, sid)
                            }
                            refreshSessionsForWorkspace(workspaceId)
                        }
                        is SseStreamSignal.Disconnected -> {
                            flushStreamingBuffersNow()
                            _state.update {
                                it.copy(
                                    sseStatus = SseStatus.DISCONNECTED,
                                    sseStatusDetail = "${signal.reason} (${signal.retryingInMs / 1000.0}s)",
                                )
                            }
                            appendLog("sse", "disconnected", "${signal.reason} (retry ${signal.retryingInMs}ms)")
                        }
                        SseStreamSignal.WorkspaceNotFound -> {
                            appendLog("sse", "404", "Workspace reaped — recovering $workspacePath")
                            val prevMainAgent = _state.value.activeMainAgent
                            val client = api ?: return@collect
                            runCatching {
                                client.createWorkspace(
                                    CreateWorkspaceRequest(
                                        path = workspacePath,
                                        clientId = client.clientId,
                                        permissionMode = _state.value.permissionMode,
                                    ),
                                )
                            }.onSuccess { recovered ->
                                ensureAgentInitialized(client, recovered.id)
                                if (prevMainAgent == "plan") {
                                    runCatching { client.setMainAgent(recovered.id, "plan") }
                                }
                                activateWorkspaceAndSession(recovered, _state.value.activeSessionId)
                            }.onFailure { e ->
                                _state.update {
                                    it.copy(
                                        sseStatus = SseStatus.DISCONNECTED,
                                        sseStatusDetail = e.message ?: "Recovery failed",
                                    )
                                }
                                showError("Workspace recovery failed: ${e.message}")
                            }
                        }
                        is SseStreamSignal.Event -> {
                            runCatching { handleCrushEvent(workspaceId, signal.event) }
                                .onFailure { e -> appendLog("sse", "handler_error", e.message.orEmpty()) }
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val reason = t.message ?: t::class.simpleName ?: "Stream error"
                appendLog("sse", "crash_guarded", reason)
                _state.update { it.copy(sseStatus = SseStatus.DISCONNECTED, sseStatusDetail = reason) }
            }
        }
    }

    private fun scheduleStreamBufferFlush() {
        if (streamFlushJob?.isActive == true) return
        streamFlushJob = scope.launch {
            delay(80L)
            flushStreamingBuffersNow()
        }
    }

    private fun flushStreamingBuffersNow() {
        val msgSnapshot: Map<String, Message>
        val progressSnapshot: Map<String, String>
        synchronized(streamBufferLock) {
            if (pendingMsgUpdates.isEmpty() && pendingToolProgress.isEmpty()) return
            msgSnapshot = LinkedHashMap(pendingMsgUpdates)
            progressSnapshot = LinkedHashMap(pendingToolProgress)
            pendingMsgUpdates.clear()
            pendingToolProgress.clear()
        }

        _state.update { s ->
            val activeSid = s.activeSessionId
            val nextMsgs = if (msgSnapshot.isEmpty()) s.messages else {
                val relevant = msgSnapshot.values.filter { it.sessionId == activeSid }
                if (relevant.isEmpty()) s.messages else {
                    val map = s.messages.associateBy { it.id }.toMutableMap()
                    relevant.forEach { map[it.id] = it }
                    map.values.sortedBy { it.createdAt }
                }
            }
            val nextProgress = if (progressSnapshot.isEmpty()) s.toolProgressByCallId
            else s.toolProgressByCallId + progressSnapshot
            s.copy(messages = nextMsgs, toolProgressByCallId = nextProgress)
        }
    }

    private fun handleCrushEvent(workspaceId: String, event: CrushEvent) {
        when (event) {
            is CrushEvent.SessionEvt -> {
                val incoming = event.session
                appendLog("session", event.eventKind, incoming.title.ifBlank { incoming.id.take(8) })
                _state.update { s ->
                    val currentList = s.sessionsByWorkspace[workspaceId].orEmpty()
                    val nextList = when (event.eventKind) {
                        "deleted" -> currentList.filterNot { it.id == incoming.id }
                        else -> {
                            val existing = currentList.firstOrNull { it.id == incoming.id }
                            val merged = if (existing != null) {
                                incoming.copy(
                                    isBusy = existing.isBusy,
                                    attachedClients = existing.attachedClients,
                                )
                            } else incoming
                            (listOf(merged) + currentList.filterNot { it.id == incoming.id })
                                .sortedByDescending { it.updatedAt }
                        }
                    }
                    s.copy(sessionsByWorkspace = s.sessionsByWorkspace + (workspaceId to nextList))
                }
            }

            is CrushEvent.MessageEvt -> {
                val msg = event.message
                if (msg.sessionId != _state.value.activeSessionId) return
                if (event.eventKind == "deleted") {
                    synchronized(streamBufferLock) { pendingMsgUpdates.remove(msg.id) }
                    _state.update { s -> s.copy(messages = s.messages.filterNot { it.id == msg.id }) }
                } else {
                    val isNewMessage = _state.value.messages.none { it.id == msg.id }
                    synchronized(streamBufferLock) {
                        pendingMsgUpdates[msg.id] = msg
                    }
                    if (isNewMessage) {
                        flushStreamingBuffersNow()
                    } else {
                        // Throttle frequent streaming token updates to ~12.5 FPS to save phone CPU/battery
                        scheduleStreamBufferFlush()
                    }
                }
            }

            is CrushEvent.RunCompleteEvt -> {
                flushStreamingBuffersNow()
                val rc = event.data
                appendLog(
                    "run_complete",
                    event.eventKind,
                    if (rc.error.isNotBlank()) "Error: ${rc.error}"
                    else if (rc.cancelled) "Cancelled"
                    else "Finished (${rc.sessionId.take(8)})",
                )
                if (rc.error.isNotBlank()) showError(rc.error)
                if (rc.sessionId == _state.value.activeSessionId) {
                    _state.update { it.copy(toolProgressByCallId = emptyMap()) }
                    refreshMessagesAndSession(workspaceId, rc.sessionId)
                }
                refreshSessionsForWorkspace(workspaceId)
                refreshAgentInfo(workspaceId)
            }

            is CrushEvent.AgentEvt -> {
                val ae = event.data
                appendLog("agent_event", ae.type, ae.error.ifBlank { ae.progress.ifBlank { ae.sessionTitle } })
                when (ae.type) {
                    "error" -> if (ae.error.isNotBlank()) showError(ae.error)
                    "summarize" -> {
                        _state.update {
                            it.copy(
                                isSummarizing = !ae.done,
                                summarizeProgress = if (ae.done) "" else ae.progress.ifBlank { "Summarizing..." },
                            )
                        }
                        if (ae.done && ae.sessionId == _state.value.activeSessionId) {
                            refreshMessagesAndSession(workspaceId, ae.sessionId)
                        }
                    }
                    "re_authenticate" -> showError("Provider '${ae.providerId}' requires re-authentication")
                    "aws_sso_auth" -> showInfo("AWS SSO: ${ae.awsSsoUrl.ifBlank { ae.awsSsoCommand }}")
                    "aws_sso_auth_result" -> {
                        if (ae.error.isNotBlank()) showError("AWS SSO failed: ${ae.error}")
                        else showInfo("AWS SSO authenticated")
                    }
                    "agent_finished" -> {
                        flushStreamingBuffersNow()
                        if (ae.sessionId == _state.value.activeSessionId) {
                            refreshMessagesAndSession(workspaceId, ae.sessionId)
                        }
                    }
                }
            }

            is CrushEvent.ToolProgressEvt -> {
                val tp = event.data
                if (tp.sessionId == _state.value.activeSessionId && tp.toolCallId.isNotBlank()) {
                    synchronized(streamBufferLock) {
                        pendingToolProgress[tp.toolCallId] = tp.output
                    }
                    scheduleStreamBufferFlush()
                }
            }

            is CrushEvent.PermissionReqEvt -> {
                val req = event.data
                appendLog("permission_request", event.eventKind, "${req.toolName}: ${req.description}")
                _state.update { s ->
                    if (s.pendingPermissions.any { it.id == req.id }) s
                    else s.copy(pendingPermissions = s.pendingPermissions + req)
                }
            }

            is CrushEvent.PermissionNotifEvt -> {
                val notif = event.data
                _state.update { s ->
                    s.copy(
                        pendingPermissions = s.pendingPermissions.filterNot {
                            it.toolCallId == notif.toolCallId && it.sessionId == notif.sessionId
                        },
                    )
                }
            }

            is CrushEvent.PermissionModeEvt -> {
                _state.update { s ->
                    s.copy(
                        activeWorkspace = s.activeWorkspace?.copy(permissionMode = event.mode),
                        workspaces = s.workspaces.map {
                            if (it.id == workspaceId) it.copy(permissionMode = event.mode) else it
                        },
                    )
                }
            }

            is CrushEvent.QuestionReqEvt -> {
                val req = event.data
                appendLog("question_batch", event.eventKind, "${req.questions.size} question(s)")
                _state.update { s ->
                    if (s.pendingQuestions.any { it.id == req.id }) s
                    else s.copy(pendingQuestions = s.pendingQuestions + req)
                }
            }

            is CrushEvent.QuestionNotifEvt -> {
                _state.update { s ->
                    s.copy(pendingQuestions = s.pendingQuestions.filterNot { it.id == event.data.batchId })
                }
            }

            is CrushEvent.PinentryReqEvt -> {
                val req = event.data
                _state.update { s ->
                    if (s.pendingPinentries.any { it.id == req.id }) s
                    else s.copy(pendingPinentries = s.pendingPinentries + req)
                }
            }

            is CrushEvent.PinentryNotifEvt -> {
                _state.update { s ->
                    s.copy(pendingPinentries = s.pendingPinentries.filterNot { it.id == event.data.requestId })
                }
            }

            is CrushEvent.SshReqEvt -> {
                val req = event.data
                _state.update { s ->
                    if (s.pendingSshPrompts.any { it.id == req.id }) s
                    else s.copy(pendingSshPrompts = s.pendingSshPrompts + req)
                }
            }

            is CrushEvent.SshNotifEvt -> {
                _state.update { s ->
                    s.copy(pendingSshPrompts = s.pendingSshPrompts.filterNot { it.id == event.data.requestId })
                }
            }

            is CrushEvent.FileEvt -> {
                val file = event.data
                if (file.sessionId == _state.value.activeSessionId) {
                    _state.update { s ->
                        val without = s.fileHistory.filterNot { it.id == file.id }
                        s.copy(fileHistory = (without + file).sortedBy { it.version })
                    }
                }
            }

            is CrushEvent.LspEvt -> {
                val le = event.data
                _state.update { s ->
                    val existing = s.lspStates[le.name] ?: LSPClientInfo(name = le.name)
                    s.copy(
                        lspStates = s.lspStates + (
                            le.name to existing.copy(
                                state = le.state,
                                error = le.error,
                                diagnosticCount = le.diagnosticCount,
                            )
                        ),
                    )
                }
            }

            is CrushEvent.McpEvt -> {
                val me = event.data
                _state.update { s ->
                    val existing = s.mcpStates[me.name] ?: MCPClientInfo(name = me.name)
                    s.copy(
                        mcpStates = s.mcpStates + (
                            me.name to existing.copy(
                                state = me.state.ifBlank { existing.state },
                                error = me.error,
                                toolCount = me.toolCount,
                                promptCount = me.promptCount,
                                resourceCount = me.resourceCount,
                            )
                        ),
                    )
                }
            }

            is CrushEvent.SkillsEvt -> _state.update { it.copy(skillStates = event.data.states) }

            is CrushEvent.ConfigChangedEvt -> {
                appendLog("config_changed", event.eventKind, "Reloading workspace config")
                refreshProvidersAndConfig(workspaceId)
                refreshAgentInfo(workspaceId)
            }

            is CrushEvent.HostThemeEvt -> {
                _state.update {
                    it.copy(hostTheme = if (event.eventKind == "deleted") null else event.data.theme)
                }
            }

            is CrushEvent.ClientSessionEvt -> {
                val cs = event.data
                _state.update { s ->
                    val next = s.clientSessions.toMutableMap()
                    if (cs.sessionId.isBlank()) next.remove(cs.clientId) else next[cs.clientId] = cs.sessionId
                    s.copy(clientSessions = next)
                }
            }

            is CrushEvent.UpdateAvailableEvt -> _state.update { it.copy(updateAvailable = event.data) }
            is CrushEvent.TerminalCallEvt -> appendLog("terminal_call", event.eventKind, event.data.op)
            is CrushEvent.UnknownEvt -> appendLog(event.rawType, event.eventKind, event.raw.toString().take(120))
        }
    }

    // =========================================================================
    // Refresh Helpers
    // =========================================================================

    private fun refreshWorkspaceMeta(workspaceId: String) {
        val client = api ?: return
        scope.launch {
            runCatching { client.getWorkspace(workspaceId) }.onSuccess { ws ->
                _state.update { it.copy(activeWorkspace = ws, skillStates = ws.skills) }
            }
            runCatching { client.getGitBranch(workspaceId) }.onSuccess { gb ->
                _state.update { it.copy(gitBranch = gb.branch) }
            }
            runCatching { client.getTheme(workspaceId) }.onSuccess { theme ->
                _state.update { it.copy(hostTheme = theme.theme) }
            }
            refreshAgentInfo(workspaceId)
            refreshHostContext(workspaceId)
        }
    }

    fun refreshAgentInfo(workspaceId: String? = _state.value.activeWorkspace?.id) {
        val client = api ?: return
        val wsId = workspaceId ?: return
        scope.launch {
            runCatching { client.getAgentInfo(wsId) }
                .onSuccess { info -> _state.update { it.copy(agentInfo = info) } }
                .onFailure { e ->
                    if (e is CrushApiException && e.statusCode == 400) {
                        _state.update { it.copy(agentInfo = AgentInfo(isReady = false, isBusy = false)) }
                    }
                }
        }
    }

    fun refreshSessionsForWorkspace(workspaceId: String? = _state.value.activeWorkspace?.id) {
        val client = api ?: return
        val wsId = workspaceId ?: return
        scope.launch {
            runCatching { client.listSessions(wsId) }.onSuccess { list ->
                val sorted = list.sortedByDescending { s -> s.updatedAt }
                _state.update { it.copy(sessionsByWorkspace = it.sessionsByWorkspace + (wsId to sorted)) }
            }
        }
    }

    private fun refreshAgentSession(workspaceId: String, sessionId: String) {
        val client = api ?: return
        scope.launch {
            runCatching { client.getAgentSession(workspaceId, sessionId) }.onSuccess { agentSess ->
                _state.update { it.copy(activeAgentSession = agentSess) }
            }
            runCatching { client.listQueuedPrompts(workspaceId, sessionId) }.onSuccess { queued ->
                _state.update { it.copy(queuedPrompts = queued) }
            }
            runCatching { client.getRunningJobsCount(workspaceId, sessionId) }.onSuccess { jobs ->
                _state.update { it.copy(runningJobsCount = jobs) }
            }
        }
    }

    private fun refreshMessagesAndSession(workspaceId: String, sessionId: String) {
        val client = api ?: return
        scope.launch {
            runCatching { client.listMessages(workspaceId, sessionId) }.onSuccess { msgs ->
                if (_state.value.activeSessionId == sessionId) {
                    _state.update { it.copy(messages = msgs.sortedBy { m -> m.createdAt }) }
                }
            }
            refreshAgentSession(workspaceId, sessionId)
        }
    }

    fun refreshFileHistory(
        workspaceId: String? = _state.value.activeWorkspace?.id,
        sessionId: String? = _state.value.activeSessionId,
    ) {
        val client = api ?: return
        val wsId = workspaceId ?: return
        val sid = sessionId ?: return
        scope.launch {
            runCatching { client.getSessionHistory(wsId, sid) }.onSuccess { hist ->
                _state.update { it.copy(fileHistory = hist.sortedBy { f -> f.version }) }
            }
            runCatching { client.listTrackedFiles(wsId, sid) }.onSuccess { files ->
                _state.update { it.copy(trackedFiles = files) }
            }
        }
    }

    fun refreshHostContext(workspaceId: String? = _state.value.activeWorkspace?.id) {
        val client = api ?: return
        val wsId = workspaceId ?: return
        scope.launch {
            runCatching { client.getHostContext(wsId) }.onSuccess { ctx ->
                _state.update { it.copy(hostContext = ctx) }
            }
        }
    }

    fun refreshProvidersAndConfig(workspaceId: String? = _state.value.activeWorkspace?.id) {
        val client = api ?: return
        val wsId = workspaceId ?: return
        scope.launch {
            runCatching { client.listProviders(wsId) }.onSuccess { provs ->
                _state.update { it.copy(providers = provs) }
            }
            runCatching { client.getWorkspace(wsId) }.onSuccess { ws ->
                _state.update { it.copy(activeWorkspace = ws) }
            }
            runCatching { client.getWorkspaceConfigRaw(wsId) }.onSuccess { raw ->
                _state.update { it.copy(workspaceConfigRaw = raw) }
            }
        }
    }

    fun refreshProjectInit(workspaceId: String? = _state.value.activeWorkspace?.id) {
        val client = api ?: return
        val wsId = workspaceId ?: return
        scope.launch {
            runCatching { client.projectNeedsInit(wsId) }.onSuccess { res ->
                _state.update { it.copy(projectNeedsInit = res.needsInit) }
            }
        }
    }

    fun refreshExtensions(workspaceId: String? = _state.value.activeWorkspace?.id) {
        val client = api ?: return
        val wsId = workspaceId ?: return
        scope.launch {
            runCatching { client.getMcpStates(wsId) }.onSuccess { map -> _state.update { it.copy(mcpStates = map) } }
            runCatching { client.listMcpPrompts(wsId) }.onSuccess { list -> _state.update { it.copy(mcpPrompts = list) } }
            runCatching { client.listMcpPendingAuth(wsId) }.onSuccess { list -> _state.update { it.copy(mcpPendingAuth = list) } }
            runCatching { client.listDisabledMcps(wsId) }.onSuccess { list -> _state.update { it.copy(mcpDisabled = list) } }
            runCatching { client.listEnabledMcps(wsId) }.onSuccess { list -> _state.update { it.copy(mcpEnabled = list) } }
            runCatching { client.getLspStates(wsId) }.onSuccess { map ->
                _state.update { it.copy(lspStates = map) }
                map.keys.forEach { lspName ->
                    runCatching { client.getLspDiagnosticCounts(wsId, lspName) }.onSuccess { counts ->
                        _state.update { s -> s.copy(lspDiagnosticCounts = s.lspDiagnosticCounts + (lspName to counts)) }
                    }
                }
            }
            runCatching { client.listSkills(wsId) }.onSuccess { list -> _state.update { it.copy(skills = list) } }
            runCatching { client.listDisabledSkills(wsId) }.onSuccess { list -> _state.update { it.copy(disabledSkills = list) } }
            runCatching { client.listEnabledSkills(wsId) }.onSuccess { list -> _state.update { it.copy(enabledSkills = list) } }
        }
    }

    // =========================================================================
    // Sessions CRUD & Selection
    // =========================================================================

    fun selectSession(sessionId: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        synchronized(streamBufferLock) {
            pendingMsgUpdates.clear()
            pendingToolProgress.clear()
        }
        _state.update {
            it.copy(
                activeSessionId = sessionId,
                messages = emptyList(),
                toolProgressByCallId = emptyMap(),
                summarizePreview = null,
                fileHistory = emptyList(),
                trackedFiles = emptyList(),
            )
        }
        scope.launch {
            if (_state.value.agentInfo?.isReady != true) {
                ensureAgentInitialized(client, wsId)
            }
            runCatching { client.setCurrentSession(wsId, sessionId) }
            refreshMessagesAndSession(wsId, sessionId)
            refreshFileHistory(wsId, sessionId)
        }
    }

    fun createSession(title: String = "") {
        val ws = _state.value.activeWorkspace ?: return
        createSessionInWorkspace(ws, title)
    }

    fun renameSession(workspaceId: String, session: Session, newTitle: String) {
        val client = api ?: return
        scope.launch {
            runCatching { client.updateSession(workspaceId, session.copy(title = newTitle.trim())) }
                .onSuccess { updated ->
                    _state.update { s ->
                        val list = s.sessionsByWorkspace[workspaceId].orEmpty()
                            .map { if (it.id == updated.id) updated else it }
                        s.copy(sessionsByWorkspace = s.sessionsByWorkspace + (workspaceId to list))
                    }
                    showInfo(str.msgSessionRenamed)
                }
                .onFailure { e -> showError("Rename failed: ${e.message}") }
        }
    }

    fun deleteSession(workspaceId: String, sessionId: String) {
        val client = api ?: return
        scope.launch {
            runCatching { client.deleteSession(workspaceId, sessionId) }
                .onSuccess {
                    val remaining = _state.value.sessionsByWorkspace[workspaceId].orEmpty()
                        .filterNot { it.id == sessionId }
                    _state.update { s ->
                        s.copy(sessionsByWorkspace = s.sessionsByWorkspace + (workspaceId to remaining))
                    }
                    if (_state.value.activeWorkspace?.id == workspaceId && _state.value.activeSessionId == sessionId) {
                        if (remaining.isNotEmpty()) {
                            selectSession(remaining.first().id)
                        } else {
                            _state.update { it.copy(activeSessionId = null, messages = emptyList()) }
                        }
                    }
                }
                .onFailure { e -> showError("Delete session failed: ${e.message}") }
        }
    }

    // =========================================================================
    // Chat, Agent Execution, Shell Mode & Compaction
    // =========================================================================

    fun sendPrompt(prompt: String, hidden: Boolean = false) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val trimmed = prompt.trim()
        val attachments = _state.value.pendingAttachments
        if (trimmed.isEmpty() && attachments.isEmpty()) return

        scope.launch {
            if (_state.value.agentInfo?.isReady != true) {
                ensureAgentInitialized(client, wsId)
            }
            var sid = _state.value.activeSessionId
            if (sid == null) {
                val created = runCatching { client.createSession(wsId, trimmed.take(48)) }
                    .getOrElse { e ->
                        showError("Create session failed: ${e.message}")
                        return@launch
                    }
                sid = created.id
                _state.update { s ->
                    val prev = s.sessionsByWorkspace[wsId].orEmpty()
                    s.copy(
                        sessionsByWorkspace = s.sessionsByWorkspace + (wsId to (listOf(created) + prev)),
                        activeSessionId = sid,
                    )
                }
                runCatching { client.setCurrentSession(wsId, sid) }
            }

            _state.update { it.copy(composerDraft = "", pendingAttachments = emptyList()) }

            val runId = generateUuidV4()
            val payload = AgentMessage(
                hiddenUserMessage = hidden,
                sessionId = sid,
                runId = runId,
                prompt = trimmed,
                attachments = attachments.map { it.toApiAttachment() }.takeIf { it.isNotEmpty() },
            )
            runCatching {
                withAutoAgentInitRetry(client, wsId) {
                    client.sendAgentMessage(wsId, payload)
                }
            }.onSuccess {
                refreshAgentSession(wsId, sid)
            }.onFailure { e ->
                showError("Send failed: ${e.message}")
            }
        }
    }

    fun runBangShellCommand(command: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val cmd = command.trim()
        if (cmd.isEmpty()) return

        scope.launch {
            if (_state.value.agentInfo?.isReady != true) {
                ensureAgentInitialized(client, wsId)
            }
            var sid = _state.value.activeSessionId
            val isFirst = _state.value.messages.isEmpty()
            if (sid == null) {
                val created = runCatching { client.createSession(wsId, "! $cmd".take(48)) }
                    .getOrElse { e ->
                        showError("Create session failed: ${e.message}")
                        return@launch
                    }
                sid = created.id
                _state.update { s ->
                    val prev = s.sessionsByWorkspace[wsId].orEmpty()
                    s.copy(
                        sessionsByWorkspace = s.sessionsByWorkspace + (wsId to (listOf(created) + prev)),
                        activeSessionId = sid,
                    )
                }
                runCatching { client.setCurrentSession(wsId, sid) }
            }
            _state.update { it.copy(isShellRunning = true, composerDraft = "") }
            runCatching {
                withAutoAgentInitRetry(client, wsId) {
                    client.runShellCommand(wsId, sid, cmd, isFirstMessage = isFirst)
                }
            }.onSuccess { res ->
                _state.update { it.copy(isShellRunning = false) }
                refreshMessagesAndSession(wsId, sid)
                if (res.exitCode != 0) showError("exit ${res.exitCode}")
            }.onFailure { e ->
                _state.update { it.copy(isShellRunning = false) }
                showError("Shell failed: ${e.message}")
            }
        }
    }

    fun cancelActiveRun() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        scope.launch {
            runCatching { client.cancelSession(wsId, sid) }
                .onFailure { e -> showError("Cancel failed: ${e.message}") }
        }
    }

    fun clearQueuedPrompts() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        scope.launch {
            runCatching { client.clearQueuedPrompts(wsId, sid) }
                .onSuccess { _state.update { it.copy(queuedPrompts = emptyList()) } }
                .onFailure { e -> showError("Clear queue failed: ${e.message}") }
        }
    }

    fun setMainAgent(agentId: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching {
                withAutoAgentInitRetry(client, wsId) {
                    client.setMainAgent(wsId, agentId)
                }
            }.onSuccess {
                refreshAgentInfo(wsId)
                showInfo(str.msgAgentSwitched(agentId.uppercase()))
            }.onFailure { e -> showError("Switch agent failed: ${e.message}") }
        }
    }

    fun initAgent() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.initAgent(wsId, interactive = true) }
                .onSuccess {
                    refreshAgentInfo(wsId)
                    showInfo("Agent initialized")
                }
                .onFailure { e -> showError("Init agent failed: ${e.message}") }
        }
    }

    fun updateAgent() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            val res = runCatching { client.updateAgent(wsId) }
            if (res.isSuccess) {
                refreshAgentInfo(wsId)
                showInfo("Agent reloaded")
            } else {
                // If coordinator didn't exist yet, initialize it cleanly
                runCatching { client.initAgent(wsId, interactive = true) }
                    .onSuccess {
                        refreshAgentInfo(wsId)
                        showInfo("Agent initialized")
                    }
                    .onFailure { e -> showError("Reload agent failed: ${e.message}") }
            }
        }
    }

    fun addSessionNote(note: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        if (note.isBlank()) return
        scope.launch {
            runCatching {
                withAutoAgentInitRetry(client, wsId) {
                    client.addSessionNote(wsId, sid, note.trim())
                }
            }.onSuccess { showInfo(str.msgNoteInjected) }
                .onFailure { e -> showError("Add note failed: ${e.message}") }
        }
    }

    fun summarizeSession(instructions: String? = null) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        scope.launch {
            _state.update { it.copy(isSummarizing = true, summarizeProgress = "Compacting...") }
            runCatching {
                withAutoAgentInitRetry(client, wsId) {
                    client.summarizeSession(wsId, sid, instructions)
                }
            }.onSuccess {
                _state.update { it.copy(isSummarizing = false, summarizeProgress = "") }
                refreshMessagesAndSession(wsId, sid)
                showInfo(str.msgCompacted)
            }.onFailure { e ->
                _state.update { it.copy(isSummarizing = false, summarizeProgress = "") }
                showError("Compact failed: ${e.message}")
            }
        }
    }

    fun previewSummarize(instructions: String? = null) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        scope.launch {
            _state.update { it.copy(isSummarizing = true, summarizeProgress = "Generating preview...") }
            runCatching {
                withAutoAgentInitRetry(client, wsId) {
                    client.previewSummarize(wsId, sid, instructions)
                }
            }.onSuccess { preview ->
                _state.update { it.copy(isSummarizing = false, summarizeProgress = "", summarizePreview = preview) }
            }.onFailure { e ->
                _state.update { it.copy(isSummarizing = false, summarizeProgress = "") }
                showError("Preview failed: ${e.message}")
            }
        }
    }

    fun acceptSummarizePreview() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        val preview = _state.value.summarizePreview ?: return
        scope.launch {
            runCatching { client.acceptSummarizePreview(wsId, sid, preview) }
                .onSuccess {
                    _state.update { it.copy(summarizePreview = null) }
                    refreshMessagesAndSession(wsId, sid)
                    showInfo(str.msgCompacted)
                }
                .onFailure { e -> showError("Accept preview failed: ${e.message}") }
        }
    }

    fun discardSummarizePreview() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        val preview = _state.value.summarizePreview ?: return
        scope.launch {
            runCatching { client.discardSummarizePreview(wsId, sid, preview.checkpointId) }
            _state.update { it.copy(summarizePreview = null) }
        }
    }

    fun undoSummarize() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        scope.launch {
            runCatching { client.undoSummarize(wsId, sid) }
                .onSuccess {
                    refreshMessagesAndSession(wsId, sid)
                    showInfo(str.msgCompactionUndone)
                }
                .onFailure { e -> showError("Undo failed: ${e.message}") }
        }
    }

    // =========================================================================
    // Permissions, Questions, Pinentry & SSH
    // =========================================================================

    fun setPermissionMode(mode: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.setPermissionMode(wsId, mode) }
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            activeWorkspace = s.activeWorkspace?.copy(permissionMode = mode),
                            workspaces = s.workspaces.map {
                                if (it.id == wsId) it.copy(permissionMode = mode) else it
                            },
                        )
                    }
                    showInfo(str.msgPermModeChanged(mode.uppercase()))
                }
                .onFailure { e -> showError("Set permission mode failed: ${e.message}") }
        }
    }

    fun grantPermission(request: PermissionRequest, action: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.grantPermission(wsId, request, action) }
                .onSuccess {
                    _state.update { s ->
                        s.copy(pendingPermissions = s.pendingPermissions.filterNot { it.id == request.id })
                    }
                }
                .onFailure { e -> showError("Permission response failed: ${e.message}") }
        }
    }

    fun autoApproveActiveSession() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        scope.launch {
            runCatching { client.autoApproveSession(wsId, sid) }
                .onSuccess { showInfo(str.msgAutoApproved) }
                .onFailure { e -> showError("Auto-approve failed: ${e.message}") }
        }
    }

    fun answerQuestion(answer: QuestionAnswer) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.answerQuestion(wsId, answer) }
                .onSuccess {
                    _state.update { s ->
                        s.copy(pendingQuestions = s.pendingQuestions.filterNot { it.id == answer.batchRequestId })
                    }
                }
                .onFailure { e -> showError("Answer failed: ${e.message}") }
        }
    }

    fun cancelQuestion(batchRequestId: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.cancelQuestion(wsId, batchRequestId) }
                .onSuccess {
                    _state.update { s ->
                        s.copy(pendingQuestions = s.pendingQuestions.filterNot { it.id == batchRequestId })
                    }
                }
                .onFailure { e -> showError("Cancel failed: ${e.message}") }
        }
    }

    fun answerPinentry(requestId: String, secret: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.answerPinentry(wsId, requestId, secret) }
                .onSuccess {
                    _state.update { s ->
                        s.copy(pendingPinentries = s.pendingPinentries.filterNot { it.id == requestId })
                    }
                }
                .onFailure { e -> showError("Pinentry failed: ${e.message}") }
        }
    }

    fun cancelPinentry(requestId: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.cancelPinentry(wsId, requestId) }
                .onSuccess {
                    _state.update { s ->
                        s.copy(pendingPinentries = s.pendingPinentries.filterNot { it.id == requestId })
                    }
                }
                .onFailure { e -> showError("Pinentry cancel failed: ${e.message}") }
        }
    }

    fun answerSsh(requestId: String, secret: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.answerSsh(wsId, requestId, secret) }
                .onSuccess {
                    _state.update { s ->
                        s.copy(pendingSshPrompts = s.pendingSshPrompts.filterNot { it.id == requestId })
                    }
                }
                .onFailure { e -> showError("SSH answer failed: ${e.message}") }
        }
    }

    fun cancelSsh(requestId: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.cancelSsh(wsId, requestId) }
                .onSuccess {
                    _state.update { s ->
                        s.copy(pendingSshPrompts = s.pendingSshPrompts.filterNot { it.id == requestId })
                    }
                }
                .onFailure { e -> showError("SSH cancel failed: ${e.message}") }
        }
    }

    // =========================================================================
    // Models, Providers, Config, Host Context & Project Init
    // =========================================================================

    fun setSessionModel(model: SelectedModel) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val sid = _state.value.activeSessionId ?: return
        scope.launch {
            try {
                // If no default large model is set yet, also persist as default large so future new sessions inherit it!
                if (_state.value.activeWorkspace?.config?.models?.get("large") == null) {
                    runCatching { client.configSetModel(wsId, ConfigScope.GLOBAL, "large", model) }
                }
                ensureAgentInitialized(client, wsId)
                withAutoAgentInitRetry(client, wsId) {
                    client.setSessionModel(wsId, sid, model)
                }
                refreshProvidersAndConfig(wsId)
                refreshAgentSession(wsId, sid)
                showInfo(str.msgModelUpdated("${model.provider}/${model.model}"))
            } catch (e: Exception) {
                showError("Set session model failed: ${e.message}")
            }
        }
    }

    fun setConfigModel(scopeInt: Int, modelType: String, model: SelectedModel) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.configSetModel(wsId, scopeInt, modelType, model) }
                .onSuccess {
                    val upd = runCatching { client.updateAgent(wsId) }
                    if (upd.isFailure) {
                        ensureAgentInitialized(client, wsId)
                    }
                    refreshProvidersAndConfig(wsId)
                    refreshAgentInfo(wsId)
                    showInfo(str.msgModelUpdated("${model.provider}/${model.model}"))
                }
                .onFailure { e -> showError("Set model failed: ${e.message}") }
        }
    }

    fun saveProviderSettings(
        scopeInt: Int,
        providerId: String,
        apiKey: String,
        baseUrl: String = "",
        apiType: String = "",
    ) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        val pid = providerId.trim()
        if (pid.isEmpty()) return

        scope.launch {
            try {
                if (baseUrl.isNotBlank()) {
                    client.configSet(wsId, scopeInt, "providers.$pid.base_url", JsonPrimitive(baseUrl.trim()))
                }
                if (apiType.isNotBlank()) {
                    client.configSet(wsId, scopeInt, "providers.$pid.type", JsonPrimitive(apiType.trim()))
                }
                if (apiKey.isNotBlank()) {
                    client.configSetProviderKey(
                        wsId,
                        ConfigProviderKeyRequest.stringKey(scopeInt, pid, apiKey.trim()),
                    )
                }
                val upd = runCatching { client.updateAgent(wsId) }
                if (upd.isFailure) {
                    ensureAgentInitialized(client, wsId)
                }
                refreshProvidersAndConfig(wsId)
                refreshAgentInfo(wsId)
                showInfo(str.msgProviderSaved(pid))
            } catch (e: Exception) {
                showError(str.msgProviderSaveFailed(e.message ?: e::class.simpleName.orEmpty()))
            }
        }
    }

    fun importCopilot() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.importCopilot(wsId) }
                .onSuccess { res ->
                    if (res.success) {
                        ensureAgentInitialized(client, wsId)
                        refreshProvidersAndConfig(wsId)
                        showInfo("GitHub Copilot token imported")
                    } else {
                        showError("No GitHub Copilot credentials found on server")
                    }
                }
                .onFailure { e -> showError("Import Copilot failed: ${e.message}") }
        }
    }

    fun refreshProviderOAuth(scopeInt: Int, providerId: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.refreshOAuth(wsId, scopeInt, providerId) }
                .onSuccess { showInfo("OAuth refreshed for $providerId") }
                .onFailure { e -> showError("OAuth refresh failed: ${e.message}") }
        }
    }

    fun setAutoCompact(scopeInt: Int, enabled: Boolean) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.configSetCompact(wsId, scopeInt, enabled) }
                .onSuccess {
                    refreshProvidersAndConfig(wsId)
                    showInfo("Auto-compaction ${if (enabled) "ON" else "OFF"}")
                }
                .onFailure { e -> showError("Toggle compact failed: ${e.message}") }
        }
    }

    fun setConfigKey(scopeInt: Int, key: String, rawJsonValue: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            val parsed: JsonElement = runCatching { CrushJson.parseToJsonElement(rawJsonValue) }
                .getOrElse { JsonPrimitive(rawJsonValue) }
            runCatching { client.configSet(wsId, scopeInt, key.trim(), parsed) }
                .onSuccess {
                    refreshProvidersAndConfig(wsId)
                    showInfo("Config '$key' updated")
                }
                .onFailure { e -> showError("Config set failed: ${e.message}") }
        }
    }

    fun removeConfigKey(scopeInt: Int, key: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.configRemove(wsId, scopeInt, key.trim()) }
                .onSuccess {
                    refreshProvidersAndConfig(wsId)
                    showInfo("Config '$key' removed")
                }
                .onFailure { e -> showError("Config remove failed: ${e.message}") }
        }
    }

    fun runProjectInitPrompt() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.projectInitPrompt(wsId) }
                .onSuccess { res ->
                    _state.update { it.copy(workspaceTab = WorkspaceTab.CHAT, mobileShowingDetail = true) }
                    sendPrompt(res.prompt)
                    runCatching { client.projectMarkInit(wsId) }
                    _state.update { it.copy(projectNeedsInit = false) }
                }
                .onFailure { e -> showError("Project init failed: ${e.message}") }
        }
    }

    fun markProjectInitialized() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.projectMarkInit(wsId) }
                .onSuccess {
                    _state.update { it.copy(projectNeedsInit = false) }
                    showInfo("Project marked initialized")
                }
                .onFailure { e -> showError("Mark init failed: ${e.message}") }
        }
    }

    fun updateHostContext(context: HostContext) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching {
                withAutoAgentInitRetry(client, wsId) {
                    client.setHostContext(wsId, context)
                }
            }.onSuccess {
                _state.update { it.copy(hostContext = context) }
                showInfo("Host context synced")
            }.onFailure { e -> showError("Update host context failed: ${e.message}") }
        }
    }

    fun updateHostTheme(theme: HostTheme?) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.setTheme(wsId, theme) }
                .onSuccess { res ->
                    _state.update { it.copy(hostTheme = res.theme) }
                    showInfo(if (theme == null) "Host theme cleared" else "Host theme synced")
                }
                .onFailure { e -> showError("Theme update failed: ${e.message}") }
        }
    }

    // =========================================================================
    // MCP, LSP & Skills Operations
    // =========================================================================

    fun startMcp(name: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.startMcp(wsId, name) }
                .onSuccess {
                    refreshExtensions(wsId)
                    showInfo("Started MCP '$name'")
                }
                .onFailure { e -> showError("Start MCP failed: ${e.message}") }
        }
    }

    fun refreshMcp(name: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching {
                client.refreshMcpTools(wsId, name)
                client.refreshMcpPrompts(wsId, name)
                client.refreshMcpResources(wsId, name)
            }.onSuccess {
                refreshExtensions(wsId)
                showInfo("Refreshed MCP '$name'")
            }.onFailure { e -> showError("Refresh MCP failed: ${e.message}") }
        }
    }

    fun toggleMcpDisabled(name: String, disabled: Boolean, persistConfig: Boolean = false) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching {
                if (persistConfig) client.setMcpDisabledConfig(wsId, name, disabled)
                else client.setMcpDisabledSession(wsId, name, disabled)
            }.onSuccess { refreshExtensions(wsId) }
                .onFailure { e -> showError("Toggle MCP failed: ${e.message}") }
        }
    }

    fun toggleDockerMcp(enable: Boolean) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching {
                if (enable) client.enableDockerMcp(wsId) else client.disableDockerMcp(wsId)
            }.onSuccess {
                refreshExtensions(wsId)
                showInfo("Docker MCP ${if (enable) "enabled" else "disabled"}")
            }.onFailure { e -> showError("Docker MCP failed: ${e.message}") }
        }
    }

    fun fetchAndInsertMcpPrompt(prompt: MCPPrompt, args: Map<String, String>) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.getMcpPrompt(wsId, prompt.clientId, prompt.promptId, args) }
                .onSuccess { res ->
                    _state.update { s ->
                        val next = if (s.composerDraft.isBlank()) res.prompt else "${s.composerDraft}\n\n${res.prompt}"
                        s.copy(composerDraft = next, workspaceTab = WorkspaceTab.CHAT, mobileShowingDetail = true)
                    }
                }
                .onFailure { e -> showError("Get MCP prompt failed: ${e.message}") }
        }
    }

    fun readMcpResource(name: String, uri: String, onLoaded: (List<MCPResourceContents>) -> Unit) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.readMcpResource(wsId, name, uri) }
                .onSuccess { onLoaded(it) }
                .onFailure { e -> showError("Read MCP resource failed: ${e.message}") }
        }
    }

    fun fetchMcpAuthUrl(name: String, onUrl: (String) -> Unit) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.getMcpAuthUrl(wsId, name) }
                .onSuccess { res ->
                    if (res.authUrl.isNotBlank()) onUrl(res.authUrl)
                    else showInfo("No auth URL pending for '$name'")
                }
                .onFailure { e -> showError("Get MCP auth URL failed: ${e.message}") }
        }
    }

    fun loadLspDiagnostics(lspName: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.getLspDiagnostics(wsId, lspName) }
                .onSuccess { diags ->
                    _state.update { s -> s.copy(lspDiagnostics = s.lspDiagnostics + (lspName to diags)) }
                }
                .onFailure { e -> showError("Load diagnostics failed: ${e.message}") }
        }
    }

    fun startLspForPath(path: String) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        if (path.isBlank()) return
        scope.launch {
            runCatching { client.startLsp(wsId, path.trim()) }
                .onSuccess {
                    refreshExtensions(wsId)
                    showInfo("LSP start requested")
                }
                .onFailure { e -> showError("Start LSP failed: ${e.message}") }
        }
    }

    fun stopAllLsps() {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.stopAllLsps(wsId) }
                .onSuccess {
                    refreshExtensions(wsId)
                    showInfo("All LSPs stopped")
                }
                .onFailure { e -> showError("Stop LSPs failed: ${e.message}") }
        }
    }

    fun toggleSkillDisabled(name: String, disabled: Boolean, persistConfig: Boolean = false) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching {
                if (persistConfig) client.setSkillDisabledConfig(wsId, name, disabled)
                else client.setSkillDisabledSession(wsId, name, disabled)
            }.onSuccess { refreshExtensions(wsId) }
                .onFailure { e -> showError("Toggle skill failed: ${e.message}") }
        }
    }

    fun previewSkill(skill: SkillInfo) {
        val client = api ?: return
        val wsId = _state.value.activeWorkspace?.id ?: return
        scope.launch {
            runCatching { client.readSkill(wsId, skill.id.ifBlank { skill.name }) }
                .onSuccess { res ->
                    val decoded = runCatching { decodeBase64(res.content).decodeToString() }
                        .getOrElse { res.content }
                    _state.update {
                        it.copy(
                            skillPreviewTitle = res.result?.name?.ifBlank { skill.name } ?: skill.name,
                            skillPreviewContent = decoded,
                        )
                    }
                }
                .onFailure { e -> showError("Read skill failed: ${e.message}") }
        }
    }

    fun closeSkillPreview() {
        _state.update { it.copy(skillPreviewTitle = null, skillPreviewContent = null) }
    }
}
