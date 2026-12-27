package com.crushdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crushdroid.api.BotStatusSnapshot
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.ui.theme.EditorialMaxProseWidth
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette

@Composable
fun BotStatusScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    var showInitConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .then(if (showBackToTree) Modifier.statusBarsPadding() else Modifier),
    ) {
        // Compact Top Action Row (only back + session/segment info + refresh)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(palette.bgLeastVisible)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showBackToTree) {
                IconButton(onClick = { store.showMobileTree() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            val segLabel = state.botStatus?.let { "${it.mainSessionId} · ${it.segmentId}" }.orEmpty()
            Text(
                text = segLabel.ifBlank { s.botCoordinatorTitle },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                color = palette.fgSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { store.refreshBotStatus() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        if (state.botIsWorkingAction) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.primary)
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = EditorialMaxProseWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.botStatus?.let { st ->
                    BudgetAndLayersCard(status = st)
                    FeatureFlagsCard(status = st)
                }

                // Maintenance Actions Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.bgLeastVisible)
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = s.botMaintenanceTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.fgBase,
                    )

                    MaintenanceActionRow(
                        icon = Icons.Outlined.Compress,
                        title = s.botCompactSegment,
                        description = s.botCompactSegmentDesc,
                        actionLabel = s.compactNow,
                        enabled = !state.botIsWorkingAction,
                        onClick = { store.compactBotNow() },
                    )
                    HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
                    MaintenanceActionRow(
                        icon = Icons.Outlined.RestartAlt,
                        title = s.botResetContext,
                        description = s.botResetContextDesc,
                        actionLabel = "/new-bot",
                        enabled = !state.botIsWorkingAction,
                        onClick = { store.resetBotContext() },
                    )
                    HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
                    MaintenanceActionRow(
                        icon = Icons.Outlined.Backup,
                        title = s.botCreateBackup,
                        description = s.botCreateBackupDesc,
                        actionLabel = "Backup",
                        enabled = !state.botIsWorkingAction,
                        onClick = { store.createBotBackup() },
                    )
                    HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
                    MaintenanceActionRow(
                        icon = Icons.Outlined.CleaningServices,
                        title = s.botInitializeFresh,
                        description = s.botInitializeFreshDesc,
                        actionLabel = "Init",
                        destructive = true,
                        enabled = !state.botIsWorkingAction,
                        onClick = { showInitConfirm = true },
                    )
                }

                // Latest Backup Manifest
                state.botLastBackup?.let { bk ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.bgLeastVisible)
                            .border(1.dp, palette.success.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.CheckCircleOutline, null, tint = palette.success, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${s.botLastBackupLabel} (${bk.reason})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.fgBase,
                            )
                        }
                        Text(
                            text = bk.backupDir,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = fonts.mono),
                            color = palette.fgSubtle,
                        )
                        Text(
                            text = "Spaces: ${bk.spacesCount} · Tasks: ${bk.tasksCount} · Ledger: ${bk.ledgerCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.fgMoreSubtle,
                        )
                    }
                }
            }
        }
    }

    if (showInitConfirm) {
        AlertDialog(
            onDismissRequest = { showInitConfirm = false },
            shape = RoundedCornerShape(6.dp),
            containerColor = palette.bgLeastVisible,
            title = { Text(s.botInitializeConfirmTitle) },
            text = { Text(s.botInitializeConfirmBody, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        showInitConfirm = false
                        store.initializeBot()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.destructive),
                    shape = RoundedCornerShape(4.dp),
                ) { Text(s.botInitializeFresh) }
            },
            dismissButton = {
                TextButton(onClick = { showInitConfirm = false }) { Text(s.cancel) }
            },
        )
    }
}

@Composable
private fun BudgetAndLayersCard(status: BotStatusSnapshot) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    val budget = status.budget
    val layers = status.layers
    val denom = budget.softLine.coerceAtLeast(1).toFloat()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = s.botContextBudgetTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.fgBase,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${formatTok(status.estimatedTokens)} / ${formatTok(budget.softLine)} (Soft)",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                color = if (status.estimatedTokens > budget.softLine && budget.softLine > 0) palette.warning else palette.accent,
            )
        }

        // Stacked 5-layer progress bar relative to SoftLine S
        val layerSpecs = listOf(
            Triple(s.botLayerSystem, layers.systemPromptTokens, palette.primary),
            Triple(s.botLayerMemory, layers.memoryBlockTokens, palette.secondary),
            Triple(s.botLayerHandoff, layers.handoffHeaderTokens, palette.warning),
            Triple(s.botLayerRetained, layers.retainedPrefixTokens, palette.accent),
            Triple(s.botLayerActive, layers.activeSegmentTokens, palette.success),
        )
        val total = layerSpecs.sumOf { it.second }.coerceAtLeast(1)
        val barBase = maxOf(total, budget.softLine).coerceAtLeast(1).toFloat()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(palette.bgBase)
                .border(1.dp, palette.separator, RoundedCornerShape(3.dp)),
        ) {
            layerSpecs.forEach { (_, toks, color) ->
                if (toks > 0) {
                    val weight = (toks / barBase).coerceAtLeast(0.005f)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(weight)
                            .background(color),
                    )
                }
            }
            val remaining = ((barBase - total) / barBase).coerceAtLeast(0f)
            if (remaining > 0.005f) {
                Spacer(modifier = Modifier.weight(remaining))
            }
        }

        // Layer Legend
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = s.botPromptLayersTitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.fgSubtle,
            )
            layerSpecs.forEach { (label, toks, color) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle, modifier = Modifier.weight(1f))
                    Text(
                        text = "${formatTok(toks)} tok",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                        color = palette.fgBase,
                    )
                }
            }
        }

        HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)

        // Key Budget Thresholds Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricTile("Window", formatTok(budget.contextWindow), Modifier.weight(1f))
            MetricTile("Soft (S)", formatTok(budget.softLine), Modifier.weight(1f))
            MetricTile("Hard", formatTok(budget.hardLine), Modifier.weight(1f))
            MetricTile("Rebuild (B)", formatTok(budget.rebuildBudget), Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricTile(s.botTabChat, "${status.activeMessages}", Modifier.weight(1f))
            MetricTile(s.botTabSpaces, "${status.spacesCount}", Modifier.weight(1f))
            MetricTile(s.botTasksSubtab, "${status.openTasksCount}", Modifier.weight(1f))
            MetricTile(s.botTabLedger, "${status.activeLedgerCount}", Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgBase)
            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.fgMoreSubtle, maxLines = 1)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = fonts.mono, fontWeight = FontWeight.SemiBold),
            color = palette.fgBase,
            maxLines = 1,
        )
    }
}

@Composable
private fun FeatureFlagsCard(status: BotStatusSnapshot) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgLeastVisible)
            .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = s.botFeatureFlagsTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.fgBase,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlagBadge("MEMORY.md", status.memoryEnabled, Modifier.weight(1f))
            FlagBadge("Helpers", status.helperAgents, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlagBadge("Verdict Gate", status.verdictGate, Modifier.weight(1f))
            FlagBadge("Review Checks", status.reviewChecks, Modifier.weight(1f))
        }
    }
}

@Composable
private fun FlagBadge(label: String, enabled: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalCrushPalette.current
    val color = if (enabled) palette.success else palette.fgMoreSubtle
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgBase)
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = if (enabled) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.fgBase, maxLines = 1)
    }
}

@Composable
private fun MaintenanceActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (destructive) palette.destructive else palette.accent,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = palette.fgBase)
            Text(description, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
        }
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.height(30.dp),
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (destructive) palette.destructive else palette.accent,
            )
        }
    }
}

private fun formatTok(tokens: Int): String = when {
    tokens >= 100_000 -> "${tokens / 1000}k"
    tokens >= 1_000 -> "${(tokens / 100) / 10.0}k"
    else -> "$tokens"
}
