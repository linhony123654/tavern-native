package com.tavern.data.model

data class PlayerProfile(
    val id: String,
    val name: String,
    val active: Boolean = false,
    val raw: String? = null
)

data class PlayerProfilesResponse(
    val ok: Boolean,
    val profiles: List<PlayerProfile>? = null,
    val error: String? = null
)

data class SwitchPlayerRequest(
    val id: String
)

data class PlayerProfileDetail(
    val id: String,
    val name: String,
    val occupation: String? = null,
    val age: String? = null,
    val appearance: String? = null,
    val background: String? = null,
    val relationships: String? = null,
    val raw: String? = null
)

data class UpdatePlayerRequest(
    val id: String,
    val raw: String
)

data class NewPlayerRequest(
    val id: String,
    val raw: String
)

data class DeletePlayerRequest(
    val id: String
)
