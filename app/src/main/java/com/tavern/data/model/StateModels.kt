package com.tavern.data.model

data class GameState(
    val time: String? = null,
    val env: String? = null,
    val world: String? = null,
    val location: String? = null,
    val weather: String? = null,
    val temp: String? = null,
    val player: String? = null,
    val npcs: List<Npc> = emptyList(),
    val events: List<Event> = emptyList(),
    val hooks: List<Hook> = emptyList(),
    val relations: List<Relation> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val intimacy: Map<String, Any>? = null,
    val customStatus: Boolean? = null,
    val lastLoreReads: LoreReadInfo? = null,
    val lastPrefsUsed: PrefsUsedInfo? = null
)

data class Npc(
    val name: String,
    val body: List<BodyPart> = emptyList(),
    val outfit: List<OutfitSlot> = emptyList(),
    val affinity: Int? = null,
    val gone: Any? = null,
    val important: Boolean? = null,
    val present: Boolean? = null
)

data class BodyPart(
    val part: String,
    val status: String
)

data class OutfitSlot(
    val slot: String,
    val worn: Boolean,
    val item: String? = null
)

data class Event(
    val time: String,
    val summary: String,
    val actors: List<String> = emptyList(),
    val type: String = ""
)

data class Hook(
    val id: String,
    val content: String,
    val plantedAt: String,
    val status: String
)

data class Relation(
    val from: String,
    val to: String,
    val type: String,
    val label: String? = null
)

data class InventoryItem(
    val name: String,
    val count: Int? = null,
    val desc: String? = null
)

data class LoreReadInfo(
    val time: String? = null,
    val files: List<LoreReadFile> = emptyList()
)

data class LoreReadFile(
    val file: String,
    val note: String? = null
)

data class PrefsUsedInfo(
    val time: String? = null,
    val items: List<String> = emptyList()
)
