package com.tavern.data.model

data class ArchiveRequest(
    val summary: String,
    val archive_through: Int,
    val header: String? = null
)

data class ArchiveResponse(
    val ok: Boolean,
    val error: String? = null
)

data class ListArchivesResponse(
    val ok: Boolean,
    val archives: List<ArchiveItem>? = null,
    val error: String? = null
)

data class ArchiveItem(
    @com.google.gson.annotations.SerializedName("file") val id: String = "",
    @com.google.gson.annotations.SerializedName("created") val time: String? = null,
    @com.google.gson.annotations.SerializedName("count") val message_count: Int? = null,
    @com.google.gson.annotations.SerializedName("preview") val summary: String? = null,
    val size: Long? = null,
    val header: String? = null
)

data class GetArchiveResponse(
    val ok: Boolean,
    val data: ArchiveDetail? = null,
    val error: String? = null
)

data class ArchiveDetail(
    val header: String? = null,
    val summary: String? = null,
    val messages: List<Message>? = null,
    val state: GameState? = null
)

data class RestoreArchiveRequest(
    @com.google.gson.annotations.SerializedName("file") val file: String
)

data class DeleteArchiveRequest(
    @com.google.gson.annotations.SerializedName("file") val file: String
)

data class NewChatRequest(
    val preserve_memory: Boolean? = true
)

data class RegenerateLastRequest(
    val index: Int? = null
)

data class ForkFromRequest(
    val index: Int
)
