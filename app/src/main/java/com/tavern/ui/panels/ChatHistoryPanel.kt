package com.tavern.ui.panels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tavern.data.model.ArchiveDetail
import com.tavern.data.model.ArchiveItem
import com.tavern.data.model.Message
import com.tavern.ui.theme.LocalTavernColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatHistoryPanel(
    messageCount: Int,
    archives: List<ArchiveItem>,
    archiveDetail: ArchiveDetail?,
    onNewChat: () -> Unit,
    onDeleteChat: () -> Unit,
    onRestore: (String) -> Unit,
    onDeleteArchive: (String) -> Unit,
    onViewArchive: (String) -> Unit,
    onClearAllHistory: () -> Unit,
    onDismissArchiveDetail: () -> Unit,
    onDismiss: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteTargetId by remember { mutableStateOf<String?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm && deleteTargetId == null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除聊天记录") },
            text = { Text("确定删除当前 $messageCount 条聊天记录？\n此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteChat()
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("清空全部记录") },
            text = { Text("确定清空当前对话和所有历史记录？\n此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showClearAllConfirm = false
                    onClearAllHistory()
                }) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text("取消") }
            }
        )
    }

    if (showDeleteConfirm && deleteTargetId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false; deleteTargetId = null },
            title = { Text("删除归档记录") },
            text = { Text("确定删除这条归档记录？\n此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteArchive(deleteTargetId!!)
                    deleteTargetId = null
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false; deleteTargetId = null }) { Text("取消") }
            }
        )
    }

    if (archiveDetail != null) {
        AlertDialog(
            onDismissRequest = onDismissArchiveDetail,
            title = {
                Text(
                    archiveDetail.header ?: "归档详情",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!archiveDetail.summary.isNullOrBlank()) {
                        Text(
                            archiveDetail.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalTavernColors.current.textSecondary
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = LocalTavernColors.current.border
                        )
                    }
                    archiveDetail.messages?.forEach { msg ->
                        ArchiveMessageItem(msg)
                    } ?: Text("无消息记录", color = LocalTavernColors.current.textTertiary)
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissArchiveDetail) { Text("关闭") }
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("聊天记录", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 当前对话
            Text("当前对话", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("进行中", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("$messageCount 条消息", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onNewChat) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("新建")
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("删除")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("历史记录", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                if (archives.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearAllConfirm = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("清空全部", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))

            if (archives.isEmpty()) {
                Text("暂无历史记录", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            } else {
                Column {
                    archives.forEach { a ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onViewArchive(a.id) }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(a.time ?: a.id, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${a.message_count ?: 0} 条", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    if (a.size != null) {
                                        Text("${"%.1f".format(a.size / 1024.0)} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    }
                                }
                                if (!a.summary.isNullOrBlank()) {
                                    Text(a.summary.take(60) + if (a.summary.length > 60) "..." else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline, maxLines = 1)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onRestore(a.id) }) { Text("恢复") }
                                IconButton(
                                    onClick = {
                                        deleteTargetId = a.id
                                        showDeleteConfirm = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "删除",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ArchiveMessageItem(msg: Message) {
    val colors = LocalTavernColors.current
    val isUser = msg.role == "user"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = if (isUser) "你" else (msg.charName ?: "AI"),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isUser) colors.accent else colors.textSecondary
        )
        Text(
            text = msg.content.take(200) + if (msg.content.length > 200) "..." else "",
            fontSize = 13.sp,
            color = colors.text,
            lineHeight = 18.sp
        )
    }
}
