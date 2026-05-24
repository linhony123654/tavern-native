package com.tavern.ui.tables

import com.tavern.data.api.TavernApi
import com.tavern.data.model.*
import com.google.gson.Gson
import kotlinx.coroutines.*

object TableManager {

    val PRESETS = listOf("npcs", "events", "inventory", "relations", "scene", "hooks", "player", "memory", "small_summary", "big_summary")
    val PRESET_LABELS = mapOf(
        "npcs" to "人物", "events" to "事件", "inventory" to "物品", "relations" to "关系",
        "scene" to "场景", "hooks" to "伏笔", "player" to "主角", "memory" to "备忘",
        "small_summary" to "小总结", "big_summary" to "大总结"
    )
    val PRESET_DESCRIPTIONS = mapOf(
        "npcs" to "当前场景中的角色，包含姓名、在场状态、好感度、身体状态、服装",
        "events" to "已发生的重要事件，按时间记录",
        "inventory" to "玩家持有的物品和数量",
        "relations" to "角色之间的关系类型和备注",
        "scene" to "当前场景的世界、地点、时间、天气、环境",
        "hooks" to "未回收的伏笔和悬念线索",
        "player" to "主角的身体状态和服装",
        "memory" to "需要长期记住的关键信息备忘",
        "small_summary" to "每次回复的简短总结（1-2句话），用于上下文回顾",
        "big_summary" to "当小总结积累到一定数量后合并的大段总结"
    )

    private const val META_KEY = "__meta"

    private val _cache = mutableMapOf<String, MutableList<Map<String, Any>>>()
    private val _descriptions = mutableMapOf<String, String>()
    private var _characterId: String? = null
    private var _saveJob: Job? = null

    // 版本计数器，表格数据变化时递增，供 UI 响应式更新
    private val _tableVersion = kotlinx.coroutines.flow.MutableStateFlow(0)
    val tableVersion: kotlinx.coroutines.flow.StateFlow<Int> = _tableVersion

    // 大总结阈值：小总结超过此数量时自动合并为大总结
    private var _summaryThreshold: Int = 10
    var summaryThreshold: Int
        get() = _summaryThreshold
        set(value) { _summaryThreshold = value.coerceIn(3, 100) }

    private fun notifyChanged() {
        _tableVersion.value++
    }

    fun getTables(): Map<String, List<Map<String, Any>>> = _cache.toMap()

    fun getTable(name: String): List<Map<String, Any>> = _cache[name]?.toList() ?: emptyList()

    fun setTable(name: String, rows: List<Map<String, Any>>) {
        _cache[name] = rows.toMutableList()
        notifyChanged()
    }

    fun deleteTable(name: String) {
        _cache.remove(name)
        _descriptions.remove(name)
        notifyChanged()
    }

    fun clear() {
        _cache.clear()
        _descriptions.clear()
        notifyChanged()
    }

    fun getDescription(name: String): String =
        _descriptions[name] ?: PRESET_DESCRIPTIONS[name] ?: ""

    fun setDescription(name: String, desc: String) {
        _descriptions[name] = desc
    }

    fun createTable(name: String, description: String = ""): Boolean {
        if (name.isBlank() || _cache.containsKey(name)) return false
        _cache[name] = mutableListOf()
        if (description.isNotBlank()) _descriptions[name] = description
        notifyChanged()
        return true
    }

    fun getAllTableNames(): List<String> {
        val ordered = mutableListOf<String>()
        PRESETS.forEach { if (_cache.containsKey(it)) ordered.add(it) }
        _cache.keys.filter { it !in PRESETS && it != META_KEY }.sorted().forEach { ordered.add(it) }
        return ordered
    }

    fun isPreset(name: String): Boolean = name in PRESETS

    fun updateRow(tableName: String, rowIndex: Int, newRow: Map<String, Any>) {
        val rows = _cache[tableName] ?: return
        if (rowIndex in rows.indices) {
            rows[rowIndex] = newRow
            notifyChanged()
        }
    }

    fun addRow(tableName: String, row: Map<String, Any>) {
        _cache.getOrPut(tableName) { mutableListOf() }.add(row)
        notifyChanged()
    }

    fun deleteRow(tableName: String, rowIndex: Int) {
        val rows = _cache[tableName] ?: return
        if (rowIndex in rows.indices) {
            rows.removeAt(rowIndex)
            notifyChanged()
        }
    }

    suspend fun loadFromServer(api: TavernApi, characterId: String) {
        _characterId = characterId
        try {
            val response = api.getTables(character = characterId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.ok == true && body.tables != null) {
                    _cache.clear()
                    _descriptions.clear()
                    body.tables.forEach { (name, rows) ->
                        if (name == META_KEY) {
                            for (metaRow in rows) {
                                val tableName = metaRow["table"] as? String ?: continue
                                val desc = metaRow["description"] as? String ?: ""
                                if (desc.isNotBlank()) _descriptions[tableName] = desc
                            }
                        } else {
                            _cache[name] = rows.toMutableList()
                        }
                    }
                }
            }
        } catch (_: Exception) { }
        notifyChanged()
    }

    fun scheduleSave(api: TavernApi) {
        _saveJob?.cancel()
        _saveJob = CoroutineScope(Dispatchers.IO).launch {
            delay(600)
            saveToServer(api)
        }
    }

    suspend fun saveToServer(api: TavernApi) {
        val charId = _characterId ?: return
        try {
            // Build tables map with meta
            val tablesToSend = _cache.toMap().toMutableMap()
            // Add meta entries for tables with descriptions
            val allNames = _cache.keys.filter { it != META_KEY }
            val metaRows = allNames
                .filter { getDescription(it).isNotBlank() }
                .map { mapOf("table" to it as Any, "description" to getDescription(it) as Any) }
            if (metaRows.isNotEmpty()) {
                tablesToSend[META_KEY] = metaRows.toMutableList()
            }
            api.saveTables(SaveTablesRequest(character = charId, tables = tablesToSend))
        } catch (_: Exception) { }
    }

    fun applyStateData(stateData: Map<String, Any>) {
        stateData.forEach { (key, value) ->
            if (key == META_KEY) return@forEach
            if (value is List<*>) {
                val parsed = value.mapNotNull { item ->
                    (item as? Map<*, *>)?.entries?.associate { (k, v) -> k.toString() to (v ?: "") }
                }
                if (key == "small_summary") {
                    // 小总结逐条追加，不删除已有记录
                    val existing = _cache.getOrPut(key) { mutableListOf() }
                    parsed.forEach { newRow ->
                        val summary = newRow["summary"] as? String
                        if (!summary.isNullOrBlank()) {
                            // 去重：如果最后一条内容相同则不追加
                            val last = existing.lastOrNull()?.get("summary") as? String
                            if (last != summary) {
                                existing.add(newRow)
                            }
                        }
                    }
                } else {
                    _cache[key] = parsed.toMutableList()
                }
            }
        }
        // Also extract scene data from state object if present
        val sceneFields = listOf("world", "location", "time", "weather", "env")
        val sceneRow = mutableMapOf<String, Any>()
        sceneFields.forEach { field ->
            val v = stateData[field]
            if (v != null && v is String && v.isNotBlank()) {
                sceneRow[field] = v
            }
        }
        if (sceneRow.isNotEmpty()) {
            _cache["scene"] = mutableListOf(sceneRow)
        }
        // 小总结超过阈值时自动合并为大总结
        checkAutoMergeSummaries()
        notifyChanged()
    }

    fun initFromState(state: com.tavern.data.model.GameState?) {
        if (state == null) return
        if (_cache.containsKey("npcs") && _cache["npcs"]!!.isNotEmpty()) return

        state.npcs.takeIf { it.isNotEmpty() }?.let { npcs ->
            _cache["npcs"] = npcs.map { npc ->
                buildMap {
                    put("name", npc.name)
                    put("present", if (npc.present == true) "是" else "否")
                    npc.affinity?.let { put("affinity", it.toString()) }
                    npc.body.takeIf { it.isNotEmpty() }?.let { parts ->
                        put("body", parts.joinToString("; ") { "${it.part}: ${it.status}" })
                    }
                    npc.outfit.takeIf { it.isNotEmpty() }?.let { slots ->
                        put("outfit", slots.joinToString("; ") { "${it.slot}: ${if (it.worn) it.item ?: "穿着" else "未穿"}" })
                    }
                }
            }.toMutableList()
        }
        state.events.takeIf { it.isNotEmpty() }?.let { events ->
            _cache["events"] = events.map { ev ->
                buildMap {
                    put("time", ev.time)
                    put("type", ev.type)
                    put("summary", ev.summary)
                    if (ev.actors.isNotEmpty()) put("actors", ev.actors.joinToString(", "))
                }
            }.toMutableList()
        }
        state.inventory.takeIf { it.isNotEmpty() }?.let { items ->
            _cache["inventory"] = items.map { item ->
                buildMap {
                    put("name", item.name)
                    item.count?.let { put("count", it.toString()) }
                    item.desc?.let { put("desc", it) }
                }
            }.toMutableList()
        }
        state.relations.takeIf { it.isNotEmpty() }?.let { rels ->
            _cache["relations"] = rels.map { r ->
                buildMap {
                    put("from", r.from)
                    put("to", r.to)
                    put("type", r.type)
                    r.label?.let { put("label", it) }
                }
            }.toMutableList()
        }
        state.hooks.takeIf { it.isNotEmpty() }?.let { hooks ->
            _cache["hooks"] = hooks.map { h ->
                buildMap {
                    put("id", h.id)
                    put("content", h.content)
                    put("plantedAt", h.plantedAt)
                    put("status", h.status)
                }
            }.toMutableList()
        }
        val sceneRow = buildMap {
            state.world?.let { put("world", it) }
            state.location?.let { put("location", it) }
            state.time?.let { put("time", it) }
            state.weather?.let { put("weather", it) }
            state.env?.let { put("env", it) }
        }
        if (sceneRow.isNotEmpty()) {
            _cache["scene"] = mutableListOf(sceneRow)
        }
        notifyChanged()
    }

    // 小总结超过阈值时自动合并为大总结，并清空小总结
    private fun checkAutoMergeSummaries() {
        val smalls = _cache["small_summary"] ?: return
        if (smalls.size < _summaryThreshold) return
        val allText = smalls.mapNotNull { it["summary"] as? String }.joinToString("\n")
        if (allText.isBlank()) return
        val bigs = _cache.getOrPut("big_summary") { mutableListOf() }
        bigs.add(mapOf("summary" to allText))
        _cache["small_summary"] = mutableListOf()
    }

    fun toMarkdown(): String {
        val parts = mutableListOf<String>()
        // 始终列出所有预设表（空表也显示占位）
        val allNames = linkedSetOf<String>()
        allNames.addAll(PRESETS.filter { it != "big_summary" }) // big_summary 不暴露给 AI
        allNames.addAll(_cache.keys.filter { it !in PRESETS && it != META_KEY })
        allNames.forEach { name ->
            val rows = _cache[name] ?: emptyList()
            if (rows.isEmpty()) {
                val label = PRESET_LABELS[name] ?: name
                parts.add("=== $label ===")
                parts.add("（暂无数据）")
                parts.add("")
                return@forEach
            }
            val label = PRESET_LABELS[name] ?: name
            val desc = getDescription(name)
            parts.add("=== $label ===")
            if (desc.isNotBlank()) parts.add("描述：$desc")
            val keys = linkedSetOf<String>()
            rows.forEach { row -> keys.addAll(row.keys) }
            if (keys.isEmpty()) return@forEach
            val keyList = keys.toList()
            parts.add("| ${keyList.joinToString(" | ")} |")
            parts.add("| ${keyList.joinToString(" | ") { "---" }} |")
            rows.forEach { row ->
                val cells = keyList.map { k ->
                    val v = row[k]
                    when (v) {
                        null -> ""
                        is List<*> -> v.joinToString(", ")
                        is Map<*, *> -> v.entries.joinToString(", ") { (mk, mv) -> "$mk:$mv" }
                        else -> v.toString().replace("|", "\\|").replace("\n", " ")
                    }
                }
                parts.add("| ${cells.joinToString(" | ")} |")
            }
            parts.add("")
        }
        return parts.joinToString("\n")
    }

    // 预设表的字段定义
    val PRESET_FIELDS = mapOf(
        "npcs" to "name, present(是/否), affinity(数字), body(部位:状态;...), outfit(部位:衣物/未穿;...)",
        "events" to "time, type, summary, actors",
        "inventory" to "name, count, desc",
        "relations" to "from, to, type, label",
        "scene" to "world, location, time, weather, env",
        "hooks" to "id, content, plantedAt, status",
        "player" to "name, body(部位:状态;...), outfit(部位:衣物/未穿;...)",
        "memory" to "key, value",
        "small_summary" to "summary(1-2句简短总结)",
        "big_summary" to "summary(合并多条小总结的大段总结)"
    )

    fun toStateFormatString(): String {
        // 始终列出所有预设表 + 已有的自定义表（big_summary 由系统管理，不暴露给 AI）
        val allNames = linkedSetOf<String>()
        allNames.addAll(PRESETS.filter { it != "big_summary" })
        allNames.addAll(_cache.keys.filter { it != META_KEY && it !in PRESETS })
        val lines = allNames.joinToString(",\n") { name ->
            val label = PRESET_LABELS[name] ?: name
            val fields = PRESET_FIELDS[name]
            if (name == "scene") {
                "  \"$name\": {${fields ?: "..."}}  /* $label，对象格式 */"
            } else {
                "  \"$name\": [{${fields ?: "..."}}]  /* ${label}表，数组格式，必须输出完整数据 */"
            }
        }
        return "{\n$lines\n}"
    }

    // 将表格缓存转换为 GameState，供状态面板显示
    fun toGameState(): GameState? {
        if (_cache.isEmpty()) return null
        val scene = _cache["scene"]?.firstOrNull()
        return GameState(
            world = scene?.get("world") as? String,
            location = scene?.get("location") as? String,
            time = scene?.get("time") as? String,
            weather = scene?.get("weather") as? String,
            env = scene?.get("env") as? String,
            npcs = (_cache["npcs"] ?: emptyList()).mapNotNull { row ->
                val name = row["name"] as? String ?: return@mapNotNull null
                Npc(
                    name = name,
                    present = (row["present"] as? String) == "是",
                    affinity = (row["affinity"] as? String)?.toIntOrNull(),
                    body = parseBodyParts(row["body"] as? String),
                    outfit = parseOutfitSlots(row["outfit"] as? String)
                )
            },
            events = (_cache["events"] ?: emptyList()).map { row ->
                Event(
                    time = row["time"] as? String ?: "",
                    type = row["type"] as? String ?: "",
                    summary = row["summary"] as? String ?: "",
                    actors = (row["actors"] as? String)?.split(", ")?.map { it.trim() } ?: emptyList()
                )
            },
            inventory = (_cache["inventory"] ?: emptyList()).map { row ->
                InventoryItem(
                    name = row["name"] as? String ?: "",
                    count = (row["count"] as? String)?.toIntOrNull(),
                    desc = row["desc"] as? String
                )
            },
            relations = (_cache["relations"] ?: emptyList()).map { row ->
                Relation(
                    from = row["from"] as? String ?: "",
                    to = row["to"] as? String ?: "",
                    type = row["type"] as? String ?: "",
                    label = row["label"] as? String
                )
            },
            hooks = (_cache["hooks"] ?: emptyList()).map { row ->
                Hook(
                    id = row["id"] as? String ?: "",
                    content = row["content"] as? String ?: "",
                    plantedAt = row["plantedAt"] as? String ?: "",
                    status = row["status"] as? String ?: ""
                )
            }
        )
    }

    private fun parseBodyParts(raw: String?): List<BodyPart> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";").map { it.trim() }.filter { it.isNotBlank() }.map { part ->
            val idx = part.indexOf(":")
            if (idx > 0) BodyPart(part.substring(0, idx).trim(), part.substring(idx + 1).trim())
            else BodyPart(part, "")
        }
    }

    private fun parseOutfitSlots(raw: String?): List<OutfitSlot> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";").map { it.trim() }.filter { it.isNotBlank() }.map { slot ->
            val idx = slot.indexOf(":")
            if (idx > 0) {
                val slotName = slot.substring(0, idx).trim()
                val item = slot.substring(idx + 1).trim()
                OutfitSlot(slot = slotName, worn = item != "未穿", item = if (item != "未穿") item else null)
            } else {
                OutfitSlot(slot = slot, worn = true, item = null)
            }
        }
    }
}
