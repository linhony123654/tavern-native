package com.tavern.data.model

data class ForumUser(
    val id: String = "",
    val name: String,
    val avatar: String,
    val bio: String? = null,
    val role: String = "普通用户",           // 普通用户 / 会员 / 超级会员 / 管理员
    val following: Int = 0,
    val followers: Int = 0,
    val likesReceived: Int = 0,
    val isFollowing: Boolean = false
)

data class ForumPost(
    val id: String,
    val title: String,
    val content: String,
    val images: List<String> = emptyList(),
    val imageDescriptions: List<String> = emptyList(), // 每张"图片"的详细文字描述
    val author: ForumUser,
    val tags: List<String> = emptyList(),
    val likes: Int = 0,
    val comments: Int = 0,
    val collects: Int = 0,
    val createdAt: String,
    val isLiked: Boolean = false,
    val isCollected: Boolean = false,
    val initialComments: List<ForumComment> = emptyList()
)

data class ForumComment(
    val id: String = "",
    val author: ForumUser,
    val content: String,
    val likes: Int = 0,
    val createdAt: String = "刚刚",
    val isLiked: Boolean = false,
    val replies: List<ForumComment> = emptyList(),
    val replyCount: Int = 0,
    val replyTo: String? = null
)

data class ForumMessage(
    val id: String,
    val type: String,
    val title: String,
    val content: String,
    val targetId: String? = null,
    val sender: ForumUser? = null,
    val unread: Boolean = true,
    val createdAt: String
)

data class ForumConfig(
    val theme: String = "",
    val prompt: String = "",
    val model: String = "deepseek-chat",
    val apiBaseUrl: String = "",
    val apiKey: String = "",
    val apiModel: String = "",
    val postCount: Int = 0,
    val autoGenerate: Boolean = false,
    val generateInterval: Int = 3600,
    // AI Prompt Modules
    val modulesEnabled: List<String> = listOf("globalConstraint", "postTypes", "userPersonas"),
    val moduleGlobalConstraint: String = "",
    val modulePostTypes: String = "",
    val moduleUserPersonas: String = "",
    val moduleInteractionRules: String = "",
    val moduleTimelineEvents: String = "",
    val moduleCommunityVibe: String = "",
    val moduleAutoReply: String = "",
    val moduleOutputSchema: String = ""
)

// Responses
data class ForumConfigResponse(
    val ok: Boolean,
    val config: ForumConfig? = null,
    val error: String? = null
)

data class ForumPostsResponse(
    val ok: Boolean,
    val posts: List<ForumPost> = emptyList(),
    val total: Int = 0,
    val hasMore: Boolean = false,
    val error: String? = null
)

data class ForumPostResponse(
    val ok: Boolean,
    val post: ForumPost? = null,
    val error: String? = null
)

data class ForumCommentsResponse(
    val ok: Boolean,
    val comments: List<ForumComment> = emptyList(),
    val total: Int = 0,
    val error: String? = null
)

data class ForumCommentResponse(
    val ok: Boolean,
    val comment: ForumComment? = null,
    val error: String? = null
)

data class ForumMessagesResponse(
    val ok: Boolean,
    val messages: List<ForumMessage> = emptyList(),
    val unreadCount: Int = 0,
    val error: String? = null
)

data class ForumUserProfileResponse(
    val ok: Boolean,
    val user: ForumUser? = null,
    val error: String? = null
)

data class ForumActionResponse(
    val ok: Boolean,
    val liked: Boolean? = null,
    val collected: Boolean? = null,
    val following: Boolean? = null,
    val likes: Int? = null,
    val collects: Int? = null,
    val error: String? = null
)

data class ForumGenerateResponse(
    val ok: Boolean,
    val generated: Int = 0,
    val posts: List<ForumPost> = emptyList(),
    val error: String? = null
)

// Requests
data class ForumConfigUpdateRequest(
    val theme: String,
    val prompt: String,
    val model: String = "deepseek-chat",
    val apiBaseUrl: String = "",
    val apiKey: String = "",
    val apiModel: String = "",
    val autoGenerate: Boolean = false,
    val generateInterval: Int = 3600,
    val modulesEnabled: List<String> = emptyList(),
    val moduleGlobalConstraint: String = "",
    val modulePostTypes: String = "",
    val moduleUserPersonas: String = "",
    val moduleInteractionRules: String = "",
    val moduleTimelineEvents: String = "",
    val moduleCommunityVibe: String = "",
    val moduleAutoReply: String = "",
    val moduleOutputSchema: String = ""
)

data class ForumGenerateRequest(
    val count: Int = 5,
    val theme: String? = null,
    val prompt: String? = null
)

data class ForumCreatePostRequest(
    val id: String,
    val title: String,
    val content: String,
    val authorName: String,
    val authorRole: String = "普通用户",
    val tags: List<String> = emptyList(),
    val imageDescriptions: List<String> = emptyList()
)

data class ForumCommentRequest(
    val content: String,
    val replyTo: String? = null,
    val authorName: String? = null,
    val authorRole: String? = null
)
