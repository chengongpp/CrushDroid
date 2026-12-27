@file:OptIn(ExperimentalSerializationApi::class)

package com.crushdroid.api

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement

val CrushJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = false
    explicitNulls = false
}

// ---------------------------------------------------------------------------
// Errors & System
// ---------------------------------------------------------------------------

@Serializable
data class ApiErrorBody(
    val message: String? = null,
    val error: String? = null,
)

class CrushApiException(
    val statusCode: Int,
    override val message: String,
    val endpoint: String = "",
) : Exception(message)

@Serializable
data class VersionInfo(
    val version: String = "",
    val commit: String = "",
    @SerialName("build_id") val buildId: String = "",
    @SerialName("go_version") val goVersion: String = "",
    val platform: String = "",
)

@Serializable
data class ServerControl(
    val command: String, // "shutdown_if_idle" | "shutdown"
)

// ---------------------------------------------------------------------------
// Workspaces, Presence, Git, Host Theme & Context
// ---------------------------------------------------------------------------

object PermissionMode {
    const val NORMAL = "normal"
    const val YOLO = "yolo"
    const val SYSADMIN = "sysadmin"
    val all = listOf(NORMAL, YOLO, SYSADMIN)
}

@Serializable
data class Workspace(
    val id: String = "",
    val path: String = "",
    @SerialName("permission_mode") val permissionMode: String = PermissionMode.NORMAL,
    val debug: Boolean = false,
    @SerialName("data_dir") val dataDir: String = "",
    val version: String = "",
    @SerialName("client_id") val clientId: String = "",
    val config: CrushConfig? = null,
    @SerialName("should_onboard") val shouldOnboard: Boolean = false,
    val channels: List<String> = emptyList(),
    val prompts: Map<String, String> = emptyMap(),
    val skills: List<SkillState> = emptyList(),
)

@Serializable
data class CreateWorkspaceRequest(
    val path: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("permission_mode") val permissionMode: String? = null,
    val debug: Boolean? = null,
    @SerialName("data_dir") val dataDir: String? = null,
    val env: List<String>? = null,
    val channels: List<String>? = null,
    val prompts: Map<String, String>? = null,
)

@Serializable
data class CurrentSession(
    @EncodeDefault
    @SerialName("session_id")
    val sessionId: String = "",
)

@Serializable
data class ClientSession(
    @SerialName("client_id") val clientId: String = "",
    @SerialName("session_id") val sessionId: String = "",
)

@Serializable
data class ConfigChanged(
    @SerialName("workspace_id") val workspaceId: String = "",
)

@Serializable
data class UpdateAvailable(
    @SerialName("current_version") val currentVersion: String = "",
    @SerialName("latest_version") val latestVersion: String = "",
    @SerialName("is_development") val isDevelopment: Boolean = false,
)

@Serializable
data class GitBranchResponse(
    val branch: String = "",
)

@Serializable
data class HostContext(
    @SerialName("open_files") val openFiles: List<String> = emptyList(),
    @SerialName("active_file") val activeFile: String = "",
    val line: Int = 0,
)

@Serializable
data class HostTheme(
    val name: String? = null,
    val source: String? = null,
    val base: String? = null,
    val palette: Map<String, String> = emptyMap(),
    val syntax: Map<String, String> = emptyMap(),
    val transparent: Boolean? = null,
)

@Serializable
data class HostThemeRequest(
    @EncodeDefault
    val theme: JsonElement = JsonNull, // HostTheme object or JsonNull to clear
)

@Serializable
data class HostThemeState(
    @SerialName("workspace_id") val workspaceId: String = "",
    val theme: HostTheme? = null,
)

// ---------------------------------------------------------------------------
// Sessions, Todos, Messages & Content Parts
// ---------------------------------------------------------------------------

@Serializable
data class TodoItem(
    val content: String = "",
    val status: String = "pending", // "pending" | "in_progress" | "completed"
    @SerialName("active_form") val activeForm: String = "",
)

@Serializable
data class Session(
    val id: String = "",
    @SerialName("parent_session_id") val parentSessionId: String = "",
    val title: String = "",
    @SerialName("message_count") val messageCount: Int = 0,
    @SerialName("prompt_tokens") val promptTokens: Long = 0,
    @SerialName("completion_tokens") val completionTokens: Long = 0,
    @SerialName("estimated_usage") val estimatedUsage: Boolean = false,
    @SerialName("summary_message_id") val summaryMessageId: String = "",
    val cost: Double = 0.0,
    val todos: List<TodoItem> = emptyList(),
    val channel: String = "",
    @SerialName("created_at") val createdAt: Long = 0,
    @SerialName("updated_at") val updatedAt: Long = 0,
    @SerialName("is_busy") val isBusy: Boolean = false,
    @SerialName("attached_clients") val attachedClients: Int = 0,
)

@Serializable
data class CreateSessionRequest(
    val title: String = "",
)

@Serializable
data class RawContentPart(
    val type: String = "",
    val data: JsonElement = JsonNull,
)

sealed interface ContentPart {
    data class Text(val text: String, val hidden: Boolean = false) : ContentPart
    data class Reasoning(
        val thinking: String,
        val signature: String = "",
        val startedAt: Long = 0,
        val finishedAt: Long = 0,
    ) : ContentPart

    data class ToolCall(
        val id: String,
        val name: String,
        val input: String,
        val type: String = "",
        val finished: Boolean = false,
        val startedAtMs: Long = 0,
    ) : ContentPart

    data class ToolResult(
        val toolCallId: String,
        val name: String,
        val content: String,
        val data: String = "",
        val mimeType: String = "",
        val metadata: String = "",
        val isError: Boolean = false,
        val outcome: String = "",
        val finishedAtMs: Long = 0,
    ) : ContentPart

    data class Finish(
        val reason: String,
        val time: Long = 0,
        val message: String = "",
        val details: String = "",
    ) : ContentPart

    data class ImageUrl(val url: String, val detail: String = "") : ContentPart
    data class Binary(val path: String, val mimeType: String, val dataBase64: String) : ContentPart
    data class ShellCommand(val command: String, val output: String, val exitCode: Int) : ContentPart
    data class SubAgentReport(
        val label: String,
        val output: String,
        val failed: Boolean = false,
        val model: String = "",
        val job: String = "",
    ) : ContentPart

    data class Unknown(val type: String, val raw: JsonElement) : ContentPart
}

@Serializable
private data class TextPartDto(val text: String = "", val hidden: Boolean = false)

@Serializable
private data class ReasoningPartDto(
    val thinking: String = "",
    val signature: String = "",
    @SerialName("started_at") val startedAt: Long = 0,
    @SerialName("finished_at") val finishedAt: Long = 0,
)

@Serializable
private data class ToolCallPartDto(
    val id: String = "",
    val name: String = "",
    val input: String = "",
    val type: String = "",
    val finished: Boolean = false,
    @SerialName("started_at_ms") val startedAtMs: Long = 0,
)

@Serializable
private data class ToolResultPartDto(
    @SerialName("tool_call_id") val toolCallId: String = "",
    val name: String = "",
    val content: String = "",
    val data: String = "",
    @SerialName("mime_type") val mimeType: String = "",
    val metadata: String = "",
    @SerialName("is_error") val isError: Boolean = false,
    val outcome: String = "",
    @SerialName("finished_at_ms") val finishedAtMs: Long = 0,
)

@Serializable
private data class FinishPartDto(
    val reason: String = "",
    val time: Long = 0,
    val message: String = "",
    val details: String = "",
)

@Serializable
private data class ImageUrlPartDto(val url: String = "", val detail: String = "")

// NOTE: Crush proto BinaryContent has no json tags -> PascalCase JSON keys!
@Serializable
private data class BinaryPartDto(
    @SerialName("Path") val path: String = "",
    @SerialName("MIMEType") val mimeType: String = "",
    @SerialName("Data") val data: String = "",
)

@Serializable
private data class ShellCommandPartDto(
    val command: String = "",
    val output: String = "",
    @SerialName("exit_code") val exitCode: Int = 0,
)

@Serializable
private data class SubAgentReportPartDto(
    val label: String = "",
    val output: String = "",
    val failed: Boolean = false,
    val model: String = "",
    val job: String = "",
)

fun RawContentPart.toTyped(): ContentPart = runCatching {
    when (type) {
        "text" -> CrushJson.decodeFromJsonElement<TextPartDto>(data).let {
            ContentPart.Text(it.text, it.hidden)
        }
        "reasoning" -> CrushJson.decodeFromJsonElement<ReasoningPartDto>(data).let {
            ContentPart.Reasoning(it.thinking, it.signature, it.startedAt, it.finishedAt)
        }
        "tool_call" -> CrushJson.decodeFromJsonElement<ToolCallPartDto>(data).let {
            ContentPart.ToolCall(it.id, it.name, it.input, it.type, it.finished, it.startedAtMs)
        }
        "tool_result" -> CrushJson.decodeFromJsonElement<ToolResultPartDto>(data).let {
            ContentPart.ToolResult(
                it.toolCallId, it.name, it.content, it.data, it.mimeType,
                it.metadata, it.isError, it.outcome, it.finishedAtMs,
            )
        }
        "finish" -> CrushJson.decodeFromJsonElement<FinishPartDto>(data).let {
            ContentPart.Finish(it.reason, it.time, it.message, it.details)
        }
        "image_url" -> CrushJson.decodeFromJsonElement<ImageUrlPartDto>(data).let {
            ContentPart.ImageUrl(it.url, it.detail)
        }
        "binary" -> CrushJson.decodeFromJsonElement<BinaryPartDto>(data).let {
            ContentPart.Binary(it.path, it.mimeType, it.data)
        }
        "shell_command" -> CrushJson.decodeFromJsonElement<ShellCommandPartDto>(data).let {
            ContentPart.ShellCommand(it.command, it.output, it.exitCode)
        }
        "sub_agent_report" -> CrushJson.decodeFromJsonElement<SubAgentReportPartDto>(data).let {
            ContentPart.SubAgentReport(it.label, it.output, it.failed, it.model, it.job)
        }
        else -> ContentPart.Unknown(type, data)
    }
}.getOrElse { ContentPart.Unknown(type, data) }

@Serializable
data class Message(
    val id: String = "",
    val role: String = "", // "user" | "assistant" | "system" | "tool"
    @SerialName("session_id") val sessionId: String = "",
    val parts: List<RawContentPart> = emptyList(),
    val model: String = "",
    @SerialName("model_name") val modelName: String = "",
    val provider: String = "",
    @SerialName("prism_model_id") val prismModelId: String = "",
    @SerialName("prism_model_name") val prismModelName: String = "",
    @SerialName("prism_model_effort_id") val prismModelEffortId: String = "",
    @SerialName("prism_model_effort_name") val prismModelEffortName: String = "",
    @SerialName("prism_hypercredit_savings") val prismHypercreditSavings: Double = 0.0,
    @SerialName("prism_dollar_savings") val prismDollarSavings: Double = 0.0,
    @SerialName("created_at") val createdAt: Long = 0,
    @SerialName("updated_at") val updatedAt: Long = 0,
    @SerialName("is_summary_message") val isSummaryMessage: Boolean = false,
) {
    fun typedParts(): List<ContentPart> = parts.map { it.toTyped() }
}

@Serializable
data class Attachment(
    @SerialName("file_path") val filePath: String,
    @SerialName("file_name") val fileName: String,
    @SerialName("mime_type") val mimeType: String,
    val content: String, // base64
)

@Serializable
data class FileVersion(
    val id: String = "",
    @SerialName("session_id") val sessionId: String = "",
    val path: String = "",
    val content: String = "",
    val version: Long = 0,
    @SerialName("created_at") val createdAt: Long = 0,
    @SerialName("updated_at") val updatedAt: Long = 0,
)

@Serializable
data class FileTrackerReadRequest(
    @SerialName("session_id") val sessionId: String,
    val path: String,
)

// ---------------------------------------------------------------------------
// Agent Execution, Queue, Compaction & Shell
// ---------------------------------------------------------------------------

@Serializable
data class AgentInfo(
    @SerialName("is_busy") val isBusy: Boolean = false,
    @SerialName("is_ready") val isReady: Boolean = false,
    val model: CatwalkModel? = null,
    @SerialName("model_cfg") val modelCfg: SelectedModel? = null,
    @SerialName("main_agent") val mainAgent: String = "coder", // "coder" | "plan" | "task"
)

@Serializable
data class AgentSession(
    val id: String = "",
    @SerialName("parent_session_id") val parentSessionId: String = "",
    val title: String = "",
    @SerialName("message_count") val messageCount: Int = 0,
    @SerialName("prompt_tokens") val promptTokens: Long = 0,
    @SerialName("completion_tokens") val completionTokens: Long = 0,
    @SerialName("estimated_usage") val estimatedUsage: Boolean = false,
    @SerialName("summary_message_id") val summaryMessageId: String = "",
    val cost: Double = 0.0,
    val todos: List<TodoItem> = emptyList(),
    val channel: String = "",
    @SerialName("created_at") val createdAt: Long = 0,
    @SerialName("updated_at") val updatedAt: Long = 0,
    @SerialName("is_busy") val isBusy: Boolean = false,
    @SerialName("attached_clients") val attachedClients: Int = 0,
    val model: CatwalkModel? = null,
    @SerialName("model_cfg") val modelCfg: SelectedModel? = null,
)

@Serializable
data class AgentMessage(
    @SerialName("hidden_user_message") val hiddenUserMessage: Boolean = false,
    @SerialName("session_id") val sessionId: String,
    @SerialName("run_id") val runId: String? = null,
    val prompt: String,
    val attachments: List<Attachment>? = null,
)

@Serializable
data class AgentInitRequest(
    @EncodeDefault val interactive: Boolean = true,
)

@Serializable
data class AgentSetMainRequest(
    @SerialName("agent_id") val agentId: String, // "coder" | "plan"
)

@Serializable
data class AgentSetSessionModelRequest(
    val model: SelectedModel,
)

@Serializable
data class SessionNote(
    val text: String,
)

@Serializable
data class SessionSummarizeRequest(
    val instructions: String? = null,
)

@Serializable
data class SummarizePreview(
    @SerialName("checkpoint_id") val checkpointId: String = "",
    @SerialName("cut_id") val cutId: String = "",
    val text: String = "",
    val replaced: Int = 0,
    val kept: Int = 0,
    @SerialName("prompt_tokens") val promptTokens: Long = 0,
    @SerialName("decay_budget") val decayBudget: Long = 0,
)

@Serializable
data class ShellCommandRequest(
    @SerialName("session_id") val sessionId: String,
    val command: String,
    @SerialName("term_width") val termWidth: Int? = null,
    @SerialName("is_first_message") val isFirstMessage: Boolean = false,
)

@Serializable
data class ShellCommandResponse(
    val output: String = "",
    @SerialName("exit_code") val exitCode: Int = 0,
)

@Serializable
data class ShellCommandRecord(
    val command: String,
    val output: String,
    @SerialName("exit_code") val exitCode: Int,
)

@Serializable
data class RunComplete(
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("run_id") val runId: String = "",
    @SerialName("message_id") val messageId: String = "",
    val text: String = "",
    val error: String = "",
    val cancelled: Boolean = false,
)

@Serializable
data class AgentEvent(
    val type: String = "", // error | response | summarize | agent_finished | re_authenticate | aws_sso_auth | aws_sso_auth_result
    val message: Message? = null,
    val error: String = "",
    @SerialName("run_id") val runId: String = "",
    @SerialName("provider_id") val providerId: String = "",
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("session_title") val sessionTitle: String = "",
    val progress: String = "",
    val done: Boolean = false,
    @SerialName("aws_sso_command") val awsSsoCommand: String = "",
    @SerialName("aws_sso_url") val awsSsoUrl: String = "",
)

@Serializable
data class ToolProgress(
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("tool_call_id") val toolCallId: String = "",
    @SerialName("shell_id") val shellId: String = "",
    val output: String = "",
)

// ---------------------------------------------------------------------------
// Permissions, Questions, Pinentry, SSH & Terminal
// ---------------------------------------------------------------------------

// CRITICAL WIRE QUIRK: `params` MUST always be serialized in JSON (even as null),
// otherwise Crush server's PermissionRequest.UnmarshalJSON returns 400 Bad Request!
@Serializable
data class PermissionRequest(
    val id: String = "",
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("tool_call_id") val toolCallId: String = "",
    @SerialName("tool_name") val toolName: String = "",
    val description: String = "",
    val action: String = "",
    @EncodeDefault val params: JsonElement = JsonNull,
    val path: String = "",
    val danger: String = "",
)

@Serializable
data class PermissionGrant(
    val permission: PermissionRequest,
    val action: String, // "allow" | "allow_session" | "deny"
)

@Serializable
data class PermissionGrantResponse(
    val resolved: Boolean = false,
)

@Serializable
data class PermissionNotification(
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("tool_call_id") val toolCallId: String = "",
    val granted: Boolean = false,
    val denied: Boolean = false,
    val cancelled: Boolean = false,
)

@Serializable
data class PermissionModePayload(
    val mode: String = PermissionMode.NORMAL,
)

@Serializable
data class QuestionChoice(
    val id: String = "",
    val label: String = "",
    val description: String = "",
)

@Serializable
data class QuestionItem(
    val id: String = "",
    val type: String = "free_text", // "yes_no" | "single_choice" | "multi_choice" | "free_text"
    val label: String = "",
    val question: String = "",
    val description: String = "",
    val choices: List<QuestionChoice> = emptyList(),
)

@Serializable
data class QuestionRequest(
    val id: String = "",
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("tool_call_id") val toolCallId: String = "",
    val questions: List<QuestionItem> = emptyList(),
    @SerialName("confirm_title") val confirmTitle: String = "",
    @SerialName("confirm_description") val confirmDescription: String = "",
)

@Serializable
data class QuestionResponseItem(
    @SerialName("request_id") val requestId: String,
    @SerialName("selected_ids") val selectedIds: List<String>? = null,
    @SerialName("fill_in_text") val fillInText: String? = null,
    val yes: Boolean? = null,
    val notes: Map<String, String>? = null,
)

@Serializable
data class QuestionAnswer(
    @SerialName("batch_request_id") val batchRequestId: String,
    val responses: List<QuestionResponseItem>,
)

@Serializable
data class QuestionCancel(
    @SerialName("batch_request_id") val batchRequestId: String = "",
)

@Serializable
data class QuestionAnswerResponse(
    val resolved: Boolean = false,
)

@Serializable
data class QuestionNotification(
    @SerialName("batch_id") val batchId: String = "",
    @SerialName("session_id") val sessionId: String = "",
)

@Serializable
data class PinentryKeyInfo(
    @SerialName("card_number") val cardNumber: String = "",
    @SerialName("key_id") val keyId: String = "",
    val fingerprint: String = "",
    val holder: String = "",
)

@Serializable
data class PinentryPromptRequest(
    val id: String = "",
    val prompt: String = "",
    val key: PinentryKeyInfo? = null,
    val kind: String = "passphrase", // "passphrase" | "pin"
    @SerialName("retry_count") val retryCount: Int = 0,
    val error: String = "",
)

@Serializable
data class PinentryAnswer(
    @SerialName("request_id") val requestId: String,
    val secret: String,
)

@Serializable
data class PinentryCancel(
    @SerialName("request_id") val requestId: String,
)

@Serializable
data class PinentryResponse(
    val resolved: Boolean = false,
)

@Serializable
data class PinentryNotification(
    @SerialName("request_id") val requestId: String = "",
)

@Serializable
data class SSHPromptRequest(
    val id: String = "",
    val prompt: String = "",
    @SerialName("key_info") val keyInfo: String = "",
    val kind: String = "password", // "password" | "confirm" | "touch"
    val title: String = "",
    val message: String = "",
)

@Serializable
data class SSHAnswer(
    @SerialName("request_id") val requestId: String,
    val secret: String,
)

@Serializable
data class SSHCancel(
    @SerialName("request_id") val requestId: String,
)

@Serializable
data class SSHResponse(
    val resolved: Boolean = false,
)

@Serializable
data class SSHNotification(
    @SerialName("request_id") val requestId: String = "",
)

@Serializable
data class TerminalCall(
    val id: String = "",
    @SerialName("client_id") val clientId: String = "",
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("tool_call_id") val toolCallId: String = "",
    val op: String = "",
    val params: JsonElement? = null,
)

@Serializable
data class TerminalResult(
    @SerialName("call_id") val callId: String,
    val content: String = "",
    val metadata: String = "",
    @SerialName("is_error") val isError: Boolean = false,
)

@Serializable
data class TerminalResponse(
    val resolved: Boolean = false,
)

// ---------------------------------------------------------------------------
// Config, Models & Providers
// ---------------------------------------------------------------------------

object ConfigScope {
    const val GLOBAL = 0
    const val WORKSPACE = 1
}

@Serializable
data class ModelPricing(
    val input: Double = 0.0,
    val output: Double = 0.0,
    @SerialName("cache_create") val cacheCreate: Double = 0.0,
    @SerialName("cache_hit") val cacheHit: Double = 0.0,
)

@Serializable
data class EffortLevel(
    val value: String = "",
    val display: String = "",
)

@Serializable
data class ModelReasoning(
    val thinking: String = "",
    @SerialName("effort_levels") val effortLevels: List<EffortLevel> = emptyList(),
    @SerialName("default_effort_level") val defaultEffortLevel: String = "",
)

@Serializable
data class ModelCapabilities(
    val vision: Boolean = false,
    val audio: Boolean = false,
)

@Serializable
data class CatwalkModel(
    val id: String = "",
    val type: String = "",
    val name: String = "",
    val pricing: ModelPricing? = null,
    @SerialName("context_window") val contextWindow: Long = 0,
    @SerialName("default_max_tokens") val defaultMaxTokens: Long = 0,
    val reasoning: ModelReasoning? = null,
    val capabilities: ModelCapabilities? = null,
    @SerialName("max_attachments") val maxAttachments: Int = 0,
)

@Serializable
data class CatwalkProvider(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    @SerialName("api_key") val apiKey: String = "",
    @SerialName("api_endpoint") val apiEndpoint: String = "",
    @SerialName("default_large_model_id") val defaultLargeModelId: String = "",
    @SerialName("default_small_model_id") val defaultSmallModelId: String = "",
    val models: List<CatwalkModel> = emptyList(),
)

@Serializable
data class SelectedModel(
    val model: String = "",
    val provider: String = "",
    @SerialName("reasoning_effort") val reasoningEffort: String? = null,
    val think: Boolean? = null,
    @SerialName("max_tokens") val maxTokens: Long? = null,
    val temperature: Double? = null,
    @SerialName("top_p") val topP: Double? = null,
    @SerialName("top_k") val topK: Long? = null,
    @SerialName("frequency_penalty") val frequencyPenalty: Double? = null,
    @SerialName("presence_penalty") val presencePenalty: Double? = null,
    @SerialName("provider_options") val providerOptions: JsonObject? = null,
)

@Serializable
data class OAuthToken(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = "",
    @SerialName("id_token") val idToken: String = "",
    @SerialName("account_id") val accountId: String = "",
    @SerialName("expires_in") val expiresIn: Int = 0,
    @SerialName("expires_at") val expiresAt: Long = 0,
    @SerialName("no_expiry") val noExpiry: Boolean = false,
)

@Serializable
data class ProviderConfig(
    val id: String = "",
    val name: String = "",
    @SerialName("base_url") val baseUrl: String = "",
    val type: String = "",
    @SerialName("api_key") val apiKey: String = "",
    val oauth: OAuthToken? = null,
    val disable: Boolean = false,
    @SerialName("flat_rate") val flatRate: Boolean = false,
    val models: List<CatwalkModel> = emptyList(),
)

@Serializable
data class CrushOptions(
    @SerialName("context_paths") val contextPaths: List<String> = emptyList(),
    @SerialName("skills_paths") val skillsPaths: List<String> = emptyList(),
    val debug: Boolean = false,
    @SerialName("debug_lsp") val debugLsp: Boolean = false,
    @SerialName("disable_auto_summarize") val disableAutoSummarize: Boolean = false,
    @SerialName("auto_summarize_threshold") val autoSummarizeThreshold: Int? = null,
    @SerialName("data_directory") val dataDirectory: String = "",
    @SerialName("disabled_tools") val disabledTools: List<String> = emptyList(),
    @SerialName("disabled_skills") val disabledSkills: List<String> = emptyList(),
    @SerialName("initialize_as") val initializeAs: String = "",
    @SerialName("default_mode") val defaultMode: String = "",
)

@Serializable
data class CrushPermissionsConfig(
    @SerialName("allowed_tools") val allowedTools: List<String> = emptyList(),
    @SerialName("blocked_commands") val blockedCommands: List<String> = emptyList(),
    @SerialName("allowed_commands") val allowedCommands: List<String> = emptyList(),
    @SerialName("safe_commands") val safeCommands: List<String> = emptyList(),
)

@Serializable
data class CrushConfig(
    val models: Map<String, SelectedModel> = emptyMap(),
    val providers: Map<String, ProviderConfig> = emptyMap(),
    val options: CrushOptions? = null,
    val permissions: CrushPermissionsConfig? = null,
    val mcp: Map<String, JsonObject> = emptyMap(),
    val lsp: Map<String, JsonObject> = emptyMap(),
)

@Serializable
data class ConfigSetRequest(
    @EncodeDefault val scope: Int = ConfigScope.WORKSPACE,
    val key: String,
    val value: JsonElement,
)

@Serializable
data class ConfigRemoveRequest(
    @EncodeDefault val scope: Int = ConfigScope.WORKSPACE,
    val key: String,
)

@Serializable
data class ConfigModelRequest(
    @EncodeDefault val scope: Int = ConfigScope.WORKSPACE,
    @SerialName("model_type") val modelType: String, // "large" | "small"
    val model: SelectedModel,
)

@Serializable
data class ConfigCompactRequest(
    @EncodeDefault val scope: Int = ConfigScope.WORKSPACE,
    @EncodeDefault val enabled: Boolean = true,
)

@Serializable
data class ConfigProviderKeyRequest(
    @EncodeDefault val scope: Int = ConfigScope.GLOBAL,
    @SerialName("provider_id") val providerId: String,
    @EncodeDefault val kind: String = "string", // "string" | "oauth"
    @SerialName("api_key") val apiKey: JsonElement,
) {
    companion object {
        fun stringKey(scope: Int, providerId: String, key: String) = ConfigProviderKeyRequest(
            scope = scope,
            providerId = providerId,
            kind = "string",
            apiKey = JsonPrimitive(key),
        )
    }
}

@Serializable
data class ConfigRefreshOAuthRequest(
    @EncodeDefault val scope: Int = ConfigScope.GLOBAL,
    @SerialName("provider_id") val providerId: String,
)

@Serializable
data class ImportCopilotResponse(
    val token: OAuthToken? = null,
    val success: Boolean = false,
)

@Serializable
data class ProjectNeedsInitResponse(
    @SerialName("needs_init") val needsInit: Boolean = false,
)

@Serializable
data class ProjectInitPromptResponse(
    val prompt: String = "",
)

// ---------------------------------------------------------------------------
// LSP Servers
// ---------------------------------------------------------------------------

object LspState {
    const val UNSTARTED = 0
    const val STARTING = 1
    const val READY = 2
    const val ERROR = 3
    const val STOPPED = 4
    const val DISABLED = 5

    fun label(state: Int): String = when (state) {
        UNSTARTED -> "Unstarted"
        STARTING -> "Starting"
        READY -> "Ready"
        ERROR -> "Error"
        STOPPED -> "Stopped"
        DISABLED -> "Disabled"
        else -> "State($state)"
    }
}

@Serializable
data class LSPClientInfo(
    val name: String = "",
    val state: Int = 0,
    val error: String = "",
    @SerialName("diagnostic_count") val diagnosticCount: Int = 0,
    @SerialName("connected_at") val connectedAt: String = "",
)

@Serializable
data class LSPEvent(
    val type: String = "", // "state_changed" | "diagnostics_changed"
    val name: String = "",
    val state: Int = 0,
    val error: String = "",
    @SerialName("diagnostic_count") val diagnosticCount: Int = 0,
)

@Serializable
data class LSPPosition(
    val line: Int = 0,
    val character: Int = 0,
)

@Serializable
data class LSPRange(
    val start: LSPPosition = LSPPosition(),
    val end: LSPPosition = LSPPosition(),
)

@Serializable
data class LSPDiagnostic(
    val range: LSPRange = LSPRange(),
    val severity: Int = 1, // 1=Error, 2=Warning, 3=Info, 4=Hint
    val source: String = "",
    val message: String = "",
)

@Serializable
data class LSPDiagnosticCounts(
    val error: Int = 0,
    val warning: Int = 0,
    val information: Int = 0,
    val hint: Int = 0,
)

@Serializable
data class LSPStartRequest(
    val path: String,
)

// ---------------------------------------------------------------------------
// MCP Servers
// ---------------------------------------------------------------------------

@Serializable
data class MCPClientInfo(
    val name: String = "",
    val state: String = "disabled", // "disabled" | "starting" | "connected" | "error" | "needs auth"
    val error: String = "",
    @SerialName("tool_count") val toolCount: Int = 0,
    @SerialName("prompt_count") val promptCount: Int = 0,
    @SerialName("resource_count") val resourceCount: Int = 0,
    @SerialName("connected_at") val connectedAt: String = "",
    val channel: Boolean = false,
    @SerialName("channel_opt_in") val channelOptIn: Boolean = false,
    @SerialName("channel_capable") val channelCapable: Boolean = false,
)

@Serializable
data class MCPEvent(
    val type: String = "",
    val name: String = "",
    val state: String = "",
    val error: String = "",
    @SerialName("tool_count") val toolCount: Int = 0,
    @SerialName("prompt_count") val promptCount: Int = 0,
    @SerialName("resource_count") val resourceCount: Int = 0,
    @SerialName("channel_message") val channelMessage: String = "",
)

@Serializable
data class MCPPromptArgument(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val required: Boolean = false,
)

@Serializable
data class MCPPrompt(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    @SerialName("prompt_id") val promptId: String = "",
    @SerialName("client_id") val clientId: String = "",
    val arguments: List<MCPPromptArgument> = emptyList(),
)

@Serializable
data class MCPNameRequest(
    val name: String,
)

@Serializable
data class MCPGetPromptRequest(
    @SerialName("client_id") val clientId: String,
    @SerialName("prompt_id") val promptId: String,
    val args: Map<String, String> = emptyMap(),
)

@Serializable
data class MCPGetPromptResponse(
    val prompt: String = "",
)

@Serializable
data class MCPReadResourceRequest(
    val name: String,
    val uri: String,
)

@Serializable
data class MCPResourceContents(
    val uri: String = "",
    @SerialName("mime_type") val mimeType: String = "",
    val text: String = "",
    val blob: String = "",
)

@Serializable
data class MCPPendingAuthServer(
    val name: String = "",
    val url: String = "",
)

@Serializable
data class MCPAuthResponse(
    @SerialName("auth_url") val authUrl: String = "",
)

@Serializable
data class MCPSetServerDisabledRequest(
    val name: String,
    val disabled: Boolean,
)

// ---------------------------------------------------------------------------
// Skills
// ---------------------------------------------------------------------------

@Serializable
data class SkillState(
    val name: String = "",
    val path: String = "",
    val state: Int = 0, // 0=Normal, 1=Error
    val error: String = "",
)

@Serializable
data class SkillsEvent(
    val states: List<SkillState> = emptyList(),
)

@Serializable
data class SkillInfo(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val label: String = "",
    val source: String = "",
    @SerialName("user_invocable") val userInvocable: Boolean = false,
)

@Serializable
data class ReadSkillRequest(
    @SerialName("skill_id") val skillId: String,
)

@Serializable
data class SkillReadMeta(
    val name: String = "",
    val description: String = "",
    val source: String = "",
    val builtin: Boolean = false,
)

@Serializable
data class ReadSkillResponse(
    val content: String = "", // base64
    val result: SkillReadMeta? = null,
)

@Serializable
data class SkillSetDisabledRequest(
    val name: String,
    val disabled: Boolean,
)

// ---------------------------------------------------------------------------
// SSE Envelope & Typed Events (All 23 PayloadTypes)
// ---------------------------------------------------------------------------

@Serializable
data class SseInnerEnvelope(
    val type: String = "", // "created" | "updated" | "deleted"
    val payload: JsonElement = JsonNull,
)

@Serializable
data class SseOuterEnvelope(
    val type: String = "",
    val payload: SseInnerEnvelope = SseInnerEnvelope(),
)

sealed interface CrushEvent {
    val eventKind: String // "created" | "updated" | "deleted"
    val rawType: String

    data class SessionEvt(override val eventKind: String, val session: Session) : CrushEvent {
        override val rawType = "session"
    }
    data class MessageEvt(override val eventKind: String, val message: Message) : CrushEvent {
        override val rawType = "message"
    }
    data class RunCompleteEvt(override val eventKind: String, val data: RunComplete) : CrushEvent {
        override val rawType = "run_complete"
    }
    data class AgentEvt(override val eventKind: String, val data: AgentEvent) : CrushEvent {
        override val rawType = "agent_event"
    }
    data class ToolProgressEvt(override val eventKind: String, val data: ToolProgress) : CrushEvent {
        override val rawType = "tool_progress"
    }
    data class PermissionReqEvt(override val eventKind: String, val data: PermissionRequest) : CrushEvent {
        override val rawType = "permission_request"
    }
    data class PermissionNotifEvt(override val eventKind: String, val data: PermissionNotification) : CrushEvent {
        override val rawType = "permission_notification"
    }
    data class PermissionModeEvt(override val eventKind: String, val mode: String) : CrushEvent {
        override val rawType = "permission_mode_changed"
    }
    data class QuestionReqEvt(override val eventKind: String, val data: QuestionRequest) : CrushEvent {
        override val rawType = "question_batch_request"
    }
    data class QuestionNotifEvt(override val eventKind: String, val data: QuestionNotification) : CrushEvent {
        override val rawType = "question_batch_notification"
    }
    data class PinentryReqEvt(override val eventKind: String, val data: PinentryPromptRequest) : CrushEvent {
        override val rawType = "pinentry_prompt_request"
    }
    data class PinentryNotifEvt(override val eventKind: String, val data: PinentryNotification) : CrushEvent {
        override val rawType = "pinentry_prompt_notification"
    }
    data class SshReqEvt(override val eventKind: String, val data: SSHPromptRequest) : CrushEvent {
        override val rawType = "ssh_prompt_request"
    }
    data class SshNotifEvt(override val eventKind: String, val data: SSHNotification) : CrushEvent {
        override val rawType = "ssh_prompt_notification"
    }
    data class TerminalCallEvt(override val eventKind: String, val data: TerminalCall) : CrushEvent {
        override val rawType = "terminal_call"
    }
    data class FileEvt(override val eventKind: String, val data: FileVersion) : CrushEvent {
        override val rawType = "file"
    }
    data class LspEvt(override val eventKind: String, val data: LSPEvent) : CrushEvent {
        override val rawType = "lsp_event"
    }
    data class McpEvt(override val eventKind: String, val data: MCPEvent) : CrushEvent {
        override val rawType = "mcp_event"
    }
    data class SkillsEvt(override val eventKind: String, val data: SkillsEvent) : CrushEvent {
        override val rawType = "skills_event"
    }
    data class ConfigChangedEvt(override val eventKind: String, val data: ConfigChanged) : CrushEvent {
        override val rawType = "config_changed"
    }
    data class HostThemeEvt(override val eventKind: String, val data: HostThemeState) : CrushEvent {
        override val rawType = "host_theme"
    }
    data class ClientSessionEvt(override val eventKind: String, val data: ClientSession) : CrushEvent {
        override val rawType = "client_session"
    }
    data class UpdateAvailableEvt(override val eventKind: String, val data: UpdateAvailable) : CrushEvent {
        override val rawType = "update_available"
    }
    data class UnknownEvt(override val rawType: String, override val eventKind: String, val raw: JsonElement) : CrushEvent
}

fun parseSseEventLine(jsonLine: String): CrushEvent? {
    val outer = runCatching { CrushJson.decodeFromString<SseOuterEnvelope>(jsonLine) }.getOrNull()
        ?: return null
    val kind = outer.payload.type
    val p = outer.payload.payload
    return runCatching {
        when (outer.type) {
            "session" -> CrushEvent.SessionEvt(kind, CrushJson.decodeFromJsonElement(p))
            "message" -> CrushEvent.MessageEvt(kind, CrushJson.decodeFromJsonElement(p))
            "run_complete" -> CrushEvent.RunCompleteEvt(kind, CrushJson.decodeFromJsonElement(p))
            "agent_event" -> CrushEvent.AgentEvt(kind, CrushJson.decodeFromJsonElement(p))
            "tool_progress" -> CrushEvent.ToolProgressEvt(kind, CrushJson.decodeFromJsonElement(p))
            "permission_request" -> CrushEvent.PermissionReqEvt(kind, CrushJson.decodeFromJsonElement(p))
            "permission_notification" -> CrushEvent.PermissionNotifEvt(kind, CrushJson.decodeFromJsonElement(p))
            "permission_mode_changed" -> CrushEvent.PermissionModeEvt(
                kind,
                CrushJson.decodeFromJsonElement<PermissionModePayload>(p).mode,
            )
            "question_batch_request" -> CrushEvent.QuestionReqEvt(kind, CrushJson.decodeFromJsonElement(p))
            "question_batch_notification" -> CrushEvent.QuestionNotifEvt(kind, CrushJson.decodeFromJsonElement(p))
            "pinentry_prompt_request" -> CrushEvent.PinentryReqEvt(kind, CrushJson.decodeFromJsonElement(p))
            "pinentry_prompt_notification" -> CrushEvent.PinentryNotifEvt(kind, CrushJson.decodeFromJsonElement(p))
            "ssh_prompt_request" -> CrushEvent.SshReqEvt(kind, CrushJson.decodeFromJsonElement(p))
            "ssh_prompt_notification" -> CrushEvent.SshNotifEvt(kind, CrushJson.decodeFromJsonElement(p))
            "terminal_call" -> CrushEvent.TerminalCallEvt(kind, CrushJson.decodeFromJsonElement(p))
            "file" -> CrushEvent.FileEvt(kind, CrushJson.decodeFromJsonElement(p))
            "lsp_event" -> CrushEvent.LspEvt(kind, CrushJson.decodeFromJsonElement(p))
            "mcp_event" -> CrushEvent.McpEvt(kind, CrushJson.decodeFromJsonElement(p))
            "skills_event" -> CrushEvent.SkillsEvt(kind, CrushJson.decodeFromJsonElement(p))
            "config_changed" -> CrushEvent.ConfigChangedEvt(kind, CrushJson.decodeFromJsonElement(p))
            "host_theme" -> CrushEvent.HostThemeEvt(kind, CrushJson.decodeFromJsonElement(p))
            "client_session" -> CrushEvent.ClientSessionEvt(kind, CrushJson.decodeFromJsonElement(p))
            "update_available" -> CrushEvent.UpdateAvailableEvt(kind, CrushJson.decodeFromJsonElement(p))
            else -> CrushEvent.UnknownEvt(outer.type, kind, p)
        }
    }.getOrElse {
        CrushEvent.UnknownEvt(outer.type, kind, p)
    }
}
