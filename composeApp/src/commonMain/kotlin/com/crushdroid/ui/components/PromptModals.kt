package com.crushdroid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crushdroid.api.*
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.ui.theme.LocalCrushFonts
import com.crushdroid.ui.theme.LocalCrushPalette
import com.crushdroid.util.DiffUtil
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Composable
fun PermissionRequestDialog(
    request: PermissionRequest,
    queueCount: Int,
    onAllow: () -> Unit,
    onAllowSession: () -> Unit,
    onDeny: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    val paramsObj = request.params as? JsonObject

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = palette.bgLeastVisible,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.5.dp,
                    color = if (request.danger.isNotBlank()) palette.destructive else palette.primary,
                    shape = RoundedCornerShape(6.dp),
                ),
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (request.danger.isNotBlank()) Icons.Outlined.Warning else Icons.Outlined.Security,
                        contentDescription = null,
                        tint = if (request.danger.isNotBlank()) palette.destructive else palette.warning,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.permissionRequired, style = MaterialTheme.typography.titleMedium, color = palette.fgBase)
                        Text(
                            text = "${request.toolName} · ${request.action.ifBlank { "execute" }}" +
                                if (queueCount > 1) " (1/$queueCount)" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                        )
                    }
                }

                if (request.danger.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.destructive.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                            .border(1.dp, palette.destructive.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .padding(8.dp),
                    ) {
                        Text(
                            text = "${s.dangerPrefix}: ${request.danger}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.destructive,
                        )
                    }
                }

                if (request.description.isNotBlank()) {
                    Text(request.description, style = MaterialTheme.typography.bodySmall, color = palette.fgBase)
                }

                if (request.path.isNotBlank()) {
                    Text("${s.pathPrefix}: ${request.path}", style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                }

                val bashCmd = (paramsObj?.get("command") as? JsonPrimitive)?.contentOrNull
                val oldContent = (paramsObj?.get("old_content") as? JsonPrimitive)?.contentOrNull
                val newContent = (paramsObj?.get("new_content") as? JsonPrimitive)?.contentOrNull
                val filePath = (paramsObj?.get("file_path") as? JsonPrimitive)?.contentOrNull

                when {
                    !bashCmd.isNullOrBlank() -> CodeBlockView(code = bashCmd, language = "shell")
                    oldContent != null || newContent != null -> {
                        if (!filePath.isNullOrBlank()) {
                            Text(filePath, style = MaterialTheme.typography.labelSmall, color = palette.info)
                        }
                        val diffLines = remember(oldContent, newContent) {
                            DiffUtil.compute(oldContent.orEmpty(), newContent.orEmpty())
                        }
                        UnifiedDiffView(lines = diffLines, maxLines = 120)
                    }
                    request.params != JsonNull -> CodeBlockView(code = request.params.toString(), language = "params")
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onDeny,
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.destructive),
                        modifier = Modifier.weight(1f),
                    ) { Text(s.deny) }
                    FilledTonalButton(
                        onClick = onAllowSession,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1.2f),
                    ) { Text(s.allowSession) }
                    Button(
                        onClick = onAllow,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text(s.allow) }
                }
            }
        }
    }
}

@Composable
fun QuestionBatchDialog(
    request: QuestionRequest,
    onSubmit: (QuestionAnswer) -> Unit,
    onCancel: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current

    val yesNoMap = remember(request.id) { mutableStateMapOf<String, Boolean>() }
    val selectedIdsMap = remember(request.id) { mutableStateMapOf<String, Set<String>>() }
    val freeTextMap = remember(request.id) { mutableStateMapOf<String, String>() }
    val noteMap = remember(request.id) { mutableStateMapOf<String, String>() }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = palette.bgLeastVisible,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, palette.secondary, RoundedCornerShape(6.dp)),
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.QuestionAnswer, null, tint = palette.secondary)
                    Column {
                        Text(request.confirmTitle.ifBlank { s.agentQuestion }, style = MaterialTheme.typography.titleMedium, color = palette.fgBase)
                        if (request.confirmDescription.isNotBlank()) {
                            Text(request.confirmDescription, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                        }
                    }
                }

                request.questions.forEachIndexed { idx, q ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bgLessVisible.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("${idx + 1}. ${q.question.ifBlank { q.label }}", style = MaterialTheme.typography.titleMedium, color = palette.fgBase)
                        if (q.description.isNotBlank()) {
                            Text(q.description, style = MaterialTheme.typography.bodySmall, color = palette.fgSubtle)
                        }

                        when (q.type) {
                            "yes_no" -> {
                                val current = yesNoMap[q.id]
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = current == true, onClick = { yesNoMap[q.id] = true }, shape = RoundedCornerShape(4.dp), label = { Text(s.yes) })
                                    FilterChip(selected = current == false, onClick = { yesNoMap[q.id] = false }, shape = RoundedCornerShape(4.dp), label = { Text(s.no) })
                                }
                            }
                            "single_choice" -> {
                                val current = selectedIdsMap[q.id].orEmpty()
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    q.choices.forEach { choice ->
                                        val selected = choice.id in current
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedIdsMap[q.id] = setOf(choice.id) }
                                                .padding(vertical = 2.dp),
                                        ) {
                                            RadioButton(selected = selected, onClick = { selectedIdsMap[q.id] = setOf(choice.id) })
                                            Column {
                                                Text(choice.label, style = MaterialTheme.typography.bodySmall, color = palette.fgBase)
                                                if (choice.description.isNotBlank()) {
                                                    Text(choice.description, style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            "multi_choice" -> {
                                val current = selectedIdsMap[q.id].orEmpty()
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    q.choices.forEach { choice ->
                                        val selected = choice.id in current
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedIdsMap[q.id] = if (selected) current - choice.id else current + choice.id
                                                }
                                                .padding(vertical = 2.dp),
                                        ) {
                                            Checkbox(
                                                checked = selected,
                                                onCheckedChange = {
                                                    selectedIdsMap[q.id] = if (selected) current - choice.id else current + choice.id
                                                },
                                            )
                                            Column {
                                                Text(choice.label, style = MaterialTheme.typography.bodySmall, color = palette.fgBase)
                                                if (choice.description.isNotBlank()) {
                                                    Text(choice.description, style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                OutlinedTextField(
                                    value = freeTextMap[q.id].orEmpty(),
                                    onValueChange = { freeTextMap[q.id] = it },
                                    label = { Text(s.yourAnswer) },
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                )
                            }
                        }

                        if (q.type != "free_text") {
                            OutlinedTextField(
                                value = noteMap[q.id].orEmpty(),
                                onValueChange = { noteMap[q.id] = it },
                                label = { Text(s.optionalNote) },
                                singleLine = true,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(4.dp), modifier = Modifier.weight(1f)) { Text(s.cancel) }
                    Button(
                        onClick = {
                            val responses = request.questions.map { q ->
                                val note = noteMap[q.id]?.trim().takeIf { !it.isNullOrEmpty() }
                                QuestionResponseItem(
                                    requestId = q.id,
                                    selectedIds = selectedIdsMap[q.id]?.toList()?.takeIf { it.isNotEmpty() },
                                    fillInText = freeTextMap[q.id]?.takeIf { q.type == "free_text" },
                                    yes = if (q.type == "yes_no") (yesNoMap[q.id] ?: false) else null,
                                    notes = note?.let { mapOf("_question" to it) },
                                )
                            }
                            onSubmit(QuestionAnswer(batchRequestId = request.id, responses = responses))
                        },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1.4f),
                    ) { Text(s.submitAnswers) }
                }
            }
        }
    }
}

@Composable
fun PinentryPromptDialog(
    request: PinentryPromptRequest,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var secret by remember(request.id) { mutableStateOf("") }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = palette.bgLeastVisible,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, palette.attention, RoundedCornerShape(6.dp)),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Key, null, tint = palette.attention)
                    Text(
                        text = if (request.kind == "pin") s.gpgPinRequired else s.gpgPassphraseRequired,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.fgBase,
                    )
                }
                Text(request.prompt, style = MaterialTheme.typography.bodySmall, color = palette.fgBase)
                request.key?.let { k ->
                    val meta = listOfNotNull(
                        k.holder.takeIf { it.isNotBlank() },
                        k.keyId.takeIf { it.isNotBlank() },
                        k.cardNumber.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = palette.fgSubtle)
                    }
                }
                if (request.error.isNotBlank()) {
                    Text(request.error, style = MaterialTheme.typography.bodySmall, color = palette.destructive)
                }
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text(if (request.kind == "pin") "PIN" else s.passwordOrPassphrase) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(4.dp), modifier = Modifier.weight(1f)) { Text(s.cancel) }
                    Button(
                        onClick = { onSubmit(secret) },
                        enabled = secret.isNotEmpty(),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text(s.unlock) }
                }
            }
        }
    }
}

@Composable
fun SshPromptDialog(
    request: SSHPromptRequest,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var secret by remember(request.id) { mutableStateOf("") }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = palette.bgLeastVisible,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, palette.info, RoundedCornerShape(6.dp)),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Terminal, null, tint = palette.info)
                    Text(
                        text = request.title.ifBlank { s.sshPromptDefault(request.kind) },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.fgBase,
                    )
                }
                if (request.message.isNotBlank()) {
                    Text(request.message, style = MaterialTheme.typography.bodySmall, color = palette.fgBase)
                }
                if (request.prompt.isNotBlank()) {
                    val fonts = LocalCrushFonts.current
                    Text(
                        request.prompt,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = fonts.mono),
                        color = palette.fgSubtle,
                    )
                }
                if (request.keyInfo.isNotBlank()) {
                    Text(request.keyInfo, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                }
                if (request.kind == "password") {
                    OutlinedTextField(
                        value = secret,
                        onValueChange = { secret = it },
                        label = { Text(s.passwordOrPassphrase) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(4.dp), modifier = Modifier.weight(1f)) { Text(s.cancel) }
                    Button(
                        onClick = { onSubmit(if (request.kind == "password") secret else "yes") },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            when (request.kind) {
                                "confirm" -> s.confirmYes
                                "touch" -> s.continueAction
                                else -> s.submit
                            },
                        )
                    }
                }
            }
        }
    }
}
