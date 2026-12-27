package com.crushdroid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.crushdroid.api.BotPendingQuestion
import com.crushdroid.i18n.LocalStrings
import com.crushdroid.ui.theme.LocalCrushPalette

@Composable
fun BotAskUserDialog(
    question: BotPendingQuestion,
    queueCount: Int,
    onAnswer: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalCrushPalette.current
    val s = LocalStrings.current
    var answerText by remember(question.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = palette.bgLeastVisible,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (queueCount > 1) "${s.botAskUserTitle} ($queueCount)" else s.botAskUserTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.fgBase,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MarkdownText(
                    markdown = question.question,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (question.options.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        question.options.forEach { opt ->
                            val selected = answerText == opt
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) palette.primary.copy(alpha = 0.2f) else palette.bgBase)
                                    .border(
                                        1.dp,
                                        if (selected) palette.primary else palette.separator,
                                        RoundedCornerShape(4.dp),
                                    )
                                    .clickable { answerText = opt }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) palette.fgBase else palette.fgSubtle,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    label = { Text(s.botCustomAnswerLabel) },
                    shape = RoundedCornerShape(4.dp),
                    minLines = 1,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAnswer(answerText.trim()) },
                enabled = answerText.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(s.submit)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        },
    )
}
