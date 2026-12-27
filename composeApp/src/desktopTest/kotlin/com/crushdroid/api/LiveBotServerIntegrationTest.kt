package com.crushdroid.api

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LiveBotServerIntegrationTest {

    @Test
    fun endToEndAgainstRealCrushBotServer() = runBlocking {
        val exePath = System.getenv("CRUSH_BOT_EXE")?.takeIf { it.isNotBlank() }
        val crushExe = exePath?.let { File(it) }?.takeIf { it.exists() }
            ?: return@runBlocking // Skip gracefully when no bot binary is supplied

        val port = ServerSocket(0).use { it.localPort }
        val baseUrl = "http://127.0.0.1:$port"
        val tempRoot = File(System.getProperty("java.io.tmpdir"), "crushdroid-bot-test-${System.currentTimeMillis()}").apply {
            mkdirs()
        }
        val botDir = File(tempRoot, "bot-data").apply { mkdirs() }

        val proc = ProcessBuilder(
            crushExe.absolutePath,
            "bot",
            "--host",
            baseUrl,
            "--bot-dir",
            botDir.absolutePath,
            "--memory",
        )
            .directory(tempRoot)
            .redirectErrorStream(true)
            .start()

        val client = CrushApiClient(ServerConnectionConfig(baseUrl = baseUrl))
        val sse = CrushSseClient(ServerConnectionConfig(baseUrl = baseUrl), client.clientId)

        try {
            var ready = false
            for (attempt in 1..80) {
                if (runCatching { client.health() }.getOrDefault(false)) {
                    ready = true
                    break
                }
                delay(250)
            }
            assertTrue(ready, "Crush Bot server did not become healthy at $baseUrl")

            // 1. Bot Status (verifying mixed PascalCase budget & snake_case layers)
            val status = client.getBotStatus()
            assertTrue(status.mainSessionId.startsWith("bot_main_"))
            assertTrue(status.segmentId.startsWith("seg_"))
            assertTrue(status.budget.softLine > 0, "Expected positive SoftLine, got ${status.budget.softLine}")
            assertTrue(status.budget.contextWindow > 0)
            assertTrue(status.memoryEnabled)

            // 2. Connect Bot SSE stream & verify live Connected + context_reset event delivery
            val sseConnected = CompletableDeferred<Boolean>()
            val resetEventReceived = CompletableDeferred<String>()
            val sseJob = launch {
                sse.streamBotEvents().collect { signal ->
                    when (signal) {
                        BotSseSignal.Connected -> sseConnected.complete(true)
                        is BotSseSignal.Event -> {
                            if (signal.event.type == BotEventType.CONTEXT_RESET && signal.event.segmentId.isNotBlank()) {
                                resetEventReceived.complete(signal.event.segmentId)
                            }
                        }
                        else -> Unit
                    }
                }
            }
            assertTrue(withTimeout(8_000) { sseConnected.await() }, "Bot SSE did not connect")

            // 3. Messages & Search (null-slice safe)
            val initialMsgs = client.listBotMessages()
            assertTrue(initialMsgs.isEmpty())
            val searchHits = client.searchBotMessages("nonexistent")
            assertTrue(searchHits.isEmpty())

            // 4. Spaces CRUD & context.md optimistic locking (including 409 Conflict)
            val createdSpace = client.createBotSpace(
                BotCreateSpaceRequest(
                    name = "CrushDroid Bot 联调",
                    goal = "验证全部 /v1/bot/* 端点",
                    color = "#7B61FF",
                    projects = listOf(tempRoot.absolutePath),
                ),
            )
            assertTrue(createdSpace.id.startsWith("spc_"))
            assertEquals("CrushDroid Bot 联调", createdSpace.name)

            val updatedSpace = client.updateBotSpace(
                createdSpace.id,
                BotUpdateSpaceRequest(goal = "更新后的目标"),
            )
            assertEquals("更新后的目标", updatedSpace.goal)

            val spaceDetail = client.getBotSpace(createdSpace.id)
            assertEquals(createdSpace.id, spaceDetail.space.id)

            val initialCtx = client.getBotSpaceContext(createdSpace.id)
            assertEquals(createdSpace.id, initialCtx.spaceId)

            // Stale revision must throw 409 Conflict
            val conflictErr = runCatching {
                client.putBotSpaceContext(
                    createdSpace.id,
                    BotWriteSpaceContextRequest(revision = "stale-rev", summary = "## Test\nconflict"),
                )
            }.exceptionOrNull()
            assertTrue(conflictErr is CrushApiException && conflictErr.statusCode == 409, "Expected 409, got $conflictErr")

            // Valid revision succeeds
            val savedCtx = client.putBotSpaceContext(
                createdSpace.id,
                BotWriteSpaceContextRequest(revision = initialCtx.revision, summary = "## 最新进展\n全部接口联调通过"),
            )
            assertTrue(savedCtx.summary.contains("全部接口联调通过"))
            assertNotEquals(initialCtx.revision, savedCtx.revision)

            // 5. Tasks list (null-slice safe)
            val tasks = client.listBotTasks(createdSpace.id)
            assertTrue(tasks.isEmpty())

            // 6. Working-State Ledger CRUD
            val entry = client.addBotLedgerEntry(
                BotCreateLedgerRequest(
                    kind = BotLedgerKind.CONSTRAINT,
                    scope = "global",
                    text = "保持回答简洁",
                ),
            )
            assertTrue(entry.id.isNotBlank())
            assertEquals(BotLedgerStatus.ACTIVE, entry.status)

            val editedEntry = client.updateBotLedgerEntry(entry.id, "保持回答简洁且给出文件路径")
            assertEquals("保持回答简洁且给出文件路径", editedEntry.text)
            assertEquals(BotLedgerStatus.ACTIVE, editedEntry.status)

            val closedEntry = client.closeBotLedgerEntry(editedEntry.id, "verified")
            assertEquals(BotLedgerStatus.DONE, closedEntry.status)

            val ledgerAll = client.listBotLedger()
            assertTrue(ledgerAll.any { it.id == editedEntry.id })

            // 7. Isolated MEMORY.md read & write
            val mem0 = client.getBotMemory()
            assertTrue(mem0.enabled)
            val memPut = client.updateBotMemory("# User Prefs\n- Prefer Kotlin & Compose Multiplatform\n")
            assertTrue(memPut.updated)
            val mem1 = client.getBotMemory()
            assertTrue(mem1.content.contains("Compose Multiplatform"))

            // 8. Manual zero-LLM context reset + live SSE EventContextReset verification
            val resetResp = client.resetBotContext()
            assertTrue(resetResp.reset)
            assertTrue(resetResp.segmentId.startsWith("seg_"))
            val sseSegId = withTimeout(5_000) { resetEventReceived.await() }
            assertEquals(resetResp.segmentId, sseSegId)

            // 9. Online Backup & Initialize
            val backup = client.createBotBackup()
            assertEquals("manual", backup.reason)
            assertTrue(backup.backupDir.isNotBlank())
            assertEquals(1, backup.spacesCount)

            val initResp = client.initializeBot()
            assertTrue(initResp.mainSessionId.startsWith("bot_main_"))
            assertNotEquals(status.mainSessionId, initResp.mainSessionId)
            assertNotNull(initResp.backup)

            sseJob.cancel()
        } finally {
            client.close()
            proc.destroyForcibly()
            runCatching { tempRoot.deleteRecursively() }
        }
    }
}
