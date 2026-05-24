package com.tavern.data.model

import com.google.gson.annotations.SerializedName

data class TavernData(
    val character: CharacterInfo? = null,
    val state: GameState? = null,
    val messages: List<Message> = emptyList(),
    val settings: AppSettings? = null,
    val flowerPathHistory: List<FlowerPathEntry> = emptyList(),
    val memory: String? = null,
    val playerProfiles: List<PlayerProfile> = emptyList(),
    val apiModel: ApiModelInfo? = null,
    val _learn: String? = null,
    val _preferences: String? = null,
    val _messages_total: Int? = null,
    val _should_archive: Boolean? = null,
    val _context_stats: ContextStats? = null,
    val lore_context: String? = null,
    val lore_files: List<String>? = null
)

data class FlowerPathEntry(
    val time: String,
    val text: String
)

data class ContextStats(
    val messages_total: Int? = null,
    val messages_chars: Int? = null,
    val messages_est_tokens: Int? = null,
    val state_chars: Int? = null,
    val state_est_tokens: Int? = null,
    val total_est_tokens: Int? = null,
    val per_message: List<MessageStat>? = null,
    val model_limit: Int? = null,
    val yellow_threshold: Int? = null,
    val red_threshold: Int? = null,
    val warning: String? = null
)

data class MessageStat(
    val role: String,
    val chars: Int,
    val est_tokens: Int,
    val time: String? = null,
    val preview: String? = null
)

data class GenericResponse(
    val ok: Boolean,
    val error: String? = null
)

data class AuthVerifyRequest(
    val key: String
)

data class AuthMeResponse(
    val ok: Boolean,
    val user: AuthUser? = null,
    val error: String? = null
)

data class AuthUser(
    val id: String,
    val username: String,
    val role: String? = null,
    val forumRole: String? = null
)

data class TurnRequest(
    val user_msg: TurnMessage? = null,
    val char_msg: TurnMessage? = null,
    val state: Map<String, Any>? = null,
    val npcs: List<Npc>? = null,
    val flower_path: FlowerPathEntry? = null,
    val events: List<Event>? = null,
    val hooks: List<Hook>? = null,
    val relations: List<Relation>? = null,
    val lore_reads: List<String>? = null,
    val memory: String? = null,
    val time_delta_min: Int? = null,
    val prefs_used: List<String>? = null
)

data class TurnMessage(
    val content: String,
    val time: String? = null,
    val charName: String? = null,
    val gen_time: Int? = null,
    val input_tokens: Int? = null,
    val output_tokens: Int? = null,
    val cache_read: Int? = null,
    val reasoning: String? = null
)

data class TurnResponse(
    val ok: Boolean,
    val msg_count: Int? = null,
    val time: String? = null,
    val word_count: Int? = null,
    val est_tokens: Int? = null,
    val warning: String? = null,
    val error: String? = null
)

data class ChatCompletionResponse(
    val choices: List<ChatCompletionChoice>? = null
)

data class ChatCompletionChoice(
    val message: ChatCompletionMessage? = null
)

data class ChatCompletionMessage(
    val content: String? = null,
    @SerializedName("reasoning_content") val reasoning: String? = null
)

data class ChatCompletionChunk(
    val choices: List<ChatCompletionChunkChoice>? = null
)

data class ChatCompletionChunkChoice(
    val delta: ChatCompletionChunkDelta? = null
)

data class ChatCompletionChunkDelta(
    val content: String? = null,
    @SerializedName("reasoning_content") val reasoning: String? = null
)

data class SearchResponse(
    val ok: Boolean,
    val results: List<SearchResult>? = null,
    val error: String? = null
)

data class SearchResult(
    val index: Int,
    val role: String,
    val content: String,
    val time: String? = null
)

data class MemoryResponse(
    val ok: Boolean,
    val memory: String? = null,
    val error: String? = null
)

data class LearnResponse(
    val ok: Boolean,
    val content: String? = null,
    val error: String? = null
)
