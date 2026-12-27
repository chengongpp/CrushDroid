package com.crushdroid.api

import com.crushdroid.platform.createPlatformHttpClient
import com.crushdroid.platform.generateUuidV4
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement

data class ServerConnectionConfig(
    val baseUrl: String,
    val customHeaders: Map<String, String> = emptyMap(),
    val trustAllCerts: Boolean = false,
) {
    val normalizedBaseUrl: String
        get() {
            var u = baseUrl.trim().trimEnd('/')
            if (!u.startsWith("http://", ignoreCase = true) && !u.startsWith("https://", ignoreCase = true)) {
                u = "http://$u"
            }
            return u
        }

    val docsUrl: String get() = "$normalizedBaseUrl/v1/docs/"
    val openApiUrl: String get() = "$normalizedBaseUrl/v1/docs/openapi.json"
}

/**
 * Complete HTTP/HTTPS client for all Crush 1.0.0 Server API endpoints (/v1/...).
 *
 * Strictly omits Origin and Sec-Fetch-Site headers to comply with Crush's
 * TCP anti-CSRF middleware, and handles all Crush wire quirks (such as
 * required `client_id` query params and non-omitted `PermissionRequest.params`).
 */
class CrushApiClient(
    val config: ServerConnectionConfig,
    val clientId: String = generateUuidV4(),
) {
    private val http: HttpClient = createPlatformHttpClient(
        trustAllCerts = config.trustAllCerts,
        isStreaming = false,
    )

    val baseUrl: String = config.normalizedBaseUrl

    fun close() {
        http.close()
    }

    private fun HttpRequestBuilder.applyCommonHeaders(hasJsonBody: Boolean = false) {
        if (hasJsonBody) {
            contentType(ContentType.Application.Json)
        }
        header(HttpHeaders.Accept, "application/json")
        config.customHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && !k.equals("Origin", ignoreCase = true) &&
                !k.equals("Sec-Fetch-Site", ignoreCase = true)
            ) {
                header(k.trim(), v.trim())
            }
        }
    }

    private suspend inline fun <reified T> decodeOrThrow(
        response: HttpResponse,
        endpoint: String,
    ): T {
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response.status.value, text, endpoint)
        }
        if (text.isBlank()) {
            @Suppress("UNCHECKED_CAST")
            if (Unit is T) return Unit as T
        }
        return CrushJson.decodeFromString<T>(text)
    }

    private suspend fun ensureSuccess(response: HttpResponse, endpoint: String) {
        if (!response.status.isSuccess()) {
            throw buildApiException(response.status.value, response.bodyAsText(), endpoint)
        }
    }

    private fun buildApiException(status: Int, body: String, endpoint: String): CrushApiException {
        val parsed = runCatching { CrushJson.decodeFromString<ApiErrorBody>(body) }.getOrNull()
        val msg = parsed?.message?.takeIf { it.isNotBlank() }
            ?: parsed?.error?.takeIf { it.isNotBlank() }
            ?: body.trim().takeIf { it.isNotBlank() }
            ?: "HTTP $status"
        return CrushApiException(statusCode = status, message = msg, endpoint = endpoint)
    }

    private suspend inline fun <reified R> getJson(
        path: String,
        crossinline block: HttpRequestBuilder.() -> Unit = {},
    ): R {
        val res = http.get("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = false)
            block()
        }
        return decodeOrThrow(res, "GET $path")
    }

    private suspend inline fun <reified B, reified R> postJson(
        path: String,
        body: B,
        crossinline block: HttpRequestBuilder.() -> Unit = {},
    ): R {
        val res = http.post("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = true)
            setBody(CrushJson.encodeToString(body))
            block()
        }
        return decodeOrThrow(res, "POST $path")
    }

    private suspend inline fun <reified B> postNoBodyResponse(
        path: String,
        body: B,
        crossinline block: HttpRequestBuilder.() -> Unit = {},
    ) {
        val res = http.post("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = true)
            setBody(CrushJson.encodeToString(body))
            block()
        }
        ensureSuccess(res, "POST $path")
    }

    private suspend fun postEmpty(
        path: String,
        block: HttpRequestBuilder.() -> Unit = {},
    ) {
        val res = http.post("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = false)
            block()
        }
        ensureSuccess(res, "POST $path")
    }

    private suspend inline fun <reified R> postEmptyForJson(
        path: String,
        crossinline block: HttpRequestBuilder.() -> Unit = {},
    ): R {
        val res = http.post("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = false)
            block()
        }
        return decodeOrThrow(res, "POST $path")
    }

    private suspend inline fun <reified B, reified R> putJson(
        path: String,
        body: B,
        crossinline block: HttpRequestBuilder.() -> Unit = {},
    ): R {
        val res = http.put("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = true)
            setBody(CrushJson.encodeToString(body))
            block()
        }
        return decodeOrThrow(res, "PUT $path")
    }

    private suspend inline fun <reified R> getJsonOrNullList(
        path: String,
        crossinline block: HttpRequestBuilder.() -> Unit = {},
    ): List<R> {
        val res = http.get("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = false)
            block()
        }
        val text = res.bodyAsText()
        if (!res.status.isSuccess()) {
            throw buildApiException(res.status.value, text, "GET $path")
        }
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed == "null") return emptyList()
        return CrushJson.decodeFromString<List<R>>(trimmed)
    }

    private suspend inline fun <reified R> deleteForJson(
        path: String,
        crossinline block: HttpRequestBuilder.() -> Unit = {},
    ): R {
        val res = http.delete("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = false)
            block()
        }
        return decodeOrThrow(res, "DELETE $path")
    }

    private suspend fun deleteNoBody(
        path: String,
        block: HttpRequestBuilder.() -> Unit = {},
    ) {
        val res = http.delete("$baseUrl$path") {
            applyCommonHeaders(hasJsonBody = false)
            block()
        }
        ensureSuccess(res, "DELETE $path")
    }

    // =========================================================================
    // 1. System
    // =========================================================================

    suspend fun health(): Boolean {
        val res = http.get("$baseUrl/v1/health") { applyCommonHeaders() }
        return res.status.isSuccess()
    }

    suspend fun version(): VersionInfo = getJson("/v1/version")

    suspend fun serverControl(command: String) =
        postNoBodyResponse("/v1/control", ServerControl(command))

    suspend fun serverConfig(): CrushConfig = getJson("/v1/config")

    suspend fun serverConfigRaw(): JsonObject = getJson("/v1/config")

    suspend fun retireClient(id: String = clientId) =
        deleteNoBody("/v1/clients/$id")

    // =========================================================================
    // 2. Workspaces, Presence, Host App & Git
    // =========================================================================

    suspend fun listWorkspaces(): List<Workspace> = getJson("/v1/workspaces")

    suspend fun createWorkspace(request: CreateWorkspaceRequest): Workspace =
        postJson("/v1/workspaces", request)

    suspend fun getWorkspace(workspaceId: String): Workspace =
        getJson("/v1/workspaces/$workspaceId")

    suspend fun deleteWorkspace(workspaceId: String) =
        deleteNoBody("/v1/workspaces/$workspaceId") {
            parameter("client_id", clientId)
        }

    suspend fun setCurrentSession(workspaceId: String, sessionId: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/current-session", CurrentSession(sessionId)) {
            parameter("client_id", clientId)
        }

    suspend fun getTheme(workspaceId: String): HostThemeState =
        getJson("/v1/workspaces/$workspaceId/theme")

    suspend fun setTheme(workspaceId: String, theme: HostTheme?): HostThemeState {
        val elem: JsonElement = if (theme == null) JsonNull else CrushJson.encodeToJsonElement(theme)
        return postJson("/v1/workspaces/$workspaceId/theme", HostThemeRequest(elem)) {
            parameter("client_id", clientId)
        }
    }

    suspend fun getHostContext(workspaceId: String): HostContext =
        getJson("/v1/workspaces/$workspaceId/host-context")

    suspend fun setHostContext(workspaceId: String, context: HostContext) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/host-context", context)

    suspend fun getWorkspaceConfig(workspaceId: String): CrushConfig =
        getJson("/v1/workspaces/$workspaceId/config")

    suspend fun getWorkspaceConfigRaw(workspaceId: String): JsonObject =
        getJson("/v1/workspaces/$workspaceId/config")

    suspend fun listProviders(workspaceId: String): List<CatwalkProvider> =
        getJson("/v1/workspaces/$workspaceId/providers")

    suspend fun getGitBranch(workspaceId: String): GitBranchResponse =
        getJson("/v1/workspaces/$workspaceId/git/branch")

    // =========================================================================
    // 3. Sessions, Messages, History & File Tracker
    // =========================================================================

    suspend fun listSessions(workspaceId: String): List<Session> =
        getJson("/v1/workspaces/$workspaceId/sessions")

    suspend fun createSession(workspaceId: String, title: String = ""): Session =
        postJson("/v1/workspaces/$workspaceId/sessions", CreateSessionRequest(title))

    suspend fun getSession(workspaceId: String, sessionId: String): Session =
        getJson("/v1/workspaces/$workspaceId/sessions/$sessionId")

    suspend fun updateSession(workspaceId: String, session: Session): Session =
        putJson("/v1/workspaces/$workspaceId/sessions/${session.id}", session)

    suspend fun deleteSession(workspaceId: String, sessionId: String) =
        deleteNoBody("/v1/workspaces/$workspaceId/sessions/$sessionId")

    suspend fun getSessionHistory(workspaceId: String, sessionId: String): List<FileVersion> =
        getJson("/v1/workspaces/$workspaceId/sessions/$sessionId/history")

    suspend fun listMessages(workspaceId: String, sessionId: String): List<Message> =
        getJson("/v1/workspaces/$workspaceId/sessions/$sessionId/messages")

    suspend fun listSessionUserMessages(workspaceId: String, sessionId: String): List<Message> =
        getJson("/v1/workspaces/$workspaceId/sessions/$sessionId/messages/user")

    suspend fun listWorkspaceUserMessages(workspaceId: String): List<Message> =
        getJson("/v1/workspaces/$workspaceId/messages/user")

    suspend fun listTrackedFiles(workspaceId: String, sessionId: String): List<String> =
        getJson("/v1/workspaces/$workspaceId/sessions/$sessionId/filetracker/files")

    suspend fun recordFileRead(workspaceId: String, sessionId: String, path: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/filetracker/read", FileTrackerReadRequest(sessionId, path))

    suspend fun getFileLastRead(workspaceId: String, path: String, sessionId: String? = null): String =
        getJson("/v1/workspaces/$workspaceId/filetracker/lastread") {
            parameter("path", path)
            if (!sessionId.isNullOrBlank()) parameter("session_id", sessionId)
        }

    // =========================================================================
    // 4. Agent Execution, Queue, Compaction & Shell
    // =========================================================================

    suspend fun getAgentInfo(workspaceId: String): AgentInfo =
        getJson("/v1/workspaces/$workspaceId/agent")

    suspend fun sendAgentMessage(workspaceId: String, message: AgentMessage) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/agent", message)

    suspend fun initAgent(workspaceId: String, interactive: Boolean = false) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/agent/init", AgentInitRequest(interactive))

    suspend fun updateAgent(workspaceId: String) =
        postEmpty("/v1/workspaces/$workspaceId/agent/update")

    suspend fun setMainAgent(workspaceId: String, agentId: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/agent/main", AgentSetMainRequest(agentId))

    suspend fun getDefaultSmallModel(workspaceId: String, providerId: String): SelectedModel =
        getJson("/v1/workspaces/$workspaceId/agent/default-small-model") {
            parameter("provider_id", providerId)
        }

    suspend fun getAgentSession(workspaceId: String, sessionId: String): AgentSession =
        getJson("/v1/workspaces/$workspaceId/agent/sessions/$sessionId")

    suspend fun setSessionModel(workspaceId: String, sessionId: String, model: SelectedModel) =
        postNoBodyResponse(
            "/v1/workspaces/$workspaceId/agent/sessions/$sessionId/model",
            AgentSetSessionModelRequest(model),
        )

    suspend fun cancelSession(workspaceId: String, sessionId: String) =
        postEmpty("/v1/workspaces/$workspaceId/agent/sessions/$sessionId/cancel")

    suspend fun getQueuedPromptsCount(workspaceId: String, sessionId: String): Int =
        getJson("/v1/workspaces/$workspaceId/agent/sessions/$sessionId/prompts/queued")

    suspend fun listQueuedPrompts(workspaceId: String, sessionId: String): List<String> =
        getJson("/v1/workspaces/$workspaceId/agent/sessions/$sessionId/prompts/list")

    suspend fun clearQueuedPrompts(workspaceId: String, sessionId: String) =
        postEmpty("/v1/workspaces/$workspaceId/agent/sessions/$sessionId/prompts/clear")

    suspend fun getRunningJobsCount(workspaceId: String, sessionId: String): Int =
        getJson("/v1/workspaces/$workspaceId/agent/sessions/$sessionId/jobs/running")

    suspend fun addSessionNote(workspaceId: String, sessionId: String, text: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/agent/sessions/$sessionId/notes", SessionNote(text))

    suspend fun summarizeSession(workspaceId: String, sessionId: String, instructions: String? = null) =
        postNoBodyResponse(
            "/v1/workspaces/$workspaceId/agent/sessions/$sessionId/summarize",
            SessionSummarizeRequest(instructions?.takeIf { it.isNotBlank() }),
        )

    suspend fun undoSummarize(workspaceId: String, sessionId: String) =
        deleteNoBody("/v1/workspaces/$workspaceId/agent/sessions/$sessionId/summarize")

    suspend fun previewSummarize(
        workspaceId: String,
        sessionId: String,
        instructions: String? = null,
    ): SummarizePreview = postJson(
        "/v1/workspaces/$workspaceId/agent/sessions/$sessionId/summarize/preview",
        SessionSummarizeRequest(instructions?.takeIf { it.isNotBlank() }),
    )

    suspend fun acceptSummarizePreview(
        workspaceId: String,
        sessionId: String,
        preview: SummarizePreview,
    ) = postNoBodyResponse(
        "/v1/workspaces/$workspaceId/agent/sessions/$sessionId/summarize/preview/accept",
        preview,
    )

    suspend fun discardSummarizePreview(workspaceId: String, sessionId: String, checkpointId: String) =
        deleteNoBody("/v1/workspaces/$workspaceId/agent/sessions/$sessionId/summarize/preview/$checkpointId")

    suspend fun runShellCommand(
        workspaceId: String,
        sessionId: String,
        command: String,
        termWidth: Int = 100,
        isFirstMessage: Boolean = false,
    ): ShellCommandResponse = postJson(
        "/v1/workspaces/$workspaceId/agent/sessions/$sessionId/shell",
        ShellCommandRequest(sessionId, command, termWidth, isFirstMessage),
    )

    suspend fun recordShellCommand(
        workspaceId: String,
        sessionId: String,
        command: String,
        output: String,
        exitCode: Int,
    ) = postNoBodyResponse(
        "/v1/workspaces/$workspaceId/agent/sessions/$sessionId/shell/record",
        ShellCommandRecord(command, output, exitCode),
    )

    // =========================================================================
    // 5. Permissions, Questions, Pinentry, SSH & Terminal
    // =========================================================================

    suspend fun setPermissionMode(workspaceId: String, mode: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/permissions/mode", PermissionModePayload(mode))

    suspend fun grantPermission(
        workspaceId: String,
        permission: PermissionRequest,
        action: String, // "allow" | "allow_session" | "deny"
    ): PermissionGrantResponse = postJson(
        "/v1/workspaces/$workspaceId/permissions/grant",
        PermissionGrant(permission = permission, action = action),
    )

    suspend fun autoApproveSession(workspaceId: String, sessionId: String) =
        postEmpty("/v1/workspaces/$workspaceId/sessions/$sessionId/auto-approve")

    suspend fun answerQuestion(workspaceId: String, answer: QuestionAnswer): QuestionAnswerResponse =
        postJson("/v1/workspaces/$workspaceId/questions/answer", answer)

    suspend fun cancelQuestion(workspaceId: String, batchRequestId: String = ""): QuestionAnswerResponse =
        postJson("/v1/workspaces/$workspaceId/questions/cancel", QuestionCancel(batchRequestId))

    suspend fun answerPinentry(workspaceId: String, requestId: String, secret: String): PinentryResponse =
        postJson("/v1/workspaces/$workspaceId/pinentry/answer", PinentryAnswer(requestId, secret))

    suspend fun cancelPinentry(workspaceId: String, requestId: String): PinentryResponse =
        postJson("/v1/workspaces/$workspaceId/pinentry/cancel", PinentryCancel(requestId))

    suspend fun answerSsh(workspaceId: String, requestId: String, secret: String): SSHResponse =
        postJson("/v1/workspaces/$workspaceId/ssh/answer", SSHAnswer(requestId, secret))

    suspend fun cancelSsh(workspaceId: String, requestId: String): SSHResponse =
        postJson("/v1/workspaces/$workspaceId/ssh/cancel", SSHCancel(requestId))

    suspend fun sendTerminalResult(workspaceId: String, result: TerminalResult): TerminalResponse =
        postJson("/v1/workspaces/$workspaceId/terminal/result", result) {
            parameter("client_id", clientId)
        }

    // =========================================================================
    // 6. Config & Project Initialization
    // =========================================================================

    suspend fun configSet(workspaceId: String, scope: Int, key: String, value: JsonElement) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/config/set", ConfigSetRequest(scope, key, value))

    suspend fun configRemove(workspaceId: String, scope: Int, key: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/config/remove", ConfigRemoveRequest(scope, key))

    suspend fun configSetModel(workspaceId: String, scope: Int, modelType: String, model: SelectedModel) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/config/model", ConfigModelRequest(scope, modelType, model))

    suspend fun configSetCompact(workspaceId: String, scope: Int, enabled: Boolean) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/config/compact", ConfigCompactRequest(scope, enabled))

    suspend fun configSetProviderKey(workspaceId: String, request: ConfigProviderKeyRequest) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/config/provider-key", request)

    suspend fun importCopilot(workspaceId: String): ImportCopilotResponse =
        postEmptyForJson("/v1/workspaces/$workspaceId/config/import-copilot")

    suspend fun refreshOAuth(workspaceId: String, scope: Int, providerId: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/config/refresh-oauth", ConfigRefreshOAuthRequest(scope, providerId))

    suspend fun projectNeedsInit(workspaceId: String): ProjectNeedsInitResponse =
        getJson("/v1/workspaces/$workspaceId/project/needs-init")

    suspend fun projectMarkInit(workspaceId: String) =
        postEmpty("/v1/workspaces/$workspaceId/project/init")

    suspend fun projectInitPrompt(workspaceId: String): ProjectInitPromptResponse =
        getJson("/v1/workspaces/$workspaceId/project/init-prompt")

    // =========================================================================
    // 7. LSP Servers
    // =========================================================================

    suspend fun getLspStates(workspaceId: String): Map<String, LSPClientInfo> =
        getJson("/v1/workspaces/$workspaceId/lsps")

    suspend fun getLspDiagnostics(workspaceId: String, lspName: String): Map<String, List<LSPDiagnostic>> =
        getJson("/v1/workspaces/$workspaceId/lsps/$lspName/diagnostics")

    suspend fun getLspDiagnosticCounts(workspaceId: String, lspName: String): LSPDiagnosticCounts =
        getJson("/v1/workspaces/$workspaceId/lsps/$lspName/diagnostic-counts")

    suspend fun startLsp(workspaceId: String, path: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/lsps/start", LSPStartRequest(path))

    suspend fun stopAllLsps(workspaceId: String) =
        postEmpty("/v1/workspaces/$workspaceId/lsps/stop")

    // =========================================================================
    // 8. MCP Servers
    // =========================================================================

    suspend fun getMcpStates(workspaceId: String): Map<String, MCPClientInfo> =
        getJson("/v1/workspaces/$workspaceId/mcp/states")

    suspend fun startMcp(workspaceId: String, name: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/mcp/start", MCPNameRequest(name))

    suspend fun refreshMcpTools(workspaceId: String, name: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/mcp/refresh-tools", MCPNameRequest(name))

    suspend fun refreshMcpPrompts(workspaceId: String, name: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/mcp/refresh-prompts", MCPNameRequest(name))

    suspend fun refreshMcpResources(workspaceId: String, name: String) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/mcp/refresh-resources", MCPNameRequest(name))

    suspend fun listMcpPrompts(workspaceId: String): List<MCPPrompt> =
        getJson("/v1/workspaces/$workspaceId/mcp/prompts")

    suspend fun getMcpPrompt(
        workspaceId: String,
        clientId: String,
        promptId: String,
        args: Map<String, String> = emptyMap(),
    ): MCPGetPromptResponse = postJson(
        "/v1/workspaces/$workspaceId/mcp/get-prompt",
        MCPGetPromptRequest(clientId, promptId, args),
    )

    suspend fun readMcpResource(workspaceId: String, name: String, uri: String): List<MCPResourceContents> =
        postJson("/v1/workspaces/$workspaceId/mcp/read-resource", MCPReadResourceRequest(name, uri))

    suspend fun listMcpPendingAuth(workspaceId: String): List<MCPPendingAuthServer> =
        getJson("/v1/workspaces/$workspaceId/mcp/pending-auth")

    suspend fun getMcpAuthUrl(workspaceId: String, name: String): MCPAuthResponse =
        getJson("/v1/workspaces/$workspaceId/mcp/auth-url") {
            parameter("name", name)
        }

    suspend fun startMcpAuth(workspaceId: String, name: String): MCPAuthResponse =
        postJson("/v1/workspaces/$workspaceId/mcp/auth", MCPNameRequest(name))

    suspend fun enableDockerMcp(workspaceId: String) =
        postEmpty("/v1/workspaces/$workspaceId/mcp/docker/enable")

    suspend fun disableDockerMcp(workspaceId: String) =
        postEmpty("/v1/workspaces/$workspaceId/mcp/docker/disable")

    suspend fun listDisabledMcps(workspaceId: String): List<String> =
        getJson("/v1/workspaces/$workspaceId/mcp/disabled")

    suspend fun setMcpDisabledSession(workspaceId: String, name: String, disabled: Boolean) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/mcp/disabled", MCPSetServerDisabledRequest(name, disabled))

    suspend fun listEnabledMcps(workspaceId: String): List<String> =
        getJson("/v1/workspaces/$workspaceId/mcp/enabled")

    suspend fun setMcpDisabledConfig(workspaceId: String, name: String, disabled: Boolean) =
        postNoBodyResponse(
            "/v1/workspaces/$workspaceId/mcp/config-disabled",
            MCPSetServerDisabledRequest(name, disabled),
        )

    // =========================================================================
    // 9. Skills
    // =========================================================================

    suspend fun listSkills(workspaceId: String): List<SkillInfo> =
        getJson("/v1/workspaces/$workspaceId/skills")

    suspend fun readSkill(workspaceId: String, skillId: String): ReadSkillResponse =
        postJson("/v1/workspaces/$workspaceId/skills/read", ReadSkillRequest(skillId))

    suspend fun listDisabledSkills(workspaceId: String): List<String> =
        getJson("/v1/workspaces/$workspaceId/skills/disabled")

    suspend fun setSkillDisabledSession(workspaceId: String, name: String, disabled: Boolean) =
        postNoBodyResponse("/v1/workspaces/$workspaceId/skills/disabled", SkillSetDisabledRequest(name, disabled))

    suspend fun listEnabledSkills(workspaceId: String): List<String> =
        getJson("/v1/workspaces/$workspaceId/skills/enabled")

    suspend fun setSkillDisabledConfig(workspaceId: String, name: String, disabled: Boolean) =
        postNoBodyResponse(
            "/v1/workspaces/$workspaceId/skills/config-disabled",
            SkillSetDisabledRequest(name, disabled),
        )

    // =========================================================================
    // 10. Bot Coordinator (/v1/bot/...)
    // =========================================================================

    suspend fun getBotStatus(): BotStatusSnapshot =
        getJson("/v1/bot/status")

    suspend fun listBotMessages(limit: Int = 300, includeTrace: Boolean = true): List<BotMessage> =
        getJsonOrNullList("/v1/bot/messages") {
            parameter("limit", limit)
            if (includeTrace) parameter("include_trace", "1")
        }

    suspend fun sendBotMessage(
        prompt: String,
        attachments: List<BotMessageAttachment> = emptyList(),
    ): BotSendMessageResponse = postJson(
        "/v1/bot/messages",
        BotSendMessageRequest(
            prompt = prompt,
            attachments = attachments.takeIf { it.isNotEmpty() },
        ),
    )

    suspend fun cancelBotTurn(): BotCancelResponse =
        postEmptyForJson("/v1/bot/cancel")

    suspend fun compactBotNow(): BotStatusSnapshot =
        postEmptyForJson("/v1/bot/compact")

    suspend fun resetBotContext(): BotResetResponse =
        postEmptyForJson("/v1/bot/reset")

    suspend fun createBotBackup(): BotBackupManifest =
        postEmptyForJson("/v1/bot/backup")

    suspend fun initializeBot(): BotInitializeResponse =
        postEmptyForJson("/v1/bot/initialize")

    suspend fun answerBotQuestion(questionId: String, answer: String): BotAnswerQuestionResponse =
        postJson("/v1/bot/questions/$questionId/answer", BotAnswerQuestionRequest(answer))

    suspend fun listBotSpaces(): List<BotTaskSpace> =
        getJsonOrNullList("/v1/bot/spaces")

    suspend fun createBotSpace(request: BotCreateSpaceRequest): BotTaskSpace =
        postJson("/v1/bot/spaces", request)

    suspend fun getBotSpace(spaceId: String): BotSpaceDetail =
        getJson("/v1/bot/spaces/$spaceId")

    suspend fun updateBotSpace(spaceId: String, request: BotUpdateSpaceRequest): BotTaskSpace =
        putJson("/v1/bot/spaces/$spaceId", request)

    suspend fun getBotSpaceContext(spaceId: String): BotSpaceContextDocument =
        getJson("/v1/bot/spaces/$spaceId/context")

    suspend fun putBotSpaceContext(
        spaceId: String,
        request: BotWriteSpaceContextRequest,
    ): BotSpaceContextDocument =
        putJson("/v1/bot/spaces/$spaceId/context", request)

    suspend fun listBotTasks(spaceId: String? = null): List<BotAssignmentTask> =
        getJsonOrNullList("/v1/bot/tasks") {
            if (!spaceId.isNullOrBlank()) parameter("space_id", spaceId)
        }

    suspend fun getBotTask(taskSessionId: String): BotAssignmentTask =
        getJson("/v1/bot/tasks/$taskSessionId")

    suspend fun markBotTaskComplete(taskSessionId: String): BotAssignmentTask =
        postEmptyForJson("/v1/bot/tasks/$taskSessionId/complete")

    suspend fun listBotLedger(): List<BotWorkingStateEntry> =
        getJsonOrNullList("/v1/bot/ledger")

    suspend fun addBotLedgerEntry(request: BotCreateLedgerRequest): BotWorkingStateEntry =
        postJson("/v1/bot/ledger", request)

    suspend fun updateBotLedgerEntry(entryId: String, text: String): BotWorkingStateEntry =
        putJson("/v1/bot/ledger/$entryId", BotUpdateLedgerRequest(text))

    suspend fun closeBotLedgerEntry(entryId: String, note: String? = null): BotWorkingStateEntry =
        deleteForJson("/v1/bot/ledger/$entryId") {
            if (!note.isNullOrBlank()) parameter("note", note)
        }

    suspend fun getBotMemory(): BotMemoryResponse =
        getJson("/v1/bot/memory")

    suspend fun updateBotMemory(content: String): BotUpdateMemoryResponse =
        putJson("/v1/bot/memory", BotUpdateMemoryRequest(content))

    suspend fun searchBotMessages(query: String, limit: Int = 20): List<BotSearchHit> =
        getJsonOrNullList("/v1/bot/search") {
            parameter("q", query)
            parameter("limit", limit)
        }

    suspend fun listBotInbox(
        direction: String? = null,
        source: String? = null,
        status: String? = null,
        threadId: String? = null,
        limit: Int = 100,
    ): List<BotInboxMessage> =
        getJsonOrNullList("/v1/bot/inbox") {
            if (!direction.isNullOrBlank()) parameter("direction", direction)
            if (!source.isNullOrBlank()) parameter("source", source)
            if (!status.isNullOrBlank()) parameter("status", status)
            if (!threadId.isNullOrBlank()) parameter("thread_id", threadId)
            parameter("limit", limit)
        }

    suspend fun deliverBotInbox(request: BotDeliverInboxRequest): BotDeliverInboxResponse =
        postJson("/v1/bot/inbox", request)

    suspend fun getBotInboxMessage(messageId: String): BotInboxMessage =
        getJson("/v1/bot/inbox/$messageId")

    suspend fun updateBotInboxMessage(
        messageId: String,
        request: BotUpdateInboxRequest,
    ): BotInboxMessage =
        putJson("/v1/bot/inbox/$messageId", request)

    suspend fun deleteBotInboxMessage(messageId: String) =
        deleteNoBody("/v1/bot/inbox/$messageId")

    suspend fun sendBotPeerInbox(request: BotSendPeerInboxRequest): BotInboxMessage =
        postJson("/v1/bot/inbox/send", request)

    suspend fun listBotPeers(): List<BotPeerInfo> =
        getJsonOrNullList("/v1/bot/inbox/peers")

    suspend fun getBotInboxPgp(): BotPgpSettingsSnapshot =
        getJson("/v1/bot/inbox/pgp")

    suspend fun generateBotPgpKey(request: BotGeneratePgpRequest = BotGeneratePgpRequest()): BotOwnPgpInfo =
        postJson("/v1/bot/inbox/pgp/generate", request)

    suspend fun deleteBotPgpKey() =
        deleteNoBody("/v1/bot/inbox/pgp/key")

    suspend fun addBotTrustedPgpKey(request: BotAddTrustedPgpRequest): BotPgpTrustedKey =
        postJson("/v1/bot/inbox/pgp/trusted", request)

    suspend fun updateBotTrustedPgpKey(keyId: String, request: BotUpdateTrustedPgpRequest): BotPgpTrustedKey =
        putJson("/v1/bot/inbox/pgp/trusted/$keyId", request)

    suspend fun deleteBotTrustedPgpKey(keyId: String) =
        deleteNoBody("/v1/bot/inbox/pgp/trusted/$keyId")
}
