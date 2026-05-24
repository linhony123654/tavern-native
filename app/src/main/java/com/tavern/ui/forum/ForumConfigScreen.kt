package com.tavern.ui.forum

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tavern.data.model.ForumConfig
import com.tavern.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ForumConfigScreen(
    onNavigateBack: () -> Unit,
    viewModel: ForumViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val config = uiState.forumConfig

    var theme by remember { mutableStateOf(config?.theme ?: "综合讨论") }
    var prompt by remember { mutableStateOf(config?.prompt ?: "") }
    var model by remember { mutableStateOf(config?.model ?: "deepseek-chat") }
    var apiBaseUrl by remember { mutableStateOf(config?.apiBaseUrl ?: "") }
    var apiKey by remember { mutableStateOf(config?.apiKey ?: "") }
    var apiModel by remember { mutableStateOf(config?.apiModel ?: "") }
    var autoGenerate by remember { mutableStateOf(config?.autoGenerate ?: false) }
    var interval by remember { mutableStateOf((config?.generateInterval ?: 3600).toString()) }
    var fetchedModels by remember { mutableStateOf(listOf<String>()) }
    var isFetchingModels by remember { mutableStateOf(false) }

    // Module states
    var modulesEnabled by remember {
        mutableStateOf(
            config?.modulesEnabled?.toSet() ?: setOf("globalConstraint", "postTypes", "userPersonas")
        )
    }
    val moduleTexts = remember {
        mutableStateMapOf(
            "globalConstraint" to (config?.moduleGlobalConstraint ?: ""),
            "postTypes" to (config?.modulePostTypes ?: ""),
            "userPersonas" to (config?.moduleUserPersonas ?: ""),
            "interactionRules" to (config?.moduleInteractionRules ?: ""),
            "timelineEvents" to (config?.moduleTimelineEvents ?: ""),
            "communityVibe" to (config?.moduleCommunityVibe ?: "")
        )
    }
    var expandedModule by remember { mutableStateOf<String?>(null) }

    // Update local state when config loads
    LaunchedEffect(config) {
        config?.let {
            theme = it.theme
            prompt = it.prompt
            model = it.model
            apiBaseUrl = it.apiBaseUrl
            apiKey = it.apiKey
            apiModel = it.apiModel
            autoGenerate = it.autoGenerate
            interval = it.generateInterval.toString()
            modulesEnabled = it.modulesEnabled.toSet()
            moduleTexts["globalConstraint"] = it.moduleGlobalConstraint
            moduleTexts["postTypes"] = it.modulePostTypes
            moduleTexts["userPersonas"] = it.moduleUserPersonas
            moduleTexts["interactionRules"] = it.moduleInteractionRules
            moduleTexts["timelineEvents"] = it.moduleTimelineEvents
            moduleTexts["communityVibe"] = it.moduleCommunityVibe
            moduleTexts["autoReply"] = it.moduleAutoReply
            moduleTexts["outputSchema"] = it.moduleOutputSchema
        }
    }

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
                IconButton(onClick = onNavigateBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "返回", tint = LocalTavernColors.current.text, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = "论坛配置",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalTavernColors.current.text
                )
                TextButton(
                    onClick = {
                        viewModel.saveForumConfig(
                            ForumConfig(
                                theme = theme,
                                prompt = prompt,
                                model = model,
                                apiBaseUrl = apiBaseUrl,
                                apiKey = apiKey,
                                apiModel = apiModel,
                                autoGenerate = autoGenerate,
                                generateInterval = interval.toIntOrNull() ?: 3600,
                                modulesEnabled = modulesEnabled.toList(),
                                moduleGlobalConstraint = moduleTexts["globalConstraint"] ?: "",
                                modulePostTypes = moduleTexts["postTypes"] ?: "",
                                moduleUserPersonas = moduleTexts["userPersonas"] ?: "",
                                moduleInteractionRules = moduleTexts["interactionRules"] ?: "",
                                moduleTimelineEvents = moduleTexts["timelineEvents"] ?: "",
                                moduleCommunityVibe = moduleTexts["communityVibe"] ?: "",
                                moduleAutoReply = moduleTexts["autoReply"] ?: "",
                                moduleOutputSchema = moduleTexts["outputSchema"] ?: ""
                            )
                        )
                    },
                    enabled = !uiState.isLoadingConfig
                ) {
                    Text("保存", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = LocalTavernColors.current.accent)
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
                // Theme
                ConfigSection(title = "论坛主题") {
                    BasicTextField(
                        value = theme,
                        onValueChange = { theme = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(LocalTavernColors.current.card)
                            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text),
                        singleLine = true,
                        decorationBox = { innerTextField ->
                            if (theme.isEmpty()) {
                                Text("例如：足球、科技、美食...", fontSize = 15.sp, color = LocalTavernColors.current.textTertiary)
                            }
                            innerTextField()
                        }
                    )
                }

                // Prompt
                ConfigSection(title = "AI 提示词（基础）") {
                    BasicTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(LocalTavernColors.current.card)
                            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text, lineHeight = 22.sp),
                        decorationBox = { innerTextField ->
                            if (prompt.isEmpty()) {
                                Text(
                                    "输入提示词，控制 AI 生成帖子的风格和内容...",
                                    fontSize = 15.sp,
                                    color = LocalTavernColors.current.textTertiary,
                                    lineHeight = 22.sp
                                )
                            }
                            innerTextField()
                        }
                    )
                }

                // Custom API Config
                val scope = rememberCoroutineScope()
                ConfigSection(title = "自定义 API") {
                    // Base URL
                    BasicTextField(
                        value = apiBaseUrl,
                        onValueChange = { apiBaseUrl = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(LocalTavernColors.current.card)
                            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text),
                        singleLine = true,
                        decorationBox = { innerTextField ->
                            if (apiBaseUrl.isEmpty()) {
                                Text("https://api.deepseek.com/v1", fontSize = 15.sp, color = LocalTavernColors.current.textTertiary)
                            }
                            innerTextField()
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // API Key
                    BasicTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(LocalTavernColors.current.card)
                            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text),
                        singleLine = true,
                        decorationBox = { innerTextField ->
                            if (apiKey.isEmpty()) {
                                Text("sk-...", fontSize = 15.sp, color = LocalTavernColors.current.textTertiary)
                            }
                            innerTextField()
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Model selection
                    var expanded by remember { mutableStateOf(false) }
                    val allModels = if (fetchedModels.isEmpty()) {
                        listOf("deepseek-chat", "deepseek-reasoner", "gpt-4o", "gpt-3.5-turbo", "自定义...")
                    } else {
                        fetchedModels + "自定义..."
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        BasicTextField(
                            value = apiModel,
                            onValueChange = { apiModel = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(LocalTavernColors.current.card)
                                .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text),
                            singleLine = true,
                            decorationBox = { innerTextField ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (apiModel.isEmpty()) {
                                            Text("选择或输入模型...", fontSize = 15.sp, color = LocalTavernColors.current.textTertiary)
                                        }
                                        innerTextField()
                                    }
                                    IconButton(onClick = { expanded = true }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "展开", tint = LocalTavernColors.current.textSecondary, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        )
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            allModels.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m, fontSize = 14.sp, color = LocalTavernColors.current.text) },
                                    onClick = {
                                        if (m == "自定义...") {
                                            apiModel = ""
                                        } else {
                                            apiModel = m
                                        }
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (apiBaseUrl.isBlank()) {
                                    viewModel.showToast("请先填写 Base URL")
                                    return@Button
                                }
                                scope.launch {
                                    isFetchingModels = true
                                    try {
                                        val models = viewModel.fetchForumModels(apiBaseUrl, apiKey)
                                        fetchedModels = models
                                        if (models.isNotEmpty()) {
                                            viewModel.showToast("获取到 ${models.size} 个模型")
                                        } else {
                                            viewModel.showToast("未获取到模型，请检查地址和密钥")
                                        }
                                    } catch (e: Exception) {
                                        viewModel.showToast("获取失败: ${e.message}")
                                    } finally {
                                        isFetchingModels = false
                                    }
                                }
                            },
                            enabled = !isFetchingModels,
                            colors = ButtonDefaults.buttonColors(containerColor = LocalTavernColors.current.accent)
                        ) {
                            if (isFetchingModels) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("获取模型", fontSize = 13.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        val ok = viewModel.testForumApi(apiBaseUrl, apiKey, apiModel)
                                        if (ok) {
                                            viewModel.showToast("连接成功")
                                        } else {
                                            viewModel.showToast("连接失败，请检查配置")
                                        }
                                    } catch (e: Exception) {
                                        viewModel.showToast("测试失败: ${e.message}")
                                    }
                                }
                            },
                            enabled = apiBaseUrl.isNotBlank() && apiModel.isNotBlank()
                        ) {
                            Text("测试连接", fontSize = 13.sp)
                        }
                    }
                }

                // Auto generate switch
                ConfigSection(title = "自动生成") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("定时生成帖子", fontSize = 15.sp, color = LocalTavernColors.current.text)
                            Text("按设定间隔自动调用 AI 生成", fontSize = 12.sp, color = LocalTavernColors.current.textTertiary)
                        }
                        Switch(
                            checked = autoGenerate,
                            onCheckedChange = { autoGenerate = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = LocalTavernColors.current.accent
                            )
                        )
                    }
                    if (autoGenerate) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("间隔（秒）", fontSize = 14.sp, color = LocalTavernColors.current.textSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            BasicTextField(
                                value = interval,
                                onValueChange = { interval = it.filter { c -> c.isDigit() } },
                                modifier = Modifier
                                    .width(100.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LocalTavernColors.current.card)
                                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text),
                                singleLine = true
                            )
                        }
                    }
                }

                // Divider
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = LocalTavernColors.current.border)
                Spacer(modifier = Modifier.height(8.dp))

                // ===== AI Prompt Modules =====
                Text(
                    text = "AI 提示词模块",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalTavernColors.current.text
                )
                Text(
                    text = "选择启用的模块并在下方编辑提示词内容",
                    fontSize = 12.sp,
                    color = LocalTavernColors.current.textSecondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                ForumPromptDefaults.ALL_MODULES.forEach { (key, label) ->
                    val isEnabled = key in modulesEnabled
                    val isExpanded = expandedModule == key
                    val currentText = moduleTexts[key] ?: ""
                    val hasCustom = currentText.isNotBlank()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(LocalTavernColors.current.card)
                            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        modulesEnabled = if (checked) modulesEnabled + key else modulesEnabled - key
                                    },
                                    modifier = Modifier.size(32.dp),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = LocalTavernColors.current.accent
                                    )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(label, fontSize = 15.sp, color = LocalTavernColors.current.text, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (hasCustom) "已自定义" else "使用默认",
                                        fontSize = 11.sp,
                                        color = if (hasCustom) LocalTavernColors.current.accent else LocalTavernColors.current.textTertiary
                                    )
                                }
                            }
                            TextButton(onClick = { expandedModule = if (isExpanded) null else key }) {
                                Text(if (isExpanded) "收起" else "编辑", fontSize = 13.sp, color = LocalTavernColors.current.accent)
                            }
                        }

                        if (isExpanded) {
                            Spacer(modifier = Modifier.height(10.dp))
                            BasicTextField(
                                value = currentText,
                                onValueChange = { moduleTexts[key] = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 300.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LocalTavernColors.current.bg)
                                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 13.sp,
                                    color = LocalTavernColors.current.text,
                                    lineHeight = 20.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = {
                                        moduleTexts[key] = ForumPromptDefaults.getDefault(key)
                                    }
                                ) {
                                    Text("恢复默认", fontSize = 12.sp, color = LocalTavernColors.current.textSecondary)
                                }
                            }
                        }
                    }
                }

                // AI Generate Button
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LocalTavernColors.current.accent)
                        .clickable(enabled = !uiState.isGenerating) {
                            viewModel.generatePosts(count = 5)
                        }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isGenerating) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("🤖 立即生成 5 篇帖子", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                var showPromptDialog by remember { mutableStateOf(false) }
                TextButton(
                    onClick = { showPromptDialog = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("👁 查看本次注入的提示词", fontSize = 13.sp, color = LocalTavernColors.current.accent)
                }
                if (showPromptDialog) {
                    val fullPrompt = remember { viewModel.getFullPrompt(count = 5) }
                    AlertDialog(
                        onDismissRequest = { showPromptDialog = false },
                        containerColor = LocalTavernColors.current.card,
                        title = { Text("本次注入的提示词", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = LocalTavernColors.current.text) },
                        text = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 400.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(fullPrompt, fontSize = 12.sp, color = LocalTavernColors.current.text, lineHeight = 18.sp)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showPromptDialog = false }) {
                                Text("关闭", fontSize = 14.sp, color = LocalTavernColors.current.accent)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "当前已生成帖子数：${config?.postCount ?: 0}",
                    fontSize = 13.sp,
                    color = LocalTavernColors.current.textSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Toast
        uiState.toastMessage?.let { msg ->
            LaunchedEffect(msg) {
                delay(2000)
                viewModel.clearToast()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LocalTavernColors.current.card)
                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(text = msg, fontSize = 14.sp, color = LocalTavernColors.current.text)
            }
        }
    }
}

@Composable
private fun ConfigSection(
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
private fun ModelChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) LocalTavernColors.current.accent.copy(alpha = 0.12f) else LocalTavernColors.current.borderLight)
            .border(1.dp, if (selected) LocalTavernColors.current.accent else LocalTavernColors.current.border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = if (selected) LocalTavernColors.current.accent else LocalTavernColors.current.textSecondary,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}
