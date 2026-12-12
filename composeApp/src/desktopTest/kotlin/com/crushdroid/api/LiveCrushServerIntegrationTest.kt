package com.crushdroid.api

import com.crushdroid.util.RemoteFsHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LiveCrushServerIntegrationTest {

    @Test
    fun endToEndAgainstRealCrush100Server() = runBlocking {
        val crushExe = File("../Temp/crush.exe").takeIf { it.exists() }
            ?: File("Temp/crush.exe").takeIf { it.exists() }
            ?: return@runBlocking // Skip gracefully if Temp/crush.exe is not present

        val port = ServerSocket(0).use { it.localPort }
        val baseUrl = "http://127.0.0.1:$port"
        val tempWorkDir = File(System.getProperty("java.io.tmpdir"), "crushdroid-test-${System.currentTimeMillis()}").apply {
            mkdirs()
        }

        val proc = ProcessBuilder(
            crushExe.absolutePath,
            "server",
            "--clean",
            "--host",
            baseUrl,
        )
            .directory(tempWorkDir)
            .redirectErrorStream(true)
            .start()

        val client = CrushApiClient(ServerConnectionConfig(baseUrl = baseUrl))
        val sse = CrushSseClient(ServerConnectionConfig(baseUrl = baseUrl), client.clientId)

        try {
            // Wait up to 20s for Crush server to bind and become healthy (accounts for heavy parallel build load)
            var ready = false
            for (attempt in 1..80) {
                if (runCatching { client.health() }.getOrDefault(false)) {
                    ready = true
                    break
                }
                delay(250)
            }
            assertTrue(ready, "Crush server did not become healthy at $baseUrl")

            // 1. Version & server config
            val version = client.version()
            assertTrue(version.version.startsWith("v1."), "Expected v1.x, got ${version.version}")
            val srvCfg = client.serverConfigRaw()
            assertNotNull(srvCfg)

            // 2. Open workspace
            val ws = client.createWorkspace(
                CreateWorkspaceRequest(
                    path = tempWorkDir.absolutePath,
                    clientId = client.clientId,
                    permissionMode = PermissionMode.NORMAL,
                ),
            )
            assertTrue(ws.id.isNotBlank())
            val workspaces = client.listWorkspaces()
            assertTrue(workspaces.any { it.id == ws.id })

            // 3. Connect SSE and verify live Connected signal
            val sseConnected = kotlinx.coroutines.CompletableDeferred<Boolean>()
            val themeReceived = kotlinx.coroutines.CompletableDeferred<String>()
            val sseJob = launch {
                sse.streamWorkspaceEvents(ws.id).collect { signal ->
                    when (signal) {
                        SseStreamSignal.Connected -> sseConnected.complete(true)
                        is SseStreamSignal.Event -> {
                            val evt = signal.event
                            if (evt is CrushEvent.HostThemeEvt && evt.data.theme?.name != null) {
                                themeReceived.complete(evt.data.theme.name)
                            }
                        }
                        else -> Unit
                    }
                }
            }

            assertTrue(withTimeout(8_000) { sseConnected.await() }, "SSE did not connect")

            // 4. Create, select, rename, list sessions
            val session = client.createSession(ws.id, "Integration Test Session")
            assertEquals("Integration Test Session", session.title)
            client.setCurrentSession(ws.id, session.id)
            val renamed = client.updateSession(ws.id, session.copy(title = "Renamed Session"))
            assertEquals("Renamed Session", renamed.title)
            val sessions = client.listSessions(ws.id)
            assertTrue(sessions.any { it.id == session.id })

            // 5. Permissions mode, Host Context, Host Theme (verifying SSE delivery!)
            client.setPermissionMode(ws.id, PermissionMode.YOLO)
            // Under --clean without API keys, /host-context requires an initialized agent coordinator
            val hostCtxRes = runCatching {
                client.setHostContext(ws.id, HostContext(activeFile = "README.md", line = 12, openFiles = listOf("README.md")))
                client.getHostContext(ws.id)
            }
            if (hostCtxRes.isSuccess) {
                assertEquals("README.md", hostCtxRes.getOrThrow().activeFile)
                assertEquals(12, hostCtxRes.getOrThrow().line)
            } else {
                val err = hostCtxRes.exceptionOrNull()
                assertTrue(err is CrushApiException && err.statusCode == 400, "Unexpected /host-context error: $err")
            }

            client.setTheme(ws.id, HostTheme(name = "CrushDroidTestTheme", palette = mapOf("primary" to "#6B50FF")))
            assertEquals("CrushDroidTestTheme", withTimeout(5_000) { themeReceived.await() })
            client.setTheme(ws.id, null)

            // 6. Providers, Save Provider API Key (verifies fix!), LSP, MCP, Skills, Agent info, Project Init
            val providers = client.listProviders(ws.id)
            assertTrue(providers.isNotEmpty(), "Expected embedded providers list")
            client.configSetProviderKey(
                ws.id,
                ConfigProviderKeyRequest.stringKey(ConfigScope.WORKSPACE, "openai", "sk-crushdroid-test-key"),
            )
            val updatedWsCfg = client.getWorkspaceConfig(ws.id)
            assertEquals("sk-crushdroid-test-key", updatedWsCfg.providers["openai"]?.apiKey)
            val lsps = client.getLspStates(ws.id)
            assertNotNull(lsps)
            val mcps = client.getMcpStates(ws.id)
            assertNotNull(mcps)
            val skills = client.listSkills(ws.id)
            assertNotNull(skills)
            // Under --clean without API keys, /agent returns 400 "agent coordinator not initialized"
            val agentResult = runCatching { client.getAgentInfo(ws.id) }
            if (agentResult.isFailure) {
                val err = agentResult.exceptionOrNull()
                assertTrue(
                    err is CrushApiException && err.statusCode == 400,
                    "Unexpected /agent error: $err",
                )
            }
            val needsInit = client.projectNeedsInit(ws.id)
            assertNotNull(needsInit)

            // 6b. Remote directory browsing & folder creation via ephemeral shell session (no chat pollution)
            val mkdirResp = client.runShellCommand(
                workspaceId = ws.id,
                sessionId = RemoteFsHelper.EPHEMERAL_SHELL_SESSION_ID,
                command = RemoteFsHelper.buildMkdirCommand(tempWorkDir.absolutePath, "sub_workspace_dir"),
            )
            assertEquals(0, mkdirResp.exitCode, "Remote mkdir failed: ${mkdirResp.output}")
            val createdPath = RemoteFsHelper.parseCreatedPath(mkdirResp.output)
            assertNotNull(createdPath, "Expected resolved created path from mkdir output: ${mkdirResp.output}")
            assertTrue(File(tempWorkDir, "sub_workspace_dir").isDirectory, "Created folder should exist on disk")

            val listResp = client.runShellCommand(
                workspaceId = ws.id,
                sessionId = RemoteFsHelper.EPHEMERAL_SHELL_SESSION_ID,
                command = RemoteFsHelper.buildListDirsCommand(tempWorkDir.absolutePath),
            )
            assertEquals(0, listResp.exitCode, "Remote listDirs failed: ${listResp.output}")
            val listing = RemoteFsHelper.parseListingOutput(listResp.output, tempWorkDir.absolutePath)
            assertTrue("sub_workspace_dir" in listing.directories, "Expected sub_workspace_dir in ${listing.directories}")
            val sessMessagesAfterBrowse = client.listMessages(ws.id, session.id)
            assertTrue(sessMessagesAfterBrowse.isEmpty(), "Browsing must not pollute session messages")

            // 7. Cleanup session, workspace, SSE, client
            sseJob.cancel()
            client.deleteSession(ws.id, session.id)
            client.deleteWorkspace(ws.id)
            client.retireClient()
        } finally {
            client.close()
            proc.destroyForcibly()
            tempWorkDir.deleteRecursively()
        }
    }
}
