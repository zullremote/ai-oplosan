package ai.bayurizki.oplosan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.LocalOplosanPalette
import ai.bayurizki.oplosan.ui.theme.OplosanCodeBackground
import ai.bayurizki.oplosan.ui.theme.OplosanCodeHeader
import ai.bayurizki.oplosan.ui.theme.OplosanCodeText
import ai.bayurizki.oplosan.ui.theme.OplosanRed
import ai.bayurizki.oplosan.ui.theme.OplosanRedDark
import ai.bayurizki.oplosan.ui.theme.OplosanSlateSoft
import ai.bayurizki.oplosan.ui.theme.OplosanTextPrimary
import ai.bayurizki.oplosan.ui.theme.OplosanTextSecondary

sealed interface MarkdownBlock {
    data class Heading(val text: String, val level: Int) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class Bullet(val text: String) : MarkdownBlock
    data class Numbered(val marker: String, val text: String) : MarkdownBlock
    data class Quote(val text: String) : MarkdownBlock
    data class Code(val language: String, val code: String) : MarkdownBlock
}

private val NUMBERED_REGEX = Regex("^(\\d+)\\.\\s+(.*)$")

/** Lightweight Markdown block parser that is safe for partially streamed replies. */
fun parseMarkdown(raw: String): List<MarkdownBlock> {
    val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')
    val blocks = ArrayList<MarkdownBlock>()
    val codeLines = ArrayList<String>()
    var inCode = false
    var codeLanguage = ""

    fun flushCode() {
        blocks += MarkdownBlock.Code(codeLanguage, codeLines.joinToString("\n"))
        codeLines.clear()
        codeLanguage = ""
    }

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                inCode = true
                codeLanguage = trimmed.removePrefix("```").trim()
                codeLines.clear()
            } else {
                flushCode()
                inCode = false
            }
            continue
        }
        if (inCode) {
            codeLines += line
            continue
        }
        if (trimmed.isBlank()) continue

        val numbered = NUMBERED_REGEX.matchEntire(trimmed)
        when {
            trimmed.startsWith("### ") -> blocks += MarkdownBlock.Heading(trimmed.removePrefix("### ").trim(), 3)
            trimmed.startsWith("## ") -> blocks += MarkdownBlock.Heading(trimmed.removePrefix("## ").trim(), 2)
            trimmed.startsWith("# ") -> blocks += MarkdownBlock.Heading(trimmed.removePrefix("# ").trim(), 1)
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ") ->
                blocks += MarkdownBlock.Bullet(trimmed.drop(2).trim())
            trimmed.startsWith("• ") -> blocks += MarkdownBlock.Bullet(trimmed.drop(2).trim())
            numbered != null -> blocks += MarkdownBlock.Numbered(numbered.groupValues[1], numbered.groupValues[2].trim())
            trimmed.startsWith("> ") -> blocks += MarkdownBlock.Quote(trimmed.removePrefix("> ").trim())
            else -> {
                val last = blocks.lastOrNull()
                if (last is MarkdownBlock.Paragraph) {
                    blocks[blocks.lastIndex] = MarkdownBlock.Paragraph(last.text + "\n" + trimmed.trim())
                } else {
                    blocks += MarkdownBlock.Paragraph(trimmed.trim())
                }
            }
        }
    }

    // An unterminated fence (common while streaming) is still rendered as a code block.
    if (inCode) flushCode()
    return blocks
}

@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = OplosanTextPrimary,
    onCopyCode: (String) -> Unit
) {
    val blocks = remember(text) { parseMarkdown(text) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = inlineMarkdown(block.text, textColor),
                        style = style.copy(fontFamily = FontFamily.Default),
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                is MarkdownBlock.Paragraph -> Text(
                    text = inlineMarkdown(block.text, textColor),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Default),
                    color = textColor
                )

                is MarkdownBlock.Bullet -> Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp, start = 2.dp, end = 8.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(OplosanRed)
                    )
                    Text(
                        text = inlineMarkdown(block.text, textColor),
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Default),
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                is MarkdownBlock.Numbered -> Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = "${block.marker}.",
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Default),
                        color = OplosanRedDark,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.widthIn(min = 22.dp)
                    )
                    Text(
                        text = inlineMarkdown(block.text, textColor),
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Default),
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                is MarkdownBlock.Quote -> Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp, bottom = 2.dp, end = 8.dp)
                            .width(3.dp)
                            .size(width = 3.dp, height = 18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(OplosanRed)
                    )
                    Text(
                        text = inlineMarkdown(block.text, OplosanTextSecondary),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Default),
                        color = OplosanTextSecondary,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.weight(1f)
                    )
                }

                is MarkdownBlock.Code -> CodeBlock(
                    language = block.language,
                    code = block.code,
                    onCopy = { onCopyCode(block.code) }
                )
            }
        }
    }
}

@Composable
private fun CodeBlock(language: String, code: String, onCopy: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(OplosanCodeBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(OplosanCodeHeader)
                .padding(start = 12.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = language.ifBlank { "kode" },
                color = OplosanCodeText.copy(alpha = 0.72f),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Salin blok kode",
                    tint = OplosanCodeText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                text = code.trimEnd('\n'),
                color = OplosanCodeText,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                softWrap = false
            )
        }
    }
}

private data class InlineMarkdownColors(
    val codeBackground: Color,
    val codeText: Color,
    val linkColor: Color
)

/** Renders inline **bold**, *italic*, `code`, ~~strike~~ and [links](url) as an AnnotatedString. */
@Composable
fun inlineMarkdown(text: String, baseColor: Color): AnnotatedString {
    val palette = LocalOplosanPalette.current
    val colors = InlineMarkdownColors(
        codeBackground = palette.surfaceAlt,
        codeText = palette.redOnSoft,
        linkColor = OplosanBlue
    )
    return remember(text, baseColor, colors) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = baseColor)) {
                appendInline(text, baseColor, colors, bold = false, italic = false, strike = false)
            }
        }
    }
}

private fun AnnotatedString.Builder.appendInline(
    text: String,
    baseColor: Color,
    colors: InlineMarkdownColors,
    bold: Boolean,
    italic: Boolean,
    strike: Boolean
) {
    val baseStyle = SpanStyle(
        color = baseColor,
        fontFamily = FontFamily.Default,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        textDecoration = if (strike) TextDecoration.LineThrough else null
    )

    fun emitPlain(value: String) {
        withStyle(baseStyle) { append(value) }
    }

    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(baseStyle) {
                        appendInline(text.substring(i + 2, end), baseColor, colors, true, italic, strike)
                    }
                    i = end + 2
                } else {
                    emitPlain("**")
                    i += 2
                }
            }

            text.startsWith("~~", i) -> {
                val end = text.indexOf("~~", i + 2)
                if (end > i + 2) {
                    withStyle(baseStyle) {
                        appendInline(text.substring(i + 2, end), baseColor, colors, bold, italic, true)
                    }
                    i = end + 2
                } else {
                    emitPlain("~~")
                    i += 2
                }
            }

            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        baseStyle.copy(
                            fontFamily = FontFamily.Monospace,
                            background = colors.codeBackground,
                            color = colors.codeText
                        )
                    ) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    emitPlain("`")
                    i += 1
                }
            }

            text[i] == '*' && i + 1 < text.length && !text[i + 1].isWhitespace() && text[i + 1] != '*' -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1 && (end + 1 >= text.length || text[end + 1] != '*')) {
                    withStyle(baseStyle) {
                        appendInline(text.substring(i + 1, end), baseColor, colors, bold, true, strike)
                    }
                    i = end + 1
                } else {
                    emitPlain("*")
                    i += 1
                }
            }

            text[i] == '[' -> {
                val closeLabel = text.indexOf(']', i + 1)
                if (closeLabel > i + 1 && closeLabel + 1 < text.length && text[closeLabel + 1] == '(') {
                    val closeUrl = text.indexOf(')', closeLabel + 2)
                    if (closeUrl > closeLabel + 2) {
                        val label = text.substring(i + 1, closeLabel)
                        withStyle(
                            baseStyle.copy(
                                color = colors.linkColor,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append(label)
                        }
                        i = closeUrl + 1
                        continue
                    }
                }
                emitPlain("[")
                i += 1
            }

            else -> {
                // Append whole code points so surrogate pairs (4-byte UTF-8 emoji) stay intact.
                val codePoint = text.codePointAt(i)
                val charCount = Character.charCount(codePoint)
                emitPlain(text.substring(i, i + charCount))
                i += charCount
            }
        }
    }
}
