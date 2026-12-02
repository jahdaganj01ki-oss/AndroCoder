package com.androcoder.ui.chat.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.androcoder.ui.theme.CodeBg

/**
 * Lightweight Markdown renderer: splits content on ``` code fences and renders fenced blocks in a
 * monospace, tinted box with a copy button; everything else as plain text.
 */
@Composable
fun MarkdownText(content: String, modifier: Modifier = Modifier) {
    val segments = splitCodeFences(content)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        segments.forEach { seg ->
            when (seg) {
                is Segment.Code -> CodeBlock(seg.body, seg.language)
                is Segment.Text -> if (seg.body.isNotBlank()) {
                    Text(text = seg.body.trim(), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun CodeBlock(code: String, language: String) {
    val clipboard = LocalClipboardManager.current
    val isMermaid = language.equals("mermaid", ignoreCase = true)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isMermaid) MaterialTheme.colorScheme.primaryContainer else CodeBg)
            .padding(8.dp),
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isMermaid) "📊 Mermaid-Diagramm" else if (language.isNotBlank()) "[$language]" else "[Code]",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMermaid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { clipboard.setText(AnnotatedString(code)) }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Code kopieren")
                }
            }
            Text(
                text = code,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelSmall,
                color = if (isMermaid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private sealed interface Segment {
    data class Text(val body: String) : Segment
    data class Code(val body: String, val language: String = "") : Segment
}

private fun splitCodeFences(content: String): List<Segment> {
    val result = mutableListOf<Segment>()
    val parts = content.split("```")
    parts.forEachIndexed { index, part ->
        if (index % 2 == 1) {
            val lines = part.lineSequence().toList()
            val first = lines.firstOrNull()?.trim().orEmpty()
            val language = if (first.matches(Regex("^[a-zA-Z0-9_+-]{1,20}$"))) first else ""
            val body = if (language.isNotBlank()) lines.drop(1).joinToString("\n") else part
            result += Segment.Code(body.trim('\n'), language)
        } else {
            result += Segment.Text(part)
        }
    }
    return result
}