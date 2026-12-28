package com.crushdroid.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "EN"),
    ZH_CN("zh-CN", "简体中文"),
    ;

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code != null && code.startsWith("zh", ignoreCase = true)) ZH_CN else EN
    }
}

interface AppStrings {
    // Common
    val cancel: String
    val save: String
    val close: String
    val delete: String
    val create: String
    val apply: String
    val refresh: String
    val retry: String
    val edit: String
    val rename: String
    val clear: String
    val start: String
    val stop: String
    val send: String
    val copyCode: String
    val disconnect: String
    val connect: String
    val connecting: String
    val language: String
    // Connect Screen
    val apiClientBadge: String
    val connectSubtitle: String
    val quickConnect: String
    val serverUrlLabel: String
    val serverUrlPlaceholder: String
    val savedServers: String
    val newProfile: String
    val editProfile: String
    val displayName: String
    val baseUrlLabel: String
    val proxyHeaderName: String
    val proxyHeaderValue: String
    val proxyHeaderPlaceholder: String
    val trustSelfSignedTls: String
    val trustSelfSignedTlsDesc: String
    val authHeaderBadge: String
    val selfSignedBadge: String
    val recentPathsCount: (Int) -> String
    val serverStartupHintTitle: String
    val serverStartupHintBody: String
    // Workspace-Session Unified Tree
    val workspacesAndSessions: String
    val openWorkspace: String
    val newWorkspace: String
    val openWorkspaceTitle: String
    val serverDirPath: String
    val serverDirPlaceholder: String
    val permissionModeLabel: String
    val advancedOptions: String
    val hideAdvanced: String
    val customDataDir: String
    val enableWorkspaceDebug: String
    val shutdownIdle: String
    val apiDocs: String
    val filterSessionsPlaceholder: String
    val noWorkspacesHint: String
    val noSessionsInWorkspace: String
    val newSession: String
    val newSessionTitle: String
    val sessionTitleOptional: String
    val renameSessionTitle: String
    val untitledSession: String
    val subSessionOf: (String) -> String
    val selectSessionHint: String
    val selectSessionSubhint: String
    val busyTag: String
    val msgsUnit: String
    val clientsUnit: String
    val closeWorkspace: String
    // Navigation Tabs
    val tabChat: String
    val tabFiles: String
    val tabTools: String
    val tabConfig: String
    // Chat Screen
    val readyToCrush: String
    val readyToCrushHint: String
    val configureProviderModel: String
    val selectModel: String
    val agentCoder: String
    val agentPlan: String
    val permPrefix: String
    val todosLabel: String
    val jobsLabel: String
    val autoApproveSession: String
    val addSessionNote: String
    val compactContext: String
    val undoCompaction: String
    val reloadAgentConfig: String
    val shellModePlaceholder: String
    val queueFollowUpPlaceholder: String
    val askCrushPlaceholder: String
    val runningShell: String
    val crushWorking: String
    val queuedPrefix: (Int) -> String
    val compactionPreviewTitle: (Int, Int, Long) -> String
    val acceptCompaction: String
    val discard: String
    val compactDialogTitle: String
    val compactDialogDesc: String
    val compactInstructionsLabel: String
    val preview: String
    val compactNow: String
    val sessionNoteLabel: String
    val injectNote: String
    val thinkingLabel: String
    val thoughtForSeconds: (Long) -> String
    val compactedSummary: String
    val subAgentLabel: String
    val failedTag: String
    val doneTag: String
    val runningTag: String
    val okTag: String
    val errorTag: String
    val exitCodeLabel: (Int) -> String
    val activeSessionTodos: (Int, Int) -> String
    // Files & Diffs
    val filesAndDiffs: String
    val hostEditorContext: String
    val noHostContextHint: String
    val sessionFileChanges: (Int) -> String
    val noFileChanges: String
    val trackedReadFiles: (Int) -> String
    val noTrackedFiles: String
    val syncHostContextTitle: String
    val activeFilePath: String
    val lineNumberLabel: String
    val openFilesLabel: String
    val sync: String
    val diffVersionsLabel: (Long, Long) -> String
    val latestFullFile: String
    val versionsCount: (Int) -> String
    // Extensions (MCP / LSP / Skills)
    val extensions: String
    val mcpTab: String
    val lspTab: String
    val skillsTab: String
    val enableDockerMcp: String
    val disableDocker: String
    val readUri: String
    val pendingMcpAuth: String
    val authorize: String
    val mcpServersCount: (Int) -> String
    val noMcpConfigured: String
    val mcpPromptsCount: (Int) -> String
    val insertIntoChat: String
    val noArgsRequired: String
    val readMcpResource: String
    val mcpServerName: String
    val resourceUri: String
    val readAction: String
    val mcpResourceContents: String
    val startLspPathLabel: String
    val stopAllLsps: String
    val noLspActive: String
    val noDiagnostics: String
    val noSkillsDiscovered: String
    val viewSkillMd: String
    val invokeSkill: String
    val skillDiscoveryErrors: String
    // Settings (Models / Providers / Config / Events)
    val modelsAndConfig: String
    val modelsTab: String
    val providersTab: String
    val configTab: String
    val eventsTab: String
    val currentAssignment: String
    val sessionModelLabel: String
    val inheritsLarge: String
    val largeModelLabel: String
    val smallModelLabel: String
    val unsetLabel: String
    val pinToSession: String
    val defaultLarge: String
    val defaultSmall: String
    val workspaceScope: String
    val globalScope: String
    val searchModelPlaceholder: String
    val noConfiguredProviders: String
    val goToProviders: String
    val selectModelTitle: (String) -> String
    val reasoningEffort: String
    val enableThinkingMode: String
    val maxTokensOptional: String
    val setProviderKeyTitle: String
    val providerIdLabel: String
    val apiKeyLabel: String
    val customBaseUrlOptional: String
    val providerTypeOptional: String
    val saveProviderSettings: String
    val refreshOAuth: String
    val importCopilotBtn: String
    val availableProvidersCount: (Int) -> String
    val statusOAuth: String
    val statusApiKeySet: String
    val statusNotConfigured: String
    val projectInitAndAgent: String
    val projectNeedsInitMsg: String
    val projectInitializedMsg: String
    val runInitPrompt: String
    val markInited: String
    val initAgent: String
    val reloadAgent: String
    val autoCompactionEnabled: String
    val hostThemeSync: String
    val syncPantera: String
    val syncEmerald: String
    val editConfigKeyTitle: String
    val configKeyLabel: String
    val configValueLabel: String
    val setKey: String
    val removeKey: String
    val resolvedWorkspaceConfig: String
    val liveSseStreamHeader: (String, Int) -> String
    val appSettings: String
    // Interactive Prompt Modals
    val permissionRequired: String
    val dangerPrefix: String
    val pathPrefix: String
    val deny: String
    val allowSession: String
    val allow: String
    val agentQuestion: String
    val yes: String
    val no: String
    val yourAnswer: String
    val optionalNote: String
    val submitAnswers: String
    val gpgPinRequired: String
    val gpgPassphraseRequired: String
    val unlock: String
    val sshPromptDefault: (String) -> String
    val passwordOrPassphrase: String
    val confirmYes: String
    val continueAction: String
    val submit: String
    // Banners / Status
    val msgProviderSaved: (String) -> String
    val msgProviderSaveFailed: (String) -> String
    val msgConnectionFailed: (String) -> String
    val msgWorkspaceOpened: String
    val msgWorkspaceClosed: String
    val msgSessionRenamed: String
    val msgAgentSwitched: (String) -> String
    val msgPermModeChanged: (String) -> String
    val msgAutoApproved: String
    val msgNoteInjected: String
    val msgCompacted: String
    val msgCompactionUndone: String
    val msgModelUpdated: (String) -> String
    // Theme & Slash commands
    val themeLabel: String
    val selectThemeTitle: String
    val syncThemeToServer: String
    val slashCommandsTitle: String
    val cmdNewDesc: String
    val cmdModelDesc: String
    val cmdCompactDesc: String
    val cmdCompactPreviewDesc: String
    val cmdRestoreDesc: String
    val cmdPlanDesc: String
    val cmdYoloDesc: String
    val cmdSysadminDesc: String
    val cmdAutoApproveDesc: String
    val cmdNoteDesc: String
    val cmdInitDesc: String
    val cmdThemeDesc: String
    val cmdMcpDesc: String
    val cmdLspDesc: String
    val cmdSkillsDesc: String
    val cmdFilesDesc: String
    val cmdClearQueueDesc: String
    val cmdCancelDesc: String
    val cmdReloadDesc: String
    val cmdSkillBadge: String
    val cmdMcpPromptBadge: String
    val cmdSystemBadge: String
    // Sidebar & Reconnect
    val collapseSidebar: String
    val expandSidebar: String
    val reconnectNow: String
    val sseDisconnectedBanner: (String) -> String
    val ssePausedBackground: String
    // Remote Directory Browser
    val parentDirectory: String
    val homeDirectory: String
    val newFolder: String
    val folderNamePlaceholder: String
    val noSubfolders: String
    val showHiddenFolders: String
    val browsePathAction: String
    val openServerCwd: String
    // Bot Coordinator Mode
    val botCoordinatorTitle: String
    val botTabChat: String
    val botTabSpaces: String
    val botTabLedger: String
    val botTabStatus: String
    val botReadyTitle: String
    val botReadyHint: String
    val botAskPlaceholder: String
    val botSteerPlaceholder: String
    val botSteeredNotice: String
    val botTurnCancelled: String
    val botCompactDone: String
    val botCompactedNotice: (Int, Int) -> String
    val botEmergencyRebuildNotice: (String) -> String
    val botContextResetNotice: String
    val botBackupCreated: String
    val botInitializedNotice: String
    val botSpaceCreated: String
    val botSpaceUpdated: String
    val botContextSaved: String
    val botContextConflict: String
    val botTaskCompleted: String
    val botLedgerAdded: String
    val botLedgerUpdated: String
    val botLedgerClosed: String
    val botMemorySaved: String
    val botWorkingLabel: String
    val botTaskReportBadge: String
    val botQuotePrefix: String
    val botSearchPlaceholder: String
    val botSearchNoHits: String
    val botAskUserTitle: String
    val botCustomAnswerLabel: String
    val botCmdCompactDesc: String
    val botCmdResetDesc: String
    val botCmdBackupDesc: String
    val botCmdSearchDesc: String
    val botCmdSpacesDesc: String
    val botCmdLedgerDesc: String
    val botCmdStatusDesc: String
    val botCmdCancelDesc: String
    val botSpacesSubtab: String
    val botTasksSubtab: String
    val botNewSpace: String
    val botEditSpace: String
    val botSpaceName: String
    val botSpaceGoal: String
    val botSpaceColor: String
    val botSpaceProjects: String
    val botSpaceContextTitle: String
    val botSpaceContextHint: String
    val botNoSpaces: String
    val botNoTasks: String
    val botFilterAll: String
    val botFilterOpen: String
    val botFilterClosed: String
    val botMarkComplete: String
    val botInspectSession: String
    val botDeliverables: String
    val botEvidence: String
    val botDoneWhen: String
    val botConclusion: String
    val botLedgerSubtab: String
    val botMemorySubtab: String
    val botAddLedger: String
    val botEditLedger: String
    val botLedgerKindLabel: String
    val botLedgerScopeLabel: String
    val botLedgerTextLabel: String
    val botLedgerReplacesLabel: String
    val botLedgerActiveFilter: String
    val botLedgerClosedFilter: String
    val botNoLedgerEntries: String
    val botCloseEntry: String
    val botCloseNoteOptional: String
    val botMemoryEnabledBadge: String
    val botMemoryDisabledBadge: String
    val botMemoryEditHint: String
    val botMemoryPlaceholder: String
    val botPreviewMode: String
    val botEditMode: String
    val botContextBudgetTitle: String
    val botPromptLayersTitle: String
    val botFeatureFlagsTitle: String
    val botMaintenanceTitle: String
    val botCompactSegment: String
    val botCompactSegmentDesc: String
    val botResetContext: String
    val botResetContextDesc: String
    val botCreateBackup: String
    val botCreateBackupDesc: String
    val botInitializeFresh: String
    val botInitializeFreshDesc: String
    val botInitializeConfirmTitle: String
    val botInitializeConfirmBody: String
    val botLastBackupLabel: String
    val botLayerSystem: String
    val botLayerMemory: String
    val botLayerHandoff: String
    val botLayerRetained: String
    val botLayerActive: String
    val botReloadLatest: String
    val botThinkingCount: (Int) -> String
    val botToolCallsCount: (Int) -> String
    val botToolInputLabel: String
    val botToolOutputLabel: String
    // Bot Inbox
    val botTabInbox: String
    val botCmdInboxDesc: String
    val botInboxNewNotice: (String, String) -> String
    val botInboxDelivered: String
    val botInboxPeerSent: String
    val botInboxFilterUnread: String
    val botInboxFilterInbound: String
    val botInboxFilterOutbound: String
    val botInboxEmpty: String
    val botInboxComposeTitle: String
    val botInboxModeLocal: String
    val botInboxModePeer: String
    val botInboxSourceLabel: String
    val botInboxSenderLabel: String
    val botInboxPeerTargetLabel: String
    val botInboxSubjectLabel: String
    val botInboxBodyLabel: String
    val botInboxPriorityLabel: String
    val botInboxWakeToggle: String
    val botInboxMarkRead: String
    val botInboxMarkUnread: String
    val botInboxMarkActioned: String
    val botInboxArchive: String
    val botInboxReplyPeer: String
    val botInboxHandledNoteLabel: String
    val botInboxThreadLabel: String
    // Embedded Web Auth (Native Crush Server Token)
    val embeddedAuthTitle: String
    val embeddedAuthDesc: String
    val embeddedApiKeyLabel: String
    val embeddedApiKeyPlaceholder: String
    val embeddedRememberKey: String
    val embeddedUnlockAction: String
    val embeddedAuthInvalidKey: String
    val embeddedAuthExpired: String
    val embeddedProbingServer: String
    val embeddedSignOut: String
    val embeddedCurrentHostLabel: String
    val apiKeyOptionalLabel: String
    val apiKeyBadge: String
    // Bot Inbox PGP Security
    val botPgpSettingsTitle: String
    val botPgpOwnKeySection: String
    val botPgpOwnKeyHint: String
    val botPgpGenerateKey: String
    val botPgpRotateKey: String
    val botPgpDeleteKey: String
    val botPgpCopyPublicKey: String
    val botPgpPublicKeyCopied: String
    val botPgpNoOwnKey: String
    val botPgpKeyNameLabel: String
    val botPgpKeyEmailLabel: String
    val botPgpTrustedSection: String
    val botPgpTrustedHint: String
    val botPgpAddTrusted: String
    val botPgpTrustedLabelInput: String
    val botPgpTrustedArmorInput: String
    val botPgpNoTrustedKeys: String
    val botPgpKeyGenerated: String
    val botPgpKeyDeleted: String
    val botPgpTrustedAdded: String
    val botPgpTrustedRemoved: String
    val botPgpBadgeTrusted: String
    val botPgpBadgeUnsigned: String
    val botPgpBadgeUntrusted: String
    val botPgpBadgeInvalid: String
    val botPgpBadgeSignedOut: String
    val botInboxFilterSuspicious: String
    // Bot Sidebar Delegated Sessions
    val botNoDelegatedSessions: String
    val botUngroupedSpace: String
    val botFilterDelegatedPlaceholder: String
}

object EnStrings : AppStrings {
    override val cancel = "Cancel"
    override val save = "Save"
    override val close = "Close"
    override val delete = "Delete"
    override val create = "Create"
    override val apply = "Apply"
    override val refresh = "Refresh"
    override val retry = "Retry"
    override val edit = "Edit"
    override val rename = "Rename"
    override val clear = "Clear"
    override val start = "Start"
    override val stop = "Stop"
    override val send = "Send"
    override val copyCode = "Copy"
    override val disconnect = "Disconnect"
    override val connect = "Connect"
    override val connecting = "Connecting..."
    override val language = "Language"
    override val apiClientBadge = "1.0 API"
    override val connectSubtitle = "HTTP / HTTPS client for Crush 1.0.0 Server"
    override val quickConnect = "Quick Connect"
    override val serverUrlLabel = "Server URL (http:// or https://)"
    override val serverUrlPlaceholder = "http://192.168.1.10:8080"
    override val savedServers = "Saved Servers"
    override val newProfile = "New Profile"
    override val editProfile = "Edit Server Profile"
    override val displayName = "Display Name"
    override val baseUrlLabel = "Base URL (HTTP / HTTPS)"
    override val proxyHeaderName = "Optional Proxy Header Name"
    override val proxyHeaderValue = "Optional Proxy Header Value"
    override val proxyHeaderPlaceholder = "Bearer <token> or Basic <b64>"
    override val trustSelfSignedTls = "Trust Self-Signed TLS"
    override val trustSelfSignedTlsDesc = "Allow self-signed HTTPS certs on private networks"
    override val authHeaderBadge = "Auth Header"
    override val selfSignedBadge = "Self-signed TLS"
    override val recentPathsCount: (Int) -> String = { "$it recent" }
    override val serverStartupHintTitle = "Starting Crush 1.0.0 Server"
    override val serverStartupHintBody = "crush server --host http://0.0.0.0:8080\nUse LAN/Tailscale IP (or 10.0.2.2 in emulator). For HTTPS/auth, put Caddy/Nginx/Tailscale Serve in front."
    override val workspacesAndSessions = "Workspaces & Sessions"
    override val openWorkspace = "Open Workspace"
    override val newWorkspace = "+ Workspace"
    override val openWorkspaceTitle = "Open / Create Workspace"
    override val serverDirPath = "Server Directory Path"
    override val serverDirPlaceholder = "/home/user/project or C:\\Users\\dev\\repo"
    override val permissionModeLabel = "Mode"
    override val advancedOptions = "Advanced"
    override val hideAdvanced = "Hide Advanced"
    override val customDataDir = "Custom Data Dir (optional)"
    override val enableWorkspaceDebug = "Workspace Debug Logging"
    override val shutdownIdle = "Shutdown Idle"
    override val apiDocs = "API Docs"
    override val filterSessionsPlaceholder = "Search..."
    override val noWorkspacesHint = "No open workspaces"
    override val noSessionsInWorkspace = "No sessions"
    override val newSession = "New Session"
    override val newSessionTitle = "New Session"
    override val sessionTitleOptional = "Title (optional)"
    override val renameSessionTitle = "Rename Session"
    override val untitledSession = "Untitled Session"
    override val subSessionOf: (String) -> String = { "Sub-session of $it" }
    override val selectSessionHint = "Select a session"
    override val selectSessionSubhint = "Choose a workspace and session from the left sidebar, or create a new one."
    override val busyTag = "BUSY"
    override val msgsUnit = "msgs"
    override val clientsUnit = "clients"
    override val closeWorkspace = "Close Workspace"
    override val tabChat = "Chat"
    override val tabFiles = "Files"
    override val tabTools = "Tools"
    override val tabConfig = "Config"
    override val readyToCrush = "Ready to Crush"
    override val readyToCrushHint = "Send a prompt below, or toggle ! Shell Mode to execute server commands."
    override val configureProviderModel = "Configure Provider & Model"
    override val selectModel = "Select Model"
    override val agentCoder = "CODER"
    override val agentPlan = "PLAN"
    override val permPrefix = "PERM"
    override val todosLabel = "TODOS"
    override val jobsLabel = "JOBS"
    override val autoApproveSession = "Auto-Approve Session"
    override val addSessionNote = "Add Session Note"
    override val compactContext = "Compact Context..."
    override val undoCompaction = "Undo Compaction"
    override val reloadAgentConfig = "Reload Agent Config"
    override val shellModePlaceholder = "! Shell command..."
    override val queueFollowUpPlaceholder = "Queue follow-up..."
    override val askCrushPlaceholder = "Message Crush..."
    override val runningShell = "Running shell command..."
    override val crushWorking = "Crush is working..."
    override val queuedPrefix: (Int) -> String = { "Queued ($it):" }
    override val compactionPreviewTitle: (Int, Int, Long) -> String = { r, k, t -> "Compaction Preview (replace $r, keep $k, ~${t} tok)" }
    override val acceptCompaction = "Accept"
    override val discard = "Discard"
    override val compactDialogTitle = "Compact Session Context"
    override val compactDialogDesc = "Summarize older messages to free up context tokens."
    override val compactInstructionsLabel = "Optional focus instructions"
    override val preview = "Preview"
    override val compactNow = "Compact"
    override val sessionNoteLabel = "Context note for next turn"
    override val injectNote = "Inject Note"
    override val thinkingLabel = "Thinking"
    override val thoughtForSeconds: (Long) -> String = { "Thought for ${it}s" }
    override val compactedSummary = "SUMMARY"
    override val subAgentLabel = "Sub-Agent"
    override val failedTag = "FAILED"
    override val doneTag = "DONE"
    override val runningTag = "RUNNING"
    override val okTag = "OK"
    override val errorTag = "ERROR"
    override val exitCodeLabel: (Int) -> String = { "exit $it" }
    override val activeSessionTodos: (Int, Int) -> String = { d, t -> "Todos ($d/$t)" }
    override val filesAndDiffs = "Files & Diffs"
    override val hostEditorContext = "Host Editor Context"
    override val noHostContextHint = "Not set"
    override val sessionFileChanges: (Int) -> String = { "Modified Files ($it)" }
    override val noFileChanges = "None"
    override val trackedReadFiles: (Int) -> String = { "Tracked Read Files ($it)" }
    override val noTrackedFiles = "None"
    override val syncHostContextTitle = "Sync Host Editor Context"
    override val activeFilePath = "Active File Path"
    override val lineNumberLabel = "Line Number (1-based)"
    override val openFilesLabel = "Open Files (one per line)"
    override val sync = "Sync"
    override val diffVersionsLabel: (Long, Long) -> String = { a, b -> "Diff v$a → v$b" }
    override val latestFullFile = "Full File"
    override val versionsCount: (Int) -> String = { "$it versions" }
    override val extensions = "Extensions"
    override val mcpTab = "MCP"
    override val lspTab = "LSP"
    override val skillsTab = "Skills"
    override val enableDockerMcp = "Enable Docker"
    override val disableDocker = "Disable Docker"
    override val readUri = "Read URI"
    override val pendingMcpAuth = "Pending MCP Auth"
    override val authorize = "Authorize"
    override val mcpServersCount: (Int) -> String = { "MCP Servers ($it)" }
    override val noMcpConfigured = "None"
    override val mcpPromptsCount: (Int) -> String = { "MCP Prompts ($it)" }
    override val insertIntoChat = "Insert to Chat"
    override val noArgsRequired = "No arguments required."
    override val readMcpResource = "Read MCP Resource"
    override val mcpServerName = "MCP Server Name"
    override val resourceUri = "Resource URI"
    override val readAction = "Read"
    override val mcpResourceContents = "MCP Resource Contents"
    override val startLspPathLabel = "Start LSP for file path"
    override val stopAllLsps = "Stop All LSPs"
    override val noLspActive = "None"
    override val noDiagnostics = "No diagnostics"
    override val noSkillsDiscovered = "None"
    override val viewSkillMd = "SKILL.md"
    override val invokeSkill = "Invoke"
    override val skillDiscoveryErrors = "Skill Discovery Errors"
    override val modelsAndConfig = "Models & Config"
    override val modelsTab = "Models"
    override val providersTab = "Providers"
    override val configTab = "Config"
    override val eventsTab = "Events"
    override val currentAssignment = "Current Model"
    override val sessionModelLabel = "Session"
    override val inheritsLarge = "(inherits large)"
    override val largeModelLabel = "Large"
    override val smallModelLabel = "Small"
    override val unsetLabel = "unset"
    override val pinToSession = "Session"
    override val defaultLarge = "Default Large"
    override val defaultSmall = "Default Small"
    override val workspaceScope = "Workspace"
    override val globalScope = "Global"
    override val searchModelPlaceholder = "Filter models..."
    override val noConfiguredProviders = "No providers with API key configured"
    override val goToProviders = "Configure Providers"
    override val selectModelTitle: (String) -> String = { "Select $it" }
    override val reasoningEffort = "Reasoning Effort"
    override val enableThinkingMode = "Enable Thinking Mode"
    override val maxTokensOptional = "Max Tokens (optional)"
    override val setProviderKeyTitle = "Provider Credentials & Endpoint"
    override val providerIdLabel = "Provider ID (e.g. anthropic, openai, gemini)"
    override val apiKeyLabel = "API Key or \$ENV_VAR"
    override val customBaseUrlOptional = "Custom Base URL (optional)"
    override val providerTypeOptional = "API Type (optional: openai, anthropic, openai-compat)"
    override val saveProviderSettings = "Save Provider"
    override val refreshOAuth = "Refresh OAuth"
    override val importCopilotBtn = "Import GitHub Copilot Token"
    override val availableProvidersCount: (Int) -> String = { "Providers ($it)" }
    override val statusOAuth = "OAuth"
    override val statusApiKeySet = "API Key Set"
    override val statusNotConfigured = "Not configured"
    override val projectInitAndAgent = "Project & Agent"
    override val projectNeedsInitMsg = "Not initialized"
    override val projectInitializedMsg = "Initialized"
    override val runInitPrompt = "Run Init Prompt"
    override val markInited = "Mark Inited"
    override val initAgent = "Init Agent"
    override val reloadAgent = "Reload Agent"
    override val autoCompactionEnabled = "Auto-Compaction"
    override val hostThemeSync = "Host Theme Sync"
    override val syncPantera = "Pantera"
    override val syncEmerald = "Emerald"
    override val editConfigKeyTitle = "Config Key Editor"
    override val configKeyLabel = "Key (e.g. options.debug)"
    override val configValueLabel = "JSON Value (true, 120, \"AGENTS.md\")"
    override val setKey = "Set Key"
    override val removeKey = "Remove"
    override val resolvedWorkspaceConfig = "Workspace Config JSON"
    override val liveSseStreamHeader: (String, Int) -> String = { st, n -> "SSE ($st) · $n events" }
    override val appSettings = "App Settings"
    override val permissionRequired = "Permission Required"
    override val dangerPrefix = "DANGER"
    override val pathPrefix = "Path"
    override val deny = "Deny"
    override val allowSession = "Session"
    override val allow = "Allow"
    override val agentQuestion = "Agent Question"
    override val yes = "Yes"
    override val no = "No"
    override val yourAnswer = "Your answer"
    override val optionalNote = "Optional note"
    override val submitAnswers = "Submit Answers"
    override val gpgPinRequired = "GPG PIN Required"
    override val gpgPassphraseRequired = "GPG Passphrase Required"
    override val unlock = "Unlock"
    override val sshPromptDefault: (String) -> String = { "SSH Prompt ($it)" }
    override val passwordOrPassphrase = "Password / Passphrase"
    override val confirmYes = "Confirm (Yes)"
    override val continueAction = "Continue"
    override val submit = "Submit"
    override val msgProviderSaved: (String) -> String = { "Provider '$it' saved" }
    override val msgProviderSaveFailed: (String) -> String = { "Save provider failed: $it" }
    override val msgConnectionFailed: (String) -> String = { "Connection failed: $it" }
    override val msgWorkspaceOpened = "Workspace opened"
    override val msgWorkspaceClosed = "Workspace closed"
    override val msgSessionRenamed = "Session renamed"
    override val msgAgentSwitched: (String) -> String = { "Switched agent to $it" }
    override val msgPermModeChanged: (String) -> String = { "Permission mode: $it" }
    override val msgAutoApproved = "Auto-approve enabled for this session"
    override val msgNoteInjected = "Session note injected for next turn"
    override val msgCompacted = "Session compacted"
    override val msgCompactionUndone = "Undid latest compaction"
    override val msgModelUpdated: (String) -> String = { "Model updated: $it" }
    override val themeLabel = "Theme"
    override val selectThemeTitle = "Select Theme"
    override val syncThemeToServer = "Sync to Server"
    override val slashCommandsTitle = "Commands"
    override val cmdNewDesc = "Create a new session"
    override val cmdModelDesc = "Switch active model"
    override val cmdCompactDesc = "Compact & summarize session context"
    override val cmdCompactPreviewDesc = "Preview context compaction before applying"
    override val cmdRestoreDesc = "Undo / restore latest compaction checkpoint"
    override val cmdPlanDesc = "Toggle Coder / Plan agent mode"
    override val cmdYoloDesc = "Toggle YOLO permission mode"
    override val cmdSysadminDesc = "Toggle Sysadmin permission mode"
    override val cmdAutoApproveDesc = "Auto-approve tool calls in this session"
    override val cmdNoteDesc = "Inject a context note for the next turn"
    override val cmdInitDesc = "Run project initialization prompt (AGENTS.md)"
    override val cmdThemeDesc = "Switch color theme"
    override val cmdMcpDesc = "Open MCP servers & prompts"
    override val cmdLspDesc = "Open LSP servers & diagnostics"
    override val cmdSkillsDesc = "Browse & toggle skills"
    override val cmdFilesDesc = "View modified files & diffs"
    override val cmdClearQueueDesc = "Clear queued follow-up prompts"
    override val cmdCancelDesc = "Cancel active agent run"
    override val cmdReloadDesc = "Reload agent from server config"
    override val cmdSkillBadge = "SKILL"
    override val cmdMcpPromptBadge = "MCP"
    override val cmdSystemBadge = "SYS"
    override val collapseSidebar = "Collapse sidebar"
    override val expandSidebar = "Expand sidebar"
    override val reconnectNow = "Reconnect"
    override val sseDisconnectedBanner: (String) -> String = { "Live stream disconnected: $it" }
    override val ssePausedBackground = "Paused in background"
    override val parentDirectory = "Parent directory"
    override val homeDirectory = "Home directory"
    override val newFolder = "New Folder"
    override val folderNamePlaceholder = "Folder name..."
    override val noSubfolders = "No subfolders"
    override val showHiddenFolders = "Hidden folders"
    override val browsePathAction = "Browse"
    override val openServerCwd = "Open server directory (.)"
    // Bot Coordinator Mode
    override val botCoordinatorTitle = "Bot Coordinator"
    override val botTabChat = "Bot"
    override val botTabSpaces = "Spaces"
    override val botTabLedger = "Ledger"
    override val botTabStatus = "Status"
    override val botReadyTitle = "Bot Coordinator Ready"
    override val botReadyHint = "Delegate tasks across projects, organize worklines in Spaces, and track cross-turn constraints."
    override val botAskPlaceholder = "Message Bot Coordinator... (/ for commands)"
    override val botSteerPlaceholder = "Steer active turn..."
    override val botSteeredNotice = "Message injected as mid-turn steer"
    override val botTurnCancelled = "Bot turn cancelled"
    override val botCompactDone = "Segment compacted"
    override val botCompactedNotice: (Int, Int) -> String = { before, after -> "Compacted: ${before / 1000}k → ${after / 1000}k tok" }
    override val botEmergencyRebuildNotice: (String) -> String = { "Emergency segment rebuild ($it)" }
    override val botContextResetNotice = "Context reset (history preserved for search)"
    override val botBackupCreated = "Online backup snapshot created"
    override val botInitializedNotice = "Bot backed up and initialized fresh"
    override val botSpaceCreated = "Task space created"
    override val botSpaceUpdated = "Task space updated"
    override val botContextSaved = "context.md saved (will sync next turn)"
    override val botContextConflict = "Revision conflict: context.md changed on server. Reload first."
    override val botTaskCompleted = "Task marked completed"
    override val botLedgerAdded = "Ledger entry added"
    override val botLedgerUpdated = "Ledger entry updated"
    override val botLedgerClosed = "Ledger entry closed"
    override val botMemorySaved = "MEMORY.md saved"
    override val botWorkingLabel = "Bot coordinating"
    override val botTaskReportBadge = "TASK REPORT"
    override val botQuotePrefix = "Re: "
    override val botSearchPlaceholder = "Search full Bot history (supports OR)..."
    override val botSearchNoHits = "No matching messages found"
    override val botAskUserTitle = "Bot Coordinator Question"
    override val botCustomAnswerLabel = "Your response"
    override val botCmdCompactDesc = "Run synchronous segment compaction now"
    override val botCmdResetDesc = "Zero-LLM context reset (preserves searchable history)"
    override val botCmdBackupDesc = "Create an online backup snapshot"
    override val botCmdSearchDesc = "Search archived and active Bot messages"
    override val botCmdSpacesDesc = "Open task spaces & delegated tasks"
    override val botCmdLedgerDesc = "Open working-state ledger & MEMORY.md"
    override val botCmdStatusDesc = "Inspect context budget layers & maintenance"
    override val botCmdCancelDesc = "Cancel active Bot coordinator turn"
    override val botSpacesSubtab = "Spaces"
    override val botTasksSubtab = "Tasks"
    override val botNewSpace = "New Space"
    override val botEditSpace = "Edit Space"
    override val botSpaceName = "Space Name"
    override val botSpaceGoal = "Goal"
    override val botSpaceColor = "Color tag (optional)"
    override val botSpaceProjects = "Project paths (one per line)"
    override val botSpaceContextTitle = "context.md Brief"
    override val botSpaceContextHint = "Edits trigger a delta notice on the Bot's next turn."
    override val botNoSpaces = "No task spaces yet"
    override val botNoTasks = "No delegated tasks"
    override val botFilterAll = "All"
    override val botFilterOpen = "Open"
    override val botFilterClosed = "Closed"
    override val botMarkComplete = "Mark Complete"
    override val botInspectSession = "Open Session"
    override val botDeliverables = "Deliverables"
    override val botEvidence = "Evidence"
    override val botDoneWhen = "Done When"
    override val botConclusion = "Conclusion"
    override val botLedgerSubtab = "Ledger"
    override val botMemorySubtab = "MEMORY.md"
    override val botAddLedger = "Add Entry"
    override val botEditLedger = "Edit Entry"
    override val botLedgerKindLabel = "Kind"
    override val botLedgerScopeLabel = "Scope"
    override val botLedgerTextLabel = "Content"
    override val botLedgerReplacesLabel = "Replaces (for corrections)"
    override val botLedgerActiveFilter = "Active"
    override val botLedgerClosedFilter = "Closed"
    override val botNoLedgerEntries = "No working-state ledger entries"
    override val botCloseEntry = "Close Entry"
    override val botCloseNoteOptional = "Resolution note (optional)"
    override val botMemoryEnabledBadge = "ENABLED"
    override val botMemoryDisabledBadge = "DISABLED"
    override val botMemoryEditHint = "Saving refreshes the frozen prompt prefix on the next turn."
    override val botMemoryPlaceholder = "Long-term preferences and facts in Markdown..."
    override val botPreviewMode = "Preview"
    override val botEditMode = "Edit"
    override val botContextBudgetTitle = "Context Budget"
    override val botPromptLayersTitle = "Prompt Layers"
    override val botFeatureFlagsTitle = "Coordinator Flags"
    override val botMaintenanceTitle = "Context & Backup"
    override val botCompactSegment = "Compact Segment"
    override val botCompactSegmentDesc = "Summarize active segment into a handoff header now"
    override val botResetContext = "Reset Context (/new-bot)"
    override val botResetContextDesc = "Zero-LLM fresh segment; full history remains searchable"
    override val botCreateBackup = "Online Backup"
    override val botCreateBackupDesc = "Snapshot SQLite, spaces/, and memory/ to backups/"
    override val botInitializeFresh = "Initialize Fresh Bot"
    override val botInitializeFreshDesc = "Back up everything, then start a brand-new main conversation"
    override val botInitializeConfirmTitle = "Initialize Fresh Bot?"
    override val botInitializeConfirmBody = "This will create a backup first, then clear schedules and working-state ledger and start a new main conversation."
    override val botLastBackupLabel = "Latest Backup"
    override val botLayerSystem = "System"
    override val botLayerMemory = "Memory"
    override val botLayerHandoff = "Handoff"
    override val botLayerRetained = "Retained"
    override val botLayerActive = "Active"
    override val botReloadLatest = "Reload Latest"
    override val botThinkingCount: (Int) -> String = { if (it <= 1) "Thinking" else "Thinking ($it)" }
    override val botToolCallsCount: (Int) -> String = { if (it == 1) "1 tool call" else "$it tool calls" }
    override val botToolInputLabel = "Input"
    override val botToolOutputLabel = "Output"
    // Bot Inbox
    override val botTabInbox = "Inbox"
    override val botCmdInboxDesc = "Open Bot inbox & peer mail"
    override val botInboxNewNotice: (String, String) -> String = { from, title -> "New inbox from $from: $title" }
    override val botInboxDelivered = "Delivered to Bot inbox"
    override val botInboxPeerSent = "Sent to peer Bot"
    override val botInboxFilterUnread = "Unread"
    override val botInboxFilterInbound = "Received"
    override val botInboxFilterOutbound = "Sent"
    override val botInboxEmpty = "No inbox messages yet"
    override val botInboxComposeTitle = "Compose Inbox Mail"
    override val botInboxModeLocal = "Deliver Local"
    override val botInboxModePeer = "Send to Peer Bot"
    override val botInboxSourceLabel = "Source (e.g. inmail, webhook, human)"
    override val botInboxSenderLabel = "Sender"
    override val botInboxPeerTargetLabel = "Peer Bot name or URL (http://...)"
    override val botInboxSubjectLabel = "Subject"
    override val botInboxBodyLabel = "Message body (Markdown)"
    override val botInboxPriorityLabel = "Priority"
    override val botInboxWakeToggle = "Wake Bot automatically"
    override val botInboxMarkRead = "Mark Read"
    override val botInboxMarkUnread = "Mark Unread"
    override val botInboxMarkActioned = "Actioned"
    override val botInboxArchive = "Archive"
    override val botInboxReplyPeer = "Reply Bot"
    override val botInboxHandledNoteLabel = "Handled note"
    override val botInboxThreadLabel = "Thread"
    // Embedded Web Auth
    override val embeddedAuthTitle = "Server Authentication"
    override val embeddedAuthDesc = "This Crush server requires the API key configured via CRUSH_SERVER_AUTH_TOKEN."
    override val embeddedApiKeyLabel = "API Key (CRUSH_SERVER_AUTH_TOKEN)"
    override val embeddedApiKeyPlaceholder = "Enter server token..."
    override val embeddedRememberKey = "Remember API key in this browser"
    override val embeddedUnlockAction = "Authenticate"
    override val embeddedAuthInvalidKey = "Invalid API key. Check CRUSH_SERVER_AUTH_TOKEN on the server."
    override val embeddedAuthExpired = "Authentication required or expired. Please enter the server API key."
    override val embeddedProbingServer = "Connecting to Crush server..."
    override val embeddedSignOut = "Sign Out / Switch API Key"
    override val embeddedCurrentHostLabel = "Current Server"
    override val apiKeyOptionalLabel = "Crush API Key (optional, CRUSH_SERVER_AUTH_TOKEN)"
    override val apiKeyBadge = "API Key"
    // Bot Inbox PGP Security
    override val botPgpSettingsTitle = "Inbox PGP Security"
    override val botPgpOwnKeySection = "Bot Own PGP Keypair"
    override val botPgpOwnKeyHint = "Outbound Bot-to-Bot mail is signed automatically. Private keys stay on disk and never enter the agent context."
    override val botPgpGenerateKey = "Generate PGP Key"
    override val botPgpRotateKey = "Rotate Key"
    override val botPgpDeleteKey = "Delete Key"
    override val botPgpCopyPublicKey = "Copy Public Key"
    override val botPgpPublicKeyCopied = "PGP public key copied"
    override val botPgpNoOwnKey = "No PGP keypair generated for this Bot yet."
    override val botPgpKeyNameLabel = "Key Name (optional)"
    override val botPgpKeyEmailLabel = "Email (optional)"
    override val botPgpTrustedSection = "Trusted PGP Public Keys"
    override val botPgpTrustedHint = "Inbound mail with a valid signature from an enabled key is received normally; unsigned or untrusted mail is marked suspicious."
    override val botPgpAddTrusted = "Add Trusted Key"
    override val botPgpTrustedLabelInput = "Label (e.g. Peer Bot B, Ops Gateway)"
    override val botPgpTrustedArmorInput = "ASCII-armored PGP Public Key (-----BEGIN PGP PUBLIC KEY BLOCK-----)"
    override val botPgpNoTrustedKeys = "No trusted PGP keys configured. All unsigned inbound mail will be marked suspicious."
    override val botPgpKeyGenerated = "Bot PGP keypair generated"
    override val botPgpKeyDeleted = "Bot PGP keypair deleted"
    override val botPgpTrustedAdded = "Trusted PGP key added"
    override val botPgpTrustedRemoved = "Trusted PGP key removed"
    override val botPgpBadgeTrusted = "Verified"
    override val botPgpBadgeUnsigned = "Suspicious (Unsigned)"
    override val botPgpBadgeUntrusted = "Suspicious (Untrusted)"
    override val botPgpBadgeInvalid = "Suspicious (Invalid Sig)"
    override val botPgpBadgeSignedOut = "Signed"
    override val botInboxFilterSuspicious = "Suspicious"
    // Bot Sidebar Delegated Sessions
    override val botNoDelegatedSessions = "No delegated task sessions yet"
    override val botUngroupedSpace = "Ungrouped"
    override val botFilterDelegatedPlaceholder = "Filter delegated sessions..."
}

object ZhCnStrings : AppStrings {
    override val cancel = "取消"
    override val save = "保存"
    override val close = "关闭"
    override val delete = "删除"
    override val create = "创建"
    override val apply = "应用"
    override val refresh = "刷新"
    override val retry = "重试"
    override val edit = "编辑"
    override val rename = "重命名"
    override val clear = "清空"
    override val start = "启动"
    override val stop = "停止"
    override val send = "发送"
    override val copyCode = "复制"
    override val disconnect = "断开连接"
    override val connect = "连接"
    override val connecting = "连接中..."
    override val language = "界面语言"
    override val apiClientBadge = "1.0 API"
    override val connectSubtitle = "Crush 1.0.0 Server HTTP / HTTPS 客户端"
    override val quickConnect = "快速连接"
    override val serverUrlLabel = "服务器地址（http:// 或 https://）"
    override val serverUrlPlaceholder = "http://192.168.1.10:8080"
    override val savedServers = "已保存服务器"
    override val newProfile = "新建配置"
    override val editProfile = "编辑服务器配置"
    override val displayName = "名称"
    override val baseUrlLabel = "服务器 URL（HTTP / HTTPS）"
    override val proxyHeaderName = "反代认证 Header 名称（可选）"
    override val proxyHeaderValue = "反代认证 Header 值（可选）"
    override val proxyHeaderPlaceholder = "Bearer <token> 或 Basic <b64>"
    override val trustSelfSignedTls = "信任自签名 HTTPS 证书"
    override val trustSelfSignedTlsDesc = "允许私有网络中的自签名 TLS 证书"
    override val authHeaderBadge = "自定义认证头"
    override val selfSignedBadge = "自签名 TLS"
    override val recentPathsCount: (Int) -> String = { "${it}个最近路径" }
    override val serverStartupHintTitle = "如何启动 Crush 1.0.0 Server"
    override val serverStartupHintBody = "crush server --host http://0.0.0.0:8080\n请使用局域网或 Tailscale IP 连接（模拟器填 10.0.2.2）。如需 HTTPS/鉴权，可在前端配置 Caddy/Nginx/Tailscale Serve。"
    override val workspacesAndSessions = "工作区与会话"
    override val openWorkspace = "打开工作区"
    override val newWorkspace = "+ 工作区"
    override val openWorkspaceTitle = "打开 / 创建工作区"
    override val serverDirPath = "服务器目录路径"
    override val serverDirPlaceholder = "/home/user/project 或 C:\\Users\\dev\\repo"
    override val permissionModeLabel = "权限模式"
    override val advancedOptions = "高级选项"
    override val hideAdvanced = "收起高级选项"
    override val customDataDir = "自定义数据目录（可选）"
    override val enableWorkspaceDebug = "开启工作区调试日志"
    override val shutdownIdle = "空闲关停"
    override val apiDocs = "API 文档"
    override val filterSessionsPlaceholder = "搜索..."
    override val noWorkspacesHint = "暂无已打开的工作区"
    override val noSessionsInWorkspace = "暂无会话"
    override val newSession = "新建会话"
    override val newSessionTitle = "新建会话"
    override val sessionTitleOptional = "标题（可选）"
    override val renameSessionTitle = "重命名会话"
    override val untitledSession = "未命名会话"
    override val subSessionOf: (String) -> String = { "子会话 · $it" }
    override val selectSessionHint = "选择一个会话"
    override val selectSessionSubhint = "从左侧可折叠工作区列表中点击会话，或直接新建会话开始对话。"
    override val busyTag = "运行中"
    override val msgsUnit = "条消息"
    override val clientsUnit = "客户端"
    override val closeWorkspace = "关闭工作区"
    override val tabChat = "对话"
    override val tabFiles = "文件"
    override val tabTools = "扩展"
    override val tabConfig = "设置"
    override val readyToCrush = "准备就绪"
    override val readyToCrushHint = "在下方输入提示词开始编程，或切换 ! Shell 模式在服务端直接执行命令。"
    override val configureProviderModel = "配置模型与 Provider"
    override val selectModel = "选择模型"
    override val agentCoder = "编程"
    override val agentPlan = "规划"
    override val permPrefix = "权限"
    override val todosLabel = "任务"
    override val jobsLabel = "后台"
    override val autoApproveSession = "本会话自动批准权限"
    override val addSessionNote = "添加会话备注 (Note)"
    override val compactContext = "压缩上下文..."
    override val undoCompaction = "撤销上次压缩"
    override val reloadAgentConfig = "重载 Agent 配置"
    override val shellModePlaceholder = "! 执行 Shell 命令..."
    override val queueFollowUpPlaceholder = "排队发送后续消息..."
    override val askCrushPlaceholder = "输入消息或 / 命令..."
    override val runningShell = "正在执行 Shell 命令..."
    override val crushWorking = "Crush 正在处理..."
    override val queuedPrefix: (Int) -> String = { "待发队列 ($it):" }
    override val compactionPreviewTitle: (Int, Int, Long) -> String = { r, k, t -> "压缩预览（替换 $r 条，保留 $k 条，约 ${t} tok）" }
    override val acceptCompaction = "确认压缩"
    override val discard = "放弃"
    override val compactDialogTitle = "压缩会话上下文"
    override val compactDialogDesc = "将早期历史对话总结压缩，释放上下文窗口。"
    override val compactInstructionsLabel = "保留重点说明（可选）"
    override val preview = "预览"
    override val compactNow = "立即压缩"
    override val sessionNoteLabel = "注入下一轮对话的上下文备注"
    override val injectNote = "注入备注"
    override val thinkingLabel = "思考过程"
    override val thoughtForSeconds: (Long) -> String = { "已思考 ${it}秒" }
    override val compactedSummary = "上下文摘要"
    override val subAgentLabel = "子代理"
    override val failedTag = "失败"
    override val doneTag = "完成"
    override val runningTag = "运行中"
    override val okTag = "完成"
    override val errorTag = "错误"
    override val exitCodeLabel: (Int) -> String = { "退出码 $it" }
    override val activeSessionTodos: (Int, Int) -> String = { d, t -> "当前任务清单 ($d/$t)" }
    override val filesAndDiffs = "文件与 Diff"
    override val hostEditorContext = "宿主编辑器上下文"
    override val noHostContextHint = "未设置"
    override val sessionFileChanges: (Int) -> String = { "会话文件变更 ($it)" }
    override val noFileChanges = "暂无"
    override val trackedReadFiles: (Int) -> String = { "已追踪读取文件 ($it)" }
    override val noTrackedFiles = "暂无"
    override val syncHostContextTitle = "同步宿主编辑器上下文"
    override val activeFilePath = "当前活动文件路径"
    override val lineNumberLabel = "光标行号（从 1 开始）"
    override val openFilesLabel = "已打开文件列表（每行一个）"
    override val sync = "同步"
    override val diffVersionsLabel: (Long, Long) -> String = { a, b -> "Diff v$a → v$b" }
    override val latestFullFile = "完整文件"
    override val versionsCount: (Int) -> String = { "${it}个版本" }
    override val extensions = "扩展与工具"
    override val mcpTab = "MCP"
    override val lspTab = "LSP"
    override val skillsTab = "技能"
    override val enableDockerMcp = "启用 Docker"
    override val disableDocker = "停用 Docker"
    override val readUri = "读取 URI"
    override val pendingMcpAuth = "待授权 MCP"
    override val authorize = "去授权"
    override val mcpServersCount: (Int) -> String = { "MCP 服务 ($it)" }
    override val noMcpConfigured = "暂无"
    override val mcpPromptsCount: (Int) -> String = { "MCP 提示词 ($it)" }
    override val insertIntoChat = "插入对话"
    override val noArgsRequired = "无需参数。"
    override val readMcpResource = "读取 MCP 资源"
    override val mcpServerName = "MCP 服务名称"
    override val resourceUri = "资源 URI"
    override val readAction = "读取"
    override val mcpResourceContents = "MCP 资源内容"
    override val startLspPathLabel = "按文件路径启动 LSP"
    override val stopAllLsps = "停止全部 LSP"
    override val noLspActive = "暂无"
    override val noDiagnostics = "无诊断信息"
    override val noSkillsDiscovered = "暂无"
    override val viewSkillMd = "查看 SKILL.md"
    override val invokeSkill = "调用"
    override val skillDiscoveryErrors = "Skill 加载错误"
    override val modelsAndConfig = "模型与配置"
    override val modelsTab = "模型"
    override val providersTab = "Provider"
    override val configTab = "配置"
    override val eventsTab = "事件"
    override val currentAssignment = "当前模型分配"
    override val sessionModelLabel = "当前会话"
    override val inheritsLarge = "（继承大槽位模型）"
    override val largeModelLabel = "大槽位 (Large)"
    override val smallModelLabel = "小槽位 (Small)"
    override val unsetLabel = "未设置"
    override val pinToSession = "仅当前会话"
    override val defaultLarge = "默认 Large"
    override val defaultSmall = "默认 Small"
    override val workspaceScope = "当前工作区"
    override val globalScope = "全局配置"
    override val searchModelPlaceholder = "筛选模型..."
    override val noConfiguredProviders = "暂无已配置 Key 的 Provider"
    override val goToProviders = "前往配置 Provider"
    override val selectModelTitle: (String) -> String = { "配置 $it" }
    override val reasoningEffort = "推理强度 (Effort)"
    override val enableThinkingMode = "开启深度思考 (Thinking)"
    override val maxTokensOptional = "最大输出 Token（可选）"
    override val setProviderKeyTitle = "Provider 凭据与端点配置"
    override val providerIdLabel = "Provider ID（如 anthropic, openai, gemini）"
    override val apiKeyLabel = "API Key 或 \$环境变量"
    override val customBaseUrlOptional = "自定义 Base URL（可选）"
    override val providerTypeOptional = "接口类型（可选：openai / anthropic / openai-compat）"
    override val saveProviderSettings = "保存 Provider 设置"
    override val refreshOAuth = "刷新 OAuth"
    override val importCopilotBtn = "导入服务器 GitHub Copilot 凭据"
    override val availableProvidersCount: (Int) -> String = { "可用 Provider ($it)" }
    override val statusOAuth = "已 OAuth 登录"
    override val statusApiKeySet = "已配置 Key"
    override val statusNotConfigured = "未配置"
    override val projectInitAndAgent = "项目初始化与 Agent"
    override val projectNeedsInitMsg = "未初始化"
    override val projectInitializedMsg = "已初始化"
    override val runInitPrompt = "执行初始化提示词"
    override val markInited = "标记已初始化"
    override val initAgent = "初始化 Agent"
    override val reloadAgent = "重载 Agent"
    override val autoCompactionEnabled = "自动压缩上下文"
    override val hostThemeSync = "同步宿主主题"
    override val syncPantera = "Pantera 暗紫"
    override val syncEmerald = "翡翠青绿"
    override val editConfigKeyTitle = "原始配置键值编辑"
    override val configKeyLabel = "配置键（如 options.debug）"
    override val configValueLabel = "JSON 值（如 true、120、\"AGENTS.md\"）"
    override val setKey = "写入配置"
    override val removeKey = "删除键"
    override val resolvedWorkspaceConfig = "工作区生效配置 JSON"
    override val liveSseStreamHeader: (String, Int) -> String = { st, n -> "实时 SSE（$st）· $n 条事件" }
    override val appSettings = "客户端设置"
    override val permissionRequired = "需要权限批准"
    override val dangerPrefix = "高危操作"
    override val pathPrefix = "路径"
    override val deny = "拒绝"
    override val allowSession = "本会话允许"
    override val allow = "允许一次"
    override val agentQuestion = "Agent 提问"
    override val yes = "是"
    override val no = "否"
    override val yourAnswer = "请输入回答"
    override val optionalNote = "附加说明（可选）"
    override val submitAnswers = "提交回答"
    override val gpgPinRequired = "需要 GPG PIN"
    override val gpgPassphraseRequired = "需要 GPG 密钥口令"
    override val unlock = "解锁"
    override val sshPromptDefault: (String) -> String = { "SSH 认证提示 ($it)" }
    override val passwordOrPassphrase = "密码 / 密钥口令"
    override val confirmYes = "确认 (是)"
    override val continueAction = "继续"
    override val submit = "提交"
    override val msgProviderSaved: (String) -> String = { "已保存 Provider「$it」设置" }
    override val msgProviderSaveFailed: (String) -> String = { "保存 Provider 设置失败：$it" }
    override val msgConnectionFailed: (String) -> String = { "连接失败：$it" }
    override val msgWorkspaceOpened = "工作区已打开"
    override val msgWorkspaceClosed = "工作区已关闭"
    override val msgSessionRenamed = "会话已重命名"
    override val msgAgentSwitched: (String) -> String = { "已切换主 Agent 为 $it" }
    override val msgPermModeChanged: (String) -> String = { "权限模式已切换为 $it" }
    override val msgAutoApproved = "已开启当前会话自动批准"
    override val msgNoteInjected = "已为下一轮对话注入备注"
    override val msgCompacted = "上下文压缩完成"
    override val msgCompactionUndone = "已撤销最近一次压缩"
    override val msgModelUpdated: (String) -> String = { "模型已更新：$it" }
    override val themeLabel = "外观主题"
    override val selectThemeTitle = "选择主题"
    override val syncThemeToServer = "同步主题到服务端"
    override val slashCommandsTitle = "快捷命令"
    override val cmdNewDesc = "新建一个会话"
    override val cmdModelDesc = "切换当前模型"
    override val cmdCompactDesc = "立即压缩并总结会话上下文"
    override val cmdCompactPreviewDesc = "先预览压缩结果再决定是否应用"
    override val cmdRestoreDesc = "撤销并恢复最近一次上下文压缩"
    override val cmdPlanDesc = "切换 编程(Coder) / 规划(Plan) 模式"
    override val cmdYoloDesc = "切换 YOLO 免确认权限模式"
    override val cmdSysadminDesc = "切换 Sysadmin 高级权限模式"
    override val cmdAutoApproveDesc = "本会话自动批准后续工具调用"
    override val cmdNoteDesc = "向下一轮对话注入上下文备注"
    override val cmdInitDesc = "运行项目初始化提示词（AGENTS.md）"
    override val cmdThemeDesc = "切换应用配色主题"
    override val cmdMcpDesc = "管理 MCP 服务与提示词"
    override val cmdLspDesc = "查看 LSP 语言服务与诊断"
    override val cmdSkillsDesc = "浏览与开关 Skills 技能"
    override val cmdFilesDesc = "查看会话文件变更与 Diff"
    override val cmdClearQueueDesc = "清空待发送消息队列"
    override val cmdCancelDesc = "取消当前正在运行的任务"
    override val cmdReloadDesc = "从服务端配置重载 Agent"
    override val cmdSkillBadge = "技能"
    override val cmdMcpPromptBadge = "MCP"
    override val cmdSystemBadge = "系统"
    override val collapseSidebar = "收起左侧栏"
    override val expandSidebar = "展开左侧栏"
    override val reconnectNow = "立即重连"
    override val sseDisconnectedBanner: (String) -> String = { "实时长连接已断开：$it" }
    override val ssePausedBackground = "后台已暂停长连接以省电"
    override val parentDirectory = "上级目录"
    override val homeDirectory = "主目录"
    override val newFolder = "新建文件夹"
    override val folderNamePlaceholder = "文件夹名称..."
    override val noSubfolders = "无子文件夹"
    override val showHiddenFolders = "显示隐藏目录"
    override val browsePathAction = "浏览"
    override val openServerCwd = "打开服务器当前目录 (.)"
    // Bot Mode
    override val botCoordinatorTitle = "Bot"
    override val botTabChat = "对话"
    override val botTabSpaces = "事项"
    override val botTabLedger = "记忆"
    override val botTabStatus = "状态"
    override val botReadyTitle = "Bot 已就绪"
    override val botReadyHint = "跨项目委派执行任务、用事项空间沉淀上下文、用记忆维护跨轮次约定。"
    override val botAskPlaceholder = "向 Bot 发消息...（输入 / 打开命令，Ctrl+Enter 发送）"
    override val botSteerPlaceholder = "向进行中的轮次追加引导..."
    override val botSteeredNotice = "已作为轮次中引导消息注入"
    override val botTurnCancelled = "已取消当前 Bot 轮次"
    override val botCompactDone = "分段压缩完成"
    override val botCompactedNotice: (Int, Int) -> String = { before, after -> "已完成分段压缩：${before / 1000}k → ${after / 1000}k tok" }
    override val botEmergencyRebuildNotice: (String) -> String = { "已触发紧急零模型重建（$it）" }
    override val botContextResetNotice = "上下文已重置（历史消息仍可检索）"
    override val botBackupCreated = "在线备份快照已创建"
    override val botInitializedNotice = "已备份并重新初始化 Bot 主会话"
    override val botSpaceCreated = "事项空间已创建"
    override val botSpaceUpdated = "事项空间已更新"
    override val botContextSaved = "context.md 已保存（下轮生效）"
    override val botContextConflict = "版本冲突：服务端 context.md 已被修改，请先重新加载。"
    override val botTaskCompleted = "任务已标记为完成"
    override val botLedgerAdded = "已添加记忆条目"
    override val botLedgerUpdated = "已更新记忆条目"
    override val botLedgerClosed = "已关闭记忆条目"
    override val botMemorySaved = "MEMORY.md 已保存"
    override val botWorkingLabel = "Bot 处理中"
    override val botTaskReportBadge = "任务汇报"
    override val botQuotePrefix = "回复："
    override val botSearchPlaceholder = "检索全部历史对话（支持 OR）..."
    override val botSearchNoHits = "未找到匹配的历史消息"
    override val botAskUserTitle = "Bot 提问"
    override val botCustomAnswerLabel = "输入你的回复"
    override val botCmdCompactDesc = "立即执行同步分段压缩"
    override val botCmdResetDesc = "零 LLM 手动重置上下文（保留历史检索）"
    override val botCmdBackupDesc = "创建 SQLite、事项与记忆在线备份"
    override val botCmdSearchDesc = "全文检索归档与当前历史消息"
    override val botCmdSpacesDesc = "查看事项空间与委派任务"
    override val botCmdLedgerDesc = "管理工作记忆与 MEMORY.md"
    override val botCmdStatusDesc = "查看上下文预算分层与维护操作"
    override val botCmdCancelDesc = "取消当前正在运行的 Bot 轮次"
    override val botSpacesSubtab = "事项空间"
    override val botTasksSubtab = "委派任务"
    override val botNewSpace = "新建事项"
    override val botEditSpace = "编辑事项"
    override val botSpaceName = "事项名称"
    override val botSpaceGoal = "目标说明"
    override val botSpaceColor = "颜色标记（可选）"
    override val botSpaceProjects = "关联项目路径（每行一个）"
    override val botSpaceContextTitle = "context.md 简报"
    override val botSpaceContextHint = "保存后将在 Bot 下一轮对话自动触发增量变更通知。"
    override val botNoSpaces = "暂无事项空间"
    override val botNoTasks = "暂无委派任务"
    override val botFilterAll = "全部"
    override val botFilterOpen = "进行中"
    override val botFilterClosed = "已结束"
    override val botMarkComplete = "标记完成"
    override val botInspectSession = "进入会话"
    override val botDeliverables = "交付产物"
    override val botEvidence = "核对材料"
    override val botDoneWhen = "验收标准"
    override val botConclusion = "结论总结"
    override val botLedgerSubtab = "工作记忆"
    override val botMemorySubtab = "MEMORY.md"
    override val botAddLedger = "新增记忆"
    override val botEditLedger = "编辑记忆"
    override val botLedgerKindLabel = "类型"
    override val botLedgerScopeLabel = "作用域"
    override val botLedgerTextLabel = "记忆内容"
    override val botLedgerReplacesLabel = "替代旧行为（仅纠偏类型）"
    override val botLedgerActiveFilter = "生效中"
    override val botLedgerClosedFilter = "已关闭"
    override val botNoLedgerEntries = "暂无工作记忆条目"
    override val botCloseEntry = "关闭记忆"
    override val botCloseNoteOptional = "解决备注（可选）"
    override val botMemoryEnabledBadge = "已启用"
    override val botMemoryDisabledBadge = "未启用"
    override val botMemoryEditHint = "保存后将在下一轮触发仅刷新系统提示词的前缀更新。"
    override val botMemoryPlaceholder = "使用 Markdown 编写长期记忆与偏好..."
    override val botPreviewMode = "预览"
    override val botEditMode = "编辑"
    override val botContextBudgetTitle = "上下文预算"
    override val botPromptLayersTitle = "提示词分层"
    override val botFeatureFlagsTitle = "Bot 特性开关"
    override val botMaintenanceTitle = "上下文与备份维护"
    override val botCompactSegment = "手动分段压缩"
    override val botCompactSegmentDesc = "立即将当前活跃段总结为交接摘要"
    override val botResetContext = "重置上下文 (/new-bot)"
    override val botResetContextDesc = "零模型消耗开启新段，全部历史消息保留可搜"
    override val botCreateBackup = "创建在线备份"
    override val botCreateBackupDesc = "在线快照 SQLite、spaces/ 与 memory/ 至 backups/"
    override val botInitializeFresh = "重新初始化 Bot"
    override val botInitializeFreshDesc = "先完整备份，再清空工作记忆/定时任务并开启全新主会话"
    override val botInitializeConfirmTitle = "确认重新初始化 Bot？"
    override val botInitializeConfirmBody = "将先自动创建完整备份，随后清空工作记忆与定时任务并开启全新的主会话。"
    override val botLastBackupLabel = "最近备份"
    override val botLayerSystem = "系统提示"
    override val botLayerMemory = "长期记忆"
    override val botLayerHandoff = "交接摘要"
    override val botLayerRetained = "保留前缀"
    override val botLayerActive = "活跃对话"
    override val botReloadLatest = "重新加载最新"
    override val botThinkingCount: (Int) -> String = { if (it <= 1) "思考过程" else "思考过程 ($it)" }
    override val botToolCallsCount: (Int) -> String = { "工具调用 ($it)" }
    override val botToolInputLabel = "参数"
    override val botToolOutputLabel = "返回"
    // Bot 信箱
    override val botTabInbox = "信箱"
    override val botCmdInboxDesc = "查看 Bot 信箱与跨 Bot 通信"
    override val botInboxNewNotice: (String, String) -> String = { from, title -> "收到来自 $from 的新信件：$title" }
    override val botInboxDelivered = "已投递至 Bot 信箱"
    override val botInboxPeerSent = "已发送给目标 Bot"
    override val botInboxFilterUnread = "未读"
    override val botInboxFilterInbound = "收件"
    override val botInboxFilterOutbound = "发件"
    override val botInboxEmpty = "信箱暂无消息"
    override val botInboxComposeTitle = "投递 / 发送信件"
    override val botInboxModeLocal = "投递给本 Bot"
    override val botInboxModePeer = "发给其他 Bot"
    override val botInboxSourceLabel = "来源系统（如 inmail / github / human）"
    override val botInboxSenderLabel = "发件人"
    override val botInboxPeerTargetLabel = "目标 Bot 名称或 URL（http://...）"
    override val botInboxSubjectLabel = "主题"
    override val botInboxBodyLabel = "正文内容（支持 Markdown）"
    override val botInboxPriorityLabel = "优先级"
    override val botInboxWakeToggle = "自动唤醒 Bot 处理"
    override val botInboxMarkRead = "标为已读"
    override val botInboxMarkUnread = "标为未读"
    override val botInboxMarkActioned = "已处理"
    override val botInboxArchive = "归档"
    override val botInboxReplyPeer = "回复该 Bot"
    override val botInboxHandledNoteLabel = "处理备注"
    override val botInboxThreadLabel = "会话线索"
    // 内嵌 Web 鉴权
    override val embeddedAuthTitle = "服务器鉴权"
    override val embeddedAuthDesc = "当前 Crush 服务器已启用鉴权，请输入环境变量 CRUSH_SERVER_AUTH_TOKEN 对应的 API Key。"
    override val embeddedApiKeyLabel = "API Key（CRUSH_SERVER_AUTH_TOKEN）"
    override val embeddedApiKeyPlaceholder = "输入服务器鉴权密钥..."
    override val embeddedRememberKey = "在此浏览器记住 API Key"
    override val embeddedUnlockAction = "验证并进入"
    override val embeddedAuthInvalidKey = "API Key 无效，请核对服务端设置的 CRUSH_SERVER_AUTH_TOKEN。"
    override val embeddedAuthExpired = "鉴权已失效或未认证，请重新输入服务器 API Key。"
    override val embeddedProbingServer = "正在连接当前 Crush 服务器..."
    override val embeddedSignOut = "退出登录 / 更换 API Key"
    override val embeddedCurrentHostLabel = "当前服务器"
    override val apiKeyOptionalLabel = "Crush API Key（可选，CRUSH_SERVER_AUTH_TOKEN）"
    override val apiKeyBadge = "API Key"
    // Bot 信箱 PGP 安全设置
    override val botPgpSettingsTitle = "信箱 PGP 安全设置"
    override val botPgpOwnKeySection = "本机 Bot PGP 密钥"
    override val botPgpOwnKeyHint = "发往其他 Bot 的信件会自动使用该密钥签名；私钥仅保存在服务端磁盘，绝不泄露给 Agent 上下文。"
    override val botPgpGenerateKey = "生成 PGP 密钥"
    override val botPgpRotateKey = "重新生成"
    override val botPgpDeleteKey = "删除密钥"
    override val botPgpCopyPublicKey = "复制公钥"
    override val botPgpPublicKeyCopied = "已复制 PGP 公钥"
    override val botPgpNoOwnKey = "当前 Bot 尚未生成 PGP 密钥对。"
    override val botPgpKeyNameLabel = "密钥名称（可选）"
    override val botPgpKeyEmailLabel = "邮箱（可选）"
    override val botPgpTrustedSection = "信任的 PGP 公钥清单"
    override val botPgpTrustedHint = "仅使用已启用信任公钥签名的来信会正常接收；未签名或签名未通过的来信将被系统自动标记为可疑，PGP 信息不会透出给 Agent。"
    override val botPgpAddTrusted = "添加信任公钥"
    override val botPgpTrustedLabelInput = "备注名称（如 运维网关 / Peer Bot B）"
    override val botPgpTrustedArmorInput = "粘贴 PGP 公钥块（-----BEGIN PGP PUBLIC KEY BLOCK-----）"
    override val botPgpNoTrustedKeys = "尚未配置信任公钥，所有未签名来信均会标记为可疑（未签名）。"
    override val botPgpKeyGenerated = "已生成 Bot PGP 密钥对"
    override val botPgpKeyDeleted = "已删除 Bot PGP 密钥对"
    override val botPgpTrustedAdded = "已添加信任 PGP 公钥"
    override val botPgpTrustedRemoved = "已移除信任 PGP 公钥"
    override val botPgpBadgeTrusted = "已验签"
    override val botPgpBadgeUnsigned = "可疑（未签名）"
    override val botPgpBadgeUntrusted = "可疑（未信任）"
    override val botPgpBadgeInvalid = "可疑（签名无效）"
    override val botPgpBadgeSignedOut = "已签名"
    override val botInboxFilterSuspicious = "可疑"
    // Bot 侧栏委派子会话
    override val botNoDelegatedSessions = "Bot 暂未委派子会话"
    override val botUngroupedSpace = "未归类事项"
    override val botFilterDelegatedPlaceholder = "筛选委派子会话..."
}

fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.EN -> EnStrings
    AppLanguage.ZH_CN -> ZhCnStrings
}

val LocalStrings = staticCompositionLocalOf<AppStrings> { EnStrings }
