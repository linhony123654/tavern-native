package com.tavern.data.model

data class StylesResponse(
    val ok: Boolean,
    val styles: List<String>? = null,
    val error: String? = null
)

data class ActiveStyleResponse(
    val ok: Boolean,
    val style: String? = null,
    val error: String? = null
)

data class SetActiveStyleRequest(
    val style: String
)

data class StyleContentResponse(
    val ok: Boolean,
    val content: String? = null,
    val error: String? = null
)

data class StyleSaveRequest(
    val name: String,
    val content: String
)

data class StyleDeleteRequest(
    val name: String
)
