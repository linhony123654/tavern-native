package com.tavern.ui.forum

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tavern.ui.theme.*

@Composable
fun ForumPublishScreen(
    onNavigateBack: () -> Unit,
    onPublishSuccess: () -> Unit,
    viewModel: ForumViewModel = viewModel()
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var tagInput by remember { mutableStateOf("") }
    val tags = remember { mutableStateListOf<String>() }
    val imageDescriptions = remember { mutableStateListOf<String>("") }
    var showDiscardDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalTavernColors.current.bg)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (title.isNotBlank() || content.isNotBlank()) showDiscardDialog = true
                        else onNavigateBack()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "返回", tint = LocalTavernColors.current.text, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = "发布笔记",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalTavernColors.current.text
                )
                val canPublish = title.isNotBlank() && content.isNotBlank()
                TextButton(
                    onClick = {
                        // TODO: call API to publish
                        onPublishSuccess()
                    },
                    enabled = canPublish
                ) {
                    Text(
                        text = "发布",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canPublish) LocalTavernColors.current.accent else LocalTavernColors.current.textTertiary
                    )
                }
            }

            // Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Title
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LocalTavernColors.current.text),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        if (title.isEmpty()) {
                            Text("填写标题会有更多赞哦~", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LocalTavernColors.current.textTertiary)
                        }
                        innerTextField()
                    }
                )

                // Content
                BasicTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text, lineHeight = 22.sp),
                    decorationBox = { innerTextField ->
                        if (content.isEmpty()) {
                            Text("添加正文", fontSize = 15.sp, color = LocalTavernColors.current.textTertiary, lineHeight = 22.sp)
                        }
                        innerTextField()
                    }
                )

                // Image descriptions
                PublishSection(title = "图片描述（${imageDescriptions.size} 张）") {
                    imageDescriptions.forEachIndexed { index, desc ->
                        ImageDescInput(
                            index = index + 1,
                            value = desc,
                            onValueChange = { imageDescriptions[index] = it },
                            onDelete = { if (imageDescriptions.size > 1) imageDescriptions.removeAt(index) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (imageDescriptions.size < 9) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(10.dp))
                                .background(LocalTavernColors.current.card)
                                .clickable { imageDescriptions.add("") }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = LocalTavernColors.current.accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("添加图片描述", fontSize = 14.sp, color = LocalTavernColors.current.accent)
                            }
                        }
                    }
                }

                // Tags
                PublishSection(title = "话题标签") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = tagInput,
                            onValueChange = { tagInput = it },
                            modifier = Modifier.weight(1f),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text),
                            singleLine = true,
                            decorationBox = { innerTextField ->
                                if (tagInput.isEmpty()) {
                                    Text("输入标签按回车添加", fontSize = 15.sp, color = LocalTavernColors.current.textTertiary)
                                }
                                innerTextField()
                            }
                        )
                        TextButton(
                            onClick = {
                                val t = tagInput.trim()
                                if (t.isNotBlank() && !tags.contains(t)) {
                                    tags.add(t)
                                    tagInput = ""
                                }
                            }
                        ) {
                            Text("添加", fontSize = 14.sp, color = LocalTavernColors.current.accent)
                        }
                    }
                    if (tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            tags.forEach { tag ->
                                TagChip(tag = tag, onDelete = { tags.remove(tag) })
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Discard dialog
        if (showDiscardDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                title = { Text("放弃编辑？", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
                text = { Text("退出后内容将不会保存", fontSize = 14.sp, color = LocalTavernColors.current.textSecondary) },
                confirmButton = {
                    TextButton(onClick = onNavigateBack) {
                        Text("确认退出", fontSize = 14.sp, color = LocalTavernColors.current.danger)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDiscardDialog = false }) {
                        Text("继续编辑", fontSize = 14.sp, color = LocalTavernColors.current.accent)
                    }
                }
            )
        }
    }
}

@Composable
private fun PublishSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = LocalTavernColors.current.textSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        content()
    }
}

@Composable
private fun ImageDescInput(
    index: Int,
    value: String,
    onValueChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 10.dp)
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(LocalTavernColors.current.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$index",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = LocalTavernColors.current.accent
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(LocalTavernColors.current.card)
                .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = LocalTavernColors.current.text, lineHeight = 20.sp),
            decorationBox = { innerTextField ->
                if (value.isEmpty()) {
                    Text("描述这张\"图\"的内容...", fontSize = 14.sp, color = LocalTavernColors.current.textTertiary)
                }
                innerTextField()
            }
        )
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Close, contentDescription = "删除", tint = LocalTavernColors.current.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun TagChip(tag: String, onDelete: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(LocalTavernColors.current.accent.copy(alpha = 0.12f))
            .border(1.dp, LocalTavernColors.current.accent, RoundedCornerShape(999.dp))
            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("#$tag", fontSize = 13.sp, color = LocalTavernColors.current.accent)
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "删除",
                tint = LocalTavernColors.current.accent,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onDelete)
                    .padding(2.dp)
            )
        }
    }
}
