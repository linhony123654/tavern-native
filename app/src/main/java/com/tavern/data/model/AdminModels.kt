package com.tavern.data.model

data class AdminStatsResponse(
    val ok: Boolean,
    val server: AdminServerInfo? = null,
    val project: AdminProjectInfo? = null,
    val auth: AdminAuthInfo? = null,
    val interfaces: List<Map<String, Any>>? = null,
    val error: String? = null
)

data class AdminServerInfo(
    val uptime: String? = null,
    val uptimeSeconds: Int? = null,
    val platform: String? = null,
    val pythonVersion: String? = null,
    val pid: Int? = null,
    val memory: Map<String, Any>? = null,
    val cpuUsage: Any? = null,
    val lastPollTime: Any? = null
)

data class AdminProjectInfo(
    val totalSize: String? = null,
    val dataDirSize: String? = null,
    val characterCount: Int? = null,
    val profileCount: Int? = null,
    val loreFileCount: Int? = null,
    val totalMessages: Int? = null,
    val activeCharacter: String? = null,
    val pendingMessage: Boolean? = null,
    val pendingContent: String? = null,
    val diskBreakdown: Map<String, Any>? = null,
    val characterMessageCounts: List<CharacterMessageCount>? = null,
    val recentMessages: List<Map<String, Any>>? = null
)

data class CharacterMessageCount(
    val name: String,
    val count: Int
)

data class AdminAuthInfo(
    val storeType: String? = null,
    val keyCount: Int? = null
)

data class RecentConversation(
    val character: String? = null,
    val last_message: String? = null,
    val time: String? = null,
    val message_count: Int? = null
)

data class ApiKeyItem(
    val id: String,
    val name: String,
    val key: String? = null,
    val role: String? = null,
    val created_at: String? = null
)

data class ApiKeysResponse(
    val ok: Boolean,
    val keys: List<ApiKeyItem>? = null,
    val error: String? = null
)

data class CreateApiKeyRequest(
    val name: String,
    val role: String = "user"
)

data class CreateApiKeyResponse(
    val ok: Boolean,
    val key: String? = null,
    val error: String? = null
)

data class DeleteApiKeyRequest(
    val key: String
)

data class UsersResponse(
    val ok: Boolean,
    val users: List<UserInfo>? = null,
    val error: String? = null
)

data class UserInfo(
    val username: String,
    val dirSize: String? = null,
    val characterCount: Int? = null
)

data class DeleteUserRequest(
    val username: String
)

data class AdminQueryRequest(
    val db: String? = null,
    val type: String? = null,
    val table: String? = null,
    val limit: Int? = 20,
    val sql: String? = null
)

data class AdminQueryResponse(
    val ok: Boolean,
    val columns: List<String>? = null,
    val rows: List<List<Any>>? = null,
    val rowCount: Int? = null,
    val durationMs: Int? = null,
    val error: String? = null
)

data class QueryTablesResponse(
    val ok: Boolean,
    val tables: List<String>? = null,
    val error: String? = null
)

data class StoreTypeResponse(
    val ok: Boolean,
    val store_type: String? = null,
    val error: String? = null
)

data class SetStoreTypeRequest(
    val store_type: String
)
