package com.androcoder.ui.chat.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.androcoder.ui.theme.CodeBg

/**
 * Lightweight Markdown renderer: splits content on ``` code fences and renders fenced blocks in a
 * monospace, tinted box; everything else as plain text. Avoids a heavyweight dependency while
 * keeping code readable.
 */
@Composable
fun MarkdownText(content: String, modifier: Modifier = Modifier) {
    val segments = splitCodeFences(content)
    Column(modifier = modifier, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
        segments.forEach { seg ->
            when (seg) {
                is Segment.Code -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CodeBg)
                        .padding(10.dp),
                ) {
                    Text(
                        text = seg.body,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                is Segment.Text -> if (seg.body.isNotBlank()) {
                    Text(text = seg.body.trim(), style = MaterialTheme.typography.bodyLarge)
                }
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
            // Inside a fence: drop an optional leading language token on the first line.
            val body = part.lineSequence().drop(1).joinToString("\n").trim('\n')
            result += Segment.Code(if (body.isBlank()) part.trim() else body)
        } else {
            result += Segment.Text(part)
        }
    }
    return result
}