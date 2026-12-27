package com.crushdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crushdroid.api.BotInboxDirection
import com.crushdroid.api.BotInboxMessage
import com.crushdroid.api.BotInboxPriority
import com.crushdroid.api.BotInboxStatus
import com.crushdroid.api.BotInboxTrustStatus
import com.crushdroid.api.BotPeerInfo
import com.crushdroid.api.BotPgpSettingsSnapshot
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.platform.copyToClipboard
import com.crushdroid.state.CrushStore
import com.crushdroid.state.CrushUiState
import com.crushdroid.ui.components.MarkdownText
import com.crushdroid.ui.theme.EditorialMaxProseWidth
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette

@Composable
fun BotInboxScreen(
    state: CrushUiState,
    store: CrushStore,
    showBackToTree: Boolean,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current

    // 0 = All, 1 = Unread, 2 = Inbound, 3 = Outbound, 4 = Suspicious
    var filterMode by remember { mutableStateOf(0) }
    var sourceFilter by remember { mutableStateOf<String?>(null) }
    var showComposeDialog by remember { mutableStateOf(false) }
    var showPgpDialog by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<BotInboxMessage?>(null) }

    val unreadCount = remember(state.botInbox) {
        state.botInbox.count { it.direction == BotInboxDirection.INBOUND && it.status == BotInboxStatus.UNREAD }
    }
    val suspiciousCount = remember(state.botInbox) {
        state.botInbox.count { it.direction == BotInboxDirection.INBOUND && it.suspicious }
    }
    val sources = remember(state.botInbox) {
        state.botInbox.map { it.source }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filteredItems = remember(state.botInbox, filterMode, sourceFilter) {
        state.botInbox
            .distinctBy { it.id }
            .filter { msg ->
                val modeOk = when (filterMode) {
                    1 -> msg.direction == BotInboxDirection.INBOUND && msg.status == BotInboxStatus.UNREAD
                    2 -> msg.direction == BotInboxDirection.INBOUND
                    3 -> msg.direction == BotInboxDirection.OUTBOUND
                    4 -> msg.direction == BotInboxDirection.INBOUND && msg.suspicious
                    else -> true
                }
                val sourceOk = sourceFilter == null || msg.source == sourceFilter
                modeOk && sourceOk
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .then(if (showBackToTree) Modifier.statusBarsPadding() else Modifier),
    ) {
        // Compact Filter + Action Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(palette.bgLeastVisible)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showBackToTree) {
                IconButton(onClick = { store.showMobileTree() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InboxTopChip(
                    label = "${s.botFilterAll} (${state.botInbox.size})",
                    selected = filterMode == 0,
                    onClick = { filterMode = 0 },
                )
                InboxTopChip(
                    label = "${s.botInboxFilterUnread} ($unreadCount)",
                    selected = filterMode == 1,
                    onClick = { filterMode = 1 },
                )
                InboxTopChip(
                    label = s.botInboxFilterInbound,
                    selected = filterMode == 2,
                    onClick = { filterMode = 2 },
                )
                InboxTopChip(
                    label = s.botInboxFilterOutbound,
                    selected = filterMode == 3,
                    onClick = { filterMode = 3 },
                )
                if (suspiciousCount > 0) {
                    InboxTopChip(
                        label = "${s.botInboxFilterSuspicious} ($suspiciousCount)",
                        selected = filterMode == 4,
                        onClick = { filterMode = 4 },
                    )
                }
            }
            IconButton(
                onClick = {
                    store.refreshBotPgpSettings()
                    showPgpDialog = true
                },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    Icons.Outlined.VerifiedUser,
                    contentDescription = s.botPgpSettingsTitle,
                    tint = if (state.botPgpSettings?.ownKey?.hasKey == true) palette.success else palette.secondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = {
                    replyTarget = null
                    showComposeDialog = true
                },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(Icons.Outlined.EditNote, contentDescription = s.botInboxComposeTitle, tint = palette.accent, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = { store.refreshBotInbox() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = palette.separator, thickness = 1.dp)

        // Dynamic Source System Filter Chips (when multiple systems deliver mail)
        if (sources.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgBase)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = sourceFilter == null,
                    onClick = { sourceFilter = null },
                    shape = RoundedCornerShape(4.dp),
                    label = { Text(s.botFilterAll) },
                )
                sources.forEach { src ->
                    FilterChip(
                        selected = sourceFilter == src,
                        onClick = { sourceFilter = if (sourceFilter == src) null else src },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text(src) },
                    )
                }
            }
            HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (filteredItems.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Inbox, null, tint = palette.fgMoreSubtle, modifier = Modifier.size(28.dp))
                        Text(s.botInboxEmpty, style = MaterialTheme.typography.bodyMedium, color = palette.fgSubtle)
                        Button(
                            onClick = {
                                replyTarget = null
                                showComposeDialog = true
                            },
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.botInboxComposeTitle)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = EditorialMaxProseWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredItems, key = { "bot-inbox:${it.id}" }) { msg ->
                        InboxMessageCard(
                            msg = msg,
                            onToggleRead = {
                                val nextStatus = if (msg.status == BotInboxStatus.UNREAD) BotInboxStatus.READ else BotInboxStatus.UNREAD
                                store.updateBotInboxItem(msg.id, status = nextStatus)
                            },
                            onMarkActioned = {
                                store.updateBotInboxItem(msg.id, status = BotInboxStatus.ACTIONED)
                            },
                            onArchive = {
                                store.updateBotInboxItem(msg.id, status = BotInboxStatus.ARCHIVED)
                            },
                            onReplyPeer = {
                                replyTarget = msg
                                showComposeDialog = true
                            },
                            onDelete = { store.deleteBotInboxItem(msg.id) },
                        )
                    }
                }
            }
        }
    }

    if (showPgpDialog) {
        BotPgpSettingsDialog(
            snapshot = state.botPgpSettings ?: BotPgpSettingsSnapshot(),
            onRefresh = { store.refreshBotPgpSettings() },
            onGenerateKey = { name, email, force -> store.generateBotPgpKey(name, email, force) },
            onDeleteOwnKey = { store.deleteBotPgpKey() },
            onAddTrusted = { label, armor -> store.addBotTrustedPgpKey(label, armor) },
            onToggleTrusted = { id, enabled -> store.toggleBotTrustedPgpKey(id, enabled) },
            onDeleteTrusted = { id -> store.deleteBotTrustedPgpKey(id) },
            onDismiss = { showPgpDialog = false },
        )
    }

    if (showComposeDialog) {
        ComposeInboxDialog(
            peers = state.botPeers,
            replyTo = replyTarget,
            onDismiss = {
                showComposeDialog = false
                replyTarget = null
            },
            onDeliverLocal = { source, sender, subject, body, priority, wake ->
                store.deliverBotInboxMail(source, sender, subject, body, priority, wake)
                showComposeDialog = false
                replyTarget = null
            },
            onSendPeer = { peer, subject, body, threadId, priority ->
                store.sendPeerBotMail(peer, subject, body, threadId, priority)
                showComposeDialog = false
                replyTarget = null
            },
        )
    }
}

@Composable
private fun InboxTopChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) palette.primary.copy(alpha = 0.18f) else palette.bgBase)
            .border(1.dp, if (selected) palette.primary else palette.separator, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) palette.fgBase else palette.fgSubtle,
            maxLines = 1,
        )
    }
}

@Composable
private fun InboxMessageCard(
    msg: BotInboxMessage,
    onToggleRead: () -> Unit,
    onMarkActioned: () -> Unit,
    onArchive: () -> Unit,
    onReplyPeer: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    var expanded by remember(msg.id) { mutableStateOf(false) }

    val isOutbound = msg.direction == BotInboxDirection.OUTBOUND
    val isUnread = !isOutbound && msg.status == BotInboxStatus.UNREAD

    val priorityColor = when (msg.priority) {
        BotInboxPriority.URGENT -> palette.error
        BotInboxPriority.HIGH -> palette.warning
        BotInboxPriority.LOW -> palette.fgMoreSubtle
        else -> palette.accent
    }
    val statusColor = when (msg.status) {
        BotInboxStatus.UNREAD -> palette.primary
        BotInboxStatus.ACTIONED -> palette.success
        BotInboxStatus.ARCHIVED -> palette.fgMoreSubtle
        else -> palette.fgSubtle
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.bgLeastVisible)
            .border(
                1.dp,
                if (isUnread) palette.primary.copy(alpha = 0.6f) else palette.separator,
                RoundedCornerShape(4.dp),
            ),
    ) {
        if (isUnread) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(palette.primary),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Header line: direction icon + source + sender + priority + status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expanded = !expanded
                        if (expanded && isUnread) onToggleRead()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (isOutbound) Icons.Outlined.Outbox else Icons.Outlined.MoveToInbox,
                    contentDescription = null,
                    tint = if (isOutbound) palette.secondary else if (isUnread) palette.primary else palette.fgSubtle,
                    modifier = Modifier.size(16.dp),
                )
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = palette.bgBase,
                    modifier = Modifier.border(1.dp, palette.separator, RoundedCornerShape(3.dp)),
                ) {
                    Text(
                        text = msg.source.ifBlank { "external" },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                val peerLabel = if (isOutbound) {
                    "→ ${msg.recipient.ifBlank { msg.replyToURL }}"
                } else {
                    msg.sender.ifBlank { msg.source }
                }
                Text(
                    text = peerLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.fgBase,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (msg.priority == BotInboxPriority.HIGH || msg.priority == BotInboxPriority.URGENT) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = priorityColor.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = msg.priority.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = priorityColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = statusColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = msg.status.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = palette.fgMoreSubtle,
                    modifier = Modifier.size(16.dp),
                )
            }

            // Trust / PGP Verification Badge Row (human-facing audit indicator)
            if (!isOutbound && (msg.suspicious || msg.trustStatus.isNotBlank())) {
                val (badgeIcon, badgeLabel, badgeColor) = when {
                    !msg.suspicious && msg.trustStatus == BotInboxTrustStatus.TRUSTED -> Triple(
                        Icons.Outlined.VerifiedUser,
                        if (msg.verifiedKeyLabel.isNotBlank()) "${s.botPgpBadgeTrusted} · ${msg.verifiedKeyLabel}" else s.botPgpBadgeTrusted,
                        palette.success,
                    )
                    msg.trustStatus == BotInboxTrustStatus.INVALID -> Triple(
                        Icons.Outlined.GppBad,
                        s.botPgpBadgeInvalid,
                        palette.error,
                    )
                    msg.trustStatus == BotInboxTrustStatus.UNTRUSTED -> Triple(
                        Icons.Outlined.GppMaybe,
                        s.botPgpBadgeUntrusted,
                        palette.warning,
                    )
                    else -> Triple(
                        Icons.Outlined.GppMaybe,
                        s.botPgpBadgeUnsigned,
                        palette.warning,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(badgeColor.copy(alpha = 0.12f))
                        .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(13.dp))
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = badgeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else if (isOutbound && msg.trustStatus == BotInboxTrustStatus.SIGNED) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.success.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = palette.success, modifier = Modifier.size(13.dp))
                    Text(
                        text = s.botPgpBadgeSignedOut,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.success,
                    )
                }
            }

            // Subject & compact preview
            if (msg.subject.isNotBlank()) {
                Text(
                    text = msg.subject,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = palette.fgBase,
                    maxLines = if (expanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        expanded = !expanded
                        if (expanded && isUnread) onToggleRead()
                    },
                )
            }

            if (!expanded && msg.body.isNotBlank()) {
                Text(
                    text = msg.body.replace('\n', ' '),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.fgSubtle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        expanded = true
                        if (isUnread) onToggleRead()
                    },
                )
            }

            if (expanded) {
                if (msg.body.isNotBlank()) {
                    HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)
                    MarkdownText(markdown = msg.body, modifier = Modifier.fillMaxWidth())
                }

                // Metadata & thread details
                val metaParts = buildList {
                    if (msg.senderKind.isNotBlank()) add("kind:${msg.senderKind}")
                    if (msg.threadId.isNotBlank()) add("${s.botInboxThreadLabel}:${msg.threadId}")
                    if (msg.replyToURL.isNotBlank()) add("peer:${msg.replyToURL}")
                    msg.metadata.forEach { (k, v) -> add("$k=$v") }
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                        color = palette.fgMoreSubtle,
                    )
                }

                if (msg.handledNote.isNotBlank()) {
                    Text(
                        text = "${s.botInboxHandledNoteLabel}: ${msg.handledNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.success,
                    )
                }

                HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), thickness = 1.dp)

                // Actions row
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isOutbound) {
                        OutlinedButton(
                            onClick = onToggleRead,
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text(
                                text = if (isUnread) s.botInboxMarkRead else s.botInboxMarkUnread,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        if (msg.status != BotInboxStatus.ACTIONED) {
                            OutlinedButton(
                                onClick = onMarkActioned,
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp),
                            ) {
                                Text(s.botInboxMarkActioned, style = MaterialTheme.typography.labelSmall, color = palette.success)
                            }
                        }
                        if (msg.status != BotInboxStatus.ARCHIVED) {
                            OutlinedButton(
                                onClick = onArchive,
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp),
                            ) {
                                Text(s.botInboxArchive, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (msg.replyToURL.isNotBlank()) {
                        OutlinedButton(
                            onClick = onReplyPeer,
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Reply, null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.botInboxReplyPeer, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = palette.destructive, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposeInboxDialog(
    peers: List<BotPeerInfo>,
    replyTo: BotInboxMessage?,
    onDismiss: () -> Unit,
    onDeliverLocal: (source: String, sender: String, subject: String, body: String, priority: String, wakeBot: Boolean) -> Unit,
    onSendPeer: (peer: String, subject: String, body: String, threadId: String?, priority: String) -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current

    var mode by remember(replyTo?.id) { mutableStateOf(if (replyTo != null) 1 else 0) } // 0 = Local, 1 = Peer Bot
    var source by remember { mutableStateOf("inmail") }
    var sender by remember { mutableStateOf("human") }
    var peerTarget by remember(replyTo?.id) {
        mutableStateOf(replyTo?.replyToURL?.takeIf { it.isNotBlank() } ?: peers.firstOrNull()?.name.orEmpty())
    }
    var subject by remember(replyTo?.id) {
        val base = replyTo?.subject.orEmpty()
        mutableStateOf(if (base.isNotBlank() && !base.startsWith("Re:", ignoreCase = true)) "Re: $base" else base)
    }
    var body by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(BotInboxPriority.NORMAL) }
    var wakeBot by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = { Text(s.botInboxComposeTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text(s.botInboxModeLocal) },
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text(s.botInboxModePeer) },
                    )
                }

                if (mode == 0) {
                    OutlinedTextField(
                        value = source,
                        onValueChange = { source = it },
                        label = { Text(s.botInboxSourceLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = sender,
                        onValueChange = { sender = it },
                        label = { Text(s.botInboxSenderLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    if (peers.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            peers.forEach { p ->
                                FilterChip(
                                    selected = peerTarget == p.name || peerTarget == p.url,
                                    onClick = { peerTarget = p.name },
                                    shape = RoundedCornerShape(4.dp),
                                    label = { Text(p.name) },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = peerTarget,
                        onValueChange = { peerTarget = it },
                        label = { Text(s.botInboxPeerTargetLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(s.botInboxSubjectLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(s.botInboxBodyLabel) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BotInboxPriority.all.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(p) },
                        )
                    }
                }

                if (mode == 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable { wakeBot = !wakeBot },
                    ) {
                        Checkbox(checked = wakeBot, onCheckedChange = { wakeBot = it })
                        Text(s.botInboxWakeToggle, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                    }
                }
            }
        },
        confirmButton = {
            val canSubmit = (subject.isNotBlank() || body.isNotBlank()) && (mode == 0 || peerTarget.isNotBlank())
            Button(
                onClick = {
                    if (mode == 0) {
                        onDeliverLocal(source, sender, subject, body, priority, wakeBot)
                    } else {
                        onSendPeer(peerTarget, subject, body, replyTo?.threadId, priority)
                    }
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(s.send)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}

@Composable
private fun BotPgpSettingsDialog(
    snapshot: BotPgpSettingsSnapshot,
    onRefresh: () -> Unit,
    onGenerateKey: (name: String, email: String, force: Boolean) -> Unit,
    onDeleteOwnKey: () -> Unit,
    onAddTrusted: (label: String, publicKey: String) -> Unit,
    onToggleTrusted: (keyId: String, enabled: Boolean) -> Unit,
    onDeleteTrusted: (keyId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val fonts = LocalCrushFonts.current
    val s = LocalStrings.current

    var genName by remember { mutableStateOf("") }
    var genEmail by remember { mutableStateOf("") }
    var showAddTrusted by remember { mutableStateOf(false) }
    var trustedLabel by remember { mutableStateOf("") }
    var trustedArmor by remember { mutableStateOf("") }
    var copiedPublicKey by remember { mutableStateOf(false) }

    val own = snapshot.ownKey

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.VerifiedUser, null, tint = palette.secondary, modifier = Modifier.size(19.dp))
                    Text(s.botPgpSettingsTitle, style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Refresh, contentDescription = s.refresh, tint = palette.fgSubtle, modifier = Modifier.size(16.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .widthIn(min = 300.dp, max = 560.dp)
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Section 1: Bot Own PGP Keypair
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgBase, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = s.botPgpOwnKeySection,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.fgBase,
                    )
                    Text(
                        text = s.botPgpOwnKeyHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.fgSubtle,
                    )

                    if (own.hasKey) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                                .border(1.dp, palette.success.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (own.userId.isNotBlank()) {
                                Text(
                                    text = own.userId,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.fgBase,
                                )
                            }
                            Text(
                                text = "FP: ${own.fingerprint}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                                color = palette.success,
                            )
                            if (own.keyId.isNotBlank()) {
                                Text(
                                    text = "Key ID: ${own.keyId}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                                    color = palette.fgMoreSubtle,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Button(
                                onClick = {
                                    copyToClipboard(own.publicKeyArmored)
                                    copiedPublicKey = true
                                },
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (copiedPublicKey) s.botPgpPublicKeyCopied else s.botPgpCopyPublicKey,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    copiedPublicKey = false
                                    onGenerateKey(genName, genEmail, true)
                                },
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Icon(Icons.Outlined.Autorenew, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.botPgpRotateKey, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    copiedPublicKey = false
                                    onDeleteOwnKey()
                                },
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, null, tint = palette.destructive, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.botPgpDeleteKey, style = MaterialTheme.typography.labelSmall, color = palette.destructive)
                            }
                        }
                    } else {
                        Text(
                            text = s.botPgpNoOwnKey,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.fgMoreSubtle,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = genName,
                                onValueChange = { genName = it },
                                label = { Text(s.botPgpKeyNameLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = genEmail,
                                onValueChange = { genEmail = it },
                                label = { Text(s.botPgpKeyEmailLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Button(
                            onClick = { onGenerateKey(genName, genEmail, false) },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                        ) {
                            Icon(Icons.Outlined.VpnKey, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.botPgpGenerateKey, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Section 2: Trusted PGP Public Keys
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgBase, RoundedCornerShape(4.dp))
                        .border(1.dp, palette.separator, RoundedCornerShape(4.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${s.botPgpTrustedSection} (${snapshot.trustedKeys.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.fgBase,
                        )
                        TextButton(
                            onClick = { showAddTrusted = !showAddTrusted },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Icon(if (showAddTrusted) Icons.Outlined.Close else Icons.Outlined.Add, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(if (showAddTrusted) s.cancel else s.botPgpAddTrusted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(
                        text = s.botPgpTrustedHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.fgSubtle,
                    )

                    if (showAddTrusted) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                                .border(1.dp, palette.primary.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedTextField(
                                value = trustedLabel,
                                onValueChange = { trustedLabel = it },
                                label = { Text(s.botPgpTrustedLabelInput) },
                                singleLine = true,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = trustedArmor,
                                onValueChange = { trustedArmor = it },
                                label = { Text(s.botPgpTrustedArmorInput) },
                                minLines = 4,
                                maxLines = 8,
                                textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    onAddTrusted(trustedLabel, trustedArmor)
                                    trustedLabel = ""
                                    trustedArmor = ""
                                    showAddTrusted = false
                                },
                                enabled = trustedArmor.isNotBlank(),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth().height(34.dp),
                            ) {
                                Text(s.save, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (snapshot.trustedKeys.isEmpty()) {
                        Text(
                            text = s.botPgpNoTrustedKeys,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.fgMoreSubtle,
                        )
                    } else {
                        snapshot.trustedKeys.forEach { tk ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.bgLeastVisible, RoundedCornerShape(4.dp))
                                    .border(
                                        1.dp,
                                        if (tk.enabled) palette.separator else palette.separator.copy(alpha = 0.4f),
                                        RoundedCornerShape(4.dp),
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = tk.label.ifBlank { tk.keyId },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (tk.enabled) palette.fgBase else palette.fgMoreSubtle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tk.fingerprint,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fonts.mono),
                                        color = if (tk.enabled) palette.accent else palette.fgMoreSubtle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (tk.userIds.isNotEmpty()) {
                                        Text(
                                            text = tk.userIds.joinToString(", "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.fgSubtle,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Switch(
                                    checked = tk.enabled,
                                    onCheckedChange = { onToggleTrusted(tk.id, it) },
                                )
                                IconButton(
                                    onClick = { onDeleteTrusted(tk.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = s.delete,
                                        tint = palette.destructive,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.close) }
        },
    )
}
