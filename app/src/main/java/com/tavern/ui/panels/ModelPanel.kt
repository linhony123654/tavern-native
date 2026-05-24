package com.tavern.ui.panels

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tavern.data.model.ApiSource
import com.tavern.data.model.AppSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ModelPanel(
    settings: AppSettings?,
    onLoadConfig: suspend () -> AppSettings?,
    onSwitchModel: (String) -> Unit,
    onAddApiSource: (String, String, String, String) -> Unit,
    onUpdateApiSource: (ApiSource) -> Unit,
    onDeleteApiSource: (String) -> Unit,
    onFetchModels: suspend (String, String) -> List<String>,
    onDismiss: () -> Unit
) {
    var panelSettings by remember { mutableStateOf(settings) }
    var isLoading by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<ApiSource?>(null) }

    LaunchedEffect(Unit) {
        isLoading = true
        val loaded = onLoadConfig()
        loaded?.let { panelSettings = it }
        isLoading = false
    }

    val apiEnabled = panelSettings?.apiEnabled == true
    val activeId = panelSettings?.apiActive ?: ""
    val sources = panelSettings?.apiSources ?: emptyList()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("模型设置", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭")
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            } else {
                LazyColumn {
                    item {
                        ListItem(
                            headlineContent = { Text("本地后端") },
                            supportingContent = { Text("使用本地 Claude Code 生成回复") },
                            trailingContent = {
                                if (!apiEnabled) {
                                    Icon(Icons.Default.Check, contentDescription = "当前", tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            modifier = Modifier.clickable { onSwitchModel("local") }
                        )
                        HorizontalDivider()
                    }
                    items(sources) { source ->
                        val isCurrent = apiEnabled && source.id == activeId
                        ListItem(
                            headlineContent = { Text(source.name) },
                            supportingContent = {
                                Column {
                                    Text("模型: ${source.model}", style = MaterialTheme.typography.bodySmall)
                                    if (!source.baseUrl.isNullOrBlank()) {
                                        Text(source.baseUrl, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            },
                            trailingContent = {
                                if (isCurrent) {
                                    Icon(Icons.Default.Check, contentDescription = "当前", tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            modifier = Modifier.combinedClickable(
                                onClick = { onSwitchModel(source.id) },
                                onLongClick = {
                                    editingSource = source
                                    showDialog = true
                                }
                            )
                        )
                        HorizontalDivider()
                    }
                    item {
                        ListItem(
                            headlineContent = { Text("添加外部 API") },
                            supportingContent = { Text("配置新的模型提供商") },
                            leadingContent = {
                                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            modifier = Modifier.clickable {
                                editingSource = null
                                showDialog = true
                            }
                        )
                        HorizontalDivider()
                    }
                    if (sources.isEmpty()) {
                        item {
                            Text(
                                "暂无外部 API 源，点击上方添加",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showDialog) {
        ApiSourceDialog(
            source = editingSource,
            onConfirm = { source ->
                if (editingSource == null) {
                    onAddApiSource(source.name, source.model, source.baseUrl ?: "", source.apiKey ?: "")
                } else {
                    onUpdateApiSource(source)
                }
                showDialog = false
                editingSource = null
            },
            onDelete = { id ->
                onDeleteApiSource(id)
                showDialog = false
                editingSource = null
            },
            onFetchModels = onFetchModels,
            onDismiss = {
                showDialog = false
                editingSource = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApiSourceDialog(
    source: ApiSource?,
    onConfirm: (ApiSource) -> Unit,
    onDelete: (String) -> Unit,
    onFetchModels: suspend (String, String) -> List<String>,
    onDismiss: () -> Unit
) {
    val isEditing = source != null
    var name by remember { mutableStateOf(source?.name ?: "") }
    var model by remember { mutableStateOf(source?.model ?: "") }
    var baseUrl by remember { mutableStateOf(source?.baseUrl ?: "") }
    var apiKey by remember { mutableStateOf(source?.apiKey ?: "") }
    var fetchedModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetching by remember { mutableStateOf(false) }
    var fetchError by remember { mutableStateOf<String?>(null) }
    var modelExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "编辑 API 源" else "添加外部 API") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = {
                        baseUrl = it
                        fetchError = null
                        fetchedModels = emptyList()
                    },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("如 https://api.openai.com/v1") }
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                isFetching = true
                                fetchError = null
                                fetchedModels = try {
                                    onFetchModels(baseUrl, apiKey)
                                } catch (e: Exception) {
                                    fetchError = e.message ?: "请求失败"
                                    emptyList()
                                }
                                isFetching = false
                                if (fetchedModels.isNotEmpty()) {
                                    modelExpanded = true
                                }
                            }
                        },
                        enabled = baseUrl.isNotBlank() && !isFetching
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("获取模型列表")
                        }
                    }
                    when {
                        isFetching -> {}
                        fetchError != null -> Text(
                            "失败",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        fetchedModels.isNotEmpty() -> Text(
                            "${fetchedModels.size} 个模型",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        else -> Text(
                            "未获取",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                fetchError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = modelExpanded,
                    onExpandedChange = { modelExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = model,
                        onValueChange = {
                            model = it
                            modelExpanded = false
                        },
                        label = { Text("模型 ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelExpanded)
                        }
                    )
                    ExposedDropdownMenu(
                        expanded = modelExpanded,
                        onDismissRequest = { modelExpanded = false }
                    ) {
                        fetchedModels.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m) },
                                onClick = {
                                    model = m
                                    modelExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val id = source?.id ?: ("api_" + System.currentTimeMillis())
                    onConfirm(
                        ApiSource(
                            id = id,
                            name = name,
                            model = model,
                            baseUrl = baseUrl,
                            apiKey = apiKey
                        )
                    )
                },
                enabled = name.isNotBlank() && model.isNotBlank()
            ) {
                Text(if (isEditing) "保存" else "添加")
            }
        },
        dismissButton = {
            Row {
                if (isEditing) {
                    TextButton(
                        onClick = { onDelete(source!!.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("删除")
                    }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}
