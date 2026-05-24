package com.tavern.data.model

data class CharacterInfo(
    val name: String,
    val desc: String
)

data class CharacterListItem(
    val id: String,
    val name: String
)

data class CharacterListResponse(
    val ok: Boolean,
    val characters: List<CharacterListItem>? = null,
    val error: String? = null
)

data class CurrentCharacterResponse(
    val ok: Boolean,
    val id: String? = null
)

data class SwitchCharacterRequest(
    val id: String
)

data class SwitchCharacterResponse(
    val ok: Boolean,
    val id: String? = null,
    val character: CharacterInfo? = null,
    val subproject: Boolean? = null,
    val error: String? = null
)

data class DeleteCharacterRequest(
    val id: String
)

data class CharacterCardData(
    val name: String = "",
    val description: String? = null,
    val first_mes: String? = null,
    val scenario: String? = null,
    val personality: String? = null,
    val mes_example: String? = null,
    val creator_notes: String? = null,
    val alternate_greetings: List<String>? = null
)

data class CharacterCardResponse(
    val ok: Boolean,
    val card: CharacterCardData? = null,
    val error: String? = null
)

data class UpdateCharacterCardRequest(
    val id: String,
    val name: String,
    val description: String? = null,
    val personality: String? = null,
    val scenario: String? = null,
    val first_mes: String? = null,
    val mes_example: String? = null,
    val creator_notes: String? = null
)
