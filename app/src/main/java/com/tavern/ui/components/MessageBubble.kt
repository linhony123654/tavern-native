package com.tavern.ui.components

import com.tavern.ui.theme.LocalTavernColors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tavern.data.api.TextFormat
import com.tavern.data.model.Message
import com.tavern.data.model.Npc

@Composable
fun MessageBubble(
    message: Message,
    npcs: List<Npc> = emptyList(),
    onNpcClick: (Npc) -> Unit = {},
    modifier: Modifier = Modifier,
    onRegenerate: () -> Unit = {},
    textFormat: TextFormat = TextFormat(),
    filterTags: Boolean = false
) {
    val isUser = message.role == "user"
    val clipboardManager = LocalClipboardManager.current
    val cleanText = if (filterTags) stripContentTags(message.content) else message.content

    val fontFamily = when (textFormat.fontFamilyName) {
        "monospace" -> FontFamily.Monospace
        "sans" -> FontFamily.SansSerif
        else -> FontFamily.Serif
    }
    val textColor = MaterialTheme.colorScheme.onBackground
    val textStyle = androidx.compose.ui.text.TextStyle(
        fontSize = textFormat.fontSize.sp,
        lineHeight = (textFormat.fontSize * textFormat.lineHeightMultiplier).sp,
        letterSpacing = textFormat.letterSpacing.sp,
        color = textColor,
        fontFamily = fontFamily
    )

    val hPadding = textFormat.horizontalPadding.dp
    val (plainText, artifacts) = remember(cleanText) { extractArtifacts(cleanText) }
    var selectedArtifact by remember { mutableStateOf<CodeArtifact?>(null) }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isUser) hPadding else 0.dp)
            .padding(bottom = 32.dp)
    ) {
        val maxBubbleWidth = maxWidth * 0.82f
        if (isUser) {
            // User message: light background, rounded, right-aligned, width auto-adjusts
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .widthIn(max = maxBubbleWidth)
                    .wrapContentWidth(align = Alignment.End)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .padding(horizontal = (hPadding * 0.6f).coerceAtLeast(8.dp), vertical = 12.dp)
            ) {
                SpacedMarkdownText(
                    markdown = plainText,
                    paragraphSpacing = textFormat.paragraphSpacing,
                    style = textStyle,
                    fillWidth = false
                )
            }
        } else {
            // Char message: transparent background, full width with padding
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPadding)
            ) {
                // NPC name chips - clickable to open status
                val mentionedNpcs = npcs.filter { npc ->
                    cleanText.contains(npc.name)
                }
                if (mentionedNpcs.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        mentionedNpcs.forEach { npc ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.clickable { onNpcClick(npc) }
                            ) {
                                Text(
                                    text = npc.name,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                // Reasoning chain (thinking process) - collapsible
                if (!message.reasoning.isNullOrBlank()) {
                    ReasoningBlock(reasoning = message.reasoning)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Main text content (code blocks removed)
                SpacedMarkdownText(
                    markdown = plainText,
                    paragraphSpacing = textFormat.paragraphSpacing,
                    modifier = Modifier.fillMaxWidth(),
                    style = textStyle
                )

                // Code artifact cards (Claude-style)
                if (artifacts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        artifacts.forEach { artifact ->
                            ArtifactCard(
                                artifact = artifact,
                                onClick = { selectedArtifact = artifact }
                            )
                        }
                    }
                }

                // Action buttons - always visible (Claude style)
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(cleanText))
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "复制",
                            modifier = Modifier.size(15.dp),
                            tint = LocalTavernColors.current.textTertiary
                        )
                    }
                    IconButton(
                        onClick = onRegenerate,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "重新生成",
                            modifier = Modifier.size(15.dp),
                            tint = LocalTavernColors.current.textTertiary
                        )
                    }
                }
            }
        }
    }

    // Full-screen code viewer dialog
    selectedArtifact?.let { artifact ->
        CodeViewerDialog(
            artifact = artifact,
            onDismiss = { selectedArtifact = null }
        )
    }
}

@Composable
private fun ArtifactCard(
    artifact: CodeArtifact,
    onClick: () -> Unit
) {
    val lineCount = artifact.code.count { it == '\n' } + 1
    val firstLine = artifact.code.lineSequence().firstOrNull()?.take(40) ?: ""

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LocalTavernColors.current.card,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, LocalTavernColors.current.border.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artifact.filename,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalTavernColors.current.text
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${artifact.language.ifBlank { "Text" }} · $lineCount 行",
                    fontSize = 12.sp,
                    color = LocalTavernColors.current.textTertiary
                )
                if (firstLine.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = firstLine,
                        fontSize = 11.sp,
                        color = LocalTavernColors.current.textTertiary.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
            }
            // Tilted preview card
            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(width = 48.dp, height = 56.dp)
                    .graphicsLayer {
                        rotationZ = 8f
                        shadowElevation = 4f
                    }
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(0.5.dp, LocalTavernColors.current.border.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = artifact.language.take(2).uppercase().ifBlank { "</>" },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalTavernColors.current.accent,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun CodeViewerDialog(
    artifact: CodeArtifact,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
        val onSurfaceMuted = onSurfaceColor.copy(alpha = 0.6f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(WindowInsets.systemBars.asPaddingValues())
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = artifact.filename,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onSurfaceColor
                        )
                        if (artifact.language.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = artifact.language.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurfaceMuted,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { clipboardManager.setText(AnnotatedString(artifact.code)) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "复制代码",
                                tint = onSurfaceMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "关闭",
                                tint = onSurfaceMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Thin divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                )

                // Code content
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(16.dp)
                ) {
                    val scrollState = rememberScrollState()
                    Text(
                        text = highlightCode(artifact.code, artifact.language),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = onSurfaceColor,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                    )
                }
            }
        }
    }
}

data class CodeArtifact(
    val filename: String,
    val language: String,
    val code: String
)

@Composable
private fun SpacedMarkdownText(
    markdown: String,
    paragraphSpacing: Float,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle,
    fillWidth: Boolean = true
) {
    val innerModifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth()
    if (paragraphSpacing <= 0) {
        BasicMarkdownText(markdown = markdown, modifier = modifier.then(innerModifier), style = style)
    } else {
        val paragraphs = remember(markdown) {
            markdown.split(Regex("\n{2,}"))
        }
        Column(modifier = modifier.then(innerModifier)) {
            paragraphs.forEachIndexed { index, para ->
                if (para.isNotBlank()) {
                    BasicMarkdownText(
                        markdown = para.trim(),
                        modifier = innerModifier,
                        style = style
                    )
                }
                if (index < paragraphs.size - 1 && paragraphSpacing > 0) {
                    Spacer(modifier = Modifier.height(paragraphSpacing.dp))
                }
            }
        }
    }
}

@Composable
private fun BasicMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle
) {
    val colors = LocalTavernColors.current
    val annotated = remember(markdown, colors) {
        parseMarkdownToAnnotatedString(markdown, colors)
    }
    Text(text = annotated, modifier = modifier, style = style)
}

private fun parseMarkdownToAnnotatedString(
    text: String,
    colors: com.tavern.ui.theme.TavernColors
): androidx.compose.ui.text.AnnotatedString {
    val builder = androidx.compose.ui.text.AnnotatedString.Builder()
    val lines = text.split('\n')

    lines.forEachIndexed { lineIndex, rawLine ->
        val line = rawLine.trimEnd()
        val trimmed = line.trimStart()

        when {
            Regex("^(#{1,6})\\s+(.*)$").find(trimmed) != null -> {
                val match = Regex("^(#{1,6})\\s+(.*)$").find(trimmed)!!
                val content = match.groupValues[2].trim()
                builder.withStyle(
                    SpanStyle(fontWeight = FontWeight.Bold)
                ) { append(content) }
            }
            trimmed.startsWith("> ") -> {
                builder.append("> ")
                parseInlineMarkdown(builder, trimmed.removePrefix("> ").trim(), colors)
            }
            trimmed.startsWith("- ") -> {
                builder.append("　• ")
                parseInlineMarkdown(builder, trimmed.removePrefix("- ").trim(), colors)
            }
            trimmed.startsWith("* ") -> {
                builder.append("　• ")
                parseInlineMarkdown(builder, trimmed.removePrefix("* ").trim(), colors)
            }
            else -> {
                parseInlineMarkdown(builder, line, colors)
            }
        }

        if (lineIndex < lines.size - 1) {
            builder.append('\n')
        }
    }

    return builder.toAnnotatedString()
}

private fun parseInlineMarkdown(
    builder: androidx.compose.ui.text.AnnotatedString.Builder,
    text: String,
    colors: com.tavern.ui.theme.TavernColors
) {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end != -1) {
                    builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    builder.append(text[i]); i++
                }
            }
            text.startsWith("*", i) || text.startsWith("_", i) -> {
                val ch = text[i]
                val end = text.indexOf(ch, i + 1)
                if (end != -1) {
                    builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    builder.append(text[i]); i++
                }
            }
            text.startsWith("~~", i) -> {
                val end = text.indexOf("~~", i + 2)
                if (end != -1) {
                    builder.withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    builder.append(text[i]); i++
                }
            }
            text.startsWith("`", i) -> {
                val end = text.indexOf("`", i + 1)
                if (end != -1) {
                    builder.withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = colors.border.copy(alpha = 0.25f)
                        )
                    ) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    builder.append(text[i]); i++
                }
            }
            text.startsWith("[", i) -> {
                val closeBracket = text.indexOf("]", i)
                val openParen = text.indexOf("(", closeBracket)
                val closeParen = text.indexOf(")", openParen)
                if (closeBracket != -1 && openParen == closeBracket + 1 && closeParen != -1) {
                    builder.withStyle(
                        SpanStyle(
                            color = colors.accent,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append(text.substring(i + 1, closeBracket))
                    }
                    i = closeParen + 1
                } else {
                    builder.append(text[i]); i++
                }
            }
            else -> {
                builder.append(text[i]); i++
            }
        }
    }
}

private fun extractArtifacts(markdown: String): Pair<String, List<CodeArtifact>> {
    val pattern = Regex("""```(\w*)\n?([\s\S]*?)```""")
    val artifacts = mutableListOf<CodeArtifact>()
    val textBuilder = StringBuilder()
    var lastEnd = 0
    var artifactIndex = 1

    pattern.findAll(markdown).forEach { match ->
        val start = match.range.first
        if (start > lastEnd) {
            textBuilder.append(markdown.substring(lastEnd, start))
        }
        val language = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd('\n')
        if (code.isNotBlank()) {
            val ext = when (language.lowercase()) {
                "kotlin" -> "kt"
                "javascript" -> "js"
                "typescript" -> "ts"
                "python" -> "py"
                "markdown" -> "md"
                "shell", "bash" -> "sh"
                "html" -> "html"
                "css" -> "css"
                "json" -> "json"
                "xml" -> "xml"
                "sql" -> "sql"
                "java" -> "java"
                "c" -> "c"
                "cpp", "c++" -> "cpp"
                "go" -> "go"
                "rust" -> "rs"
                else -> "txt"
            }
            val filename = if (language.isBlank()) "文件 $artifactIndex.txt" else "文件 $artifactIndex.$ext"
            artifacts.add(CodeArtifact(filename, language, code))
            artifactIndex++
        }
        lastEnd = match.range.last + 1
    }

    if (lastEnd < markdown.length) {
        textBuilder.append(markdown.substring(lastEnd))
    }

    return textBuilder.toString() to artifacts
}

@Composable
private fun ReasoningBlock(reasoning: String) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (expanded) "▾" else "▸",
                fontSize = 12.sp,
                color = LocalTavernColors.current.textTertiary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "思维链 · ${reasoning.length} 字",
                fontSize = 12.sp,
                color = LocalTavernColors.current.textTertiary
            )
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = reasoning,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = LocalTavernColors.current.textSecondary
            )
        }
    }
}

private fun stripContentTags(text: String): String {
    return text.replace(Regex("<content>([\\s\\S]*?)</content>", RegexOption.IGNORE_CASE)) { match ->
        match.groupValues[1]
    }.replace(Regex("<[^>]+>"), "")
}

private fun highlightCode(code: String, language: String): AnnotatedString {
    val builder = AnnotatedString.Builder(code)

    val keywords = setOf(
        "package", "import", "fun", "val", "var", "class", "object", "interface",
        "data", "sealed", "open", "abstract", "override", "suspend", "inline",
        "return", "if", "else", "when", "for", "while", "do", "break", "continue",
        "throw", "try", "catch", "finally", "true", "false", "null", "lateinit",
        "companion", "init", "get", "set", "by", "as", "is", "in", "this", "super",
        "const", "internal", "public", "private", "protected", "operator", "infix",
        "crossinline", "noinline", "reified", "expect", "actual", "typealias",
        "where", "out", "field", "property", "receiver", "param", "setparam",
        "delegate", "dynamic", "external", "annotation",
        "function", "let", "const", "def", "from", "elif", "lambda", "yield",
        "async", "await", "pass", "raise", "assert", "del", "global", "nonlocal",
        "print", "input", "len", "range", "enumerate", "zip", "map", "filter",
        "reduce", "sum", "min", "max", "sorted", "reversed", "list", "dict",
        "set", "tuple", "str", "int", "float", "bool", "None", "self", "cls",
        "and", "or", "not", "extends", "export", "default", "switch", "case",
        "instanceof", "void", "delete", "of", "with", "debugger", "static",
        "constructor", "undefined", "NaN", "Infinity", "volatile", "transient",
        "synchronized", "strictfp", "implements", "enum", "record", "throws",
        "goto", "auto", "char", "double", "extern", "float", "long", "register",
        "short", "signed", "sizeof", "struct", "typedef", "union", "unsigned",
        "volatile", "restrict", "_Alignas", "_Alignof", "_Atomic", "_Bool",
        "_Complex", "_Generic", "_Imaginary", "_Noreturn", "_Static_assert",
        "_Thread_local", "chan", "defer", "fallthrough", "func", "go", "goto",
        "map", "range", "select", "type", "crate", "dyn", "fn", "impl", "loop",
        "match", "mod", "move", "mut", "pub", "ref", "Self", "trait", "unsafe",
        "use", "SELECT", "FROM", "WHERE", "INSERT", "UPDATE", "DELETE", "CREATE",
        "DROP", "ALTER", "TABLE", "INDEX", "VIEW", "JOIN", "LEFT", "RIGHT",
        "INNER", "OUTER", "ON", "GROUP", "ORDER", "HAVING", "LIMIT", "OFFSET",
        "UNION", "DISTINCT", "EXISTS", "THEN", "END", "PRIMARY", "FOREIGN",
        "REFERENCES", "AUTO_INCREMENT", "UNIQUE", "CHECK", "CONSTRAINT", "VALUES",
        "INTO"
    )

    val keywordColor = Color(0xFFAF00DB)
    val stringColor = Color(0xFFA31515)
    val commentColor = Color(0xFF808080)
    val numberColor = Color(0xFF098658)
    val typeColor = Color(0xFF267F99)
    val functionColor = Color(0xFF795E26)

    val commentRanges = Regex("""//.*$|/\*[\s\S]*?\*/""", RegexOption.MULTILINE)
        .findAll(code).map { it.range }.toList()
    val stringRanges = Regex("(?:\"(?:[^\"\\\\]|\\\\.)*\")|(?:'(?:[^'\\\\]|\\\\.)*')|(?:\"\"\"[\\s\\S]*?\"\"\")|(?:'''[\\s\\S]*?''')")
        .findAll(code).map { it.range }.toList()

    fun isProtected(pos: Int, endPos: Int = pos): Boolean {
        return commentRanges.any { pos >= it.first && endPos <= it.last } ||
                stringRanges.any { pos >= it.first && endPos <= it.last }
    }

    commentRanges.forEach { range ->
        builder.addStyle(SpanStyle(color = commentColor), range.first, range.last + 1)
    }
    stringRanges.forEach { range ->
        builder.addStyle(SpanStyle(color = stringColor), range.first, range.last + 1)
    }

    Regex("""\b(?:0[xX][0-9a-fA-F_]+|0[bB][01_]+|0[oO][0-7_]+|\d[\d_]*(?:\.\d[\d_]*)?(?:[eE][+-]?\d[\d_]*)?[fFdDlLuUyYzZmM]?)\b""")
        .findAll(code).forEach { match ->
            if (!isProtected(match.range.first)) {
                builder.addStyle(SpanStyle(color = numberColor), match.range.first, match.range.last + 1)
            }
        }

    val keywordPattern = Regex("""\b(?:${keywords.joinToString("|") { Regex.escape(it) }})\b""")
    keywordPattern.findAll(code).forEach { match ->
        if (!isProtected(match.range.first)) {
            builder.addStyle(SpanStyle(color = keywordColor), match.range.first, match.range.last + 1)
        }
    }

    Regex("""\b[A-Z][a-zA-Z0-9_]*\b""").findAll(code).forEach { match ->
        if (!isProtected(match.range.first) && match.value !in keywords) {
            builder.addStyle(SpanStyle(color = typeColor), match.range.first, match.range.last + 1)
        }
    }

    Regex("""\b([a-zA-Z_][a-zA-Z0-9_]*)\s*\(""").findAll(code).forEach { match ->
        val group = match.groups[1] ?: return@forEach
        if (!isProtected(group.range.first) && group.value !in keywords) {
            builder.addStyle(SpanStyle(color = functionColor), group.range.first, group.range.last + 1)
        }
    }

    return builder.toAnnotatedString()
}
