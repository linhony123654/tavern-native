package com.tavern.data.model

import com.google.gson.annotations.SerializedName

data class Message(
    val role: String,
    val content: String,
    val time: String? = null,
    val charName: String? = null,
    val gen_time: Int? = null,
    val input_tokens: Int? = null,
    val output_tokens: Int? = null,
    val cache_read: Int? = null,
    val reasoning: String? = null
)

data class SendMessageRequest(
    val message: String
)

data class SendMessageResponse(
    val ok: Boolean,
    val error: String? = null
)

data class CheckInputResponse(
    val hasMessage: Boolean,
    val message: String? = null
)

data class RecentMessage(
    var role: String? = null,
    @SerializedName("preview") var content: String? = null,
    var time: String? = null,
    @SerializedName("charName") var charName: String? = null,
    @SerializedName("charId") var characterId: String? = null,
    var msgCount: Int? = null
)

data class RecentMessagesResponse(
    val ok: Boolean,
    val messages: List<RecentMessage>? = null,
    val error: String? = null
)

data class DeleteMessageRequest(
    val index: Int
)
