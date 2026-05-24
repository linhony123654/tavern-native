package com.tavern.ui.panels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tavern.data.model.PlayerProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerPanel(
    profiles: List<PlayerProfile>,
    onSwitch: (String) -> Unit,
    onNew: (String) -> Unit,
    onUpdate: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingName by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("玩家档案", style = MaterialTheme.typography.headlineSmall)
                Row {
                    IconButton(onClick = {
                        editingId = null
                        editingName = ""
                        showForm = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "新增")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                }
            }

            // New/Edit form
            if (showForm) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = editingName,
                    onValueChange = { editingName = it },
                    label = { Text(if (editingId == null) "新档案名称" else "编辑名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showForm = false }) { Text("取消") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        if (editingName.isNotBlank()) {
                            if (editingId != null) {
                                onUpdate(editingId!!, editingName)
                            } else {
                                onNew(editingName)
                            }
                            showForm = false
                        }
                    }) { Text(if (editingId == null) "创建" else "保存") }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            if (profiles.isEmpty()) {
                Text("暂无档案", modifier = Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                profiles.forEach { profile ->
                    var expanded by remember { mutableStateOf(false) }
                    Column {
                        ListItem(
                            headlineContent = { Text(profile.name) },
                            supportingContent = if (expanded && !profile.raw.isNullOrBlank()) {
                                { Text(profile.raw, style = MaterialTheme.typography.bodySmall) }
                            } else null,
                            trailingContent = {
                                Row {
                                    if (profile.active) {
                                        Icon(Icons.Default.Check, contentDescription = "当前", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(32.dp)) {
                                        Text(if (expanded) "▲" else "▼", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = {
                                        editingId = profile.id
                                        editingName = profile.name
                                        showForm = true
                                    }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(18.dp))
                                    }
                                    if (!profile.active) {
                                        IconButton(onClick = { onDelete(profile.id) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        )
                        if (!profile.active) {
                            TextButton(
                                onClick = {
                                    onSwitch(profile.id)
                                    onDismiss()
                                },
                                modifier = Modifier.padding(start = 16.dp)
                            ) {
                                Text("切换到此档案")
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
