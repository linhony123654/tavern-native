package com.tavern.ui.forum

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.tavern.data.api.ApiClient
import com.tavern.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class ForumUiState(
    // Home
    val posts: List<ForumPost> = emptyList(),
    val isLoadingPosts: Boolean = false,
    val hasMorePosts: Boolean = false,
    val postsPage: Int = 1,
    val selectedTag: String? = null,

    // Post detail
    val currentPost: ForumPost? = null,
    val comments: List<ForumComment> = emptyList(),
    val isLoadingComments: Boolean = false,
    val commentText: String = "",
    val replyToCommentId: String? = null,
    val replyToAuthorName: String? = null,

    // Messages
    val messages: List<ForumMessage> = emptyList(),
    val unreadCount: Int = 0,
    val isLoadingMessages: Boolean = false,
    val messageType: String = "all",

    // Profile
    val profileUser: ForumUser? = null,
    val userPosts: List<ForumPost> = emptyList(),
    val isLoadingProfile: Boolean = false,

    // Config
    val forumConfig: ForumConfig? = null,
    val isLoadingConfig: Boolean = false,
    val isGenerating: Boolean = false,

    // Common
    val errorMessage: String? = null,
    val toastMessage: String? = null
)

class ForumViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = ApiClient.getInstance(application)
    private val _uiState = MutableStateFlow(ForumUiState())
    val uiState: StateFlow<ForumUiState> = _uiState.asStateFlow()
    private val logFile = java.io.File(application.filesDir, "forum_generate.log")

    init {
        loadForumConfig()
    }

    private fun logDebug(tag: String, message: String) {
        val time = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", java.util.Locale.getDefault()).format(java.util.Date())
        val line = "[$time] [$tag] $message\n"
        try {
            logFile.appendText(line)
        } catch (_: Exception) {}
    }

    // ==================== Home / Posts ====================

    fun loadPosts(refresh: Boolean = false, tag: String? = null) {
        viewModelScope.launch {
            val page = if (refresh) 1 else _uiState.value.postsPage
            _uiState.update { it.copy(isLoadingPosts = true, selectedTag = tag ?: it.selectedTag) }
            try {
                val api = apiClient.getApi()
                val response = api.getForumPosts(page = page, pageSize = 20, tag = tag)
                if (response.isSuccessful) {
                    response.body()?.let { body ->
                        val newPosts = if (refresh) body.posts else _uiState.value.posts + body.posts
                        _uiState.update {
                            it.copy(
                                posts = newPosts,
                                hasMorePosts = body.hasMore,
                                postsPage = page + 1,
                                isLoadingPosts = false
                            )
                        }
                    }
                } else {
                    _uiState.update { it.copy(errorMessage = "加载失败", isLoadingPosts = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "加载失败: ${e.message}", isLoadingPosts = false) }
            }
        }
    }

    fun refreshPosts() {
        _uiState.update { it.copy(postsPage = 1, posts = emptyList()) }
        loadPosts(refresh = true, tag = _uiState.value.selectedTag)
    }

    fun selectTag(tag: String?) {
        _uiState.update { it.copy(selectedTag = tag, postsPage = 1, posts = emptyList()) }
        loadPosts(refresh = true, tag = tag)
    }

    // ==================== Post Detail ====================

    fun loadPostDetail(postId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPosts = true) }
            try {
                val api = apiClient.getApi()
                val response = api.getForumPost(postId)
                if (response.isSuccessful) {
                    response.body()?.post?.let { post ->
                        _uiState.update { it.copy(currentPost = post, isLoadingPosts = false) }
                        loadComments(postId)
                    }
                } else {
                    _uiState.update { it.copy(errorMessage = "帖子不存在", isLoadingPosts = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "加载失败: ${e.message}", isLoadingPosts = false) }
            }
        }
    }

    fun loadComments(postId: String, refresh: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingComments = true) }
            try {
                val api = apiClient.getApi()
                val response = api.getForumComments(postId)
                if (response.isSuccessful) {
                    _uiState.update { it.copy(comments = response.body()?.comments ?: emptyList(), isLoadingComments = false) }
                } else {
                    _uiState.update { it.copy(errorMessage = "加载评论失败", isLoadingComments = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "加载评论失败: ${e.message}", isLoadingComments = false) }
            }
        }
    }

    fun onCommentTextChange(text: String) {
        _uiState.update { it.copy(commentText = text) }
    }

    fun setReplyTo(commentId: String?, authorName: String?) {
        _uiState.update { it.copy(replyToCommentId = commentId, replyToAuthorName = authorName) }
    }

    fun submitComment(postId: String) {
        val text = _uiState.value.commentText.trim()
        if (text.isEmpty()) return
        val replyTo = _uiState.value.replyToCommentId
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.postForumComment(postId, ForumCommentRequest(content = text, replyTo = replyTo))
                if (response.isSuccessful && response.body()?.ok == true) {
                    _uiState.update { it.copy(commentText = "", replyToCommentId = null, replyToAuthorName = null, toastMessage = "评论成功") }
                    loadComments(postId)
                    // 触发 AI 自动回复
                    generateAutoReplies(postId, text)
                } else {
                    _uiState.update { it.copy(toastMessage = "评论失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "评论出错: ${e.message}") }
            }
        }
    }

    private fun generateAutoReplies(postId: String, userComment: String) {
        viewModelScope.launch {
            try {
                kotlinx.coroutines.delay((1000..2500).random().toLong())
                val config = _uiState.value.forumConfig
                val modulesEnabled = config?.modulesEnabled ?: emptyList()
                // 自动回复由 autoReply 模块控制
                if (!modulesEnabled.contains("autoReply")) {
                    logDebug("REPLY", "autoReply module not enabled, skip")
                    return@launch
                }

                val post = _uiState.value.currentPost ?: return@launch
                val existingComments = _uiState.value.comments
                logDebug("REPLY", "start AI reply generation for post=${post.id}, userComment=${userComment.take(30)}")

                // 获取 API
                val source = if (!config?.apiBaseUrl.isNullOrBlank() && !config?.apiModel.isNullOrBlank()) {
                    ApiSource(
                        id = "forum",
                        name = "论坛自定义",
                        model = config!!.apiModel,
                        apiKey = config.apiKey.takeIf { it.isNotBlank() },
                        baseUrl = config.apiBaseUrl.takeIf { it.isNotBlank() }
                    )
                } else {
                    fetchActiveApiSource()
                }
                if (source == null) {
                    logDebug("REPLY", "No API source available")
                    return@launch
                }

                val systemPrompt = buildReplySystemPrompt(config)
                val userPrompt = buildReplyUserPrompt(post, userComment, existingComments)
                logDebug("REPLY", "systemPrompt length=${systemPrompt.length}")
                logDebug("REPLY", "userPrompt length=${userPrompt.length}")

                val responseText = callAiApi(source, systemPrompt, userPrompt)
                if (responseText == null) {
                    logDebug("REPLY", "AI call returned null")
                    return@launch
                }
                logDebug("REPLY", "AI response length=${responseText.length}")
                logDebug("REPLY_RAW", responseText)

                val replies = parseAiReplies(responseText)
                logDebug("REPLY", "Parsed ${replies.size} replies")
                if (replies.isEmpty()) return@launch

                // 保存到后端
                val api = apiClient.getApi()
                var savedCount = 0
                replies.forEach { reply ->
                    try {
                        val commentReq = ForumCommentRequest(
                            content = reply.content,
                            replyTo = reply.replyTo,
                            authorName = reply.author.name,
                            authorRole = reply.author.role
                        )
                        val resp = api.postForumComment(postId, commentReq)
                        if (resp.isSuccessful && resp.body()?.ok == true) {
                            savedCount++
                            logDebug("REPLY", "Saved reply by ${reply.author.name}")
                        } else {
                            logDebug("REPLY", "Save failed: ${resp.code()}")
                        }
                    } catch (e: Exception) {
                        logDebug("REPLY", "Save exception: ${e.message}")
                    }
                }

                // 刷新评论列表
                loadComments(postId)
                _uiState.update { it.copy(toastMessage = "新增 ${savedCount} 条 AI 回复") }
                logDebug("REPLY", "Done, saved $savedCount / ${replies.size}")
            } catch (e: Exception) {
                logDebug("REPLY", "Exception: ${e.javaClass.name}: ${e.message}")
            }
        }
    }

    private fun buildReplySystemPrompt(config: ForumConfig?): String {
        val parts = mutableListOf<String>()
        parts.add("【回复生成专用指令】\n你是小红书社区论坛的活跃用户，需要根据帖子和已有评论，生成真实自然的回复评论。")

        if (config?.modulesEnabled?.contains("globalConstraint") == true) {
            parts.add(config.moduleGlobalConstraint.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.GLOBAL_CONSTRAINT)
        }
        if (config?.modulesEnabled?.contains("communityVibe") == true) {
            parts.add(config.moduleCommunityVibe.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.COMMUNITY_VIBE)
        }
        if (config?.modulesEnabled?.contains("userPersonas") == true) {
            parts.add(config.moduleUserPersonas.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.USER_PERSONAS)
        }
        if (config?.modulesEnabled?.contains("interactionRules") == true) {
            parts.add(config.moduleInteractionRules.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.INTERACTION_RULES)
        }
        if (config?.modulesEnabled?.contains("autoReply") == true) {
            parts.add(config.moduleAutoReply.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.AUTO_REPLY)
        }

        parts.add("""【回复输出格式】
纯 JSON 数组，每条约 20-80 字，不要 markdown 代码块：
[
  {"content": "回复内容", "authorName": "昵称", "authorRole": "普通用户|会员|超级会员|管理员", "replyTo": "被回复用户昵称或null", "likes": 12}
]
要求：
- 生成 4-5 条回复
- 每条回复要有信息量或情绪价值，不能敷衍
- 50% 概率 replyTo 为用户的昵称（楼中楼回复），50% 概率为 null（新开楼层）
- 不同用户的语气要有明显差异
- 不要任何 JSON 以外的文字""")

        return parts.joinToString("\n\n---\n\n")
    }

    private fun buildReplyUserPrompt(post: ForumPost, userComment: String, existingComments: List<ForumComment>): String {
        val existingLines = if (existingComments.isNotEmpty()) {
            existingComments.take(8).mapIndexed { idx, c ->
                "${idx + 1}. ${c.author.name}(${c.author.role}): ${c.content.take(60)}"
            }.joinToString("\n")
        } else "暂无"
        return """【帖子标题】${post.title}
【帖子内容】${post.content.take(200)}

【已有评论】
$existingLines

【用户的最新评论】
用户说："$userComment"

请围绕帖子和用户的评论，生成 4-5 条真实用户风格的回复评论。
要求：
- 回复要像是真实用户看到了帖子或评论后的自然反应
- 可以有赞同、补充、追问、轻微反对等不同态度
- 楼中楼回复要直接回应用户评论的具体内容
- 新楼层可以从新角度展开讨论"""
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseAiReplies(responseText: String): List<ForumComment> {
        val gson = Gson()
        logDebug("REPLY_PARSE", "input length=${responseText.length}")
        return try {
            val type = object : com.google.gson.reflect.TypeToken<List<Map<String, Any>>>() {}.type
            val list = gson.fromJson<List<Map<String, Any>>>(responseText, type) ?: emptyList()
            list.mapNotNull { map ->
                val content = map["content"] as? String ?: return@mapNotNull null
                val authorName = map["authorName"] as? String ?: "匿名用户"
                val authorRole = map["authorRole"] as? String ?: "普通用户"
                val replyTo = map["replyTo"] as? String
                val likes = (map["likes"] as? Number)?.toInt() ?: (0..50).random()
                ForumComment(
                    id = "ai_reply_${System.currentTimeMillis()}_${(0..9999).random()}",
                    author = ForumUser(id = "ai_${System.currentTimeMillis()}", name = authorName, avatar = "", role = authorRole),
                    content = content,
                    likes = likes,
                    createdAt = "刚刚",
                    replyTo = replyTo?.takeIf { it != "null" && it.isNotBlank() }
                )
            }
        } catch (e: Exception) {
            logDebug("REPLY_PARSE", "parse failed: ${e.javaClass.name}: ${e.message}")
            emptyList()
        }
    }

    fun likePost(postId: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.likeForumPost(postId)
                if (response.isSuccessful) {
                    response.body()?.let { result ->
                        val liked = result.liked ?: false
                        val toast = if (liked) "已点赞" else "取消点赞"
                        _uiState.update { current ->
                            val updatedPosts = current.posts.map { post ->
                                if (post.id == postId) post.copy(isLiked = liked, likes = result.likes ?: post.likes) else post
                            }
                            val updatedCurrent = current.currentPost?.let {
                                if (it.id == postId) it.copy(isLiked = liked, likes = result.likes ?: it.likes) else it
                            }
                            current.copy(posts = updatedPosts, currentPost = updatedCurrent, toastMessage = toast)
                        }
                    }
                } else {
                    _uiState.update { it.copy(toastMessage = "点赞失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "点赞出错: ${e.message}") }
            }
        }
    }

    fun collectPost(postId: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.collectForumPost(postId)
                if (response.isSuccessful) {
                    response.body()?.let { result ->
                        val collected = result.collected ?: false
                        val toast = if (collected) "已收藏" else "取消收藏"
                        _uiState.update { current ->
                            val updatedPosts = current.posts.map { post ->
                                if (post.id == postId) post.copy(isCollected = collected, collects = result.collects ?: post.collects) else post
                            }
                            val updatedCurrent = current.currentPost?.let {
                                if (it.id == postId) it.copy(isCollected = collected, collects = result.collects ?: it.collects) else it
                            }
                            current.copy(posts = updatedPosts, currentPost = updatedCurrent, toastMessage = toast)
                        }
                    }
                } else {
                    _uiState.update { it.copy(toastMessage = "收藏失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "收藏出错: ${e.message}") }
            }
        }
    }

    fun likeComment(commentId: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.likeForumComment(commentId)
                if (response.isSuccessful) {
                    _uiState.update { it.copy(toastMessage = "已点赞") }
                } else {
                    _uiState.update { it.copy(toastMessage = "点赞失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "点赞出错: ${e.message}") }
            }
        }
    }

    // ==================== Messages ====================

    fun loadMessages(refresh: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMessages = true) }
            try {
                val api = apiClient.getApi()
                val response = api.getForumMessages(type = _uiState.value.messageType)
                if (response.isSuccessful) {
                    response.body()?.let { body ->
                        _uiState.update {
                            it.copy(
                                messages = body.messages,
                                unreadCount = body.unreadCount,
                                isLoadingMessages = false
                            )
                        }
                    }
                } else {
                    _uiState.update { it.copy(errorMessage = "加载消息失败", isLoadingMessages = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "加载消息失败: ${e.message}", isLoadingMessages = false) }
            }
        }
    }

    fun setMessageType(type: String) {
        _uiState.update { it.copy(messageType = type) }
        loadMessages()
    }

    fun readMessage(msgId: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.readForumMessage(msgId)
                _uiState.update { current ->
                    current.copy(
                        messages = current.messages.map { if (it.id == msgId) it.copy(unread = false) else it },
                        unreadCount = (current.unreadCount - 1).coerceAtLeast(0)
                    )
                }
            } catch (_: Exception) {}
        }
    }

    fun readAllMessages() {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.readAllForumMessages()
                _uiState.update { current ->
                    current.copy(
                        messages = current.messages.map { it.copy(unread = false) },
                        unreadCount = 0
                    )
                }
            } catch (_: Exception) {}
        }
    }

    // ==================== Profile ====================

    fun loadUserProfile(userId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingProfile = true) }
            try {
                val api = apiClient.getApi()
                val profileResp = api.getForumUserProfile(userId)
                val postsResp = api.getForumUserPosts(userId)
                if (profileResp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            profileUser = profileResp.body()?.user,
                            userPosts = postsResp.body()?.posts ?: emptyList(),
                            isLoadingProfile = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(errorMessage = "加载用户资料失败", isLoadingProfile = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "加载用户资料失败: ${e.message}", isLoadingProfile = false) }
            }
        }
    }

    fun followUser(userId: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.followForumUser(userId)
                if (response.isSuccessful) {
                    response.body()?.let { result ->
                        _uiState.update { current ->
                            val updatedUser = current.profileUser?.let {
                                if (it.id == userId) it.copy(isFollowing = result.following ?: false) else it
                            }
                            current.copy(profileUser = updatedUser)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    // ==================== Config / AI Generate ====================

    fun loadForumConfig() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingConfig = true) }
            try {
                val api = apiClient.getApi()
                val response = api.getForumConfig()
                if (response.isSuccessful) {
                    _uiState.update { it.copy(forumConfig = response.body()?.config, isLoadingConfig = false) }
                } else {
                    _uiState.update { it.copy(isLoadingConfig = false) }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingConfig = false) }
            }
        }
    }

    fun saveForumConfig(config: ForumConfig) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val request = ForumConfigUpdateRequest(
                    theme = config.theme,
                    prompt = config.prompt,
                    model = config.model,
                    apiBaseUrl = config.apiBaseUrl,
                    apiKey = config.apiKey,
                    apiModel = config.apiModel,
                    autoGenerate = config.autoGenerate,
                    generateInterval = config.generateInterval,
                    modulesEnabled = config.modulesEnabled,
                    moduleGlobalConstraint = config.moduleGlobalConstraint,
                    modulePostTypes = config.modulePostTypes,
                    moduleUserPersonas = config.moduleUserPersonas,
                    moduleInteractionRules = config.moduleInteractionRules,
                    moduleTimelineEvents = config.moduleTimelineEvents,
                    moduleCommunityVibe = config.moduleCommunityVibe,
                    moduleAutoReply = config.moduleAutoReply,
                    moduleOutputSchema = config.moduleOutputSchema
                )
                val response = api.updateForumConfig(request)
                if (response.isSuccessful && response.body()?.ok == true) {
                    _uiState.update { it.copy(forumConfig = config, toastMessage = "配置已保存") }
                } else {
                    _uiState.update { it.copy(errorMessage = "保存失败") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "保存出错: ${e.message}") }
            }
        }
    }

    fun generatePosts(count: Int = 5) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true) }
            logDebug("GENERATE", "===== START generatePosts count=$count =====")
            try {
                val forumConfig = _uiState.value.forumConfig
                logDebug("GENERATE", "forumConfig apiBaseUrl=${forumConfig?.apiBaseUrl}, apiModel=${forumConfig?.apiModel}, apiKeyEmpty=${forumConfig?.apiKey.isNullOrBlank()}")
                val source = if (!forumConfig?.apiBaseUrl.isNullOrBlank() && !forumConfig?.apiModel.isNullOrBlank()) {
                    logDebug("GENERATE", "Using forum custom API")
                    ApiSource(
                        id = "forum",
                        name = "论坛自定义",
                        model = forumConfig!!.apiModel,
                        apiKey = forumConfig.apiKey.takeIf { it.isNotBlank() },
                        baseUrl = forumConfig.apiBaseUrl.takeIf { it.isNotBlank() }
                    )
                } else {
                    logDebug("GENERATE", "Falling back to global API")
                    fetchActiveApiSource()
                }
                if (source == null) {
                    logDebug("GENERATE", "ERROR: No API source available")
                    _uiState.update { it.copy(isGenerating = false, errorMessage = "未配置外部 API，请先在论坛配置或全局设置中添加 AI 接口") }
                    return@launch
                }
                logDebug("GENERATE", "API source baseUrl=${source.baseUrl}, model=${source.model}, apiKeyEmpty=${source.apiKey.isNullOrBlank()}")

                val systemPrompt = buildSystemPrompt(forumConfig)
                val userPrompt = buildUserPrompt(forumConfig, count)
                logDebug("GENERATE", "systemPrompt length=${systemPrompt.length}")
                logDebug("GENERATE", "userPrompt length=${userPrompt.length}")
                logDebug("PROMPT", "systemPrompt=\n$systemPrompt")
                logDebug("PROMPT", "userPrompt=\n$userPrompt")

                val responseText = callAiApi(source, systemPrompt, userPrompt)
                if (responseText == null) {
                    logDebug("GENERATE", "ERROR: callAiApi returned null")
                    _uiState.update { it.copy(isGenerating = false, errorMessage = "AI 调用失败") }
                    return@launch
                }
                logDebug("GENERATE", "callAiApi returned text length=${responseText.length}")
                logDebug("RESPONSE", "raw response=\n$responseText")

                // 解析 AI 返回的 JSON
                val generatedPosts = parseAiPosts(responseText, count)
                logDebug("GENERATE", "parseAiPosts returned ${generatedPosts.size} posts")
                if (generatedPosts.isEmpty()) {
                    logDebug("GENERATE", "ERROR: parseAiPosts returned empty list")
                    _uiState.update { it.copy(isGenerating = false, errorMessage = "AI 返回格式错误，无法解析") }
                    return@launch
                }

                // 保存到后端数据库
                val savedPosts = mutableListOf<ForumPost>()
                generatedPosts.forEach { post ->
                    try {
                        val api = apiClient.getApi()
                        val request = ForumCreatePostRequest(
                            id = post.id,
                            title = post.title,
                            content = post.content,
                            authorName = post.author.name,
                            authorRole = post.author.role,
                            tags = post.tags,
                            imageDescriptions = post.imageDescriptions
                        )
                        val response = api.createForumPost(request)
                        if (response.isSuccessful && response.body()?.ok == true) {
                            savedPosts.add(post)
                            logDebug("GENERATE", "Saved post ${post.id}")
                            // 保存初始评论
                            post.initialComments.forEach { comment ->
                                try {
                                    api.postForumComment(
                                        postId = post.id,
                                        request = ForumCommentRequest(
                                            content = comment.content,
                                            replyTo = comment.replyTo,
                                            authorName = comment.author.name,
                                            authorRole = comment.author.role
                                        )
                                    )
                                    logDebug("GENERATE", "Saved comment for ${post.id}")
                                } catch (e: Exception) {
                                    logDebug("GENERATE", "Failed to save comment: ${e.message}")
                                }
                            }
                        } else {
                            logDebug("GENERATE", "Failed to save post ${post.id}: ${response.code()}")
                        }
                    } catch (e: Exception) {
                        logDebug("GENERATE", "Exception saving post ${post.id}: ${e.message}")
                    }
                }

                // 合并到现有帖子列表（prepend）
                _uiState.update { current ->
                    current.copy(
                        posts = generatedPosts + current.posts,
                        isGenerating = false,
                        toastMessage = "已生成 ${generatedPosts.size} 篇帖子"
                    )
                }
                logDebug("GENERATE", "SUCCESS: generated ${generatedPosts.size} posts, saved ${savedPosts.size} to backend")
            } catch (e: Exception) {
                logDebug("GENERATE", "EXCEPTION: ${e.javaClass.name}: ${e.message}")
                _uiState.update { it.copy(isGenerating = false, errorMessage = "生成出错: ${e.message}") }
            }
            logDebug("GENERATE", "===== END generatePosts =====")
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    suspend fun fetchForumModels(baseUrl: String, apiKey: String): List<String> {
        return withContext(Dispatchers.IO) {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val url = baseUrl.trimEnd('/') + "/models"
            logDebug("MODELS", "fetchForumModels url=$url")
            val requestBuilder = Request.Builder().url(url)
            if (apiKey.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer $apiKey")
            }
            val response = client.newCall(requestBuilder.build()).execute()
            logDebug("MODELS", "responseCode=${response.code}")
            if (!response.isSuccessful) {
                val err = response.body?.string() ?: ""
                logDebug("MODELS", "ERROR body=$err")
                throw Exception("HTTP ${response.code}")
            }
            val body = response.body?.string() ?: throw Exception("Empty response")
            val gson = Gson()
            val json = gson.fromJson(body, Map::class.java) as? Map<*, *>
            val data = json?.get("data") as? List<*>
            val models = data?.mapNotNull {
                val item = it as? Map<*, *>
                item?.get("id") as? String
            } ?: emptyList()
            logDebug("MODELS", "fetched ${models.size} models")
            models
        }
    }

    suspend fun testForumApi(baseUrl: String, apiKey: String, model: String): Boolean {
        return withContext(Dispatchers.IO) {
            logDebug("TEST", "testForumApi baseUrl=$baseUrl model=$model")
            val source = ApiSource(
                id = "test",
                name = "test",
                model = model,
                apiKey = apiKey.takeIf { it.isNotBlank() },
                baseUrl = baseUrl.takeIf { it.isNotBlank() }
            )
            val responseText = callAiApi(source, "You are a helpful assistant.", "Say 'OK' only.")
            logDebug("TEST", "result=${!responseText.isNullOrBlank()}")
            !responseText.isNullOrBlank()
        }
    }

    // ==================== AI API Integration ====================

    private suspend fun fetchActiveApiSource(): ApiSource? {
        return try {
            val api = apiClient.getApi()
            val response = api.getApiConfig()
            if (!response.isSuccessful || response.body()?.ok != true) return null
            val config = response.body()?.config ?: return null
            val apiEnabled = config["apiEnabled"] as? Boolean ?: false
            if (!apiEnabled) return null
            val apiSourcesRaw = config["apiSources"] as? List<*> ?: emptyList<Any>()
            val apiActive = config["apiActive"] as? String ?: ""
            val sources = apiSourcesRaw.mapNotNull { raw ->
                val map = raw as? Map<*, *> ?: return@mapNotNull null
                ApiSource(
                    id = map["id"] as? String ?: "",
                    name = map["name"] as? String ?: "",
                    model = map["model"] as? String ?: "",
                    apiKey = map["apiKey"] as? String,
                    baseUrl = map["baseUrl"] as? String
                )
            }
            sources.find { it.id == apiActive }
        } catch (_: Exception) { null }
    }

    private fun buildSystemPrompt(config: ForumConfig?): String {
        if (config == null) return ForumPromptDefaults.GLOBAL_CONSTRAINT
        val modules = config.modulesEnabled
        val parts = mutableListOf<String>()

        // 输出格式规范必须最先出现
        if (modules.contains("outputSchema")) {
            parts.add(config.moduleOutputSchema.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.OUTPUT_SCHEMA)
        }
        if (modules.contains("globalConstraint")) {
            parts.add(config.moduleGlobalConstraint.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.GLOBAL_CONSTRAINT)
        }
        if (modules.contains("communityVibe")) {
            parts.add(config.moduleCommunityVibe.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.COMMUNITY_VIBE)
        }
        if (modules.contains("postTypes")) {
            parts.add(config.modulePostTypes.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.POST_TYPES)
        }
        if (modules.contains("userPersonas")) {
            parts.add(config.moduleUserPersonas.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.USER_PERSONAS)
        }
        if (modules.contains("interactionRules")) {
            parts.add(config.moduleInteractionRules.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.INTERACTION_RULES)
        }
        if (modules.contains("timelineEvents")) {
            parts.add(config.moduleTimelineEvents.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.TIMELINE_EVENTS)
        }
        if (modules.contains("autoReply")) {
            parts.add(config.moduleAutoReply.takeIf { it.isNotBlank() } ?: ForumPromptDefaults.AUTO_REPLY)
        }

        return parts.joinToString("\n\n---\n\n")
    }

    private fun buildUserPrompt(config: ForumConfig?, count: Int): String {
        val theme = config?.theme ?: "综合讨论"
        val customPrompt = config?.prompt ?: ""
        val recentPosts = _uiState.value.posts.take(10)
        val historyContext = if (recentPosts.isNotEmpty()) {
            val lines = recentPosts.mapIndexed { idx, post ->
                "${idx + 1}. 《${post.title}》 by ${post.author.name} | 标签：${post.tags.joinToString(",")} | 点赞${post.likes} 评论${post.comments}"
            }
            "【已生成帖子历史（最近${recentPosts.size}篇，避免重复）】\n${lines.joinToString("\n")}\n\n"
        } else ""
        return """${historyContext}请围绕"${theme}"主题，生成 ${count} 篇小红书风格的中文社区讨论帖子。
${if (customPrompt.isNotBlank()) "额外要求：$customPrompt" else ""}

【强制返回格式 - 每篇帖子必须包含 2-3 条初始评论】
[
  {
    "title": "帖子标题",
    "content": "帖子正文 100-300字",
    "tags": ["标签1", "标签2"],
    "imageDescriptions": ["图1描述"],
    "author": {"name": "昵称", "role": "普通用户"},
    "likes": 23,
    "comments": 5,
    "collects": 8,
    "createdAt": "刚刚",
    "initialComments": [
      {"content": "评论内容", "author": {"name": "昵称", "role": "普通用户"}, "likes": 12, "replyTo": null},
      {"content": "评论内容", "author": {"name": "昵称", "role": "普通用户"}, "likes": 8, "replyTo": null}
    ]
  }
]

要求：
- 纯 JSON 数组，不要 markdown 代码块标记
- 每篇帖子必须有 initialComments 数组，至少 2 条评论
- 评论内容要真实自然，体现社区互动感
- 不要任何 JSON 以外的解释文字"""
    }

    fun getFullPrompt(count: Int = 5): String {
        val config = _uiState.value.forumConfig
        val system = buildSystemPrompt(config)
        val user = buildUserPrompt(config, count)
        return "【System Prompt】\n\n$system\n\n==========\n\n【User Prompt】\n\n$user"
    }

    private suspend fun callAiApi(source: ApiSource, systemPrompt: String, userPrompt: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val url = (source.baseUrl ?: "").trimEnd('/') + "/chat/completions"
                val messages = listOf(
                    mapOf("role" to "system", "content" to systemPrompt),
                    mapOf("role" to "user", "content" to userPrompt)
                )
                val bodyMap = mapOf(
                    "model" to (source.model ?: "gpt-3.5-turbo"),
                    "messages" to messages,
                    "stream" to false,
                    "temperature" to 0.85,
                    "max_tokens" to 4096
                )
                val gson = Gson()
                val jsonBody = gson.toJson(bodyMap)
                logDebug("HTTP", "POST url=$url")
                logDebug("HTTP", "requestBody=$jsonBody")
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
                logDebug("HTTP", "responseCode=${response.code}")
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    logDebug("HTTP", "ERROR body=$errBody")
                    return@withContext null
                }
                val responseBody = response.body?.string() ?: return@withContext null
                logDebug("HTTP", "responseBody length=${responseBody.length}")
                val chatResp = gson.fromJson(responseBody, ChatCompletionResponse::class.java)
                logDebug("HTTP", "choices count=${chatResp?.choices?.size ?: 0}")
                chatResp?.choices?.firstOrNull()?.message?.content
            } catch (e: Exception) {
                logDebug("HTTP", "EXCEPTION: ${e.javaClass.name}: ${e.message}")
                null
            }
        }
    }

    private fun parseAiPosts(responseText: String, expectedCount: Int): List<ForumPost> {
        val gson = Gson()
        logDebug("PARSE", "parseAiPosts input length=${responseText.length}")
        return try {
            // 先尝试解析 JSON 数组
            val type = object : com.google.gson.reflect.TypeToken<List<Map<String, Any>>>() {}.type
            val postsList = gson.fromJson<List<Map<String, Any>>>(responseText, type)
            logDebug("PARSE", "parsed as array, size=${postsList?.size ?: 0}")
            postsList?.mapNotNull { map -> parseSinglePost(map) } ?: emptyList()
        } catch (e: Exception) {
            logDebug("PARSE", "array parse failed: ${e.javaClass.name}: ${e.message}")
            // 如果不是数组，尝试解析单个对象
            try {
                val singlePost = gson.fromJson(responseText, object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type) as? Map<String, Any>
                logDebug("PARSE", "parsed as single object, map keys=${singlePost?.keys}")
                val parsed = parseSinglePost(singlePost)
                if (parsed != null) listOf(parsed) else emptyList()
            } catch (e2: Exception) {
                logDebug("PARSE", "single object parse also failed: ${e2.javaClass.name}: ${e2.message}")
                emptyList()
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseSinglePost(map: Map<String, Any>?): ForumPost? {
        if (map == null) {
            logDebug("PARSE", "parseSinglePost: map is null")
            return null
        }
        val title = map["title"] as? String
        val content = map["content"] as? String
        logDebug("PARSE", "parseSinglePost keys=${map.keys}, title=${title != null}, content=${content != null}")
        if (title == null || content == null) return null
        val tags = (map["tags"] as? List<String>) ?: emptyList()
        val imageDescs = (map["imageDescriptions"] as? List<String>) ?: emptyList()
        val authorMap = map["author"] as? Map<String, String>
        val author = ForumUser(
            id = "ai_${System.currentTimeMillis()}_${(0..9999).random()}",
            name = authorMap?.get("name") ?: "匿名用户",
            avatar = "",
            role = authorMap?.get("role") ?: "普通用户"
        )
        val likes = (map["likes"] as? Number)?.toInt() ?: (0..100).random()
        val comments = (map["comments"] as? Number)?.toInt() ?: (0..50).random()
        val collects = (map["collects"] as? Number)?.toInt() ?: (0..30).random()
        val initialComments = parseInitialComments(map["initialComments"])
        return ForumPost(
            id = "post_${System.currentTimeMillis()}_${(0..9999).random()}",
            title = title,
            content = content,
            author = author,
            imageDescriptions = imageDescs,
            tags = tags,
            likes = likes,
            comments = comments,
            collects = collects,
            createdAt = "刚刚",
            initialComments = initialComments
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseInitialComments(raw: Any?): List<ForumComment> {
        val list = raw as? List<Map<String, Any>> ?: return emptyList()
        return list.mapNotNull { map ->
            val content = map["content"] as? String ?: return@mapNotNull null
            val authorMap = map["author"] as? Map<String, String>
            val author = ForumUser(
                id = "ai_${System.currentTimeMillis()}_${(0..9999).random()}",
                name = authorMap?.get("name") ?: "匿名用户",
                avatar = "",
                role = authorMap?.get("role") ?: "普通用户"
            )
            val likes = (map["likes"] as? Number)?.toInt() ?: (0..50).random()
            val replyTo = map["replyTo"] as? String
            ForumComment(
                id = "cmt_${System.currentTimeMillis()}_${(0..9999).random()}",
                author = author,
                content = content,
                likes = likes,
                createdAt = "刚刚",
                replyTo = replyTo?.takeIf { it != "null" }
            )
        }
    }

    // ==================== Common ====================

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    // ==================== Mock Data ====================

    private fun createMockPosts(): List<ForumPost> {
        val users = listOf(
            ForumUser(id = "u1", name = "张先生｜苏超资讯", avatar = "", role = "会员", followers = 2316, following = 15, likesReceived = 8900),
            ForumUser(id = "u2", name = "我是devon", avatar = "", role = "普通用户", followers = 120, following = 30, likesReceived = 3400),
            ForumUser(id = "u3", name = "饭饭", avatar = "", role = "超级会员", followers = 560, following = 42, likesReceived = 1200),
            ForumUser(id = "u4", name = "Wendyslow", avatar = "", role = "普通用户", followers = 89, following = 12, likesReceived = 567),
            ForumUser(id = "u5", name = "茉莉奶茶", avatar = "", role = "管理员", followers = 2300, following = 88, likesReceived = 15000),
            ForumUser(id = "u6", name = "可乐必妥", avatar = "", role = "普通用户", followers = 0, following = 15, likesReceived = 0)
        )

        return listOf(
            // 图片帖子
            ForumPost(
                id = "p1",
                title = "宿迁vs南通，首发名单来了！⚽",
                content = "这场球看得我热血沸腾，你看好哪边？",
                imageDescriptions = listOf(
                    "第一张图：宿迁队首发名单站位图，阵型 5-4-1，门将殷俊，高驰担任前锋核心，张玉宁任主教练。",
                    "第二张图：南通队首发名单，阵型 4-1-4-1，薛天翼、李贤成领衔中场，金都根挂帅。"
                ),
                images = emptyList(),
                author = users[0],
                tags = listOf("苏超", "足球", "江苏十三太保"),
                likes = 2319,
                comments = 49,
                collects = 211,
                createdAt = "2026-05-23 18:47"
            ),
            ForumPost(
                id = "p2",
                title = "Superpowers Brainstorming 技能",
                content = "用提示词约束 AI 行为的工程化实践。",
                imageDescriptions = listOf(
                    "第一张图：一张思维导图，中心是\"提示词工程\"，四周分支写着角色设定、输出格式、边界约束、 Few-shot 示例。",
                    "第二张图：代码编辑器截图，展示了一个结构化的 prompt 模板，包含 System、User、Assistant 三个角色区。"
                ),
                images = emptyList(),
                author = users[1],
                tags = listOf("AI", "提示词", "技能"),
                likes = 181,
                comments = 12,
                collects = 45,
                createdAt = "2026-05-22 10:30"
            ),
            ForumPost(
                id = "p3",
                title = "周末探店｜这家咖啡馆太治愈了 ☕",
                content = "藏在巷子里的日式咖啡馆，适合一个人发呆。",
                imageDescriptions = listOf(
                    "第一张图：咖啡馆门头特写，木质招牌上写着\" rewind \"，门口摆着几盆绿植和一辆复古自行车。",
                    "第二张图：室内环境，暖黄灯光从纸灯笼洒下，吧台后整齐排列着手冲壶和咖啡豆罐。",
                    "第三张图：手冲耶加雪菲特写，琥珀色咖啡液从滤杯缓缓滴落，配着一本翻开的村上春树。"
                ),
                images = emptyList(),
                author = users[2],
                tags = listOf("探店", "咖啡", "生活"),
                likes = 520,
                comments = 36,
                collects = 128,
                createdAt = "2026-05-21 20:15"
            ),
            ForumPost(
                id = "p4",
                title = "你们男的这么热爱工作吗哈哈？",
                content = "周末还在加班的请举手🙋‍♀️",
                imageDescriptions = listOf(
                    "第一张图：凌晨一点的办公室，只有一盏台灯亮着，电脑屏幕上是未完成的 Excel 表格，旁边放着半杯冷掉的咖啡。",
                    "第二张图：地铁末班车厢，一个穿西装的男生靠着栏杆睡着了，手里还攥着手机，屏幕亮着工作群消息。"
                ),
                images = emptyList(),
                author = users[2],
                tags = listOf("职场", "吐槽", "生活"),
                likes = 50,
                comments = 88,
                collects = 23,
                createdAt = "2026-05-21 14:00"
            ),
            ForumPost(
                id = "p5",
                title = "Codex 果然强大 💻",
                content = "用 Codex 写了一个完整的 KET Word Match 游戏。",
                imageDescriptions = listOf(
                    "第一张图：游戏界面截图，彩色方块拼成的单词矩阵，底部显示\"8/8\"和计时器，画风清新可爱。",
                    "第二张图：VS Code 分屏，左侧是 Codex 生成的 Kotlin 代码，右侧是模拟器运行效果，代码注释写得非常详细。"
                ),
                images = emptyList(),
                author = users[3],
                tags = listOf("编程", "AI", "教育"),
                likes = 63,
                comments = 7,
                collects = 34,
                createdAt = "2026-05-20 14:22"
            ),
            ForumPost(
                id = "p6",
                title = "别再抹黑流浪猫了！",
                content = "它们是守护家园生态的无声卫士。",
                imageDescriptions = listOf(
                    "第一张图：一只橘白相间的流浪猫蹲在小区花坛边，阳光洒在它蓬松的毛发上，眼神警惕又温柔。",
                    "第二张图：数据图表，显示某小区引入 TNR（诱捕-绝育-放归）后，鼠患下降 78%，鸟类数量反而回升。"
                ),
                images = emptyList(),
                author = users[4],
                tags = listOf("动物", "环保", "科普"),
                likes = 3400,
                comments = 156,
                collects = 892,
                createdAt = "2026-05-19 09:08"
            ),
            ForumPost(
                id = "p7",
                title = "江苏十三太保地图 🗺️",
                content = "手绘了一张江苏各地特色地图。",
                imageDescriptions = listOf(
                    "第一张图：手绘风格江苏省地图，用不同颜色区分苏南（粉色）、苏中（蓝色）、苏北（绿色），每个城市标注了代表性美食。",
                    "第二张图：局部放大南京区域，画着盐水鸭、鸭血粉丝汤、中山陵简笔画，旁边写着\"六朝古都\"。",
                    "第三张图：局部放大苏州区域，拙政园、平江路、苏式汤面，角落还有一只撑着油纸伞的卡通兔子。"
                ),
                images = emptyList(),
                author = users[0],
                tags = listOf("江苏", "地图", "旅行"),
                likes = 567,
                comments = 34,
                collects = 123,
                createdAt = "2026-05-18 16:45"
            ),
            ForumPost(
                id = "p8",
                title = "如何优雅地使用 DeepSeek API",
                content = "总结了一些调用 DeepSeek API 的最佳实践。",
                imageDescriptions = listOf(
                    "第一张图：一张参数调优对照表，列出了 temperature、max_tokens、top_p、presence_penalty 的推荐取值和适用场景。",
                    "第二张图：Python 代码截图，展示了流式输出的实现，终端里一行行打印着 AI 的回复，像打字机效果。"
                ),
                images = emptyList(),
                author = users[1],
                tags = listOf("DeepSeek", "API", "教程"),
                likes = 432,
                comments = 28,
                collects = 567,
                createdAt = "2026-05-16 11:20"
            ),
            ForumPost(
                id = "p9",
                title = "傍晚的鼓浪屿，光影绝了 🌅",
                content = "赶在日落前到了钢琴码头。",
                imageDescriptions = listOf(
                    "第一张图：钢琴码头全景，夕阳把海面染成金橙色，渡轮正缓缓靠岸，远处厦门岛的轮廓像剪影。",
                    "第二张图：红瓦房顶的近景，三角梅从墙头垂下来，夕阳在瓦片上投下长长的影子，光影层次分明。",
                    "第三张图：海边的礁石上，一个穿白裙的女生背对镜头，裙摆被海风吹起，手里提着一双凉鞋。",
                    "第四张图：夜幕降临前的最后一缕光，天空从橙红渐变到粉紫，路灯刚刚亮起，暖黄与冷蓝交织。"
                ),
                images = emptyList(),
                author = users[2],
                tags = listOf("旅行", "鼓浪屿", "日落"),
                likes = 1280,
                comments = 67,
                collects = 345,
                createdAt = "2026-05-15 18:30"
            ),
            ForumPost(
                id = "p10",
                title = "my first post in Tavern Forum 🍷",
                content = "欢迎来到 Tavern 论坛！",
                imageDescriptions = listOf(
                    "第一张图：一个温暖的酒馆场景，木质吧台上摆着烛台和几杯红酒，背景是模糊的书架和暖黄灯光。",
                    "第二张图：手机截屏，显示着 Tavern App 的论坛界面，瀑布流里色彩斑斓的文字卡片像一面艺术墙。"
                ),
                images = emptyList(),
                author = users[5],
                tags = listOf("Tavern", "欢迎", "AI"),
                likes = 999,
                comments = 66,
                collects = 88,
                createdAt = "2026-05-17 08:00"
            )
        )
    }

    private fun createMockComments(): List<ForumComment> {
        val users = listOf(
            ForumUser(id = "u1", name = "Nicole", avatar = "", role = "会员"),
            ForumUser(id = "u2", name = "穿背心的阿拉丁", avatar = "", role = "普通用户"),
            ForumUser(id = "u3", name = "茉莉奶茶", avatar = "", role = "管理员"),
            ForumUser(id = "u4", name = "Miss.C", avatar = "", role = "普通用户")
        )
        return listOf(
            ForumComment(
                id = "c1",
                author = users[0],
                content = "怎么感觉踢了一年了？什么时候是总决赛？还是去年和今年都举办了",
                likes = 22,
                createdAt = "2小时前",
                replyCount = 5,
                replies = listOf(
                    ForumComment(id = "c1r1", author = users[1], content = "今年是新的一届啊😂", likes = 44, createdAt = "2小时前", replyTo = "Nicole")
                )
            ),
            ForumComment(
                id = "c2",
                author = users[2],
                content = "宿迁太强了，担心南通",
                likes = 11,
                createdAt = "3小时前"
            ),
            ForumComment(
                id = "c3",
                author = users[3],
                content = "我宿迁瑟瑟发抖啊，这阵容！",
                likes = 9,
                createdAt = "3小时前"
            ),
            ForumComment(
                id = "c4",
                author = users[0],
                content = "覃虹浩场场首发，换个人吧",
                likes = 3,
                createdAt = "3小时前"
            )
        )
    }

    private fun createMockMessages(): List<ForumMessage> {
        return listOf(
            ForumMessage(id = "m1", type = "comment", title = "评论和@", content = "茉莉奶茶评论了你的帖子", sender = ForumUser(id = "u3", name = "茉莉奶茶", avatar = "", role = "管理员"), unread = true, createdAt = "2026-05-23 21:00"),
            ForumMessage(id = "m2", type = "follow", title = "新增关注", content = "Nicole 关注了你", sender = ForumUser(id = "u1", name = "Nicole", avatar = "", role = "会员"), unread = true, createdAt = "2026-05-23 20:30"),
            ForumMessage(id = "m3", type = "like", title = "赞和收藏", content = "Wendyslow 赞了你的笔记", sender = ForumUser(id = "u4", name = "Wendyslow", avatar = "", role = "普通用户"), unread = false, createdAt = "2026-05-23 18:00"),
            ForumMessage(id = "m4", type = "system", title = "系统消息", content = "欢迎来到 Tavern 论坛！", unread = false, createdAt = "2026-05-23 08:00")
        )
    }
}
