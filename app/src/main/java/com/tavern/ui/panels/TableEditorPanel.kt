package com.tavern.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tavern.data.api.TavernApi
import com.tavern.ui.tables.TableManager
import com.tavern.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableEditorPanel(
    api: TavernApi,
    onDismiss: () -> Unit
) {
    val allTables = remember { mutableStateMapOf<String, List<Map<String, Any>>>() }
    val allDescs = remember { mutableStateMapOf<String, String>() }
    var activeTab by remember { mutableStateOf("npcs") }
    var editingRow by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var showAddRowDialog by remember { mutableStateOf(false) }
    var showNewTableDialog by remember { mutableStateOf(false) }
    var showSummarySettings by remember { mutableStateOf(false) }

    // Load tables from manager
    LaunchedEffect(Unit) {
        TableManager.getTables().forEach { (name, rows) ->
            allTables[name] = rows
        }
        TableManager.getAllTableNames().forEach { name ->
            val desc = TableManager.getDescription(name)
            if (desc.isNotBlank()) allDescs[name] = desc
        }
        // Set active tab to first available table
        val names = TableManager.getAllTableNames()
        if (names.isNotEmpty() && activeTab !in allTables) {
            activeTab = names.first()
        }
    }

    fun syncToManager() {
        allTables.forEach { (name, rows) ->
            TableManager.setTable(name, rows)
        }
        allDescs.forEach { (name, desc) ->
            TableManager.setDescription(name, desc)
        }
        TableManager.scheduleSave(api)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "记忆表格",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row {
                    IconButton(onClick = { showSummarySettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "总结设置")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                }
            }

            // Tab bar with + button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allNames = TableManager.getAllTableNames().filter { it in allTables }
                allNames.forEach { name ->
                    val label = TableManager.PRESET_LABELS[name] ?: name
                    val isActive = name == activeTab
                    val count = allTables[name]?.size ?: 0
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isActive) LocalTavernColors.current.accent else LocalTavernColors.current.card,
                        border = if (!isActive) BorderStroke(1.dp, LocalTavernColors.current.border) else null,
                        modifier = Modifier.clickable { activeTab = name }
                    ) {
                        Text(
                            text = "$label${if (count > 0) " ($count)" else ""}",
                            fontSize = 13.sp,
                            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                            color = if (isActive) Color.White else LocalTavernColors.current.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                // + New table button
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LocalTavernColors.current.card,
                    border = BorderStroke(1.dp, LocalTavernColors.current.border.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable { showNewTableDialog = true }
                ) {
                    Text(
                        text = "+ 新增",
                        fontSize = 13.sp,
                        color = LocalTavernColors.current.textTertiary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Table description
            val activeDesc = allDescs[activeTab] ?: TableManager.getDescription(activeTab)
            if (activeDesc.isNotBlank()) {
                Text(
                    text = activeDesc,
                    fontSize = 12.sp,
                    color = LocalTavernColors.current.textTertiary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                )
            }

            // Table content
            val rows = allTables[activeTab] ?: emptyList()
            val activeLabel = TableManager.PRESET_LABELS[activeTab] ?: activeTab

            if (rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无$activeLabel 数据",
                        color = MaterialTheme.colorScheme.outline,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(rows) { index, row ->
                        TableRowCard(
                            row = row,
                            onEdit = { editingRow = activeTab to index },
                            onDelete = {
                                allTables[activeTab] = rows.toMutableList().apply { removeAt(index) }
                                syncToManager()
                            }
                        )
                    }
                }
            }

            // Action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showAddRowDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("新增行")
                }
                if (rows.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            allTables[activeTab] = emptyList()
                            syncToManager()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("清空")
                    }
                }
                // Delete table button (only for custom tables)
                if (!TableManager.isPreset(activeTab)) {
                    OutlinedButton(
                        onClick = {
                            allTables.remove(activeTab)
                            allDescs.remove(activeTab)
                            TableManager.deleteTable(activeTab)
                            val remaining = allTables.keys.toList()
                            activeTab = remaining.firstOrNull() ?: "npcs"
                            syncToManager()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("删除表")
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Edit row dialog
    editingRow?.let { (tableName, rowIndex) ->
        val row = allTables[tableName]?.getOrNull(rowIndex)
        if (row != null) {
            RowEditDialog(
                title = "编辑行",
                initialRow = row,
                onDismiss = { editingRow = null },
                onSave = { newRow ->
                    val updated = allTables[tableName]?.toMutableList()
                    if (updated != null && rowIndex in updated.indices) {
                        updated[rowIndex] = newRow
                        allTables[tableName] = updated
                        syncToManager()
                    }
                    editingRow = null
                }
            )
        }
    }

    // Add row dialog
    if (showAddRowDialog) {
        val existingKeys = allTables[activeTab]?.flatMap { it.keys }?.distinct() ?: emptyList()
        RowEditDialog(
            title = "新增行",
            initialRow = emptyMap(),
            suggestedKeys = existingKeys,
            onDismiss = { showAddRowDialog = false },
            onSave = { newRow ->
                val updated = (allTables[activeTab] ?: emptyList()).toMutableList()
                updated.add(newRow)
                allTables[activeTab] = updated
                syncToManager()
                showAddRowDialog = false
            }
        )
    }

    // New table dialog
    if (showNewTableDialog) {
        NewTableDialog(
            onDismiss = { showNewTableDialog = false },
            onCreate = { name, desc ->
                if (allTables.containsKey(name)) return@NewTableDialog
                allTables[name] = emptyList()
                if (desc.isNotBlank()) allDescs[name] = desc
                TableManager.createTable(name, desc)
                activeTab = name
                syncToManager()
                showNewTableDialog = false
            }
        )
    }

    // 大总结阈值设置弹窗
    if (showSummarySettings) {
        var threshold by remember { mutableStateOf(TableManager.summaryThreshold.toString()) }
        AlertDialog(
            onDismissRequest = { showSummarySettings = false },
            title = { Text("总结设置") },
            text = {
                Column {
                    Text(
                        "当小总结积累到设定数量时，自动合并为一条大总结并清空小总结表。",
                        fontSize = 13.sp,
                        color = LocalTavernColors.current.textSecondary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    OutlinedTextField(
                        value = threshold,
                        onValueChange = { threshold = it.filter { c -> c.isDigit() } },
                        label = { Text("大总结阈值") },
                        placeholder = { Text("默认 10") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        supportingText = { Text("建议 5-20，当前小总结: ${allTables["small_summary"]?.size ?: 0} 条") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = threshold.toIntOrNull() ?: 10
                    TableManager.summaryThreshold = value
                    showSummarySettings = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showSummarySettings = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun NewTableDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LocalTavernColors.current.bg,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "新建表格",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalTavernColors.current.text
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("表名") },
                    placeholder = { Text("例如：金钱、任务、技能") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("描述（可选）") },
                    placeholder = { Text("告诉 AI 这个表格记录什么") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(name.trim(), desc.trim()) },
                        enabled = name.trim().isNotBlank()
                    ) {
                        Text("创建")
                    }
                }
            }
        }
    }
}

@Composable
private fun TableRowCard(
    row: Map<String, Any>,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确认删除") },
            text = { Text("确定要删除这一行吗？") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = LocalTavernColors.current.card,
        border = BorderStroke(0.5.dp, LocalTavernColors.current.border.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                row.entries.forEach { (key, value) ->
                    val displayValue = when (value) {
                        is List<*> -> value.joinToString(", ")
                        is Map<*, *> -> value.entries.joinToString(", ") { (k, v) -> "$k: $v" }
                        else -> value.toString()
                    }
                    if (displayValue.isNotBlank()) {
                        Row(
                            modifier = Modifier.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = key,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = LocalTavernColors.current.textTertiary,
                                modifier = Modifier.width(60.dp)
                            )
                            Text(
                                text = displayValue,
                                fontSize = 13.sp,
                                color = LocalTavernColors.current.text,
                                modifier = Modifier.weight(1f),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "删除",
                    modifier = Modifier.size(14.dp),
                    tint = LocalTavernColors.current.textTertiary.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun RowEditDialog(
    title: String,
    initialRow: Map<String, Any>,
    suggestedKeys: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Map<String, Any>) -> Unit
) {
    val fields = remember {
        val list = initialRow.entries.map { it.key to it.value.toString() }.toMutableList()
        if (list.isEmpty() && suggestedKeys.isNotEmpty()) {
            suggestedKeys.forEach { list.add(it to "") }
        }
        if (list.isEmpty()) {
            list.add("" to "")
        }
        mutableStateListOf(*list.toTypedArray())
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LocalTavernColors.current.bg,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalTavernColors.current.text
                )
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(fields) { index, (key, value) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = key,
                                onValueChange = { newKey -> fields[index] = newKey to value },
                                label = { Text("字段", fontSize = 11.sp) },
                                modifier = Modifier.weight(0.35f),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                            )
                            OutlinedTextField(
                                value = value,
                                onValueChange = { newValue -> fields[index] = key to newValue },
                                label = { Text("值", fontSize = 11.sp) },
                                modifier = Modifier.weight(0.65f),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                            )
                            if (fields.size > 1) {
                                IconButton(
                                    onClick = { fields.removeAt(index) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "删除",
                                        modifier = Modifier.size(14.dp),
                                        tint = LocalTavernColors.current.textTertiary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { fields.add("" to "") }) {
                    Text("+ 添加字段", fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        val row = fields
                            .filter { it.first.isNotBlank() }
                            .associate { it.first to it.second as Any }
                        if (row.isNotEmpty()) onSave(row)
                    }) {
                        Text("保存")
                    }
                }
            }
        }
    }
}
