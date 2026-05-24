package com.tavern.data.model

data class AppSettings(
    val modelContextLimit: Int? = 200000,
    val apiEnabled: Boolean? = false,
    val apiActive: String? = null,
    val apiSources: List<ApiSource> = emptyList(),
    val streamOutput: Boolean? = false,
    val webMode: Boolean? = true,
    val godView: Boolean? = false,
    val theme: String? = null,
    val font: String? = null,
    val forumEnabled: Boolean? = false,
    val forumRole: String? = "普通用户",
    val filterTags: Boolean? = false
)

data class ApiSource(
    val id: String,
    val name: String,
    val model: String,
    val apiKey: String? = null,
    val baseUrl: String? = null
)

data class ApiModelInfo(
    val name: String,
    val model: String,
    val isLocal: Boolean? = null
)

data class PreferencesResponse(
    val ok: Boolean,
    val preferences: String? = null,
    val error: String? = null
)

data class UpdatePreferencesRequest(
    val preferences: String
)

data class ConfigResponse(
    val ok: Boolean,
    val config: Map<String, Any>? = null,
    val error: String? = null
)

data class UpdateConfigRequest(
    val config: Map<String, Any>
)
