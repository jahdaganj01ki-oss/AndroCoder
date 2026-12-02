package com.androcoder.ui.chat.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.androcoder.core.model.ChatMessage
import com.androcoder.core.model.Role
import com.androcoder.ui.theme.AssistantBubble
import com.androcoder.ui.theme.CodeBg
import com.androcoder.ui.theme.UserBubble
import com.mikepenz.markdown.m3.Markdown

@Composable
fun MessageBubble(message: ChatMessage, modifier: Modifier = Modifier) {
    val isUser = message.role == Role.USER
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isUser) UserBubble else AssistantBubble)
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isUser) "Du" else "AndroCoder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { clipboard.setText(AnnotatedString(message.content)) }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Kopieren")
                }
            }
            Markdown(content = message.content)
            message.attachments.forEach { att ->
                att.textContent?.let {
                    Text(
                        text = "📎 ${att.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

/** Renders the live streaming text with a blinking-ish cursor. */
@Composable
fun StreamingBubble(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(AssistantBubble)
                .padding(12.dp),
        ) {
            Text("AndroCoder", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            if (text.isBlank()) {
                Text("…", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            } else {
                Markdown(content = text)
            }
        }
    }
}