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
                is Segment.Code -> CodeBlock(seg.body)
                is Segment.Text -> if (seg.body.isNotBlank()) {
                    Text(text = seg.body.trim(), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun CodeBlock(code: String) {
    val clipboard = LocalClipboardManager.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CodeBg)
            .padding(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Text(
                text = code,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { clipboard.setText(AnnotatedString(code)) }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Code kopieren")
            }
        }
    }
}

private sealed interface Segment {
    data class Text(val body: String) : Segment
    data class Code(val body: String) : Segment
}

private fun splitCodeFences(content: String): List<Segment> {
    val result = mutableListOf<Segment>()
    val parts = content.split("```")
    parts.forEachIndexed { index, part ->
        if (index % 2 == 1) {
            val body = part.lineSequence().drop(1).joinToString("\n").trim('\n')
            result += Segment.Code(if (body.isBlank()) part.trim() else body)
        } else {
            result += Segment.Text(part)
        }
    }
    return result
}