package com.crushdroid.api

import com.crushdroid.i18n.AppLanguage
import com.crushdroid.i18n.stringsFor
import com.crushdroid.state.ConnectionProfile
import com.crushdroid.ui.components.MdBlock
import com.crushdroid.ui.components.TableAlign
import com.crushdroid.ui.components.parseMarkdownBlocks
import com.crushdroid.ui.theme.applyCjkLatinSpacing
import com.crushdroid.util.DiffLineKind
import com.crushdroid.util.DiffUtil
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CrushProtocolTest {

    @Test
    fun permissionGrantAlwaysSerializesParamsKey() {
        val req = PermissionRequest(
            id = "perm-1",
            sessionId = "sess-1",
            toolCallId = "tc-1",
            toolName = "bash",
            action = "execute",
            params = JsonNull,
        )
        val json = CrushJson.encodeToString(PermissionGrant(req, "allow"))
        assertTrue(json.contains("\"params\":null"), "Expected explicit params:null in JSON, got: $json")
    }

    @Test
    fun hostThemeClearAlwaysSerializesThemeNull() {
        val json = CrushJson.encodeToString(HostThemeRequest(JsonNull))
        assertTrue(json.contains("\"theme\":null"), "Expected explicit theme:null in JSON, got: $json")
    }

    @Test
    fun binaryContentPartParsesPascalCaseKeys() {
        val rawJson = """
            {
              "id": "m1",
              "role": "user",
              "session_id": "s1",
              "parts": [
                {
                  "type": "binary",
                  "data": {
                    "Path": "/tmp/img.png",
                    "MIMEType": "image/png",
                    "Data": "AQID"
                  }
                }
              ]
            }
        """.trimIndent()
        val msg = CrushJson.decodeFromString<Message>(rawJson)
        val part = msg.typedParts().single()
        assertIs<ContentPart.Binary>(part)
        assertEquals("/tmp/img.png", part.path)
        assertEquals("image/png", part.mimeType)
        assertEquals("AQID", part.dataBase64)
    }

    @Test
    fun configScopeSerializesAsInteger() {
        val req = ConfigCompactRequest(scope = ConfigScope.WORKSPACE, enabled = true)
        val json = CrushJson.encodeToString(req)
        assertTrue(json.contains("\"scope\":1"), "Expected integer scope:1, got: $json")
        assertTrue(json.contains("\"enabled\":true"), "Expected explicit enabled:true, got: $json")
    }

    @Test
    fun configProviderKeyAlwaysSerializesKindString() {
        val req = ConfigProviderKeyRequest.stringKey(ConfigScope.GLOBAL, "openai", "sk-test")
        val json = CrushJson.encodeToString(req)
        assertTrue(json.contains("\"scope\":0"), "Expected scope:0, got: $json")
        assertTrue(json.contains("\"kind\":\"string\""), "Expected explicit kind:string, got: $json")
        assertTrue(json.contains("\"api_key\":\"sk-test\""), "Expected api_key, got: $json")
    }

    @Test
    fun sseEnvelopeParsesAllKeyEventTypes() {
        val msgLine = """{"type":"message","payload":{"type":"updated","payload":{"id":"m1","role":"assistant","session_id":"s1","parts":[{"type":"text","data":{"text":"hello"}}]}}}"""
        val msgEvt = parseSseEventLine(msgLine)
        assertIs<CrushEvent.MessageEvt>(msgEvt)
        assertEquals("updated", msgEvt.eventKind)
        assertEquals("m1", msgEvt.message.id)
        val textPart = msgEvt.message.typedParts().single()
        assertIs<ContentPart.Text>(textPart)
        assertEquals("hello", textPart.text)

        val permModeLine = """{"type":"permission_mode_changed","payload":{"type":"updated","payload":{"mode":"yolo"}}}"""
        val pmEvt = parseSseEventLine(permModeLine)
        assertIs<CrushEvent.PermissionModeEvt>(pmEvt)
        assertEquals("yolo", pmEvt.mode)

        val lspLine = """{"type":"lsp_event","payload":{"type":"updated","payload":{"type":"state_changed","name":"gopls","state":2,"diagnostic_count":3}}}"""
        val lspEvt = parseSseEventLine(lspLine)
        assertIs<CrushEvent.LspEvt>(lspEvt)
        assertEquals(LspState.READY, lspEvt.data.state)
        assertEquals(3, lspEvt.data.diagnosticCount)
    }

    @Test
    fun diffUtilComputesAdditionsAndRemovals() {
        val lines = DiffUtil.compute("a\nb\nc", "a\nx\nc\nd")
        assertTrue(lines.any { it.kind == DiffLineKind.REMOVED && it.text == "b" })
        assertTrue(lines.any { it.kind == DiffLineKind.ADDED && it.text == "x" })
        assertTrue(lines.any { it.kind == DiffLineKind.ADDED && it.text == "d" })
        assertTrue(lines.any { it.kind == DiffLineKind.CONTEXT && it.text == "a" })
    }

    @Test
    fun markdownParserParsesGfmTablesAndAlignments() {
        val md = """
            Intro paragraph
            | Feature | Status | Score |
            | :--- | :---: | ---: |
            | **Tables** | `OK` | 100 |
            | Escaped \| Pipe | Done | 95 |
            After paragraph
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(3, blocks.size)
        assertIs<MdBlock.Paragraph>(blocks[0])
        val table = assertIs<MdBlock.Table>(blocks[1])
        assertEquals(listOf("Feature", "Status", "Score"), table.headers)
        assertEquals(listOf(TableAlign.LEFT, TableAlign.CENTER, TableAlign.RIGHT), table.alignments)
        assertEquals(2, table.rows.size)
        assertEquals(listOf("**Tables**", "`OK`", "100"), table.rows[0])
        assertEquals(listOf("Escaped | Pipe", "Done", "95"), table.rows[1])
        assertIs<MdBlock.Paragraph>(blocks[2])
    }

    @Test
    fun i18nStringsLoadCleanlyWithoutJvmSignatureOverflow() {
        val en = stringsFor(AppLanguage.EN)
        val zh = stringsFor(AppLanguage.ZH_CN)
        assertEquals("Cancel", en.cancel)
        assertEquals("取消", zh.cancel)
        assertEquals("Theme", en.themeLabel)
        assertEquals("外观主题", zh.themeLabel)
        assertTrue(zh.compactionPreviewTitle(2, 3, 100).contains("100"))
    }

    @Test
    fun cjkLatinMicroSpacingAppliesOptically() {
        assertEquals("使用\u2009Sarasa\u2009字体渲染\u2009100\u2009行代码", applyCjkLatinSpacing("使用Sarasa字体渲染100行代码"))
        assertEquals("Pure English text 123", applyCjkLatinSpacing("Pure English text 123"))
    }

    @Test
    fun connectionProfileBuildsNativeBearerHeaderFromApiKey() {
        val rawKey = ConnectionProfile(baseUrl = "http://127.0.0.1:8080", apiKey = "my-secret-token-123456")
        assertEquals("Bearer my-secret-token-123456", rawKey.toConnectionConfig().customHeaders["Authorization"])

        val prefixedKey = ConnectionProfile(
            baseUrl = "http://127.0.0.1:8080",
            apiKey = "Bearer my-secret-token-123456",
            authHeaderName = "X-Proxy-Auth",
            authHeaderValue = "proxy-val",
        )
        val cfg = prefixedKey.toConnectionConfig()
        assertEquals("Bearer my-secret-token-123456", cfg.customHeaders["Authorization"])
        assertEquals("proxy-val", cfg.customHeaders["X-Proxy-Auth"])

        val legacy = ConnectionProfile(
            baseUrl = "http://127.0.0.1:8080",
            authHeaderName = "Authorization",
            authHeaderValue = "Basic dXNlcjpwYXNz",
        )
        assertEquals("Basic dXNlcjpwYXNz", legacy.toConnectionConfig().customHeaders["Authorization"])
    }
}
