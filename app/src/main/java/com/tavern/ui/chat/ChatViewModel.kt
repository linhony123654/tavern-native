package com.tavern.ui.chat

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tavern.data.api.ApiClient
import com.tavern.data.api.TextFormat
import com.tavern.data.model.*
import com.tavern.ui.tables.TableManager
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class ChatUiState(
    val characterName: String = "",
    val character: CharacterInfo? = null,
    val messages: List<Message> = emptyList(),
    val state: GameState? = null,
    val settings: AppSettings? = null,
    val flowerPathHistory: List<FlowerPathEntry> = emptyList(),
    val memory: String? = null,
    val playerProfiles: List<PlayerProfile> = emptyList(),
    val apiModel: ApiModelInfo? = null,
    val loreContext: String? = null,
    val learn: String? = null,
    val preferences: String? = null,
    val contextStats: ContextStats? = null,
    val shouldArchive: Boolean = false,
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val isPolling: Boolean = true,
    val errorMessage: String? = null,
    val toastMessage: String? = null,
    val inputText: String = "",
    val selectedNpc: Npc? = null,
    val showStatusPanel: Boolean = false,
    val showInventoryPanel: Boolean = false,
    val showEventsPanel: Boolean = false,
    val showHooksPanel: Boolean = false,
    val showRelationsPanel: Boolean = false,
    val showLorePanel: Boolean = false,
    val showSettingsPanel: Boolean = false,
    val showHistoryPanel: Boolean = false,
    val showContextPanel: Boolean = false,
    val showStylePanel: Boolean = false,
    val showFormatPanel: Boolean = false,
    val showPlayerPanel: Boolean = false,
    val showCardEditor: Boolean = false,
    val showArchivePanel: Boolean = false,
    val showSearchPanel: Boolean = false,
    val showModelPanel: Boolean = false,
    val showFloorPanel: Boolean = false,
    val showTablesPanel: Boolean = false,
    val showMemoryPanel: Boolean = false,
    val showLearnPanel: Boolean = false,
    val showLoreActivePanel: Boolean = false,
    val loreFiles: List<String> = emptyList(),
    val archives: List<ArchiveItem> = emptyList(),
    val archiveDetail: com.tavern.data.model.ArchiveDetail? = null,
    val cardEditorData: CharacterCardData? = null,
    val cardEditorLoading: Boolean = false,
    val textFormat: TextFormat = TextFormat(),
    val sendAnimationActive: Boolean = false,
    val themeMode: String = "auto",
    val username: String = "",
    val lastSystemPrompt: String? = null,
    val showPromptViewer: Boolean = false,
    val ironRule: String? = null,
    val showIronRuleEditor: Boolean = false,
    val tableState: com.tavern.data.model.GameState? = null,
    val mergedState: com.tavern.data.model.GameState? = null
)

private fun mergeGameState(serverState: GameState?, tableState: GameState?): GameState? {
    if (serverState == null && tableState == null) return null
    if (serverState == null) return tableState
    if (tableState == null) return serverState
    return GameState(
        world = serverState.world ?: tableState.world,
        location = serverState.location ?: tableState.location,
        time = serverState.time ?: tableState.time,
        weather = serverState.weather ?: tableState.weather,
        env = serverState.env ?: tableState.env,
        npcs = serverState.npcs.ifEmpty { tableState.npcs },
        events = serverState.events.ifEmpty { tableState.events },
        inventory = serverState.inventory.ifEmpty { tableState.inventory },
        relations = serverState.relations.ifEmpty { tableState.relations },
        hooks = serverState.hooks.ifEmpty { tableState.hooks },
        intimacy = serverState.intimacy ?: tableState.intimacy
    )
}

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = ApiClient.getInstance(application)
    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null

    private fun hapticClick() {
        try {
            val vibrator = getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(20)
            }
        } catch (_: Exception) { }
    }

    init {
        startPolling()
        viewModelScope.launch {
            loadApiConfig()
            loadTextFormat()
            loadThemeMode()
            loadUsername()
            loadForumEnabled()
            loadTables()
            loadIronRule()
        }
        // 表格数据变化时更新 tableState，供状态面板使用
        viewModelScope.launch {
            TableManager.tableVersion.collect {
                val tableState = TableManager.toGameState()
                _uiState.update { s ->
                    val merged = mergeGameState(s.state, tableState)
                    s.copy(tableState = tableState, mergedState = merged)
                }
            }
        }
    }

    fun loadTextFormat() {
        viewModelScope.launch {
            try {
                val format = apiClient.getTextFormat()
                _uiState.update { it.copy(textFormat = format) }
            } catch (_: Exception) {}
        }
    }

    private suspend fun loadTables() {
        try {
            val api = apiClient.getApi()
            val charId = _uiState.value.characterName
            if (charId.isNotBlank()) {
                TableManager.loadFromServer(api, charId)
            }
        } catch (_: Exception) {}
    }

    fun refreshTables() {
        viewModelScope.launch { loadTables() }
    }

    fun saveTextFormat(format: TextFormat) {
        viewModelScope.launch {
            try {
                apiClient.saveTextFormat(format)
                _uiState.update { it.copy(textFormat = format) }
                showToast("格式已保存")
            } catch (_: Exception) {
                showToast("保存失败")
            }
        }
    }

    fun loadThemeMode() {
        viewModelScope.launch {
            try {
                val mode = apiClient.getThemeMode()
                _uiState.update { it.copy(themeMode = mode) }
            } catch (_: Exception) {}
        }
    }

    fun saveThemeMode(mode: String) {
        viewModelScope.launch {
            try {
                apiClient.saveThemeMode(mode)
                _uiState.update { it.copy(themeMode = mode) }
            } catch (_: Exception) {}
        }
    }

    fun loadUsername() {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val resp = api.getAuthMe()
                resp.body()?.user?.let { user ->
                    val forumRole = user.forumRole ?: "普通用户"
                    _uiState.update {
                        it.copy(
                            username = user.username,
                            settings = (it.settings ?: AppSettings()).copy(forumRole = forumRole)
                        )
                    }
                }
            } catch (_: Exception) {}
        }
    }

    fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val api = apiClient.getApi()
                    // /data 返回 playerProfiles/learn/preferences 等完整数据
                    val dataResponse = api.getData()
                    // /state?lore=auto 注入 lore_context 和 lore_files
                    val stateResponse = api.getState(lore = "auto")

                    if (dataResponse.isSuccessful) {
                        dataResponse.body()?.let { data ->
                            val oldCharName = _uiState.value.characterName
                            _uiState.update { current ->
                                val mergedSettings = data.settings?.let { newSettings ->
                                    val cs = current.settings ?: AppSettings()
                                    cs.copy(
                                        modelContextLimit = newSettings.modelContextLimit,
                                        webMode = newSettings.webMode,
                                        godView = newSettings.godView,
                                        theme = newSettings.theme,
                                        font = newSettings.font
                                    )
                                } ?: current.settings

                                // lore 数据优先从 /state?lore=auto 获取
                                val loreContext = stateResponse.body()?.lore_context
                                val loreFiles = stateResponse.body()?.lore_files ?: emptyList()

                                current.copy(
                                    characterName = data.character?.name ?: "",
                                    character = data.character,
                                    messages = if (current.isSending && current.messages.size > data.messages.size) current.messages else data.messages,
                                    state = data.state,
                                    mergedState = mergeGameState(data.state, current.tableState),
                                    settings = mergedSettings,
                                    flowerPathHistory = data.flowerPathHistory,
                                    memory = data.memory,
                                    playerProfiles = data.playerProfiles,
                                    apiModel = data.apiModel,
                                    loreContext = loreContext,
                                    loreFiles = loreFiles,
                                    learn = data._learn,
                                    preferences = data._preferences,
                                    contextStats = data._context_stats,
                                    shouldArchive = data._should_archive ?: false,
                                    isLoading = false
                                )
                            }
                            // 角色切换时重新加载表格
                            val newName = data.character?.name ?: ""
                            if (newName.isNotBlank() && newName != oldCharName) {
                                loadTables()
                            }
                        }
                    }
                } catch (_: Exception) { }
                delay(2000)
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
    }

    fun onInputChange(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun sendMessage() {
        val text = _uiState.value.inputText.trim()
        if (text.isEmpty()) return
        hapticClick()
        _uiState.update { it.copy(sendAnimationActive = true) }

        val settings = _uiState.value.settings
        val apiEnabled = settings?.apiEnabled == true
        val activeSource = settings?.apiSources?.find { it.id == settings.apiActive }

        if (apiEnabled && activeSource != null) {
            sendMessageViaApi(text, activeSource)
        } else {
            sendMessageLocal(text)
        }
    }

    fun clearSendAnimation() {
        _uiState.update { it.copy(sendAnimationActive = false) }
    }

    private fun sendMessageLocal(text: String) {
        viewModelScope.launch {
            val optimisticMessages = _uiState.value.messages.toMutableList()
            optimisticMessages.add(Message(role = "user", content = text))
            _uiState.update { it.copy(isSending = true, inputText = "", messages = optimisticMessages) }

            try {
                val api = apiClient.getApi()
                val response = api.sendMessage(SendMessageRequest(text))
                if (!response.isSuccessful || response.body()?.ok != true) {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            errorMessage = response.body()?.error ?: "发送失败"
                        )
                    }
                } else {
                    _uiState.update { it.copy(isSending = false) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSending = false, errorMessage = "发送失败: ${e.message}")
                }
            }
        }
    }

    private fun sendMessageViaApi(text: String, source: ApiSource) {
        val stream = _uiState.value.settings?.streamOutput == true
        viewModelScope.launch {
            val optimisticMessages = _uiState.value.messages.toMutableList()
            optimisticMessages.add(Message(role = "user", content = text))
            _uiState.update { it.copy(isSending = true, inputText = "", messages = optimisticMessages) }

            try {
                val systemPrompt = buildSystemPrompt()
                val openAiMessages = buildOpenAiMessages(systemPrompt, text)

                if (stream) {
                    // 流式输出：先添加空的 char 消息占位
                    val placeholderMessages = _uiState.value.messages.toMutableList()
                    placeholderMessages.add(Message(
                        role = "char",
                        content = "",
                        reasoning = "",
                        charName = _uiState.value.characterName
                    ))
                    _uiState.update { it.copy(messages = placeholderMessages) }

                    val contentBuilder = StringBuilder()
                    val reasoningBuilder = StringBuilder()
                    val lock = Object()

                    // 定期刷新 UI，避免 Compose 批量重组导致"一次性出现"
                    val uiRefreshJob = launch {
                        while (isActive) {
                            val (content, reasoning) = synchronized(lock) {
                                contentBuilder.toString() to reasoningBuilder.toString()
                            }
                            _uiState.update { current ->
                                val msgs = current.messages.toMutableList()
                                val last = msgs.lastOrNull()
                                if (last != null && last.role == "char") {
                                    msgs[msgs.size - 1] = last.copy(content = content, reasoning = reasoning)
                                }
                                current.copy(messages = msgs)
                            }
                            delay(50)
                        }
                    }

                    val (fullContent, fullReasoning, apiError) = callExternalApiStream(source, openAiMessages) { contentDelta, reasoningDelta ->
                        synchronized(lock) {
                            contentBuilder.append(contentDelta)
                            reasoningBuilder.append(reasoningDelta)
                        }
                    }

                    uiRefreshJob.cancel()

                    if (apiError != null) {
                        _uiState.update { it.copy(isSending = false, errorMessage = "API 流式调用失败: $apiError") }
                        return@launch
                    }

                    val rawContent = fullContent ?: ""
                    // Parse STATE block and update tables
                    parseStateBlock(rawContent)?.let { stateData ->
                        TableManager.applyStateData(stateData)
                        TableManager.scheduleSave(apiClient.getApi())
                    }
                    val displayContent = stripStateBlock(rawContent)
                    val finalMessages = _uiState.value.messages.toMutableList()
                    val last = finalMessages.lastOrNull()
                    if (last != null && last.role == "char") {
                        finalMessages[finalMessages.size - 1] = last.copy(content = displayContent)
                    }
                    _uiState.update { it.copy(messages = finalMessages) }

                    val (turnOk, turnErr) = postTurn(text, displayContent, fullReasoning)
                    _uiState.update { it.copy(isSending = false) }
                    if (turnOk) {
                        showToast("回复完成")
                    } else {
                        _uiState.update { it.copy(errorMessage = "消息保存失败: ${turnErr ?: "请检查网络"}") }
                    }
                } else {
                    // 非流式输出
                    val (result, apiError) = callExternalApi(source, openAiMessages)
                    if (result == null) {
                        _uiState.update { it.copy(isSending = false, errorMessage = "API 调用失败: ${apiError ?: "未知错误"}") }
                        return@launch
                    }

                    val rawContent = result.content ?: ""
                    val reasoning = result.reasoning
                    // Parse STATE block and update tables
                    parseStateBlock(rawContent)?.let { stateData ->
                        TableManager.applyStateData(stateData)
                        TableManager.scheduleSave(apiClient.getApi())
                    }
                    val displayContent = stripStateBlock(rawContent)

                    val finalMessages = _uiState.value.messages.toMutableList()
                    finalMessages.add(Message(
                        role = "char",
                        content = displayContent,
                        reasoning = reasoning,
                        charName = _uiState.value.characterName
                    ))
                    _uiState.update { it.copy(messages = finalMessages) }

                    val (turnOk, turnErr) = postTurn(text, displayContent, reasoning)
                    _uiState.update { it.copy(isSending = false) }
                    if (turnOk) {
                        showToast("回复完成")
                    } else {
                        _uiState.update { it.copy(errorMessage = "消息保存失败: ${turnErr ?: "请检查网络"}") }
                    }
                }
            } catch (e: Throwable) {
                _uiState.update { it.copy(isSending = false, errorMessage = "API 出错: ${e.message}") }
            }
        }
    }

    private fun buildSystemPrompt(): String {
        val parts = mutableListOf<String>()
        val s = _uiState.value

        // 全局铁律（优先级最高）
        s.ironRule?.let { if (it.isNotBlank()) parts.add("【全局铁律 / IRON RULE】\n$it") }

        // 记忆表格 + 输出格式要求（优先级第二）
        val tableMd = TableManager.toMarkdown()
        parts.add("【记忆表格 / TABLES】\n${tableMd.ifBlank { "（暂无数据，请在 <STATE> 块中输出表格初始数据）" }}")

        val stateFormat = TableManager.toStateFormatString()
        parts.add(
            "【输出格式要求】\n" +
            "每次回复后，在正文末尾输出状态更新块，格式如下：\n" +
            "<STATE>\n" +
            stateFormat + "\n" +
            "</STATE>\n" +
            "要求：1. 以上列出的每个表格都必须输出完整数据；2. 只修改发生变化的字段时，也要输出其他未变化字段的当前值（完整替换）；3. 不要输出任何说明文字，只输出 JSON；4. 如果某个表格在本轮没有变化，仍然输出该表格的当前完整数据；5. small_summary 表每轮必须输出 1 条简短总结（1-2句话概括本轮回复要点）。"
        )

        // 防御性读取：Gson 可能把非空字段反序列化为 null
        val desc = try { s.character?.desc } catch (_: Exception) { null }
        desc?.let { if (it.isNotBlank()) parts.add(it) }
        if (s.characterName.isNotBlank()) parts.add("角色名称：${s.characterName}")

        val activeProfile = s.playerProfiles.find { it.active }
        if (activeProfile != null) {
            val raw = activeProfile.raw
            if (!raw.isNullOrBlank()) {
                parts.add(raw)
            } else {
                parts.add("【玩家身份 / PLAYER】\n名称：${activeProfile.name}")
            }
        }

        s.memory?.let { if (it.isNotBlank()) parts.add("【长期记忆 / MEMORY】\n$it") }
        s.loreContext?.let { if (it.isNotBlank()) parts.add("【背景知识 / LORE】\n$it") }
        s.learn?.let { if (it.isNotBlank()) parts.add("【替换库 / LEARN】\n$it") }
        s.preferences?.let { if (it.isNotBlank()) parts.add("【玩家偏好 / PREFERENCES】\n$it") }
        val result = parts.joinToString("\n\n")
        _uiState.update { it.copy(lastSystemPrompt = result) }
        return result
    }

    private fun buildOpenAiMessages(systemPrompt: String, userMsg: String): List<Map<String, String>> {
        val messages = mutableListOf<Map<String, String>>()
        if (systemPrompt.isNotBlank()) {
            messages.add(mapOf("role" to "system", "content" to systemPrompt))
        }
        val contextLimit = 50
        val recent = _uiState.value.messages.let { if (it.size > contextLimit) it.takeLast(contextLimit) else it }
        recent.forEach { msg ->
            // 防御性读取：Gson 可能把非空字段反序列化为 null
            val role = try { msg.role } catch (_: Exception) { return@forEach }
            val content = try { msg.content } catch (_: Exception) { return@forEach }
            if (role.isNullOrBlank() || content == null) return@forEach
            when (role) {
                "user" -> messages.add(mapOf("role" to "user", "content" to content))
                "char" -> messages.add(mapOf("role" to "assistant", "content" to content))
            }
        }
        messages.add(mapOf("role" to "user", "content" to userMsg))
        return messages
    }

    private suspend fun callExternalApi(source: ApiSource, messages: List<Map<String, String>>): Pair<ChatCompletionMessage?, String?> {
        return withContext(Dispatchers.IO) {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val url = (source.baseUrl ?: "").trimEnd('/') + "/chat/completions"
                val bodyMap = mapOf(
                    "model" to (source.model ?: "gpt-3.5-turbo"),
                    "messages" to messages,
                    "stream" to false,
                    "temperature" to 0.85,
                    "max_tokens" to 4096
                )
                val gson = Gson()
                val jsonBody = gson.toJson(bodyMap)
                val request = Request.Builder()
                    .url(url)
                    .post(jsonBody.toRequestBody("application/json".toMediaType()))
                    .apply {
                        if (!source.apiKey.isNullOrBlank()) {
                            header("Authorization", "Bearer ${source.apiKey}")
                        }
                    }
                    .header("Content-Type", "application/json")
                    .build()
                val response = client.newCall(request).execute()
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()?.take(300) ?: ""
                    return@withContext null to "HTTP ${response.code}: $errBody"
                }
                val responseBody = response.body?.string() ?: return@withContext null to "Empty response body"
                val chatResp = gson.fromJson(responseBody, ChatCompletionResponse::class.java)
                val msg = chatResp?.choices?.firstOrNull()?.message
                if (msg == null) return@withContext null to "Invalid API response: no message"
                msg to null
            } catch (e: Throwable) {
                null to e.message
            }
        }
    }

    private suspend fun callExternalApiStream(
        source: ApiSource,
        messages: List<Map<String, String>>,
        onChunk: (contentDelta: String, reasoningDelta: String) -> Unit
    ): Triple<String?, String?, String?> {
        return withContext(Dispatchers.IO) {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val url = (source.baseUrl ?: "").trimEnd('/') + "/chat/completions"
                val bodyMap = mapOf(
                    "model" to (source.model ?: "gpt-3.5-turbo"),
                    "messages" to messages,
                    "stream" to true,
                    "temperature" to 0.85,
                    "max_tokens" to 4096
                )
                val gson = Gson()
                val jsonBody = gson.toJson(bodyMap)
                val request = Request.Builder()
                    .url(url)
                    .post(jsonBody.toRequestBody("application/json".toMediaType()))
                    .apply {
                        if (!source.apiKey.isNullOrBlank()) {
                            header("Authorization", "Bearer ${source.apiKey}")
                        }
                    }
                    .header("Content-Type", "application/json")
                    .header("Accept", "text/event-stream")
                    .build()
                val response = client.newCall(request).execute()
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()?.take(300) ?: ""
                    return@withContext Triple(null, null, "HTTP ${response.code}: $errBody")
                }
                val sourceStream = response.body?.source() ?: return@withContext Triple(null, null, "Empty response body")
                var fullContent = ""
                var fullReasoning = ""
                while (true) {
                    val line = sourceStream.readUtf8Line() ?: break
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("data:")) continue
                    val jsonStr = trimmed.removePrefix("data:").trim()
                    if (jsonStr == "[DONE]") continue
                    try {
                        val chunk = gson.fromJson(jsonStr, ChatCompletionChunk::class.java)
                        val delta = chunk?.choices?.firstOrNull()?.delta
                        val contentDelta = delta?.content ?: ""
                        val reasoningDelta = delta?.reasoning ?: ""
                        if (contentDelta.isNotEmpty() || reasoningDelta.isNotEmpty()) {
                            fullContent += contentDelta
                            fullReasoning += reasoningDelta
                            onChunk(contentDelta, reasoningDelta)
                        }
                    } catch (_: Throwable) { }
                }
                Triple(fullContent, fullReasoning, null)
            } catch (e: Throwable) {
                Triple(null, null, e.message)
            }
        }
    }

    private fun parseStateBlock(text: String): Map<String, Any>? {
        val match = Regex("<STATE>\\s*([\\s\\S]*?)\\s*</STATE>", RegexOption.IGNORE_CASE).find(text)
        return match?.groupValues?.get(1)?.trim()?.let { raw ->
            try {
                @Suppress("UNCHECKED_CAST")
                Gson().fromJson(raw, Map::class.java) as? Map<String, Any>
            } catch (_: Exception) { null }
        }
    }

    private fun stripStateBlock(text: String): String {
        return Regex("<STATE>\\s*[\\s\\S]*?\\s*</STATE>", RegexOption.IGNORE_CASE).replace(text, "").trim()
    }

    private suspend fun postTurn(userMsg: String, charContent: String, reasoning: String?): Pair<Boolean, String?> {
        return try {
            val api = apiClient.getApi()
            val time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            val userMsgObj = TurnMessage(content = userMsg, time = time)
            val charMsgObj = TurnMessage(
                content = charContent,
                time = time,
                charName = _uiState.value.characterName,
                reasoning = reasoning
            )
            val response = api.postTurn(TurnRequest(
                user_msg = userMsgObj,
                char_msg = charMsgObj
            ))
            if (!response.isSuccessful) {
                val err = response.errorBody()?.string()?.take(300) ?: ""
                return false to "HTTP ${response.code()}: $err"
            }
            val body = response.body()
            if (body?.ok != true) {
                return false to (body?.error ?: "后端返回 ok=false")
            }
            true to null
        } catch (e: Throwable) {
            false to e.message
        }
    }

    fun newChat() {
        hapticClick()
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.newChat(NewChatRequest())
                if (response.isSuccessful && response.body()?.ok == true) {
                    TableManager.clear()
                    _uiState.update { it.copy(tableState = null, mergedState = mergeGameState(it.state, null)) }
                    showToast("新对话已创建")
                }
            } catch (_: Exception) { }
        }
    }

    fun deleteCurrentChat() {
        hapticClick()
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.deleteChat()
                if (response.isSuccessful && response.body()?.ok == true) {
                    TableManager.clear()
                    _uiState.update { it.copy(tableState = null, mergedState = mergeGameState(it.state, null)) }
                    showToast("聊天记录已删除")
                }
            } catch (_: Exception) { }
        }
    }

    fun clearAllHistory() {
        hapticClick()
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val archivesToDelete = _uiState.value.archives

                val deleteResponse = api.deleteChat()
                if (deleteResponse.isSuccessful && deleteResponse.body()?.ok == true) {
                    TableManager.clear()
                    _uiState.update { it.copy(tableState = null, mergedState = mergeGameState(it.state, null)) }
                }

                archivesToDelete.forEach { archive ->
                    try {
                        api.deleteArchive(DeleteArchiveRequest(archive.id))
                    } catch (_: Exception) { }
                }

                loadArchives()
                showToast("已全部清空")
            } catch (_: Exception) { }
        }
    }

    fun triggerArchive() {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.triggerArchive()
            } catch (_: Exception) { }
        }
    }

    fun loadArchives() {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.listArchives()
                if (response.isSuccessful) {
                    _uiState.update { it.copy(archives = response.body()?.archives ?: emptyList()) }
                }
            } catch (_: Exception) { }
        }
    }

    fun restoreArchive(id: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.restoreArchive(RestoreArchiveRequest(id))
                if (response.isSuccessful && response.body()?.ok == true) {
                    loadTables()
                    loadArchives()
                    showToast("已恢复对话")
                }
            } catch (_: Exception) { }
        }
    }

    fun loadArchiveDetail(id: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.getArchive(id)
                if (response.isSuccessful) {
                    _uiState.update { it.copy(archiveDetail = response.body()?.data) }
                }
            } catch (_: Exception) { }
        }
    }

    fun clearArchiveDetail() {
        _uiState.update { it.copy(archiveDetail = null) }
    }

    fun deleteArchive(id: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.deleteArchive(DeleteArchiveRequest(id))
                if (response.isSuccessful && response.body()?.ok == true) {
                    loadArchives()
                }
            } catch (_: Exception) { }
        }
    }

    fun deleteMessage(index: Int) {
        hapticClick()
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.deleteMessage(DeleteMessageRequest(index))
            } catch (_: Exception) { }
        }
    }

    fun regenerateLast() {
        hapticClick()
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.regenerateLast(RegenerateLastRequest())
            } catch (_: Exception) { }
        }
    }

    fun switchPlayer(id: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.switchPlayer(SwitchPlayerRequest(id))
            } catch (_: Exception) { }
        }
    }

    fun newPlayer(name: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val raw = "# 玩家身份：$name\n\n## 基本信息\n- 名称：$name\n- 身份/职业：\n- 年龄/外貌：\n\n## 性格与气质\n\n## 背景\n\n## 与当前角色的关系\n"
                api.newPlayer(NewPlayerRequest(name, raw))
            } catch (_: Exception) { }
        }
    }

    fun updatePlayerName(id: String, name: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val raw = "# 玩家身份：$name\n\n## 基本信息\n- 名称：$name\n"
                api.updatePlayer(UpdatePlayerRequest(id, raw))
            } catch (_: Exception) { }
        }
    }

    fun deletePlayer(id: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.deletePlayer(DeletePlayerRequest(id))
            } catch (_: Exception) { }
        }
    }

    fun setShowLearnPanel(show: Boolean) {
        _uiState.update { it.copy(showLearnPanel = show) }
    }

    fun setShowLoreActivePanel(show: Boolean) {
        _uiState.update { it.copy(showLoreActivePanel = show) }
    }

    fun setShowStatusPanel(show: Boolean) {
        _uiState.update { it.copy(showStatusPanel = show) }
    }

    fun setShowInventoryPanel(show: Boolean) {
        _uiState.update { it.copy(showInventoryPanel = show) }
    }

    fun setShowEventsPanel(show: Boolean) {
        _uiState.update { it.copy(showEventsPanel = show) }
    }

    fun setShowHooksPanel(show: Boolean) {
        _uiState.update { it.copy(showHooksPanel = show) }
    }

    fun setShowRelationsPanel(show: Boolean) {
        _uiState.update { it.copy(showRelationsPanel = show) }
    }

    fun setShowLorePanel(show: Boolean) {
        _uiState.update { it.copy(showLorePanel = show) }
    }

    fun setShowSettingsPanel(show: Boolean) {
        _uiState.update { it.copy(showSettingsPanel = show) }
        if (show) loadApiConfig()
    }

    fun toggleApi() {
        val settings = _uiState.value.settings ?: return
        val apiEnabled = settings.apiEnabled == true
        if (apiEnabled) {
            switchModel("local")
        } else {
            val firstSource = settings.apiSources.firstOrNull()
            if (firstSource != null) {
                switchModel(firstSource.id)
            } else {
                _uiState.update { it.copy(errorMessage = "没有配置外部 API 源，请先添加") }
            }
        }
    }

    fun loadForumEnabled() {
        viewModelScope.launch {
            try {
                val enabled = apiClient.getForumEnabled()
                _uiState.update { current ->
                    val s = current.settings ?: AppSettings()
                    current.copy(settings = s.copy(forumEnabled = enabled))
                }
            } catch (_: Exception) {}
        }
    }

    fun toggleForumEnabled() {
        viewModelScope.launch {
            try {
                val current = _uiState.value.settings ?: AppSettings()
                val newValue = current.forumEnabled != true
                apiClient.saveForumEnabled(newValue)
                _uiState.update { it.copy(settings = current.copy(forumEnabled = newValue)) }
                showToast(if (newValue) "已开启论坛" else "已关闭论坛")
            } catch (_: Exception) {
                showToast("切换失败")
            }
        }
    }

    fun toggleStreamOutput() {
        viewModelScope.launch {
            val settings = _uiState.value.settings ?: return@launch
            val newValue = settings.streamOutput != true
            try {
                val api = apiClient.getApi()
                val configResponse = api.getApiConfig()
                if (!configResponse.isSuccessful || configResponse.body()?.ok != true) {
                    _uiState.update { it.copy(errorMessage = "读取配置失败") }
                    return@launch
                }
                val config = configResponse.body()?.config ?: emptyMap()
                val mutableConfig = config.toMutableMap()
                mutableConfig["streamOutput"] = newValue
                val saveResponse = api.updateApiConfig(UpdateConfigRequest(mutableConfig))
                if (saveResponse.isSuccessful && saveResponse.body()?.ok == true) {
                    loadApiConfig()
                    showToast(if (newValue) "已开启流式输出" else "已关闭流式输出")
                } else {
                    _uiState.update { it.copy(errorMessage = "保存配置失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "切换出错: ${e.message}") }
            }
        }
    }

    fun toggleFilterTags() {
        viewModelScope.launch {
            val settings = _uiState.value.settings ?: return@launch
            val newValue = settings.filterTags != true
            try {
                val api = apiClient.getApi()
                val configResponse = api.getApiConfig()
                if (!configResponse.isSuccessful || configResponse.body()?.ok != true) {
                    _uiState.update { it.copy(errorMessage = "读取配置失败") }
                    return@launch
                }
                val config = configResponse.body()?.config ?: emptyMap()
                val mutableConfig = config.toMutableMap()
                mutableConfig["filterTags"] = newValue
                val saveResponse = api.updateApiConfig(UpdateConfigRequest(mutableConfig))
                if (saveResponse.isSuccessful && saveResponse.body()?.ok == true) {
                    loadApiConfig()
                    showToast(if (newValue) "已开启标签过滤" else "已关闭标签过滤")
                } else {
                    _uiState.update { it.copy(errorMessage = "保存配置失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "切换出错: ${e.message}") }
            }
        }
    }

    fun setForumRole(role: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val configResponse = api.getApiConfig()
                if (!configResponse.isSuccessful || configResponse.body()?.ok != true) {
                    _uiState.update { it.copy(errorMessage = "读取配置失败") }
                    return@launch
                }
                val config = configResponse.body()?.config ?: emptyMap()
                val mutableConfig = config.toMutableMap()
                mutableConfig["forumRole"] = role
                val saveResponse = api.updateApiConfig(UpdateConfigRequest(mutableConfig))
                if (saveResponse.isSuccessful && saveResponse.body()?.ok == true) {
                    apiClient.saveForumRole(role)
                    loadApiConfig()
                    showToast("论坛角色已更新: $role")
                } else {
                    _uiState.update { it.copy(errorMessage = "保存角色失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "设置角色出错: ${e.message}") }
            }
        }
    }

    fun setShowHistoryPanel(show: Boolean) {
        _uiState.update { it.copy(showHistoryPanel = show) }
        if (show) loadArchives()
    }

    fun setShowContextPanel(show: Boolean) {
        _uiState.update { it.copy(showContextPanel = show) }
    }

    fun setShowStylePanel(show: Boolean) {
        _uiState.update { it.copy(showStylePanel = show) }
    }

    fun setShowFormatPanel(show: Boolean) {
        _uiState.update { it.copy(showFormatPanel = show) }
    }

    fun setShowPlayerPanel(show: Boolean) {
        _uiState.update { it.copy(showPlayerPanel = show) }
    }

    fun setShowArchivePanel(show: Boolean) {
        _uiState.update { it.copy(showArchivePanel = show) }
    }

    fun setShowSearchPanel(show: Boolean) {
        _uiState.update { it.copy(showSearchPanel = show) }
    }

    fun setShowModelPanel(show: Boolean) {
        _uiState.update { it.copy(showModelPanel = show) }
    }

    fun setShowFloorPanel(show: Boolean) {
        _uiState.update { it.copy(showFloorPanel = show) }
    }

    fun setShowTablesPanel(show: Boolean) {
        _uiState.update { it.copy(showTablesPanel = show) }
    }

    fun setShowPromptViewer(show: Boolean) {
        _uiState.update { it.copy(showPromptViewer = show) }
    }

    fun setShowMemoryPanel(show: Boolean) {
        _uiState.update { it.copy(showMemoryPanel = show) }
    }

    fun setShowCardEditor(show: Boolean) {
        _uiState.update { it.copy(showCardEditor = show) }
        if (show) loadCardEditor()
    }

    fun loadCardEditor() {
        viewModelScope.launch {
            _uiState.update { it.copy(cardEditorLoading = true) }
            try {
                val api = apiClient.getApi()
                val response = api.getCharacterCard()
                if (response.isSuccessful) {
                    _uiState.update { it.copy(cardEditorData = response.body()?.card, cardEditorLoading = false) }
                } else {
                    _uiState.update { it.copy(cardEditorLoading = false, errorMessage = "读取角色卡失败") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(cardEditorLoading = false, errorMessage = "读取角色卡失败") }
            }
        }
    }

    fun saveCardEditor(card: CharacterCardData) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.updateCharacterCard(UpdateCharacterCardRequest(
                    id = _uiState.value.characterName,
                    name = card.name,
                    description = card.description,
                    personality = card.personality,
                    scenario = card.scenario,
                    first_mes = card.first_mes,
                    mes_example = card.mes_example,
                    creator_notes = card.creator_notes
                ))
                if (response.isSuccessful && response.body()?.ok == true) {
                    _uiState.update { it.copy(showCardEditor = false, cardEditorData = null) }
                } else {
                    _uiState.update { it.copy(errorMessage = "保存失败: ${response.body()?.error}") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(errorMessage = "保存失败") }
            }
        }
    }

    private fun parseApiConfig(config: Map<String, Any>?): AppSettings? {
        if (config == null) return null
        val apiEnabled = config["apiEnabled"] as? Boolean ?: false
        val apiActive = config["apiActive"] as? String ?: ""
        val streamOutput = config["streamOutput"] as? Boolean ?: false
        val forumRole = config["forumRole"] as? String ?: "普通用户"
        val filterTags = config["filterTags"] as? Boolean ?: false
        val apiSourcesRaw = config["apiSources"] as? List<*> ?: emptyList<Any>()
        val apiSources = apiSourcesRaw.mapNotNull { raw ->
            val map = raw as? Map<*, *> ?: return@mapNotNull null
            ApiSource(
                id = map["id"] as? String ?: "",
                name = map["name"] as? String ?: "",
                model = map["model"] as? String ?: "",
                apiKey = map["apiKey"] as? String,
                baseUrl = map["baseUrl"] as? String
            )
        }
        val current = _uiState.value.settings ?: AppSettings()
        return current.copy(apiEnabled = apiEnabled, apiActive = apiActive, apiSources = apiSources, streamOutput = streamOutput, forumRole = forumRole, filterTags = filterTags)
    }

    fun loadApiConfig(): AppSettings? {
        return runBlocking {
            try {
                val api = apiClient.getApi()
                val response = api.getApiConfig()
                if (response.isSuccessful && response.body()?.ok == true) {
                    parseApiConfig(response.body()?.config)?.also { s ->
                        _uiState.update { it.copy(settings = s) }
                    }
                } else null
            } catch (_: Exception) { null }
        }
    }

    fun loadIronRule() {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.getApiConfig()
                if (response.isSuccessful && response.body()?.ok == true) {
                    val config = response.body()?.config ?: emptyMap()
                    val rule = config["tavern_global_iron_rule"] as? String ?: ""
                    _uiState.update { it.copy(ironRule = rule) }
                }
            } catch (_: Exception) {}
        }
    }

    fun saveIronRule(text: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val configResponse = api.getApiConfig()
                if (!configResponse.isSuccessful || configResponse.body()?.ok != true) {
                    _uiState.update { it.copy(errorMessage = "读取配置失败") }
                    return@launch
                }
                val config = configResponse.body()?.config ?: emptyMap()
                val mutableConfig = config.toMutableMap()
                mutableConfig["tavern_global_iron_rule"] = text
                val saveResponse = api.updateApiConfig(UpdateConfigRequest(mutableConfig))
                if (saveResponse.isSuccessful && saveResponse.body()?.ok == true) {
                    _uiState.update { it.copy(ironRule = text, showIronRuleEditor = false) }
                    showToast("全局铁律已保存")
                } else {
                    _uiState.update { it.copy(errorMessage = "保存失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "保存出错: ${e.message}") }
            }
        }
    }

    fun setShowIronRuleEditor(show: Boolean) {
        _uiState.update { it.copy(showIronRuleEditor = show) }
    }

    fun switchModel(sourceId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val api = apiClient.getApi()
                val configResponse = api.getApiConfig()
                if (!configResponse.isSuccessful || configResponse.body()?.ok != true) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "读取配置失败") }
                    return@launch
                }
                val config = configResponse.body()?.config ?: emptyMap()
                val mutableConfig = config.toMutableMap()
                if (sourceId == "local") {
                    mutableConfig["apiEnabled"] = false
                } else {
                    mutableConfig["apiEnabled"] = true
                    mutableConfig["apiActive"] = sourceId
                }
                val saveResponse = api.updateApiConfig(UpdateConfigRequest(mutableConfig))
                if (saveResponse.isSuccessful && saveResponse.body()?.ok == true) {
                    loadApiConfig()
                    val dataResponse = api.getData()
                    if (dataResponse.isSuccessful) {
                        dataResponse.body()?.let { data ->
                            _uiState.update { current ->
                                current.copy(apiModel = data.apiModel, isLoading = false)
                            }
                        }
                    }
                    showToast("已切换模型")
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "切换模型失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "切换出错: ${e.message}") }
            }
        }
    }

    fun addApiSource(name: String, model: String, baseUrl: String, apiKey: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val api = apiClient.getApi()
                val configResponse = api.getApiConfig()
                if (!configResponse.isSuccessful || configResponse.body()?.ok != true) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "读取配置失败") }
                    return@launch
                }
                val config = configResponse.body()?.config ?: emptyMap()
                val mutableConfig = config.toMutableMap()
                val sourcesRaw = mutableConfig["apiSources"] as? List<Map<String, Any>> ?: emptyList()
                val sources = sourcesRaw.toMutableList()
                val newId = "api_" + System.currentTimeMillis()
                sources.add(mapOf(
                    "id" to newId,
                    "name" to name,
                    "model" to model,
                    "baseUrl" to baseUrl,
                    "apiKey" to apiKey
                ))
                mutableConfig["apiSources"] = sources
                mutableConfig["apiEnabled"] = true
                mutableConfig["apiActive"] = newId
                val saveResponse = api.updateApiConfig(UpdateConfigRequest(mutableConfig))
                if (saveResponse.isSuccessful && saveResponse.body()?.ok == true) {
                    loadApiConfig()
                    _uiState.update { it.copy(isLoading = false) }
                    showToast("已添加并切换")
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "添加失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "添加出错: ${e.message}") }
            }
        }
    }

    fun updateApiSource(source: ApiSource) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val api = apiClient.getApi()
                val configResponse = api.getApiConfig()
                if (!configResponse.isSuccessful || configResponse.body()?.ok != true) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "读取配置失败") }
                    return@launch
                }
                val config = configResponse.body()?.config ?: emptyMap()
                val mutableConfig = config.toMutableMap()
                val sourcesRaw = mutableConfig["apiSources"] as? List<Map<String, Any>> ?: emptyList()
                val sources = sourcesRaw.map { raw ->
                    val id = raw["id"] as? String ?: ""
                    if (id == source.id) {
                        mapOf(
                            "id" to source.id,
                            "name" to source.name,
                            "model" to source.model,
                            "baseUrl" to source.baseUrl,
                            "apiKey" to source.apiKey
                        )
                    } else raw
                }
                mutableConfig["apiSources"] = sources
                val saveResponse = api.updateApiConfig(UpdateConfigRequest(mutableConfig))
                if (saveResponse.isSuccessful && saveResponse.body()?.ok == true) {
                    loadApiConfig()
                    _uiState.update { it.copy(isLoading = false) }
                    showToast("已保存")
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "保存失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "保存出错: ${e.message}") }
            }
        }
    }

    fun deleteApiSource(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val api = apiClient.getApi()
                val configResponse = api.getApiConfig()
                if (!configResponse.isSuccessful || configResponse.body()?.ok != true) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "读取配置失败") }
                    return@launch
                }
                val config = configResponse.body()?.config ?: emptyMap()
                val mutableConfig = config.toMutableMap()
                val sourcesRaw = mutableConfig["apiSources"] as? List<Map<String, Any>> ?: emptyList()
                val sources = sourcesRaw.filter { (it["id"] as? String) != id }
                mutableConfig["apiSources"] = sources
                val currentActive = mutableConfig["apiActive"] as? String
                if (currentActive == id) {
                    mutableConfig["apiActive"] = ""
                    mutableConfig["apiEnabled"] = false
                }
                val saveResponse = api.updateApiConfig(UpdateConfigRequest(mutableConfig))
                if (saveResponse.isSuccessful && saveResponse.body()?.ok == true) {
                    loadApiConfig()
                    _uiState.update { it.copy(isLoading = false) }
                    showToast("已删除")
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "删除失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "删除出错: ${e.message}") }
            }
        }
    }

    suspend fun fetchModelsFromUpstream(baseUrl: String, apiKey: String): List<String> =
        withContext(kotlinx.coroutines.Dispatchers.IO) {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val url = baseUrl.trimEnd('/').removeSuffix("/chat/completions") + "/models"
            val requestBuilder = Request.Builder().url(url)
            if (apiKey.isNotBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer $apiKey")
            }
            val response = client.newCall(requestBuilder.build()).execute()
            if (!response.isSuccessful) {
                throw Exception("HTTP ${response.code}")
            }
            val body = response.body?.string() ?: throw Exception("Empty response")
            val json = com.google.gson.JsonParser().parse(body).asJsonObject
            val data = json.getAsJsonArray("data") ?: throw Exception("No data field")
            data.toList().mapNotNull { element: com.google.gson.JsonElement ->
                element.asJsonObject.get("id")?.asString
            }.sorted()
        }

    fun selectNpc(npc: Npc?) {
        _uiState.update { it.copy(selectedNpc = npc) }
    }

    fun switchCharacter(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val api = apiClient.getApi()
                val response = api.switchCharacter(com.tavern.data.model.SwitchCharacterRequest(id))
                if (response.isSuccessful && response.body()?.ok == true) {
                    val dataResponse = api.getData()
                    val stateResponse = api.getState(lore = "auto")
                    if (dataResponse.isSuccessful) {
                        dataResponse.body()?.let { data ->
                            _uiState.update { current ->
                                current.copy(
                                    characterName = data.character?.name ?: "",
                                    messages = data.messages,
                                    state = data.state,
                                    mergedState = mergeGameState(data.state, current.tableState),
                                    settings = data.settings,
                                    flowerPathHistory = data.flowerPathHistory,
                                    memory = data.memory,
                                    playerProfiles = data.playerProfiles,
                                    apiModel = data.apiModel,
                                    contextStats = data._context_stats,
                                    shouldArchive = data._should_archive ?: false,
                                    loreContext = stateResponse.body()?.lore_context,
                                    loreFiles = stateResponse.body()?.lore_files ?: emptyList(),
                                    isLoading = false
                                )
                            }
                            loadTables()
                        }
                    } else {
                        showToast("切换失败: ${dataResponse.code()}")
                        _uiState.update { it.copy(isLoading = false) }
                    }
                } else {
                    val err = response.body()?.error ?: "HTTP ${response.code()}"
                    showToast("切换失败: $err")
                    _uiState.update { it.copy(isLoading = false) }
                }
            } catch (e: Exception) {
                showToast("切换出错: ${e.message}")
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        pollJob?.cancel()
    }
}
