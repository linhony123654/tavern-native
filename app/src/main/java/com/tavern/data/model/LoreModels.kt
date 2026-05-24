package com.tavern.data.model

import com.google.gson.annotations.SerializedName

data class LoreContentResponse(
    val ok: Boolean,
    val file: String? = null,
    val content: String? = null,
    val error: String? = null
)

data class LoreScriptsResponse(
    val ok: Boolean,
    val scripts: List<String>? = null,
    val current: String? = null,
    val error: String? = null
)

data class LoreFilesResponse(
    val ok: Boolean,
    val files: List<LoreFileItem>? = null,
    val error: String? = null
)

data class LoreFileItem(
    @SerializedName("file") val name: String,
    val size: Int? = null,
    val mtime: String? = null
)

data class LoreSaveRequest(
    val script: String,
    val file: String,
    val content: String
)

data class LoreCreateRequest(
    val script: String,
    val file: String
)

data class LoreDeleteRequest(
    val script: String,
    val file: String
)
