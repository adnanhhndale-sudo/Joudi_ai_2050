package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceHighest
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private sealed interface MdBlock {
    data class Paragraph(val text: String) : MdBlock
    data class Heading(val text: String, val level: Int) : MdBlock
    data class BulletItem(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
}

@Composable
fun MarkdownText(
    markdown: String,
    isStreaming: Boolean,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            val appendCursor = isStreaming && index == blocks.lastIndex
            when (block) {
                is MdBlock.Heading -> {
                    val style = if (block.level <= 2) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = buildInlineStyled(block.text, appendCursor),
                        style = style.copy(
                            color = CyberGreen,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                is MdBlock.Paragraph -> {
                    Text(
                        text = buildInlineStyled(block.text, appendCursor),
                        style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary)
                    )
                }

                is MdBlock.BulletItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CyberGreen,
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .size(5.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = buildInlineStyled(block.text, appendCursor),
                            style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.CodeBlock -> {
                    CodeBlockCard(
                        language = block.language,
                        code = block.code,
                        onCopyCode = onCopyCode
                    )
                }
            }
        }

        if (blocks.isEmpty() && isStreaming) {
            Text(
                text = "▍",
                color = CyberGreen,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onCopyCode: (String) -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianVoid,
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = ObsidianSurfaceHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = language.ifBlank { "code" }.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(color = CyberGreen)
                        )
                        IconButton(onClick = { onCopyCode(code) }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_code),
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = code,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMono,
                        color = TextPrimary,
                        lineHeight = 20.sp,
                        fontSize = 12.5.sp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }
    }
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    if (input.isBlank()) return emptyList()
    val lines = input.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MdBlock>()
    val paragraphBuffer = mutableListOf<String>()
    var inCodeBlock = false
    var codeLang = ""
    val codeBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(paragraphBuffer.joinToString("\n")))
            paragraphBuffer.clear()
        }
    }

    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.startsWith("```")) {
            if (inCodeBlock) {
                blocks.add(MdBlock.CodeBlock(codeLang, codeBuffer.joinToString("\n")))
                codeBuffer.clear()
                codeLang = ""
                inCodeBlock = false
            } else {
                flushParagraph()
                codeLang = trimmed.removePrefix("```").trim()
                inCodeBlock = true
            }
            continue
        }

        if (inCodeBlock) {
            codeBuffer.add(line)
            continue
        }

        when {
            trimmed.isEmpty() -> flushParagraph()
            trimmed.startsWith("### ") -> {
                flushParagraph()
                blocks.add(MdBlock.Heading(trimmed.removePrefix("### ").trim(), 3))
            }
            trimmed.startsWith("## ") -> {
                flushParagraph()
                blocks.add(MdBlock.Heading(trimmed.removePrefix("## ").trim(), 2))
            }
            trimmed.startsWith("# ") -> {
                flushParagraph()
                blocks.add(MdBlock.Heading(trimmed.removePrefix("# ").trim(), 1))
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                flushParagraph()
                blocks.add(MdBlock.BulletItem(trimmed.drop(2).trim()))
            }
            else -> paragraphBuffer.add(line)
        }
    }

    if (inCodeBlock && codeBuffer.isNotEmpty()) {
        blocks.add(MdBlock.CodeBlock(codeLang, codeBuffer.joinToString("\n")))
    } else {
        flushParagraph()
    }

    return blocks
}

private fun buildInlineStyled(raw: String, appendCursor: Boolean): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("**", i) -> {
                    val end = raw.indexOf("**", i + 2)
                    if (end != -1) {
                        val content = raw.substring(i + 2, end)
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = TextPrimary))
                        append(content)
                        pop()
                        i = end + 2
                    } else {
                        append(raw[i])
                        i++
                    }
                }
                raw[i] == '`' -> {
                    val end = raw.indexOf('`', i + 1)
                    if (end != -1) {
                        val code = raw.substring(i + 1, end)
                        pushStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMono,
                                fontSize = 13.sp,
                                color = CyberGreen,
                                background = CyberGreenContainer
                            )
                        )
                        append(" $code ")
                        pop()
                        i = end + 1
                    } else {
                        append(raw[i])
                        i++
                    }
                }
                raw[i] == '_' -> {
                    val end = raw.indexOf('_', i + 1)
                    if (end != -1 && end > i + 1 && !raw[i + 1].isWhitespace()) {
                        val italic = raw.substring(i + 1, end)
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = TextSecondary))
                        append(italic)
                        pop()
                        i = end + 1
                    } else {
                        append(raw[i])
                        i++
                    }
                }
                else -> {
                    append(raw[i])
                    i++
                }
            }
        }
        if (appendCursor) {
            pushStyle(SpanStyle(color = CyberGreen, fontWeight = FontWeight.Bold))
            append(" ▍")
            pop()
        }
    }
}
