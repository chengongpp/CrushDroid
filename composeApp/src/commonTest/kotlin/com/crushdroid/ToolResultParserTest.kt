package com.crushdroid

import com.crushdroid.ui.components.SyntaxHighlighter
import com.crushdroid.ui.theme.CrushPalette
import com.crushdroid.util.DiagnosticSeverity
import com.crushdroid.util.ToolOutputBlock
import com.crushdroid.util.ToolResultParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ToolResultParserTest {

    @Test
    fun parsesViewToolFileTagLineNumbersMoreNoteAndDiagnostics() {
        val raw = """
            <file>
                42|package main
                43|
                44|func main() {}

            (File has more lines. Use 'offset' parameter to read beyond line 44)
            </file>

            <file_diagnostics>
            Error: /repo/main.go:44:1 [gopls] missing return
            Warn: /repo/main.go:42:1 [gopls] unused import
            </file_diagnostics>

            <diagnostic_summary>
            Current file: 1 errors, 1 warnings
            Project: 1 errors, 1 warnings
            </diagnostic_summary>
        """.trimIndent()

        val parsed = ToolResultParser.parse(
            toolName = "view",
            inputJson = """{"file_path":"/repo/main.go","offset":41,"limit":10}""",
            resultContent = raw,
            resultMetadata = null,
            isError = false,
        )

        val codeBlock = assertIs<ToolOutputBlock.CodeFile>(parsed.primary)
        assertEquals("/repo/main.go", codeBlock.filePath)
        assertEquals(42, codeBlock.startLine)
        assertEquals("package main\n\nfunc main() {}", codeBlock.code)
        assertEquals("File has more lines. Use 'offset' parameter to read beyond line 44", codeBlock.hasMoreNote)

        assertFalse(parsed.diagnostics.isEmpty)
        assertEquals(2, parsed.diagnostics.fileDiagnostics.size)
        assertEquals(DiagnosticSeverity.ERROR, parsed.diagnostics.fileDiagnostics[0].severity)
        assertEquals("/repo/main.go:44:1", parsed.diagnostics.fileDiagnostics[0].location)
        assertEquals("gopls", parsed.diagnostics.fileDiagnostics[0].source)
        assertEquals("missing return", parsed.diagnostics.fileDiagnostics[0].message)
        assertEquals(DiagnosticSeverity.WARN, parsed.diagnostics.fileDiagnostics[1].severity)
        assertEquals(2, parsed.diagnostics.summaryLines.size)
    }

    @Test
    fun parsesBashToolCwdTagAnsiAndDuration() {
        val raw = "\u001B[32mPASS\u001B[0m\nok  \tgithub.com/test/pkg\t0.123s\n\n<cwd>/workspace/app</cwd>"
        val meta = """{"start_time":1000,"end_time":2450,"working_directory":"/workspace/app","description":"Run Go tests"}"""
        val input = """{"command":"go test ./...","description":"Run Go tests"}"""

        val parsed = ToolResultParser.parse(
            toolName = "bash",
            inputJson = input,
            resultContent = raw,
            resultMetadata = meta,
            isError = false,
        )

        val bash = assertIs<ToolOutputBlock.BashOutput>(parsed.primary)
        assertEquals("go test ./...", bash.command)
        assertEquals("/workspace/app", bash.cwd)
        assertEquals(1450L, bash.durationMs)
        assertFalse(bash.output.contains("<cwd>"))
        assertFalse(bash.output.contains("\u001B"))
        assertTrue(bash.output.startsWith("PASS\nok"))
    }

    @Test
    fun suppressesBashNoOutputSentinel() {
        val parsed = ToolResultParser.parse(
            toolName = "bash",
            inputJson = """{"command":"mkdir -p build"}""",
            resultContent = "no output",
            resultMetadata = """{"working_directory":"/repo"}""",
            isError = false,
        )
        val bash = assertIs<ToolOutputBlock.BashOutput>(parsed.primary)
        assertEquals("", bash.output)
        assertEquals("/repo", bash.cwd)
    }

    @Test
    fun parsesEditToolResultTagAndMetadataDiff() {
        val parsed = ToolResultParser.parse(
            toolName = "edit",
            inputJson = """{"file_path":"src/App.kt"}""",
            resultContent = "<result>\nFile modified: src/App.kt\n</result>\n",
            resultMetadata = """{"old_content":"val a = 1\nval b = 2","new_content":"val a = 1\nval b = 3","additions":1,"removals":1}""",
            isError = false,
        )

        val diff = assertIs<ToolOutputBlock.DiffBlock>(parsed.primary)
        assertEquals("src/App.kt", diff.filePath)
        assertEquals(1, diff.additions)
        assertEquals(1, diff.removals)
        assertTrue(diff.lines.isNotEmpty())
        assertEquals("File modified: src/App.kt", diff.statusNote)
    }

    @Test
    fun parsesTerminalScreenTag() {
        val raw = "Session active.\n\n<screen>\n\u001B[1m$ ls\u001B[0m\nREADME.md\n</screen>\n\nReady."
        val parsed = ToolResultParser.parse(
            toolName = "terminal",
            inputJson = """{"action":"read"}""",
            resultContent = raw,
            resultMetadata = null,
            isError = false,
        )

        val term = assertIs<ToolOutputBlock.TerminalView>(parsed.primary)
        assertEquals("screen", term.label)
        assertEquals("\$ ls\nREADME.md", term.body)
        assertFalse(term.statusHeader.contains("<screen>"))
    }

    @Test
    fun genericFallbackDetectsJsonAndStandaloneFileTag() {
        val jsonParsed = ToolResultParser.parse(
            toolName = "mcp_custom",
            inputJson = null,
            resultContent = """{"ok":true,"count":3}""",
            resultMetadata = null,
            isError = false,
        )
        val jsonBlock = assertIs<ToolOutputBlock.JsonBlock>(jsonParsed.primary)
        assertTrue(jsonBlock.prettyJson.contains('\n'))

        val standaloneFile = ToolResultParser.parse(
            toolName = "",
            inputJson = null,
            resultContent = "<file>\n     1|hello\n     2|world\n</file>",
            resultMetadata = """{"file_path":"hello.py"}""",
            isError = false,
        )
        val fileBlock = assertIs<ToolOutputBlock.CodeFile>(standaloneFile.primary)
        assertEquals("hello.py", fileBlock.filePath)
        assertEquals("hello\nworld", fileBlock.code)
        assertNull(fileBlock.hasMoreNote)
    }

    @Test
    fun syntaxHighlighterDetectsLanguagesAndProducesStyledSpans() {
        assertEquals("kotlin", SyntaxHighlighter.languageFromFilePath("src/Main.kt"))
        assertEquals("kotlin", SyntaxHighlighter.languageFromFilePath("composeApp/build.gradle.kts"))
        assertEquals("go", SyntaxHighlighter.languageFromFilePath("/repo/internal/view.go"))
        assertEquals("dockerfile", SyntaxHighlighter.languageFromFilePath("Dockerfile"))
        assertEquals("yaml", SyntaxHighlighter.languageFromFilePath(".github/workflows/ci.yml"))

        val palette = CrushPalette()
        val ktHighlighted = SyntaxHighlighter.highlight(
            code = "fun greet(name: String) = \"hi \" + 42 // comment",
            language = "kotlin",
            palette = palette,
        )
        assertTrue(ktHighlighted.spanStyles.size >= 4)

        val jsonHighlighted = SyntaxHighlighter.highlight(
            code = """{"enabled": true, "count": 10}""",
            language = "json",
            palette = palette,
        )
        assertNotNull(jsonHighlighted)
        assertTrue(jsonHighlighted.spanStyles.size >= 4)
    }
}
