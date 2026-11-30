package com.maruf.bcsprostuti.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/** Minimal markdown for chapter notes: #/##/### headings, - / * bullets, **bold**, blank-line paragraphs. */
@Composable
fun MarkdownText(md: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        md.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.isBlank() -> Spacer(Modifier.height(6.dp))
                line.startsWith("### ") -> Text(inline(line.removePrefix("### ")), style = MaterialTheme.typography.titleSmall)
                line.startsWith("## ") -> Text(inline(line.removePrefix("## ")), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                line.startsWith("# ") -> Text(inline(line.removePrefix("# ")), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") -> Row(Modifier.padding(start = 6.dp, top = 2.dp)) {
                    Text("•  ", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
                    Text(inline(line.trimStart().drop(2)), style = MaterialTheme.typography.bodyLarge)
                }
                else -> Text(inline(line), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private fun inline(s: String): AnnotatedString = buildAnnotatedString {
    val parts = s.split("**")
    parts.forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part)
    }
}
