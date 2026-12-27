@file:OptIn(ExperimentalSerializationApi::class)

package com.crushdroid.api

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// =============================================================================
// Crush Bot Coordinator Models (/v1/bot/...)
//
// NOTE on wire casing:
// Most structs in Temp/crush/internal/bot carry snake_case json tags, EXCEPT:
// - botctx.SegmentContextBudget & SegmentRebuildShares (PascalCase, no tags)
// - bot.SpaceContextDocument (PascalCase, no tags)
// - store.TermMatch returned by GET /v1/bot/search (PascalCase, no tags)
// =============================================================================

@Serializable
data class BotRebuildShares(
    @SerialName("Summary") val summary: Int = 0,
    @SerialName("RecentTurns") val recentTurns: Int = 0,
    @SerialName("UserWords") val userWords: Int = 0,
    @SerialName("Ledger") val ledger: Int = 0,
    @SerialName("Spaces") val spaces: Int = 0,
    @SerialName("Status") val status: Int = 0,
)

@Serializable
data class BotSegmentContextBudget(
    @SerialName("ContextWindow") val contextWindow: Int = 0,
    @SerialName("OutputReserve") val outputReserve: Int = 0,
    @SerialName("EffectiveWindow") val effectiveWindow: Int = 0,
    @SerialName("SoftLine") val softLine: Int = 0,
    @SerialName("HardLine") val hardLine: Int = 0,
    @SerialName("ProviderInputLimit") val providerInputLimit: Int = 0,
    @SerialName("RebuildBudget") val rebuildBudget: Int = 0,
    @SerialName("SegmentGrowth") val segmentGrowth: Int = 0,
    @SerialName("Shares") val shares: BotRebuildShares = BotRebuildShares(),
)

@Serializable
data class BotTurnStateLayers(
    @SerialName("system_prompt_tokens") val systemPromptTokens: Int = 0,
    @SerialName("memory_block_tokens") val memoryBlockTokens: Int = 0,
    @SerialName("handoff_header_tokens") val handoffHeaderTokens: Int = 0,
    @SerialName("retained_prefix_tokens") val retainedPrefixTokens: Int = 0,
    @SerialName("active_segment_tokens") val activeSegmentTokens: Int = 0,
)

@Serializable
data class BotStatusSnapshot(
    @SerialName("bot_name") val botName: String = "",
    @SerialName("main_session_id") val mainSessionId: String = "",
    @SerialName("segment_id") val segmentId: String = "",
    @SerialName("segment_started_at_ms") val segmentStartedAtMs: Long = 0L,
    @SerialName("last_turn_at_ms") val lastTurnAtMs: Long = 0L,
    val busy: Boolean = false,
    @SerialName("active_messages") val activeMessages: Int = 0,
    @SerialName("estimated_tokens") val estimatedTokens: Int = 0,
    val budget: BotSegmentContextBudget = BotSegmentContextBudget(),
    val layers: BotTurnStateLayers = BotTurnStateLayers(),
    @SerialName("spaces_count") val spacesCount: Int = 0,
    @SerialName("open_tasks_count") val openTasksCount: Int = 0,
    @SerialName("active_ledger_count") val activeLedgerCount: Int = 0,
    @SerialName("unread_inbox_count") val unreadInboxCount: Int = 0,
    @SerialName("memory_enabled") val memoryEnabled: Boolean = false,
    @SerialName("helper_agents") val helperAgents: Boolean = false,
    @SerialName("verdict_gate") val verdictGate: Boolean = false,
    @SerialName("review_checks") val reviewChecks: Boolean = false,
)

// ---------------------------------------------------------------------------
// Messages & Attachments
// ---------------------------------------------------------------------------

@Serializable
data class BotMessageAttachment(
    @SerialName("asset_id") val assetId: String = "",
    val name: String = "",
    val kind: String = "file", // "image" | "video" | "text" | "file"
    @SerialName("mime_type") val mimeType: String = "",
    val path: String = "",
    @SerialName("data_b64") val dataB64: String = "",
)

@Serializable
data class BotMessagePart(
    val type: String = "", // "text" | "thinking" | "tool_call" | "tool_result" | "image" | "video" | "file"
    val text: String = "",
    @SerialName("tool_call_id") val toolCallId: String = "",
    @SerialName("tool_name") val toolName: String = "",
    @SerialName("tool_input") val toolInput: String = "",
    @SerialName("tool_output") val toolOutput: String = "",
    @SerialName("is_error") val isError: Boolean = false,
    @SerialName("asset_id") val assetId: String = "",
    val name: String = "",
    @SerialName("mime_type") val mimeType: String = "",
    @SerialName("data_b64") val dataB64: String = "",
    val placeholder: Boolean = false,
)

@Serializable
data class BotMessage(
    val id: String = "",
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("segment_id") val segmentId: String = "",
    @SerialName("turn_id") val turnId: String = "",
    val seq: Long = 0L,
    val active: Boolean = true,
    val role: String = "", // "user" | "assistant" | "tool" | "compaction_summary" | "custom"
    @SerialName("custom_type") val customType: String = "",
    @SerialName("user_kind") val userKind: String = "", // "typed" | "questionnaire" | "report" | "system"
    val display: Boolean = true,
    val parts: List<BotMessagePart> = emptyList(),
    val attachments: List<BotMessageAttachment> = emptyList(),
    @SerialName("visible_text") val visibleText: String = "",
    @SerialName("space_id") val spaceId: String = "",
    @SerialName("task_id") val taskId: String = "",
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
    @SerialName("updated_at_ms") val updatedAtMs: Long = 0L,
    // Client-side optional metadata populated from live EventUserBubble
    val quoteQuestion: String = "",
) {
    fun displayBody(): String {
        if (visibleText.isNotBlank()) return visibleText
        return parts.filter { it.type == "text" && it.text.isNotBlank() }
            .joinToString("\n") { it.text }
    }
}

@Serializable
data class BotSendMessageRequest(
    @EncodeDefault val prompt: String,
    val attachments: List<BotMessageAttachment>? = null,
)

@Serializable
data class BotSendMessageResponse(
    @SerialName("session_id") val sessionId: String = "",
    val steered: Boolean = false,
    val accepted: Boolean = false,
)

@Serializable
data class BotCancelResponse(
    val cancelled: Boolean = false,
)

@Serializable
data class BotResetResponse(
    @SerialName("segment_id") val segmentId: String = "",
    val reset: Boolean = false,
)

@Serializable
data class BotBackupManifest(
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
    val reason: String = "",
    @SerialName("main_session_id") val mainSessionId: String = "",
    @SerialName("spaces_count") val spacesCount: Int = 0,
    @SerialName("tasks_count") val tasksCount: Int = 0,
    @SerialName("ledger_count") val ledgerCount: Int = 0,
    @SerialName("backup_dir") val backupDir: String = "",
)

@Serializable
data class BotInitializeResponse(
    @SerialName("main_session_id") val mainSessionId: String = "",
    val backup: BotBackupManifest? = null,
)

// ---------------------------------------------------------------------------
// Blocking ask_user Question
// ---------------------------------------------------------------------------

@Serializable
data class BotPendingQuestion(
    val id: String = "",
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("task_id") val taskId: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
)

@Serializable
data class BotAnswerQuestionRequest(
    @EncodeDefault val answer: String,
)

@Serializable
data class BotAnswerQuestionResponse(
    val answered: Boolean = false,
)

// ---------------------------------------------------------------------------
// Task Spaces & context.md
// ---------------------------------------------------------------------------

@Serializable
data class BotTaskSpace(
    val id: String = "",
    val name: String = "",
    val color: String = "",
    val goal: String = "",
    val projects: List<String> = emptyList(),
    @SerialName("context_revision") val contextRevision: String = "",
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
    @SerialName("updated_at_ms") val updatedAtMs: Long = 0L,
    @SerialName("last_active_at_ms") val lastActiveAtMs: Long = 0L,
)

@Serializable
data class BotCreateSpaceRequest(
    @EncodeDefault val name: String,
    @EncodeDefault val goal: String = "",
    val color: String? = null,
    val projects: List<String>? = null,
)

@Serializable
data class BotUpdateSpaceRequest(
    val name: String? = null,
    val goal: String? = null,
    val color: String? = null,
    val projects: List<String>? = null,
)

@Serializable
data class BotSpaceDetail(
    val space: BotTaskSpace = BotTaskSpace(),
    val tasks: List<BotAssignmentTask> = emptyList(),
)

@Serializable
data class BotSpaceContextDocument(
    @SerialName("SpaceID") val spaceId: String = "",
    @SerialName("Goal") val goal: String = "",
    @SerialName("Summary") val summary: String = "",
    @SerialName("Revision") val revision: String = "",
    @SerialName("SpaceDir") val spaceDir: String = "",
)

@Serializable
data class BotSpaceSectionPatch(
    @EncodeDefault val heading: String,
    @EncodeDefault val content: String,
)

@Serializable
data class BotWriteSpaceContextRequest(
    val revision: String? = null,
    val summary: String? = null,
    val sections: List<BotSpaceSectionPatch>? = null,
)

// ---------------------------------------------------------------------------
// Delegated Assignment Tasks
// ---------------------------------------------------------------------------

object BotTaskStatus {
    const val QUEUED = "queued"
    const val RUNNING = "running"
    const val WAITING_APPROVAL = "waiting_approval"
    const val WAITING_ANSWER = "waiting_answer"
    const val STOPPED = "stopped"
    const val ERROR = "error"
    const val REVIEWING = "reviewing"
    const val COMPLETED = "completed"
    const val CANCELLED = "cancelled"
    const val TAKEN_OVER = "taken_over"

    fun isOpen(status: String): Boolean =
        status != COMPLETED && status != CANCELLED && status != TAKEN_OVER
}

@Serializable
data class BotDoneWhenItem(
    val text: String = "",
    val kind: String = "", // "file_exists" | "contains" | "not_contains" | "heading"
    val file: String = "",
    val all: List<String> = emptyList(),
    val any: List<String> = emptyList(),
)

@Serializable
data class BotTaskAsset(
    val type: String = "", // "file" | "link"
    val role: String = "", // "deliverable" | "evidence"
    val src: String = "",
    val name: String = "",
)

@Serializable
data class BotAssignmentTask(
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("workspace_id") val workspaceId: String = "",
    @SerialName("workspace_dir") val workspaceDir: String = "",
    @SerialName("worktree_dir") val worktreeDir: String = "",
    @SerialName("worktree_branch") val worktreeBranch: String = "",
    @SerialName("space_id") val spaceId: String = "",
    @SerialName("assigner_session_id") val assignerSessionId: String = "",
    val title: String = "",
    val content: String = "",
    @SerialName("done_when") val doneWhen: List<BotDoneWhenItem> = emptyList(),
    @SerialName("user_words") val userWords: String = "",
    val status: String = BotTaskStatus.QUEUED,
    @SerialName("stop_by") val stopBy: String = "",
    @SerialName("close_reason") val closeReason: String = "",
    @SerialName("close_by") val closeBy: String = "",
    @SerialName("successor_session_id") val successorSessionId: String = "",
    @SerialName("review_of_session_id") val reviewOfSessionId: String = "",
    @SerialName("review_task_session_id") val reviewTaskSessionId: String = "",
    @SerialName("verdict_status") val verdictStatus: String = "",
    @SerialName("verdict_revision") val verdictRevision: Long = 0L,
    @SerialName("verdict_claimed_revision") val verdictClaimedRevision: Long = 0L,
    @SerialName("verdict_summary") val verdictSummary: String = "",
    val deliverables: List<BotTaskAsset> = emptyList(),
    val evidence: List<BotTaskAsset> = emptyList(),
    val conclusion: String = "",
    @SerialName("last_reply") val lastReply: String = "",
    @SerialName("last_error") val lastError: String = "",
    @SerialName("stalled_reason") val stalledReason: String = "",
    val revision: Long = 0L,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
    @SerialName("updated_at_ms") val updatedAtMs: Long = 0L,
    @SerialName("closed_at_ms") val closedAtMs: Long = 0L,
) {
    val isOpen: Boolean get() = BotTaskStatus.isOpen(status)
}

// ---------------------------------------------------------------------------
// Working-State Ledger
// ---------------------------------------------------------------------------

object BotLedgerKind {
    const val CORRECTION = "correction"
    const val CONSTRAINT = "constraint"
    const val OPEN_QUESTION = "open_question"
    const val CONTEXT_GAP = "context_gap"

    val all = listOf(CONSTRAINT, CORRECTION, OPEN_QUESTION, CONTEXT_GAP)
}

object BotLedgerStatus {
    const val ACTIVE = "active"
    const val SUPERSEDED = "superseded"
    const val DONE = "done"
}

@Serializable
data class BotWorkingStateEntry(
    val id: String = "",
    val kind: String = BotLedgerKind.CONSTRAINT,
    val scope: String = "global",
    val text: String = "",
    val replaces: String = "",
    @SerialName("expires_at_ms") val expiresAtMs: Long = 0L,
    val supersedes: String = "",
    val status: String = BotLedgerStatus.ACTIVE,
    @SerialName("close_reason") val closeReason: String = "",
    @SerialName("close_note") val closeNote: String = "",
    val inferred: Boolean = false,
    @SerialName("updated_by") val updatedBy: String = "",
    @SerialName("handoff_at_ms") val handoffAtMs: Long = 0L,
    @SerialName("source_message_id") val sourceMessageId: String = "",
    @SerialName("source_at_ms") val sourceAtMs: Long = 0L,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
    @SerialName("updated_at_ms") val updatedAtMs: Long = 0L,
    @SerialName("closed_at_ms") val closedAtMs: Long = 0L,
)

@Serializable
data class BotCreateLedgerRequest(
    @EncodeDefault val kind: String,
    @EncodeDefault val scope: String = "global",
    @EncodeDefault val text: String,
    val replaces: String? = null,
    @SerialName("expires_at_ms") val expiresAtMs: Long? = null,
)

@Serializable
data class BotUpdateLedgerRequest(
    @EncodeDefault val text: String,
)

// ---------------------------------------------------------------------------
// Isolated Memory & Full-History Recall Search
// ---------------------------------------------------------------------------

@Serializable
data class BotMemoryResponse(
    val enabled: Boolean = false,
    val content: String = "",
)

@Serializable
data class BotUpdateMemoryRequest(
    @EncodeDefault val content: String,
)

@Serializable
data class BotUpdateMemoryResponse(
    val updated: Boolean = false,
)

@Serializable
data class BotSearchHit(
    @SerialName("MessageID") val messageId: String = "",
    @SerialName("Body") val body: String = "",
    @SerialName("Role") val role: String = "",
    @SerialName("SpaceID") val spaceId: String = "",
    @SerialName("TaskID") val taskId: String = "",
    @SerialName("CreatedAtMs") val createdAtMs: Long = 0L,
)

// ---------------------------------------------------------------------------
// Bot Inbox & Peer-Bot Messaging (/v1/bot/inbox/...)
// ---------------------------------------------------------------------------

object BotInboxDirection {
    const val INBOUND = "inbound"
    const val OUTBOUND = "outbound"
}

object BotInboxStatus {
    const val UNREAD = "unread"
    const val READ = "read"
    const val ACTIONED = "actioned"
    const val ARCHIVED = "archived"
}

object BotInboxPriority {
    const val LOW = "low"
    const val NORMAL = "normal"
    const val HIGH = "high"
    const val URGENT = "urgent"

    val all = listOf(LOW, NORMAL, HIGH, URGENT)
}

object BotInboxTrustStatus {
    const val TRUSTED = "trusted"
    const val UNSIGNED = "unsigned"
    const val UNTRUSTED = "untrusted"
    const val INVALID = "invalid"
    const val SIGNED = "signed"
}

@Serializable
data class BotInboxMessage(
    val id: String = "",
    @SerialName("dedup_key") val dedupKey: String = "",
    val direction: String = BotInboxDirection.INBOUND,
    val source: String = "",
    val sender: String = "",
    @SerialName("sender_kind") val senderKind: String = "system", // "system" | "bot" | "human"
    val recipient: String = "",
    @SerialName("reply_to_url") val replyToURL: String = "",
    @SerialName("thread_id") val threadId: String = "",
    val subject: String = "",
    val body: String = "",
    val priority: String = BotInboxPriority.NORMAL,
    val status: String = BotInboxStatus.UNREAD,
    @SerialName("space_id") val spaceId: String = "",
    val metadata: Map<String, String> = emptyMap(),
    @SerialName("wake_bot") val wakeBot: Boolean = true,
    @SerialName("handled_note") val handledNote: String = "",
    val suspicious: Boolean = false,
    @SerialName("trust_status") val trustStatus: String = "",
    @SerialName("verified_key_label") val verifiedKeyLabel: String = "",
    @SerialName("verified_fingerprint") val verifiedFingerprint: String = "",
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
    @SerialName("read_at_ms") val readAtMs: Long = 0L,
    @SerialName("updated_at_ms") val updatedAtMs: Long = 0L,
)

@Serializable
data class BotDeliverInboxRequest(
    @SerialName("dedup_key") val dedupKey: String? = null,
    @EncodeDefault val source: String = "human",
    @EncodeDefault val sender: String = "user",
    @EncodeDefault @SerialName("sender_kind") val senderKind: String = "human",
    @SerialName("reply_to_url") val replyToURL: String? = null,
    @SerialName("thread_id") val threadId: String? = null,
    @EncodeDefault val subject: String = "",
    @EncodeDefault val body: String = "",
    @EncodeDefault val priority: String = BotInboxPriority.NORMAL,
    @SerialName("space_id") val spaceId: String? = null,
    val metadata: Map<String, String>? = null,
    @EncodeDefault @SerialName("wake_bot") val wakeBot: Boolean = true,
)

@Serializable
data class BotDeliverInboxResponse(
    val message: BotInboxMessage = BotInboxMessage(),
    val created: Boolean = false,
    val deduplicated: Boolean = false,
)

@Serializable
data class BotUpdateInboxRequest(
    val status: String? = null,
    @SerialName("handled_note") val handledNote: String? = null,
    @SerialName("space_id") val spaceId: String? = null,
)

@Serializable
data class BotSendPeerInboxRequest(
    @EncodeDefault val peer: String,
    @EncodeDefault val subject: String = "",
    @EncodeDefault val body: String = "",
    @SerialName("thread_id") val threadId: String? = null,
    @EncodeDefault val priority: String = BotInboxPriority.NORMAL,
    @SerialName("space_id") val spaceId: String? = null,
    val metadata: Map<String, String>? = null,
    @EncodeDefault @SerialName("wake_bot") val wakeBot: Boolean = true,
)

@Serializable
data class BotPeerInfo(
    val name: String = "",
    val url: String = "",
)

@Serializable
data class BotOwnPgpInfo(
    @SerialName("has_key") val hasKey: Boolean = false,
    val fingerprint: String = "",
    @SerialName("key_id") val keyId: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("public_key_armored") val publicKeyArmored: String = "",
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
)

@Serializable
data class BotPgpTrustedKey(
    val id: String = "",
    val label: String = "",
    val fingerprint: String = "",
    @SerialName("key_id") val keyId: String = "",
    @SerialName("user_ids") val userIds: List<String> = emptyList(),
    @SerialName("armored_public_key") val armoredPublicKey: String = "",
    val enabled: Boolean = true,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
    @SerialName("updated_at_ms") val updatedAtMs: Long = 0L,
)

@Serializable
data class BotPgpSettingsSnapshot(
    @SerialName("own_key") val ownKey: BotOwnPgpInfo = BotOwnPgpInfo(),
    @SerialName("trusted_keys") val trustedKeys: List<BotPgpTrustedKey> = emptyList(),
)

@Serializable
data class BotGeneratePgpRequest(
    val name: String? = null,
    val email: String? = null,
    val comment: String? = null,
    @EncodeDefault val force: Boolean = false,
)

@Serializable
data class BotAddTrustedPgpRequest(
    val label: String? = null,
    @EncodeDefault @SerialName("public_key") val publicKey: String,
    val enabled: Boolean? = null,
)

@Serializable
data class BotUpdateTrustedPgpRequest(
    val label: String? = null,
    val enabled: Boolean? = null,
)

// ---------------------------------------------------------------------------
// Bot SSE Events (GET /v1/bot/events — raw Event JSON on `data: ...`)
// ---------------------------------------------------------------------------

object BotEventType {
    const val TURN_START = "turn_start"
    const val TURN_FINISH = "turn_finish"
    const val USER_BUBBLE = "user_bubble"
    const val STEP_UPDATE = "step_update"
    const val TASK_UPDATE = "task_update"
    const val ASK_USER = "ask_user"
    const val COMPACTION = "compaction"
    const val EMERGENCY_REBUILD = "emergency_rebuild"
    const val CONTEXT_RESET = "context_reset"
    const val SPACE_UPDATE = "space_update"
    const val LEDGER_UPDATE = "ledger_update"
    const val INBOX_UPDATE = "inbox_update"
}

@Serializable
data class BotEvent(
    val type: String = "",
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("turn_id") val turnId: String = "",
    @SerialName("message_id") val messageId: String = "",
    @SerialName("timestamp_ms") val timestampMs: Long = 0L,
    val bubbles: List<String> = emptyList(),
    @SerialName("quote_question") val quoteQuestion: String = "",
    @SerialName("end_turn") val endTurn: Boolean = false,
    val parts: List<BotMessagePart> = emptyList(),
    @SerialName("wake_reasons") val wakeReasons: List<String> = emptyList(),
    val silent: Boolean = false,
    val status: String = "",
    val error: String = "",
    val task: BotAssignmentTask? = null,
    val question: BotPendingQuestion? = null,
    val inbox: BotInboxMessage? = null,
    @SerialName("segment_id") val segmentId: String = "",
    @SerialName("tokens_before") val tokensBefore: Int = 0,
    @SerialName("tokens_after") val tokensAfter: Int = 0,
    val level: String = "",
    val detail: String = "",
)

fun parseBotSseEventLine(rawJson: String): BotEvent? =
    runCatching { CrushJson.decodeFromString<BotEvent>(rawJson) }.getOrNull()
