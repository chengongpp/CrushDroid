package com.crushdroid.util

import com.crushdroid.api.CrushJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

private val PrettyToolJson = Json { prettyPrint = true }
private val ANSI_CSI_REGEX = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]")
private val ANSI_OSC_REGEX = Regex("\u001B\\][^\u0007\u001B]*(?:\u0007|\u001B\\\\)")
private val LINE_NUM_PIPE_REGEX = Regex("^\\s*(\\d+)\\|(.*)$")
private val MORE_LINES_REGEX = Regex("^\\(File has more lines\\.[^)]*\\)$")
private val DIAG_LINE_REGEX = Regex("^(Error|Warn|Warning|Info|Hint):\\s+([^\\s]+:\\d+:\\d+)\\s+(?:\\[([^\\]]+)]\\s*)?(.*)$")

enum class DiagnosticSeverity {
    ERROR,
    WARN,
    INFO,
    HINT,
}

data class DiagnosticItem(
    val severity: DiagnosticSeverity,
    val location: String,
    val source: String,
    val message: String,
    val raw: String,
)

data class ParsedDiagnostics(
    val fileDiagnostics: List<DiagnosticItem> = emptyList(),
    val projectDiagnostics: List<DiagnosticItem> = emptyList(),
    val summaryLines: List<String> = emptyList(),
) {
    val isEmpty: Boolean
        get() = fileDiagnostics.isEmpty() && projectDiagnostics.isEmpty() && summaryLines.isEmpty()
}

sealed interface ToolOutputBlock {
    data class CodeFile(
        val filePath: String,
        val code: String,
        val startLine: Int = 1,
        val hasMoreNote: String? = null,
    ) : ToolOutputBlock

    data class SkillLoaded(
        val name: String,
        val description: String,
    ) : ToolOutputBlock

    data class BashOutput(
        val command: String,
        val description: String,
        val output: String,
        val cwd: String?,
        val durationMs: Long?,
        val isBackground: Boolean,
        val shellId: String?,
    ) : ToolOutputBlock

    data class DiffBlock(
        val filePath: String,
        val lines: List<DiffLine>,
        val additions: Int,
        val removals: Int,
        val statusNote: String? = null,
    ) : ToolOutputBlock

    data class TerminalView(
        val label: String,
        val statusHeader: String,
        val body: String,
    ) : ToolOutputBlock

    data class JsonBlock(
        val prettyJson: String,
    ) : ToolOutputBlock

    data class MarkdownBlock(
        val markdown: String,
    ) : ToolOutputBlock

    data class PlainOutput(
        val text: String,
        val label: String = "output",
        val isError: Boolean = false,
    ) : ToolOutputBlock
}

data class ParsedToolPayload(
    val primary: ToolOutputBlock?,
    val diagnostics: ParsedDiagnostics = ParsedDiagnostics(),
    val cwd: String? = null,
)

object ToolResultParser {

    fun stripAnsi(text: String): String {
        if (!text.contains('\u001B')) return text
        return ANSI_OSC_REGEX.replace(ANSI_CSI_REGEX.replace(text, ""), "")
    }

    fun parse(
        toolName: String,
        inputJson: String?,
        resultContent: String,
        resultMetadata: String?,
        isError: Boolean,
    ): ParsedToolPayload {
        val normalizedTool = toolName.trim().lowercase()
        val inputObj = parseJsonObject(inputJson)
        val metaObj = parseJsonObject(resultMetadata)

        // First strip & collect any embedded diagnostics tags (<file_diagnostics>, <project_diagnostics>, <diagnostic_summary>)
        val (contentWithoutDiags, diagnostics) = extractDiagnostics(resultContent)

        // Extract trailing or embedded <cwd>...</cwd> tag
        val (contentCleanCwd, tagCwd) = extractTag(contentWithoutDiags, "cwd")
        val resolvedCwd = metaObj.str("working_directory")
            ?: tagCwd?.trim()?.takeIf { it.isNotBlank() }
            ?: inputObj.str("working_dir")

        if (isError) {
            val cleanedErr = stripAnsi(unwrapResultTag(contentCleanCwd)).trim()
            // Even on edit/write error (e.g. denied permission), preserve diff if present in metadata
            val diffBlock = buildEditOrWriteDiff(normalizedTool, inputObj, metaObj, cleanedErr)
            if (diffBlock != null) {
                return ParsedToolPayload(primary = diffBlock, diagnostics = diagnostics, cwd = resolvedCwd)
            }
            return ParsedToolPayload(
                primary = cleanedErr.takeIf { it.isNotBlank() }?.let {
                    ToolOutputBlock.PlainOutput(text = it, label = "error", isError = true)
                },
                diagnostics = diagnostics,
                cwd = resolvedCwd,
            )
        }

        // Tool-specific structured rendering
        when (normalizedTool) {
            "view" -> {
                parseViewTool(inputObj, metaObj, contentCleanCwd)?.let { block ->
                    return ParsedToolPayload(primary = block, diagnostics = diagnostics, cwd = resolvedCwd)
                }
            }
            "bash" -> {
                val block = parseBashTool(inputObj, metaObj, contentCleanCwd, resolvedCwd)
                return ParsedToolPayload(primary = block, diagnostics = diagnostics, cwd = resolvedCwd)
            }
            "edit", "multiedit", "write" -> {
                val cleanedStatus = stripAnsi(unwrapResultTag(contentCleanCwd)).trim()
                val diffBlock = buildEditOrWriteDiff(normalizedTool, inputObj, metaObj, cleanedStatus)
                if (diffBlock != null) {
                    return ParsedToolPayload(primary = diffBlock, diagnostics = diagnostics, cwd = resolvedCwd)
                }
                if (normalizedTool == "write") {
                    val filePath = inputObj.str("file_path").orEmpty()
                    val written = inputObj.str("content").orEmpty()
                    if (written.isNotBlank()) {
                        return ParsedToolPayload(
                            primary = ToolOutputBlock.CodeFile(filePath = filePath, code = written, startLine = 1),
                            diagnostics = diagnostics,
                            cwd = resolvedCwd,
                        )
                    }
                }
                if (cleanedStatus.isNotBlank()) {
                    return ParsedToolPayload(
                        primary = ToolOutputBlock.PlainOutput(text = cleanedStatus, label = "result"),
                        diagnostics = diagnostics,
                        cwd = resolvedCwd,
                    )
                }
                return ParsedToolPayload(primary = null, diagnostics = diagnostics, cwd = resolvedCwd)
            }
            "lsp_diagnostics", "diagnostics" -> {
                val leftover = stripAnsi(contentCleanCwd).trim()
                val primary = if (diagnostics.isEmpty && leftover.isNotBlank()) {
                    ToolOutputBlock.PlainOutput(text = leftover, label = "diagnostics")
                } else null
                return ParsedToolPayload(primary = primary, diagnostics = diagnostics, cwd = resolvedCwd)
            }
            "terminal" -> {
                parseTerminalTool(contentCleanCwd)?.let { block ->
                    return ParsedToolPayload(primary = block, diagnostics = diagnostics, cwd = resolvedCwd)
                }
            }
        }

        // Generic fallback: also handles standalone ToolResult (where toolName might be empty or custom)
        // 1. Check <file>...</file> tag (e.g. standalone view ToolResult)
        val (withoutFile, fileTagBody) = extractTag(contentCleanCwd, "file")
        if (fileTagBody != null) {
            val filePath = metaObj.str("file_path") ?: inputObj.str("file_path").orEmpty()
            val (cleanCode, startLine, moreNote) = parseNumberedFileBody(fileTagBody)
            return ParsedToolPayload(
                primary = ToolOutputBlock.CodeFile(
                    filePath = filePath,
                    code = cleanCode,
                    startLine = startLine,
                    hasMoreNote = moreNote,
                ),
                diagnostics = diagnostics,
                cwd = resolvedCwd,
            )
        }

        // 2. Check terminal tags (<screen> / <transcript> / <scrollback>)
        parseTerminalTool(contentCleanCwd)?.let { block ->
            return ParsedToolPayload(primary = block, diagnostics = diagnostics, cwd = resolvedCwd)
        }

        // 3. Unwrap <result>...</result> if present
        val cleaned = stripAnsi(unwrapResultTag(withoutFile)).trim()
        if (cleaned.isEmpty()) {
            return ParsedToolPayload(primary = null, diagnostics = diagnostics, cwd = resolvedCwd)
        }

        // 4. Unified diff auto-detection
        if (isUnifiedDiff(cleaned)) {
            val diffLines = parseUnifiedDiff(cleaned)
            val adds = diffLines.count { it.kind == DiffLineKind.ADDED }
            val dels = diffLines.count { it.kind == DiffLineKind.REMOVED }
            return ParsedToolPayload(
                primary = ToolOutputBlock.DiffBlock(filePath = "", lines = diffLines, additions = adds, removals = dels),
                diagnostics = diagnostics,
                cwd = resolvedCwd,
            )
        }

        // 5. Pretty JSON auto-detection (only for JSON objects/arrays, not plain numbers/strings)
        if ((cleaned.startsWith("{") && cleaned.endsWith("}")) || (cleaned.startsWith("[") && cleaned.endsWith("]"))) {
            val parsedJson = runCatching { CrushJson.parseToJsonElement(cleaned) }.getOrNull()
            if (parsedJson is JsonObject || parsedJson is JsonArray) {
                val pretty = runCatching { PrettyToolJson.encodeToString(kotlinx.serialization.json.JsonElement.serializer(), parsedJson) }
                    .getOrNull()
                if (pretty != null) {
                    return ParsedToolPayload(
                        primary = ToolOutputBlock.JsonBlock(pretty),
                        diagnostics = diagnostics,
                        cwd = resolvedCwd,
                    )
                }
            }
        }

        // 6. Markdown auto-detection for fetch/web/documentation tools
        if (normalizedTool in setOf("fetch", "web_fetch", "agentic_fetch", "web_search") && looksLikeMarkdown(cleaned)) {
            return ParsedToolPayload(
                primary = ToolOutputBlock.MarkdownBlock(cleaned),
                diagnostics = diagnostics,
                cwd = resolvedCwd,
            )
        }

        val label = when (normalizedTool) {
            "grep" -> "matches"
            "glob", "ls" -> "files"
            else -> "output"
        }
        return ParsedToolPayload(
            primary = ToolOutputBlock.PlainOutput(text = cleaned, label = label),
            diagnostics = diagnostics,
            cwd = resolvedCwd,
        )
    }

    private fun parseViewTool(
        inputObj: JsonObject?,
        metaObj: JsonObject?,
        contentCleanCwd: String,
    ): ToolOutputBlock? {
        val resourceType = metaObj.str("resource_type")
        if (resourceType == "skill") {
            return ToolOutputBlock.SkillLoaded(
                name = metaObj.str("resource_name").orEmpty().ifBlank { inputObj.str("file_path").orEmpty() },
                description = metaObj.str("resource_description").orEmpty(),
            )
        }

        val filePath = metaObj.str("file_path") ?: inputObj.str("file_path").orEmpty()
        val offset = inputObj.int("offset") ?: 0
        val (_, fileTagBody) = extractTag(contentCleanCwd, "file")

        // Prefer un-numbered metadata.content when available, while still extracting any "more lines" footer from <file>
        val metaContent = metaObj.str("content")
        if (!metaContent.isNullOrEmpty()) {
            val moreNote = fileTagBody?.let { parseNumberedFileBody(it).third }
            return ToolOutputBlock.CodeFile(
                filePath = filePath,
                code = metaContent,
                startLine = (offset + 1).coerceAtLeast(1),
                hasMoreNote = moreNote,
            )
        }

        if (fileTagBody != null) {
            val (cleanCode, startLine, moreNote) = parseNumberedFileBody(fileTagBody)
            return ToolOutputBlock.CodeFile(
                filePath = filePath,
                code = cleanCode,
                startLine = startLine.takeIf { it > 0 } ?: (offset + 1).coerceAtLeast(1),
                hasMoreNote = moreNote,
            )
        }

        val trimmed = stripAnsi(contentCleanCwd).trim()
        if (trimmed.isEmpty()) return null
        return ToolOutputBlock.CodeFile(
            filePath = filePath,
            code = trimmed,
            startLine = (offset + 1).coerceAtLeast(1),
        )
    }

    private fun parseBashTool(
        inputObj: JsonObject?,
        metaObj: JsonObject?,
        contentCleanCwd: String,
        cwd: String?,
    ): ToolOutputBlock.BashOutput {
        val command = inputObj.str("command").orEmpty()
        val description = metaObj.str("description") ?: inputObj.str("description").orEmpty()
        val isBg = metaObj.bool("background") ?: inputObj.bool("run_in_background") ?: false
        val shellId = metaObj.str("shell_id")
        val startMs = metaObj.long("start_time")
        val endMs = metaObj.long("end_time")
        val durationMs = if (startMs != null && endMs != null && endMs >= startMs && startMs > 0) {
            endMs - startMs
        } else null

        val rawOut = metaObj.str("output")?.takeIf { it.isNotEmpty() }
            ?: contentCleanCwd.trim().takeUnless { it.equals("no output", ignoreCase = true) }.orEmpty()
        val cleanOut = stripAnsi(rawOut).trimEnd()

        return ToolOutputBlock.BashOutput(
            command = command,
            description = description,
            output = cleanOut,
            cwd = cwd,
            durationMs = durationMs,
            isBackground = isBg,
            shellId = shellId,
        )
    }

    private fun buildEditOrWriteDiff(
        toolName: String,
        inputObj: JsonObject?,
        metaObj: JsonObject?,
        statusNote: String?,
    ): ToolOutputBlock.DiffBlock? {
        if (toolName !in setOf("edit", "multiedit", "write")) return null
        val filePath = inputObj.str("file_path").orEmpty()

        // 1. Metadata old_content / new_content (edit & multiedit)
        val metaOld = metaObj.str("old_content")
        val metaNew = metaObj.str("new_content")
        if (metaOld != null && metaNew != null && (metaOld.isNotEmpty() || metaNew.isNotEmpty())) {
            val lines = DiffUtil.compute(metaOld, metaNew)
            val adds = metaObj.int("additions") ?: lines.count { it.kind == DiffLineKind.ADDED }
            val dels = metaObj.int("removals") ?: lines.count { it.kind == DiffLineKind.REMOVED }
            return ToolOutputBlock.DiffBlock(
                filePath = filePath,
                lines = lines,
                additions = adds,
                removals = dels,
                statusNote = statusNote?.takeIf { it.isNotBlank() },
            )
        }

        // 2. Metadata unified diff string (write)
        val metaDiff = metaObj.str("diff")
        if (!metaDiff.isNullOrBlank()) {
            val lines = parseUnifiedDiff(metaDiff)
            val adds = metaObj.int("additions") ?: lines.count { it.kind == DiffLineKind.ADDED }
            val dels = metaObj.int("removals") ?: lines.count { it.kind == DiffLineKind.REMOVED }
            return ToolOutputBlock.DiffBlock(
                filePath = filePath,
                lines = lines,
                additions = adds,
                removals = dels,
                statusNote = statusNote?.takeIf { it.isNotBlank() },
            )
        }

        // 3. Fallback to input old_string / new_string
        val oldStr = inputObj.str("old_string") ?: inputObj.str("old_content")
        val newStr = inputObj.str("new_string") ?: inputObj.str("new_content")
        if (oldStr != null && newStr != null) {
            val lines = DiffUtil.compute(oldStr, newStr)
            return ToolOutputBlock.DiffBlock(
                filePath = filePath,
                lines = lines,
                additions = lines.count { it.kind == DiffLineKind.ADDED },
                removals = lines.count { it.kind == DiffLineKind.REMOVED },
                statusNote = statusNote?.takeIf { it.isNotBlank() },
            )
        }

        return null
    }

    private fun parseTerminalTool(content: String): ToolOutputBlock.TerminalView? {
        val (afterScreen, screen) = extractTag(content, "screen")
        if (screen != null) {
            val (afterScroll, scrollback) = extractTag(afterScreen, "scrollback")
            val body = buildString {
                val cleanScroll = scrollback?.let { stripAnsi(it).trim('\r', '\n') }.orEmpty()
                if (cleanScroll.isNotBlank()) {
                    append(cleanScroll)
                    append("\n---\n")
                }
                append(stripAnsi(screen).trim('\r', '\n'))
            }
            return ToolOutputBlock.TerminalView(
                label = "screen",
                statusHeader = stripAnsi(afterScroll).trim(),
                body = body,
            )
        }
        val (afterTranscript, transcript) = extractTag(content, "transcript")
        if (transcript != null) {
            return ToolOutputBlock.TerminalView(
                label = "transcript",
                statusHeader = stripAnsi(afterTranscript).trim(),
                body = stripAnsi(transcript).trim('\r', '\n'),
            )
        }
        return null
    }

    internal fun parseNumberedFileBody(body: String): Triple<String, Int, String?> {
        val rawLines = body.replace("\r\n", "\n").trim('\n').split('\n').toMutableList()
        var moreNote: String? = null

        // Pop optional trailing "(File has more lines...)" note and blank line before it
        while (rawLines.isNotEmpty() && rawLines.last().isBlank()) rawLines.removeAt(rawLines.lastIndex)
        if (rawLines.isNotEmpty() && MORE_LINES_REGEX.matches(rawLines.last().trim())) {
            moreNote = rawLines.removeAt(rawLines.lastIndex).trim().removePrefix("(").removeSuffix(")")
            while (rawLines.isNotEmpty() && rawLines.last().isBlank()) rawLines.removeAt(rawLines.lastIndex)
        }

        if (rawLines.isEmpty()) return Triple("", 1, moreNote)

        // Check whether lines follow Crush's "%6d|code" convention
        val matches = rawLines.map { LINE_NUM_PIPE_REGEX.matchEntire(it) }
        val matchCount = matches.count { it != null }
        if (matchCount >= (rawLines.size + 1) / 2 && matches.firstOrNull() != null) {
            val startLine = matches.firstNotNullOfOrNull { it?.groupValues?.get(1)?.toIntOrNull() } ?: 1
            val stripped = rawLines.mapIndexed { idx, orig ->
                val m = matches[idx]
                m?.groupValues?.get(2) ?: orig
            }.joinToString("\n")
            return Triple(stripped, startLine, moreNote)
        }

        return Triple(rawLines.joinToString("\n"), 1, moreNote)
    }

    internal fun extractDiagnostics(text: String): Pair<String, ParsedDiagnostics> {
        val (t1, fileDiagRaw) = extractTag(text, "file_diagnostics")
        val (t2, projDiagRaw) = extractTag(t1, "project_diagnostics")
        val (t3, summaryRaw) = extractTag(t2, "diagnostic_summary")

        val fileItems = fileDiagRaw?.let(::parseDiagnosticLines).orEmpty()
        val projItems = projDiagRaw?.let(::parseDiagnosticLines).orEmpty()
        val summaryLines = summaryRaw
            ?.replace("\r\n", "\n")
            ?.split('\n')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        return t3 to ParsedDiagnostics(
            fileDiagnostics = fileItems,
            projectDiagnostics = projItems,
            summaryLines = summaryLines,
        )
    }

    private fun parseDiagnosticLines(block: String): List<DiagnosticItem> {
        return block.replace("\r\n", "\n")
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                val m = DIAG_LINE_REGEX.matchEntire(line)
                if (m != null) {
                    val sev = when (m.groupValues[1].lowercase()) {
                        "error" -> DiagnosticSeverity.ERROR
                        "warn", "warning" -> DiagnosticSeverity.WARN
                        "hint" -> DiagnosticSeverity.HINT
                        else -> DiagnosticSeverity.INFO
                    }
                    DiagnosticItem(
                        severity = sev,
                        location = m.groupValues[2],
                        source = m.groupValues[3],
                        message = m.groupValues[4].trim(),
                        raw = line,
                    )
                } else {
                    DiagnosticItem(
                        severity = DiagnosticSeverity.INFO,
                        location = "",
                        source = "",
                        message = line,
                        raw = line,
                    )
                }
            }
    }

    internal fun extractTag(text: String, tagName: String): Pair<String, String?> {
        val open = "<$tagName>"
        val close = "</$tagName>"
        val start = text.indexOf(open)
        if (start < 0) return text to null
        val contentStart = start + open.length
        val end = text.indexOf(close, contentStart)
        if (end < 0) return text to null
        val inner = text.substring(contentStart, end)
        val remaining = buildString {
            append(text.substring(0, start))
            append(text.substring(end + close.length))
        }
        return remaining to inner
    }

    private fun unwrapResultTag(text: String): String {
        val (rest, inner) = extractTag(text, "result")
        if (inner == null) return text
        val trimmedRest = rest.trim()
        val trimmedInner = inner.trim()
        return if (trimmedRest.isEmpty()) trimmedInner else "$trimmedInner\n$trimmedRest"
    }

    internal fun isUnifiedDiff(text: String): Boolean {
        val lines = text.lineSequence().take(20).toList()
        val hasHunk = lines.any { it.startsWith("@@ ") }
        val hasHeaders = lines.any { it.startsWith("--- ") } && lines.any { it.startsWith("+++ ") }
        return hasHunk && hasHeaders
    }

    internal fun parseUnifiedDiff(diffText: String): List<DiffLine> {
        val result = mutableListOf<DiffLine>()
        var oldNum = 1
        var newNum = 1
        val hunkRegex = Regex("^@@ -(\\d+)(?:,\\d+)? \\+(\\d+)(?:,\\d+)? @@.*")

        diffText.replace("\r\n", "\n").split('\n').forEach { line ->
            when {
                line.startsWith("diff ") || line.startsWith("index ") || line.startsWith("--- ") || line.startsWith("+++ ") -> {
                    // skip unified diff file header boilerplate
                }
                line.startsWith("@@ ") -> {
                    val m = hunkRegex.matchEntire(line)
                    if (m != null) {
                        oldNum = m.groupValues[1].toIntOrNull() ?: oldNum
                        newNum = m.groupValues[2].toIntOrNull() ?: newNum
                    }
                }
                line.startsWith("+") -> {
                    result.add(DiffLine(DiffLineKind.ADDED, null, newNum++, line.substring(1)))
                }
                line.startsWith("-") -> {
                    result.add(DiffLine(DiffLineKind.REMOVED, oldNum++, null, line.substring(1)))
                }
                line.startsWith(" ") -> {
                    result.add(DiffLine(DiffLineKind.CONTEXT, oldNum++, newNum++, line.substring(1)))
                }
                line == "\\ No newline at end of file" -> Unit
                line.isNotEmpty() -> {
                    result.add(DiffLine(DiffLineKind.CONTEXT, oldNum++, newNum++, line))
                }
            }
        }
        return result
    }

    private fun looksLikeMarkdown(content: String): Boolean {
        return content.contains("# ") ||
            content.contains("## ") ||
            content.contains("```") ||
            content.contains("**") ||
            content.contains("\n- ") ||
            content.contains("\n1. ")
    }

    private fun parseJsonObject(raw: String?): JsonObject? {
        if (raw.isNullOrBlank()) return null
        return runCatching { CrushJson.parseToJsonElement(raw) as? JsonObject }.getOrNull()
    }

    private fun JsonObject?.str(key: String): String? =
        (this?.get(key) as? JsonPrimitive)?.contentOrNull

    private fun JsonObject?.int(key: String): Int? =
        (this?.get(key) as? JsonPrimitive)?.intOrNull

    private fun JsonObject?.long(key: String): Long? =
        (this?.get(key) as? JsonPrimitive)?.longOrNull

    private fun JsonObject?.bool(key: String): Boolean? =
        (this?.get(key) as? JsonPrimitive)?.booleanOrNull
}
