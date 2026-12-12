package com.crushdroid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crushdroid.platform.copyToClipboard
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette
import com.crushdroid.ui.theme.LocalCrushTextStyles
import com.crushdroid.ui.theme.applyCjkLatinSpacing
import com.crushdroid.util.DiffLine
import com.crushdroid.util.DiffLineKind
import kotlinx.coroutines.delay

internal enum class TableAlign {
    LEFT,
    CENTER,
    RIGHT,
}

internal sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Code(val language: String, val code: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Bullet(val orderedNumber: String?, val indentLevel: Int, val text: String) : MdBlock
    data class Table(
        val headers: List<String>,
        val alignments: List<TableAlign>,
        val rows: List<List<String>>,
    ) : MdBlock
    data object HorizontalRule : MdBlock
    data class Paragraph(val text: String) : MdBlock
}

private val TABLE_SEP_CELL_REGEX = Regex("^:?-{2,}:?$")
private val HR_REGEX = Regex("^([-*_])(?:\\s*\\1){2,}\\s*$")
private val NUMBERED_LIST_REGEX = Regex("^\\d+\\.\\s+.*")

internal fun splitTableRow(line: String): List<String> {
    var s = line.trim()
    if (s.startsWith("|")) s = s.substring(1)
    if (s.endsWith("|") && !s.endsWith("\\|")) s = s.substring(0, s.length - 1)

    val cells = mutableListOf<String>()
    val buf = StringBuilder()
    var i = 0
    while (i < s.length) {
        if (s[i] == '\\' && i + 1 < s.length && s[i + 1] == '|') {
            buf.append('|')
            i += 2
        } else if (s[i] == '|') {
            cells.add(buf.toString().trim())
            buf.clear()
            i++
        } else {
            buf.append(s[i])
            i++
        }
    }
    cells.add(buf.toString().trim())
    return cells
}

private fun parseTableSeparator(line: String): List<TableAlign>? {
    if (!line.contains('|') && !line.trim().startsWith("---")) return null
    val cells = splitTableRow(line)
    if (cells.isEmpty()) return null
    if (!cells.all { TABLE_SEP_CELL_REGEX.matches(it) }) return null
    return cells.map { cell ->
        val left = cell.startsWith(":")
        val right = cell.endsWith(":")
        when {
            left && right -> TableAlign.CENTER
            right -> TableAlign.RIGHT
            else -> TableAlign.LEFT
        }
    }
}

private fun isTableStart(lines: List<String>, index: Int): Boolean {
    if (index + 1 >= lines.size) return false
    val headerLine = lines[index]
    val sepLine = lines[index + 1]
    if (!headerLine.contains('|')) return false
    val sep = parseTableSeparator(sepLine) ?: return false
    val headers = splitTableRow(headerLine)
    return headers.size >= 2 || sep.size >= 2 || (headerLine.trim().startsWith("|") && sep.isNotEmpty())
}

internal fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val lines = input.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val leadingSpaces = line.indexOfFirst { it != ' ' && it != '\t' }.let { if (it < 0) 0 else it }
        val indentLevel = (leadingSpaces / 2).coerceIn(0, 3)
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("```") -> {
                val lang = trimmed.removePrefix("```").trim()
                val sb = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(lines[i])
                    i++
                }
                if (i < lines.size) i++
                blocks.add(MdBlock.Code(lang, sb.toString()))
            }
            isTableStart(lines, i) -> {
                val rawHeaders = splitTableRow(lines[i])
                val alignments = parseTableSeparator(lines[i + 1]).orEmpty()
                val colCount = maxOf(rawHeaders.size, alignments.size)
                val headers = List(colCount) { idx -> rawHeaders.getOrElse(idx) { "" } }
                val alignedCols = List(colCount) { idx -> alignments.getOrElse(idx) { TableAlign.LEFT } }
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size) {
                    val rowLine = lines[i]
                    val rowTrim = rowLine.trim()
                    if (rowTrim.isEmpty() || !rowLine.contains('|') || rowTrim.startsWith("```")) break
                    val rawCells = splitTableRow(rowLine)
                    rows.add(List(colCount) { idx -> rawCells.getOrElse(idx) { "" } })
                    i++
                }
                blocks.add(MdBlock.Table(headers, alignedCols, rows))
            }
            trimmed.startsWith("### ") -> {
                blocks.add(MdBlock.Heading(3, trimmed.removePrefix("### ")))
                i++
            }
            trimmed.startsWith("## ") -> {
                blocks.add(MdBlock.Heading(2, trimmed.removePrefix("## ")))
                i++
            }
            trimmed.startsWith("# ") -> {
                blocks.add(MdBlock.Heading(1, trimmed.removePrefix("# ")))
                i++
            }
            HR_REGEX.matches(trimmed.trimEnd()) -> {
                blocks.add(MdBlock.HorizontalRule)
                i++
            }
            trimmed.startsWith("> ") -> {
                val sb = StringBuilder()
                while (i < lines.size && lines[i].trimStart().startsWith("> ")) {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(lines[i].trimStart().removePrefix("> "))
                    i++
                }
                blocks.add(MdBlock.Quote(sb.toString()))
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                blocks.add(MdBlock.Bullet(orderedNumber = null, indentLevel = indentLevel, text = trimmed.drop(2)))
                i++
            }
            NUMBERED_LIST_REGEX.matches(trimmed) -> {
                val dotIdx = trimmed.indexOf('.')
                val num = trimmed.substring(0, dotIdx + 1)
                val body = trimmed.substring(dotIdx + 1).trimStart()
                blocks.add(MdBlock.Bullet(orderedNumber = num, indentLevel = indentLevel, text = body))
                i++
            }
            trimmed.isEmpty() -> {
                i++
            }
            else -> {
                val sb = StringBuilder(line)
                i++
                while (i < lines.size) {
                    val next = lines[i]
                    val nt = next.trimStart()
                    if (nt.isEmpty() || nt.startsWith("```") || nt.startsWith("# ") ||
                        nt.startsWith("## ") || nt.startsWith("### ") || nt.startsWith("> ") ||
                        nt.startsWith("- ") || nt.startsWith("* ") ||
                        NUMBERED_LIST_REGEX.matches(nt) ||
                        HR_REGEX.matches(nt.trimEnd()) ||
                        isTableStart(lines, i)
                    ) break
                    sb.append('\n').append(next)
                    i++
                }
                blocks.add(MdBlock.Paragraph(sb.toString()))
            }
        }
    }
    return blocks
}

private fun parseInlineMarkdown(
    text: String,
    monoFamily: FontFamily,
    codeBg: Color,
    codeFg: Color,
    linkColor: Color,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    val plainBuf = StringBuilder()

    fun flushPlain() {
        if (plainBuf.isNotEmpty()) {
            append(applyCjkLatinSpacing(plainBuf.toString()))
            plainBuf.clear()
        }
    }

    while (i < text.length) {
        when {
            text.startsWith("`", i) -> {
                val end = text.indexOf('`', i + 1)
                if (end > i) {
                    flushPlain()
                    // Subtle thin space around inline code chips for clean CJK separation
                    append('\u2009')
                    withStyle(
                        SpanStyle(
                            fontFamily = monoFamily,
                            background = codeBg,
                            color = codeFg,
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum 1, zero 1",
                        ),
                    ) {
                        append("\u2009${text.substring(i + 1, end)}\u2009")
                    }
                    append('\u2009')
                    i = end + 1
                } else {
                    plainBuf.append(text[i++])
                }
            }
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i) {
                    flushPlain()
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(applyCjkLatinSpacing(text.substring(i + 2, end)))
                    }
                    i = end + 2
                } else {
                    plainBuf.append(text[i++])
                }
            }
            text.startsWith("*", i) && !text.startsWith("**", i) -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1 && !text.substring(i + 1, end).contains('\n')) {
                    flushPlain()
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(applyCjkLatinSpacing(text.substring(i + 1, end)))
                    }
                    i = end + 1
                } else {
                    plainBuf.append(text[i++])
                }
            }
            text.startsWith("[", i) -> {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket > i && closeBracket + 1 < text.length && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen > closeBracket) {
                        flushPlain()
                        val label = text.substring(i + 1, closeBracket)
                        withStyle(SpanStyle(color = linkColor, fontWeight = FontWeight.Medium)) {
                            append(applyCjkLatinSpacing(label))
                        }
                        i = closeParen + 1
                        continue
                    }
                }
                plainBuf.append(text[i++])
            }
            else -> plainBuf.append(text[i++])
        }
    }
    flushPlain()
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = LocalCrushPalette.current.fgBase,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val styles = LocalCrushTextStyles.current
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    SelectionContainer {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            blocks.forEachIndexed { idx, block ->
                when (block) {
                    is MdBlock.Heading -> {
                        val topSpace = if (idx == 0) 0.dp else when (block.level) {
                            1 -> 8.dp
                            2 -> 6.dp
                            else -> 4.dp
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = topSpace),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            when (block.level) {
                                1 -> {
                                    Text(
                                        text = parseInlineMarkdown(block.text, fonts.mono, palette.bgMostVisible, palette.accent, palette.info),
                                        style = styles.h1,
                                        color = palette.fgBase,
                                    )
                                    HorizontalDivider(color = palette.separator, thickness = 1.dp)
                                }
                                2 -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(14.dp)
                                                .background(palette.primary, RoundedCornerShape(1.dp)),
                                        )
                                        Text(
                                            text = parseInlineMarkdown(block.text, fonts.mono, palette.bgMostVisible, palette.accent, palette.info),
                                            style = styles.h2,
                                            color = palette.fgBase,
                                        )
                                    }
                                }
                                else -> {
                                    Text(
                                        text = parseInlineMarkdown(block.text, fonts.mono, palette.bgMostVisible, palette.accent, palette.info),
                                        style = styles.h3,
                                        color = palette.accent,
                                    )
                                }
                            }
                        }
                    }
                    is MdBlock.Code -> {
                        CodeBlockView(code = block.code, language = block.language)
                    }
                    is MdBlock.Table -> {
                        MarkdownTableView(table = block, textColor = textColor)
                    }
                    is MdBlock.HorizontalRule -> {
                        HorizontalDivider(
                            color = palette.separator,
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                    is MdBlock.Quote -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.bgLessVisible.copy(alpha = 0.4f))
                                .height(IntrinsicSize.Min),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .fillMaxHeight()
                                    .background(palette.primary.copy(alpha = 0.85f)),
                            )
                            Text(
                                text = parseInlineMarkdown(block.text, fonts.mono, palette.bgMostVisible, palette.accent, palette.info),
                                style = styles.proseSmall,
                                color = palette.fgSubtle,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    is MdBlock.Bullet -> {
                        val indentDp = (block.indentLevel * 14).dp
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = indentDp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            if (block.orderedNumber != null) {
                                Text(
                                    text = block.orderedNumber,
                                    style = styles.tabularStat.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.secondary,
                                    modifier = Modifier
                                        .widthIn(min = 22.dp)
                                        .padding(top = 4.dp, end = 4.dp),
                                )
                            } else {
                                // Crisp geometric marker optically aligned to first-line midline (no unicode bullet)
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .padding(top = 9.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (block.indentLevel == 0) 4.5.dp else 3.5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (block.indentLevel == 0) palette.secondary
                                                else palette.fgMoreSubtle,
                                            ),
                                    )
                                }
                            }
                            Text(
                                text = parseInlineMarkdown(block.text, fonts.mono, palette.bgMostVisible, palette.accent, palette.info),
                                style = styles.prose,
                                color = textColor,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    is MdBlock.Paragraph -> {
                        Text(
                            text = parseInlineMarkdown(block.text, fonts.mono, palette.bgMostVisible, palette.accent, palette.info),
                            style = styles.prose,
                            color = textColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownTableView(
    table: MdBlock.Table,
    textColor: Color,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val styles = LocalCrushTextStyles.current
    val colCount = table.headers.size
    if (colCount == 0) return

    val naturalWidths = remember(table) {
        List(colCount) { col ->
            val maxUnits = maxOf(
                visualCharUnits(table.headers[col]),
                table.rows.maxOfOrNull { visualCharUnits(it.getOrElse(col) { "" }) } ?: 4,
            )
            ((maxUnits * 8.4f) + 22f).coerceIn(72f, 248f)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val dividerTotalDp = (colCount - 1).coerceAtLeast(0).toFloat()
        val availContentWidth = (maxWidth.value - 2f - dividerTotalDp).coerceAtLeast(120f)
        val naturalSum = naturalWidths.sum().coerceAtLeast(1f)

        // When table is narrower than available width, proportionally expand columns to fill 100% cleanly!
        // When wider, preserve crisp natural column widths with horizontal scrolling.
        val colWidths = if (naturalSum < availContentWidth) {
            val scale = availContentWidth / naturalSum
            naturalWidths.map { (it * scale).dp }
        } else {
            naturalWidths.map { it.dp }
        }
        val totalWidth = colWidths.fold(0.dp) { acc, w -> acc + w } + dividerTotalDp.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(3.dp))
                .background(palette.bgLeastVisible)
                .border(1.dp, palette.separator, RoundedCornerShape(3.dp))
                .then(
                    if (naturalSum >= availContentWidth) Modifier.horizontalScroll(rememberScrollState())
                    else Modifier,
                ),
        ) {
            Column {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(palette.bgLessVisible)
                        .height(IntrinsicSize.Min),
                ) {
                    table.headers.forEachIndexed { col, cellText ->
                        val align = when (table.alignments.getOrElse(col) { TableAlign.LEFT }) {
                            TableAlign.CENTER -> TextAlign.Center
                            TableAlign.RIGHT -> TextAlign.End
                            TableAlign.LEFT -> TextAlign.Start
                        }
                        Box(
                            modifier = Modifier
                                .width(colWidths[col])
                                .fillMaxHeight()
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            contentAlignment = when (align) {
                                TextAlign.Center -> Alignment.Center
                                TextAlign.End -> Alignment.CenterEnd
                                else -> Alignment.CenterStart
                            },
                        ) {
                            Text(
                                text = parseInlineMarkdown(cellText, fonts.mono, palette.bgMostVisible, palette.accent, palette.info),
                                style = styles.tableHeader,
                                color = palette.fgBase,
                                textAlign = align,
                            )
                        }
                        if (col < colCount - 1) {
                            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(palette.separator))
                        }
                    }
                }

                Box(modifier = Modifier.width(totalWidth).height(1.dp).background(palette.primary.copy(alpha = 0.55f)))

                // Body Rows
                table.rows.forEachIndexed { rowIdx, rowCells ->
                    val rowBg = if (rowIdx % 2 == 0) palette.bgBase else palette.bgLeastVisible
                    Row(
                        modifier = Modifier
                            .background(rowBg)
                            .height(IntrinsicSize.Min),
                    ) {
                        rowCells.forEachIndexed { col, cellText ->
                            val align = when (table.alignments.getOrElse(col) { TableAlign.LEFT }) {
                                TableAlign.CENTER -> TextAlign.Center
                                TableAlign.RIGHT -> TextAlign.End
                                TableAlign.LEFT -> TextAlign.Start
                            }
                            Box(
                                modifier = Modifier
                                    .width(colWidths[col])
                                    .fillMaxHeight()
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                contentAlignment = when (align) {
                                    TextAlign.Center -> Alignment.Center
                                    TextAlign.End -> Alignment.CenterEnd
                                    else -> Alignment.CenterStart
                                },
                            ) {
                                Text(
                                    text = parseInlineMarkdown(cellText, fonts.mono, palette.bgMostVisible, palette.accent, palette.info),
                                    style = styles.tableCell,
                                    color = textColor,
                                    textAlign = align,
                                )
                            }
                            if (col < colCount - 1) {
                                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(palette.separator.copy(alpha = 0.65f)))
                            }
                        }
                    }
                    if (rowIdx < table.rows.lastIndex) {
                        Box(modifier = Modifier.width(totalWidth).height(1.dp).background(palette.separator.copy(alpha = 0.5f)))
                    }
                }
            }
        }
    }
}

private fun visualCharUnits(text: String): Int {
    val plain = text.replace("**", "").replace("`", "")
    var units = 0
    for (ch in plain) {
        units += if (ch.code > 0x2E80) 2 else 1
    }
    return units.coerceAtLeast(3)
}

@Composable
fun CodeBlockView(
    code: String,
    language: String = "",
    modifier: Modifier = Modifier,
    startLineNumber: Int = 1,
    showLineNumbers: Boolean? = null,
    headerTitle: String? = null,
    footerNote: String? = null,
    isError: Boolean = false,
) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    var copied by remember(code) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400)
            copied = false
        }
    }

    val lines = remember(code) { code.split('\n') }
    val displayLineNumbers = showLineNumbers ?: (lines.size >= 3)
    val highlighted = remember(code, language, palette) {
        SyntaxHighlighter.highlight(code, language, palette)
    }
    val borderColor = if (isError) palette.destructive.copy(alpha = 0.55f) else palette.separator

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isError) palette.destructive.copy(alpha = 0.12f)
                    else palette.bgLessVisible.copy(alpha = 0.72f),
                )
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!headerTitle.isNullOrBlank()) {
                Text(
                    text = headerTitle,
                    style = styles.metaFooter,
                    color = palette.fgSubtle,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
            val langLabel = language.ifBlank { if (headerTitle.isNullOrBlank()) "code" else "" }.uppercase()
            if (langLabel.isNotBlank()) {
                Text(
                    text = langLabel,
                    style = styles.badge,
                    color = if (isError) palette.destructive else palette.fgMoreSubtle,
                    modifier = if (headerTitle.isNullOrBlank()) Modifier.weight(1f) else Modifier,
                )
            } else if (headerTitle.isNullOrBlank()) {
                Spacer(Modifier.weight(1f))
            }
            IconButton(
                onClick = {
                    copyToClipboard(code)
                    copied = true
                },
                modifier = Modifier.size(22.dp),
            ) {
                Icon(
                    imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                    contentDescription = "Copy",
                    tint = if (copied) palette.success else palette.fgSubtle,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        SelectionContainer {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
            ) {
                if (displayLineNumbers) {
                    val gutterText = remember(lines.size, startLineNumber) {
                        val lastNum = startLineNumber + lines.size - 1
                        val width = lastNum.toString().length.coerceAtLeast(2)
                        (startLineNumber..lastNum).joinToString("\n") { it.toString().padStart(width) }
                    }
                    Text(
                        text = gutterText,
                        style = styles.codeBlock,
                        color = palette.fgMostSubtle.copy(alpha = 0.75f),
                        modifier = Modifier.padding(start = 8.dp, end = 10.dp),
                    )
                }
                Text(
                    text = highlighted,
                    style = styles.codeBlock,
                    color = if (isError) palette.destructive else palette.fgBase,
                    modifier = Modifier.padding(
                        start = if (displayLineNumbers) 0.dp else 9.dp,
                        end = 10.dp,
                    ),
                )
            }
        }
        if (!footerNote.isNullOrBlank()) {
            HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
            Text(
                text = footerNote,
                style = styles.metaFooter,
                color = palette.fgMoreSubtle,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun UnifiedDiffView(
    lines: List<DiffLine>,
    modifier: Modifier = Modifier,
    maxLines: Int = 400,
) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    val shown = if (lines.size > maxLines) lines.take(maxLines) else lines
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, palette.separator, RoundedCornerShape(3.dp))
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 5.dp),
    ) {
        shown.forEach { line ->
            val bg = when (line.kind) {
                DiffLineKind.ADDED -> palette.diffInsertBg
                DiffLineKind.REMOVED -> palette.diffDeleteBg
                DiffLineKind.CONTEXT -> Color.Transparent
            }
            val fg = when (line.kind) {
                DiffLineKind.ADDED -> palette.diffInsertFg
                DiffLineKind.REMOVED -> palette.diffDeleteFg
                DiffLineKind.CONTEXT -> palette.fgSubtle
            }
            val prefix = when (line.kind) {
                DiffLineKind.ADDED -> "+"
                DiffLineKind.REMOVED -> "-"
                DiffLineKind.CONTEXT -> " "
            }
            val oldNum = line.oldLineNumber?.toString()?.padStart(4) ?: "    "
            val newNum = line.newLineNumber?.toString()?.padStart(4) ?: "    "
            Text(
                text = "$oldNum $newNum $prefix ${line.text}",
                style = styles.diffLine,
                color = fg,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .padding(horizontal = 8.dp, vertical = 1.dp),
            )
        }
        if (lines.size > maxLines) {
            Text(
                text = "... ${lines.size - maxLines} more lines ...",
                style = styles.metaFooter,
                color = palette.fgMoreSubtle,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}
