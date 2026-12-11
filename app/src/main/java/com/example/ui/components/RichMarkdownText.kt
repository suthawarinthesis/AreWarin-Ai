package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ScientificMonoFontFamily

/**
 * Clean Academic Markdown renderer for Jetpack Compose.
 * Renders headings (#, ##, ###), bullet/numbered lists, **bold**, *italic*, `inline code`,
 * horizontal rules, and [1] citation badges — with ZERO raw `**` asterisks leaked to the UI.
 */
@Composable
fun RichMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    baseStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    headingColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.secondary,
    codeBgColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                is MdBlock.Heading -> {
                    Spacer(modifier = Modifier.height(if (block.level <= 2) 4.dp else 2.dp))
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        2 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        else -> baseStyle.copy(fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = parseInlineMarkdown(
                            raw = block.text,
                            accentColor = accentColor,
                            codeBgColor = codeBgColor
                        ),
                        style = style,
                        color = headingColor
                    )
                }

                is MdBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12).dp)
                    ) {
                        Text(
                            text = "•",
                            style = baseStyle.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = parseInlineMarkdown(
                                raw = block.text,
                                accentColor = accentColor,
                                codeBgColor = codeBgColor
                            ),
                            style = baseStyle,
                            color = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12).dp)
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = baseStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = headingColor
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = parseInlineMarkdown(
                                raw = block.text,
                                accentColor = accentColor,
                                codeBgColor = codeBgColor
                            ),
                            style = baseStyle,
                            color = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(
                            raw = block.text,
                            accentColor = accentColor,
                            codeBgColor = codeBgColor
                        ),
                        style = baseStyle,
                        color = color
                    )
                }
            }
        }
    }
}

private sealed interface MdBlock {
    data object Divider : MdBlock
    data class Heading(val level: Int, val text: String) : MdBlock
    data class BulletItem(val indentLevel: Int, val text: String) : MdBlock
    data class NumberedItem(val indentLevel: Int, val number: String, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
}

private val HEADING_REGEX = Regex("^(#{1,4})\\s+(.+)$")
private val BULLET_REGEX = Regex("^(\\s*)[*\\-•]\\s+(.+)$")
private val NUMBERED_REGEX = Regex("^(\\s*)(\\d+)[.)]\\s+(.+)$")
private val DIVIDER_REGEX = Regex("^\\s*[-*_]{3,}\\s*$")

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val result = mutableListOf<MdBlock>()
    val paragraphBuf = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuf.isNotEmpty()) {
            result.add(MdBlock.Paragraph(paragraphBuf.joinToString("\n")))
            paragraphBuf.clear()
        }
    }

    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            flushParagraph()
            continue
        }
        if (DIVIDER_REGEX.matches(trimmed)) {
            flushParagraph()
            result.add(MdBlock.Divider)
            continue
        }
        val hMatch = HEADING_REGEX.matchEntire(trimmed)
        if (hMatch != null) {
            flushParagraph()
            val level = hMatch.groupValues[1].length
            val content = hMatch.groupValues[2].trim()
            result.add(MdBlock.Heading(level, content))
            continue
        }
        val bMatch = BULLET_REGEX.matchEntire(line)
        if (bMatch != null) {
            flushParagraph()
            val indent = (bMatch.groupValues[1].length / 2).coerceIn(0, 2)
            result.add(MdBlock.BulletItem(indent, bMatch.groupValues[2].trim()))
            continue
        }
        val nMatch = NUMBERED_REGEX.matchEntire(line)
        if (nMatch != null) {
            flushParagraph()
            val indent = (nMatch.groupValues[1].length / 2).coerceIn(0, 2)
            result.add(MdBlock.NumberedItem(indent, nMatch.groupValues[2], nMatch.groupValues[3].trim()))
            continue
        }
        // Strip markdown table pipe borders cleanly if model ever outputs a simple table line
        if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
            val cleanedCells = trimmed.trim('|').split("|").map { it.trim() }
            if (cleanedCells.all { it.all { ch -> ch == '-' || ch == ':' || ch == ' ' } }) {
                continue
            }
            flushParagraph()
            result.add(MdBlock.BulletItem(0, cleanedCells.filter { it.isNotBlank() }.joinToString(" — ")))
            continue
        }
        paragraphBuf.add(trimmed)
    }
    flushParagraph()
    return result
}

private val INLINE_TOKEN_REGEX = Regex(
    """(\*\*\*[^*\n]+?\*\*\*|\*\*[^*\n]+?\*\*|__[^_\n]+?__|`[^`\n]+?`|\*[^*\n]+?\*|\[\d{1,2}\])"""
)

private fun parseInlineMarkdown(
    raw: String,
    accentColor: Color,
    codeBgColor: Color
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in INLINE_TOKEN_REGEX.findAll(raw)) {
        val start = match.range.first
        if (start > cursor) {
            append(stripStrayMarkers(raw.substring(cursor, start)))
        }
        val token = match.value
        when {
            token.startsWith("***") && token.endsWith("***") && token.length > 6 -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                    append(token.substring(3, token.length - 3))
                }
            }

            (token.startsWith("**") && token.endsWith("**") && token.length > 4) ||
                (token.startsWith("__") && token.endsWith("__") && token.length > 4) -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(token.substring(2, token.length - 2))
                }
            }

            token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                withStyle(
                    SpanStyle(
                        fontFamily = ScientificMonoFontFamily,
                        background = codeBgColor
                    )
                ) {
                    append(" ${token.substring(1, token.length - 1)} ")
                }
            }

            token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(token.substring(1, token.length - 1))
                }
            }

            token.startsWith("[") && token.endsWith("]") -> {
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                ) {
                    append(token)
                }
            }

            else -> append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        append(stripStrayMarkers(raw.substring(cursor)))
    }
}

private fun stripStrayMarkers(text: String): String =
    text.replace("**", "").replace("__", "")
