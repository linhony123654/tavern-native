package com.tavern.data.model

data class TablesResponse(
    val ok: Boolean = false,
    val tables: Map<String, List<Map<String, Any>>>? = null
)

data class SaveTablesRequest(
    val character: String,
    val archive: String = "current",
    val tables: Map<String, List<Map<String, Any>>>
)
