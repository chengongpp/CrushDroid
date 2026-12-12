package com.crushdroid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crushdroid.ui.theme.LocalCrushPalette
import com.crushdroid.ui.theme.LocalCrushTextStyles
import com.crushdroid.util.DiagnosticItem
import com.crushdroid.util.DiagnosticSeverity
import com.crushdroid.util.ParsedDiagnostics
import com.crushdroid.util.ParsedToolPayload
import com.crushdroid.util.ToolOutputBlock

@Composable
fun StructuredToolOutputView(
    payload: ParsedToolPayload,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (val primary = payload.primary) {
            is ToolOutputBlock.CodeFile -> {
                val lang = remember(primary.filePath) {
                    SyntaxHighlighter.languageFromFilePath(primary.filePath)
                }
                val shortPath = remember(primary.filePath) {
                    primary.filePath.ifBlank { null }
                }
                CodeBlockView(
                    code = primary.code.take(12_000),
                    language = lang,
                    startLineNumber = primary.startLine,
                    showLineNumbers = true,
                    headerTitle = shortPath,
                    footerNote = primary.hasMoreNote,
                )
            }

            is ToolOutputBlock.SkillLoaded -> {
                SkillLoadedCard(name = primary.name, description = primary.description)
            }

            is ToolOutputBlock.BashOutput -> {
                BashToolOutputView(block = primary)
            }

            is ToolOutputBlock.DiffBlock -> {
                DiffBlockCard(block = primary)
            }

            is ToolOutputBlock.TerminalView -> {
                if (primary.statusHeader.isNotBlank()) {
                    Text(
                        text = primary.statusHeader,
                        style = LocalCrushTextStyles.current.metaFooter,
                        color = LocalCrushPalette.current.fgSubtle,
                    )
                }
                if (primary.body.isNotBlank()) {
                    CodeBlockView(
                        code = primary.body.take(8_000),
                        language = primary.label,
                        showLineNumbers = false,
                    )
                }
            }

            is ToolOutputBlock.JsonBlock -> {
                CodeBlockView(
                    code = primary.prettyJson.take(8_000),
                    language = "json",
                )
            }

            is ToolOutputBlock.MarkdownBlock -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(LocalCrushPalette.current.bgLeastVisible)
                        .border(1.dp, LocalCrushPalette.current.separator, RoundedCornerShape(3.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    MarkdownText(markdown = primary.markdown.take(8_000))
                }
            }

            is ToolOutputBlock.PlainOutput -> {
                if (primary.text.isNotBlank()) {
                    CodeBlockView(
                        code = primary.text.take(8_000),
                        language = primary.label,
                        showLineNumbers = false,
                        isError = primary.isError,
                    )
                }
            }

            null -> Unit
        }

        // Show standalone cwd pill when primary isn't BashOutput (which already renders cwd inline)
        if (payload.primary !is ToolOutputBlock.BashOutput && !payload.cwd.isNullOrBlank()) {
            MetaPillRow(cwd = payload.cwd, durationMs = null, isBackground = false, shellId = null)
        }

        if (!payload.diagnostics.isEmpty) {
            DiagnosticsCard(diagnostics = payload.diagnostics)
        }
    }
}

@Composable
private fun BashToolOutputView(block: ToolOutputBlock.BashOutput) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (block.command.isNotBlank()) {
            val highlightedCmd = remember(block.command, palette) {
                SyntaxHighlighter.highlight(block.command, "bash", palette)
            }
            SelectionContainer {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.bgLeastVisible)
                        .border(1.dp, palette.separator, RoundedCornerShape(3.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.padding(top = 2.dp).size(13.dp),
                    )
                    Text(
                        text = highlightedCmd,
                        style = styles.codeBlock,
                        color = palette.fgBase,
                    )
                }
            }
        }

        if (!block.cwd.isNullOrBlank() || block.durationMs != null || block.isBackground) {
            MetaPillRow(
                cwd = block.cwd,
                durationMs = block.durationMs,
                isBackground = block.isBackground,
                shellId = block.shellId,
            )
        }

        if (block.output.isNotBlank()) {
            CodeBlockView(
                code = block.output.take(8_000),
                language = "stdout",
                showLineNumbers = false,
            )
        }
    }
}

@Composable
private fun MetaPillRow(
    cwd: String?,
    durationMs: Long?,
    isBackground: Boolean,
    shellId: String?,
) {
    val palette = LocalCrushPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!cwd.isNullOrBlank()) {
            InlineMetaChip(
                icon = Icons.Outlined.FolderOpen,
                text = cwd,
                tint = palette.fgSubtle,
            )
        }
        if (durationMs != null) {
            val label = if (durationMs >= 1000L) {
                val secs = (durationMs / 100L) / 10.0
                "${secs}s"
            } else {
                "${durationMs}ms"
            }
            InlineMetaChip(
                icon = Icons.Outlined.Schedule,
                text = label,
                tint = palette.fgMoreSubtle,
            )
        }
        if (isBackground) {
            InlineMetaChip(
                icon = Icons.Outlined.PlayCircleOutline,
                text = shellId?.takeIf { it.isNotBlank() }?.let { "BG · $it" } ?: "BG",
                tint = palette.busy,
            )
        }
    }
}

@Composable
private fun InlineMetaChip(
    icon: ImageVector,
    text: String,
    tint: Color,
) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(palette.bgLessVisible.copy(alpha = 0.65f))
            .border(1.dp, palette.separator.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(11.dp))
        Text(
            text = text,
            style = styles.metaFooter,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DiffBlockCard(block: ToolOutputBlock.DiffBlock) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (block.filePath.isNotBlank() || block.additions > 0 || block.removals > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (block.filePath.isNotBlank()) {
                    Icon(
                        imageVector = Icons.Outlined.Difference,
                        contentDescription = null,
                        tint = palette.fgMoreSubtle,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = block.filePath,
                        style = styles.metaFooter,
                        color = palette.fgSubtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (block.additions > 0) {
                    Text(
                        text = "+${block.additions}",
                        style = styles.tabularStat,
                        color = palette.diffInsertFg,
                    )
                }
                if (block.removals > 0) {
                    Text(
                        text = "-${block.removals}",
                        style = styles.tabularStat,
                        color = palette.diffDeleteFg,
                    )
                }
            }
        }
        if (block.lines.isNotEmpty()) {
            UnifiedDiffView(lines = block.lines, maxLines = 120)
        }
    }
}

@Composable
private fun SkillLoadedCard(name: String, description: String) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.AutoFixHigh,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.padding(top = 2.dp).size(14.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = name, style = styles.toolHeader, color = palette.accent)
            if (description.isNotBlank()) {
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
            }
        }
    }
}

@Composable
private fun DiagnosticsCard(diagnostics: ParsedDiagnostics) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current

    val allItems = diagnostics.fileDiagnostics + diagnostics.projectDiagnostics
    val hasError = allItems.any { it.severity == DiagnosticSeverity.ERROR }
    val borderColor = if (hasError) palette.destructive.copy(alpha = 0.45f) else palette.warning.copy(alpha = 0.45f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgLessVisible.copy(alpha = 0.72f))
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (hasError) Icons.Outlined.ErrorOutline else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = if (hasError) palette.destructive else palette.warning,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "DIAGNOSTICS",
                style = styles.badge,
                color = if (hasError) palette.destructive else palette.warning,
                modifier = Modifier.weight(1f),
            )
            if (diagnostics.summaryLines.isNotEmpty()) {
                Text(
                    text = diagnostics.summaryLines.first(),
                    style = styles.metaFooter,
                    color = palette.fgMoreSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            allItems.take(20).forEach { item ->
                DiagnosticRow(item = item)
            }
            if (diagnostics.summaryLines.size > 1) {
                HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
                diagnostics.summaryLines.drop(1).forEach { line ->
                    Text(text = line, style = styles.metaFooter, color = palette.fgMoreSubtle)
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(item: DiagnosticItem) {
    val palette = LocalCrushPalette.current
    val styles = LocalCrushTextStyles.current
    val (icon, color) = when (item.severity) {
        DiagnosticSeverity.ERROR -> Icons.Outlined.ErrorOutline to palette.destructive
        DiagnosticSeverity.WARN -> Icons.Outlined.WarningAmber to palette.warning
        DiagnosticSeverity.HINT -> Icons.Outlined.TipsAndUpdates to palette.info
        DiagnosticSeverity.INFO -> Icons.Outlined.Info to palette.info
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.padding(top = 2.dp).size(12.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (item.location.isNotBlank()) {
                val shortLoc = item.location.substringAfterLast('/').substringAfterLast('\\')
                Text(
                    text = if (item.source.isNotBlank()) "$shortLoc · ${item.source}" else shortLoc,
                    style = styles.metaFooter,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = item.message.ifBlank { item.raw },
                style = MaterialTheme.typography.bodySmall,
                color = palette.fgBase,
            )
        }
    }
}
