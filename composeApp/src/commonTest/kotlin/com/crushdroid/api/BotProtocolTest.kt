package com.crushdroid.api

import com.crushdroid.util.BotTimelineHelper
import com.crushdroid.util.BotTimelineItem
import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BotProtocolTest {

    @Test
    fun decodesBotStatusWithMixedPascalAndSnakeCase() {
        val json = """
            {
              "main_session_id": "bot_main_12345678",
              "segment_id": "seg_abcdef01",
              "segment_started_at_ms": 1735000000000,
              "last_turn_at_ms": 1735000060000,
              "busy": true,
              "active_messages": 14,
              "estimated_tokens": 31200,
              "budget": {
                "ContextWindow": 200000,
                "OutputReserve": 16000,
                "EffectiveWindow": 184000,
                "SoftLine": 110400,
                "HardLine": 174800,
                "ProviderInputLimit": 184000,
                "RebuildBudget": 22080,
                "SegmentGrowth": 65820,
                "Shares": {
                  "Summary": 6624,
                  "RecentTurns": 4857,
                  "UserWords": 4416,
                  "Ledger": 2208,
                  "Spaces": 2208,
                  "Status": 1766
                }
              },
              "layers": {
                "system_prompt_tokens": 12000,
                "memory_block_tokens": 800,
                "handoff_header_tokens": 3200,
                "retained_prefix_tokens": 5100,
                "active_segment_tokens": 10100
              },
              "spaces_count": 3,
              "open_tasks_count": 2,
              "active_ledger_count": 4,
              "memory_enabled": true,
              "helper_agents": true,
              "verdict_gate": false,
              "review_checks": true
            }
        """.trimIndent()

        val status = CrushJson.decodeFromString<BotStatusSnapshot>(json)
        assertEquals("bot_main_12345678", status.mainSessionId)
        assertEquals("seg_abcdef01", status.segmentId)
        assertTrue(status.busy)
        assertEquals(200_000, status.budget.contextWindow)
        assertEquals(110_400, status.budget.softLine)
        assertEquals(174_800, status.budget.hardLine)
        assertEquals(6_624, status.budget.shares.summary)
        assertEquals(12_000, status.layers.systemPromptTokens)
        assertEquals(10_100, status.layers.activeSegmentTokens)
        assertEquals(3, status.spacesCount)
        assertEquals(2, status.openTasksCount)
        assertTrue(status.memoryEnabled)
        assertFalse(status.verdictGate)
    }

    @Test
    fun decodesSpaceContextAndSearchHitsPascalCase() {
        val ctxJson = """
            {
              "SpaceID": "spc_11223344",
              "Goal": "Ship CrushDroid Bot client",
              "Summary": "## Latest\nImplemented all endpoints",
              "Revision": "deadbeef",
              "SpaceDir": "/home/ch/.local/share/crush/bot/spaces/spc_11223344"
            }
        """.trimIndent()
        val doc = CrushJson.decodeFromString<BotSpaceContextDocument>(ctxJson)
        assertEquals("spc_11223344", doc.spaceId)
        assertEquals("deadbeef", doc.revision)
        assertTrue(doc.summary.contains("Implemented all endpoints"))

        val searchJson = """
            [
              {
                "MessageID": "msg-abc12345",
                "Body": "Please review auth middleware",
                "Role": "user",
                "SpaceID": "spc_11223344",
                "TaskID": "",
                "CreatedAtMs": 1735000012345
              }
            ]
        """.trimIndent()
        val hits = CrushJson.decodeFromString<List<BotSearchHit>>(searchJson)
        assertEquals(1, hits.size)
        assertEquals("msg-abc12345", hits.first().messageId)
        assertEquals("user", hits.first().role)
    }

    @Test
    fun decodesBotSseEvents() {
        val bubbleJson = """
            {
              "type": "user_bubble",
              "session_id": "bot_main_1",
              "turn_id": "turn_1",
              "message_id": "msg-1",
              "timestamp_ms": 1735000000000,
              "bubbles": ["First paragraph", "Second paragraph"],
              "quote_question": "Status?",
              "end_turn": true
            }
        """.trimIndent()
        val bubbleEv = parseBotSseEventLine(bubbleJson)
        assertNotNull(bubbleEv)
        assertEquals(BotEventType.USER_BUBBLE, bubbleEv.type)
        assertEquals(2, bubbleEv.bubbles.size)
        assertEquals("Status?", bubbleEv.quoteQuestion)
        assertTrue(bubbleEv.endTurn)

        val askJson = """
            {
              "type": "ask_user",
              "session_id": "bot_main_1",
              "timestamp_ms": 1735000000001,
              "question": {
                "id": "q_99887766",
                "session_id": "bot_main_1",
                "question": "Proceed with migration?",
                "options": ["Yes, proceed", "Skip"],
                "created_at_ms": 1735000000001
              }
            }
        """.trimIndent()
        val askEv = parseBotSseEventLine(askJson)
        assertNotNull(askEv?.question)
        assertEquals("q_99887766", askEv!!.question!!.id)
        assertEquals(listOf("Yes, proceed", "Skip"), askEv.question!!.options)

        val taskEvJson = """
            {
              "type": "task_update",
              "session_id": "bot_main_1",
              "timestamp_ms": 1735000000002,
              "task": {
                "session_id": "tsk_1",
                "workspace_id": "ws_1",
                "workspace_dir": "/repo",
                "worktree_branch": "bot/fix-123",
                "space_id": "spc_1",
                "title": "Fix auth race",
                "status": "reviewing",
                "verdict_status": "ready"
              }
            }
        """.trimIndent()
        val taskEv = parseBotSseEventLine(taskEvJson)
        assertNotNull(taskEv?.task)
        assertTrue(taskEv!!.task!!.isOpen)
        assertEquals("bot/fix-123", taskEv.task!!.worktreeBranch)
    }

    @Test
    fun encodesDefaultFieldsForBotWriteRequests() {
        val ledgerReq = CrushJson.encodeToString(
            BotCreateLedgerRequest(kind = BotLedgerKind.CONSTRAINT, text = "Keep replies concise"),
        )
        assertTrue(ledgerReq.contains("\"scope\":\"global\""))
        assertTrue(ledgerReq.contains("\"kind\":\"constraint\""))

        val spaceReq = CrushJson.encodeToString(BotCreateSpaceRequest(name = "Release v0.2"))
        assertTrue(spaceReq.contains("\"name\":\"Release v0.2\""))
        assertTrue(spaceReq.contains("\"goal\":\"\""))
    }

    @Test
    fun groupsBotThinkingToolCallsAndRepliesIntoExpandableTurns() {
        val msgs = listOf(
            BotMessage(
                id = "u1",
                turnId = "turn_1",
                role = "user",
                userKind = "typed",
                display = true,
                visibleText = "Check spaces and create one",
            ),
            BotMessage(
                id = "a1",
                turnId = "turn_1",
                role = "assistant",
                display = false,
                parts = listOf(
                    BotMessagePart(type = "thinking", text = "First list existing spaces."),
                    BotMessagePart(type = "tool_call", toolCallId = "tc_1", toolName = "bot_task_space_list", toolInput = "{}"),
                ),
            ),
            BotMessage(
                id = "t1",
                turnId = "turn_1",
                role = "tool",
                display = false,
                parts = listOf(
                    BotMessagePart(type = "tool_result", toolCallId = "tc_1", toolName = "bot_task_space_list", toolOutput = "[]", isError = false),
                ),
            ),
            BotMessage(
                id = "a2",
                turnId = "turn_1",
                role = "assistant",
                display = true,
                visibleText = "All done!",
                parts = listOf(
                    BotMessagePart(type = "thinking", text = "Now reply to user."),
                    BotMessagePart(type = "tool_call", toolCallId = "tc_2", toolName = "send_to_user", toolInput = "{\"content\":[\"All done!\"]}"),
                ),
            ),
        )

        val timeline = BotTimelineHelper.buildTimeline(msgs)
        assertEquals(2, timeline.size)
        assertTrue(timeline[0] is BotTimelineItem.UserMessage)
        val turn = timeline[1] as BotTimelineItem.BotTurn
        assertEquals(2, turn.thinkingBlocks.size)
        assertEquals(1, turn.toolCalls.size) // send_to_user filtered out
        assertEquals("bot_task_space_list", turn.toolCalls[0].name)
        assertEquals("[]", turn.toolCalls[0].output)
        assertTrue(turn.toolCalls[0].hasResult)
        assertEquals(listOf("All done!"), turn.replyBubbles)
    }

    @Test
    fun midTurnSteerNeverProducesDuplicateTimelineKeys() {
        val msgs = listOf(
            BotMessage(id = "u1", turnId = "turn_steer", role = "user", userKind = "typed", display = true, visibleText = "Start task"),
            BotMessage(id = "a1", turnId = "turn_steer", role = "assistant", display = true, visibleText = "Working on it..."),
            BotMessage(id = "u2", turnId = "turn_steer", role = "user", userKind = "typed", display = true, visibleText = "Actually also check X"),
            BotMessage(id = "a2", turnId = "turn_steer", role = "assistant", display = true, visibleText = "Sure, checked X too."),
        )

        val timeline = BotTimelineHelper.buildTimeline(msgs)
        assertEquals(4, timeline.size)
        val keys = timeline.map { it.stableKey }
        assertEquals(keys.size, keys.distinct().size)
        assertEquals("turn:turn_steer", keys[1])
        assertEquals("turn:turn_steer#2", keys[3])
    }
}
