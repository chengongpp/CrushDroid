package com.crushdroid.util

import com.crushdroid.api.BotMessage
import com.crushdroid.api.BotMessagePart
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

data class BotToolInvocation(
    val callId: String,
    val name: String,
    val input: String,
    val output: String = "",
    val isError: Boolean = false,
    val hasResult: Boolean = false,
)

sealed interface BotTimelineItem {
    val stableKey: String

    data class UserMessage(
        val message: BotMessage,
        override val stableKey: String = "user:${message.id}",
    ) : BotTimelineItem

    data class TaskReport(
        val message: BotMessage,
        override val stableKey: String = "report:${message.id}",
    ) : BotTimelineItem

    data class BotTurn(
        override val stableKey: String,
        val turnId: String,
        val thinkingBlocks: List<String>,
        val toolCalls: List<BotToolInvocation>,
        val replyBubbles: List<String>,
        val quoteQuestion: String = "",
    ) : BotTimelineItem
}

object BotTimelineHelper {

    private val prettyJson = Json {
        prettyPrint = true
        isLenient = true
    }

    /**
     * Groups canonical Bot messages (user messages, assistant step records containing
     * thinking/tool_call/visible_text, and tool_result records) into clean chronological
     * conversation blocks so each Bot turn displays expandable Thinking + Tool Calls
     * alongside its visible Markdown reply.
     */
    fun buildTimeline(messages: List<BotMessage>): List<BotTimelineItem> {
        if (messages.isEmpty()) return emptyList()
        val distinct = messages.distinctBy { it.id }

        // Index all tool results by tool_call_id across the stream.
        val resultsByCallId = LinkedHashMap<String, BotMessagePart>()
        for (msg in distinct) {
            for (part in msg.parts) {
                if (part.type == "tool_result" && part.toolCallId.isNotBlank()) {
                    resultsByCallId[part.toolCallId] = part
                }
            }
        }

        val out = ArrayList<BotTimelineItem>()
        val keyCounts = HashMap<String, Int>()
        fun uniqueKey(base: String): String {
            val n = (keyCounts[base] ?: 0) + 1
            keyCounts[base] = n
            return if (n == 1) base else "$base#$n"
        }

        var curTurnId: String? = null
        var curKeyBase: String? = null
        val curThinking = ArrayList<String>()
        val curToolCalls = ArrayList<BotToolInvocation>()
        val curToolCallIds = HashSet<String>()
        val curReplies = ArrayList<String>()
        var curQuote = ""

        fun flushTurn() {
            val keyBase = curKeyBase ?: return
            if (curThinking.isNotEmpty() || curToolCalls.isNotEmpty() || curReplies.isNotEmpty()) {
                out.add(
                    BotTimelineItem.BotTurn(
                        stableKey = uniqueKey("turn:$keyBase"),
                        turnId = curTurnId.orEmpty(),
                        thinkingBlocks = curThinking.toList(),
                        toolCalls = curToolCalls.toList(),
                        replyBubbles = curReplies.toList(),
                        quoteQuestion = curQuote,
                    ),
                )
            }
            curTurnId = null
            curKeyBase = null
            curThinking.clear()
            curToolCalls.clear()
            curToolCallIds.clear()
            curReplies.clear()
            curQuote = ""
        }

        for (msg in distinct) {
            when (msg.role) {
                "user" -> {
                    if (!msg.display && msg.userKind != "report") continue
                    flushTurn()
                    if (msg.userKind == "report") {
                        out.add(BotTimelineItem.TaskReport(msg, stableKey = uniqueKey("report:${msg.id}")))
                    } else {
                        val body = msg.displayBody().trim()
                        if (body.isNotEmpty() || msg.attachments.isNotEmpty()) {
                            out.add(BotTimelineItem.UserMessage(msg, stableKey = uniqueKey("user:${msg.id}")))
                        }
                    }
                }

                "assistant" -> {
                    val tid = msg.turnId.ifBlank { "" }
                    if (curKeyBase != null && tid.isNotEmpty() && !curTurnId.isNullOrEmpty() && curTurnId != tid) {
                        flushTurn()
                    }
                    if (curKeyBase == null) {
                        curTurnId = tid
                        curKeyBase = tid.ifEmpty { msg.id }
                    }

                    for (part in msg.parts) {
                        when (part.type) {
                            "thinking" -> {
                                val t = part.text.trim()
                                if (t.isNotEmpty() && curThinking.lastOrNull() != t) {
                                    curThinking.add(t)
                                }
                            }
                            "tool_call" -> {
                                // `send_to_user` is already rendered directly as the visible reply block;
                                // keep all real coordinator tools (assignments, spaces, ledger, search, etc.)
                                if (part.toolName == "send_to_user" || part.toolName.isBlank()) continue
                                val cid = part.toolCallId.ifBlank { "${msg.id}-${curToolCalls.size}" }
                                if (curToolCallIds.add(cid)) {
                                    val res = resultsByCallId[part.toolCallId]
                                    curToolCalls.add(
                                        BotToolInvocation(
                                            callId = cid,
                                            name = part.toolName,
                                            input = part.toolInput,
                                            output = res?.toolOutput.orEmpty(),
                                            isError = res?.isError == true,
                                            hasResult = res != null,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    val visible = msg.visibleText.trim()
                    if (visible.isNotEmpty() && !curReplies.contains(visible)) {
                        curReplies.add(visible)
                    }
                    if (msg.quoteQuestion.isNotBlank() && curQuote.isBlank()) {
                        curQuote = msg.quoteQuestion
                    }
                }

                "tool" -> {
                    // Tool result parts are already paired with their tool_call via resultsByCallId.
                    // If a live step_update arrived as a tool-only record without prior assistant message, keep turn open.
                }
            }
        }

        flushTurn()
        return out
    }

    fun formatJsonIfPossible(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return trimmed
        return runCatching {
            val elem = prettyJson.parseToJsonElement(trimmed)
            prettyJson.encodeToString(JsonElement.serializer(), elem)
        }.getOrElse { trimmed }
    }
}
