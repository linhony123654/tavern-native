package com.tavern.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tavern.data.model.*
import com.tavern.ui.theme.LocalTavernColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    onNavigateBack: () -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadAll()
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("后台管理") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (uiState.isLoading && uiState.projectInfo == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                // Stats
                item {
                    StatsGrid(
                        serverInfo = uiState.serverInfo,
                        projectInfo = uiState.projectInfo,
                        authInfo = uiState.authInfo
                    )
                }

                // Recent conversations
                item {
                    RecentConversationsCard(
                        recentMessages = uiState.projectInfo?.recentMessages ?: emptyList()
                    )
                }

                // API Keys
                item {
                    ApiKeysCard(
                        keys = uiState.apiKeys,
                        onCreate = { name, role -> viewModel.createApiKey(name, role) },
                        onDelete = { viewModel.deleteApiKey(it) }
                    )
                }

                // Users
                item {
                    UsersCard(
                        users = uiState.users,
                        onDelete = { viewModel.deleteUser(it) }
                    )
                }

                // Query
                item {
                    QueryCard(
                        tables = uiState.tables,
                        result = uiState.queryResult,
                        onQuery = { db, type, table, limit, sql ->
                            viewModel.executeQuery(db, type, table, limit, sql)
                        }
                    )
                }
            }
        }
    }

    uiState.newKeyValue?.let { key ->
        AlertDialog(
            onDismissRequest = { viewModel.clearNewKey() },
            title = { Text("新 Key 已生成") },
            text = {
                val clipboardManager = LocalClipboardManager.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(key, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { clipboardManager.setText(AnnotatedString(key)) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "复制")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearNewKey() }) {
                    Text("确定")
                }
            }
        )
    }
}

@Composable
private fun StatsGrid(
    serverInfo: AdminServerInfo?,
    projectInfo: AdminProjectInfo?,
    authInfo: AdminAuthInfo?
) {
    val colors = LocalTavernColors.current
    Column {
        Text("统计概览", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = "消息总数",
                value = "${projectInfo?.totalMessages ?: "-"}",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "角色数",
                value = "${projectInfo?.characterCount ?: "-"}",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = "运行时间",
                value = serverInfo?.uptime ?: "-",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Key 数量",
                value = "${authInfo?.keyCount ?: "-"}",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RecentConversationsCard(recentMessages: List<Map<String, Any>>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("最近对话", style = MaterialTheme.typography.titleMedium)
            if (recentMessages.isEmpty()) {
                Text("暂无记录", modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                recentMessages.take(5).forEach { msg ->
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        val charName = msg["character"] as? String ?: "未知角色"
                        val content = msg["content"] as? String ?: ""
                        Text(charName, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            content.take(80) + if (content.length > 80) "..." else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun ApiKeysCard(
    keys: List<ApiKeyItem>,
    onCreate: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var keyName by remember { mutableStateOf("") }
    var keyRole by remember { mutableStateOf("user") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("API Keys", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = keyName,
                    onValueChange = { keyName = it },
                    placeholder = { Text("名称") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (keyName.isNotBlank()) {
                            onCreate(keyName, keyRole)
                            keyName = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "生成")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (keys.isEmpty()) {
                Text("暂无 Key", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                keys.forEach { key ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(key.name, style = MaterialTheme.typography.bodyMedium)
                            key.key?.let {
                                Text(
                                    it.take(12) + "...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onDelete(key.key ?: key.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersCard(
    users: List<UserInfo>,
    onDelete: (String) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("用户管理", style = MaterialTheme.typography.titleMedium)
            if (users.isEmpty()) {
                Text("暂无用户", modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                users.forEach { user ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.username, style = MaterialTheme.typography.bodyMedium)
                            user.dirSize?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            user.characterCount?.let {
                                Text("$it 个角色", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDelete(user.username) }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueryCard(
    tables: List<String>,
    result: AdminQueryResponse?,
    onQuery: (String?, String?, String?, Int, String?) -> Unit
) {
    var selectedTable by remember { mutableStateOf<String?>(null) }
    var customSql by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("20") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("SQLite 查询", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tables.isNotEmpty()) {
                    var expanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedTable ?: "选择表")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            tables.forEach { table ->
                                DropdownMenuItem(
                                    text = { Text(table) },
                                    onClick = {
                                        selectedTable = table
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it },
                    placeholder = { Text("条数") },
                    modifier = Modifier.width(80.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = customSql,
                onValueChange = { customSql = it },
                placeholder = { Text("自定义 SQL...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onQuery(null, null, selectedTable, limit.toIntOrNull() ?: 20, customSql.takeIf { it.isNotBlank() })
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("执行查询")
            }

            result?.let { res ->
                if (res.ok && res.rows != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("结果 (${res.rowCount ?: res.rows.size} 行)", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    res.rows.take(5).forEach { row ->
                        val line = row.joinToString(", ") { v -> v?.toString() ?: "null" }
                        Text(
                            line,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    if (res.rows.size > 5) {
                        Text("... 还有 ${res.rows.size - 5} 行", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Text(res.error ?: "查询失败", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}
