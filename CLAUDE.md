# CLAUDE.md

This file provides guidance when working on the Tavern native Android client.

## Project Overview

Tavern-native is a pure native Android client for the Tavern AI role-play system. It connects to a Flask backend at `68.64.177.40:8848` (configurable) and provides the full feature set: character selection, chat, side panels (NPCs, events, lore, inventory, settings, etc.), memory tables, and an admin dashboard.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose (Material 3)
- **Navigation**: Jetpack Navigation Compose
- **Network**: Retrofit 2 + OkHttp + Gson
- **Local Storage**: DataStore Preferences
- **Async**: Kotlin Coroutines + Flow
- **Build**: Gradle (Kotlin DSL)

## Build & Deploy

```bash
export JAVA_HOME=/home/kelebituo/jdk
/home/kelebituo/gradle/bin/gradle assembleDebug

# APK output
app/build/outputs/apk/debug/app-debug.apk
# Copy to resources
cp app/build/outputs/apk/debug/app-debug.apk /home/kelebituo/资源文件夹/tavern-native.apk
```

## Versioning

Version is defined in `app/build.gradle.kts`:
```kotlin
versionCode = 8      # Increment for every release
versionName = "1.3.1" # User-visible version
```

Bump `versionCode` on every APK release so Android treats it as an update.

## Project Structure

```
tavern-native/
├── app/src/main/java/com/tavern/
│   ├── MainActivity.kt              # Entry point, sets up NavHost
│   ├── TavernApplication.kt         # Application class
│   ├── data/
│   │   ├── api/
│   │   │   ├── TavernApi.kt         # Retrofit interface (~30 endpoints)
│   │   │   └── ApiClient.kt         # Singleton OkHttp + auth interceptor
│   │   └── model/                   # All data classes
│   └── ui/
│       ├── navigation/
│       │   ├── TavernNavHost.kt     # Route definitions
│       │   └── Screen.kt            # Sealed class for routes
│       ├── login/                   # LoginScreen + LoginViewModel
│       ├── home/                    # Character grid + import/delete
│       ├── chat/                    # ChatScreen + ChatViewModel + ChatInputBar
│       ├── components/              # MessageBubble, StatusBar
│       ├── panels/                  # Bottom sheet panels (see below)
│       ├── tables/                  # TableManager (memory tables singleton)
│       ├── theme/                   # Color, Theme, Type
│       ├── admin/                   # Admin dashboard
│       └── forum/                   # Forum screens + ViewModel
```

## Critical: ApiClient Singleton

`ApiClient` is a **singleton** (`getInstance(context)`) that holds the auth state. All ViewModels must use:

```kotlin
private val apiClient = ApiClient.getInstance(application)
```

**Never** call `ApiClient(application)` directly — it creates a separate instance without the saved API key, causing auth failures (the backend returns HTML redirect instead of JSON, leading to "malformed JSON" errors).

The auth cookie is injected via OkHttp interceptor:
```kotlin
request.addHeader("Cookie", "tavern_key=$currentApiKey")
```

## Backend Auth

- Login sends `POST /api/auth/verify` with the API key
- On success, the key is saved to DataStore and set on the singleton
- All subsequent requests include `Cookie: tavern_key=xxx`
- The backend reads `request.cookies.get("tavern_key")` in Flask

## Key Patterns

1. **Polling**: ChatViewModel polls `GET /data` every 2 seconds via a coroutine Job. Call `stopPolling()` / `startPolling()` when navigating away/returning.

2. **StateFlow + collectAsStateWithLifecycle**: All ViewModels expose `StateFlow<UiState>` and screens collect with `collectAsStateWithLifecycle()`.

3. **Error handling**: Network errors show as Snackbars. Backend errors (`response.body()?.error`) are displayed to the user.

4. **File import**: Character import uses Android Storage Access Framework (`GetContent()`) → copy to cache dir → multipart POST.

5. **External API mode**: When `settings.apiEnabled == true`, chat uses OpenAI-compatible API (stream/non-stream) instead of `/turn`. The system prompt is built by `buildSystemPrompt()`.

6. **Panel pattern**: All panels follow `ModalBottomSheet` or `AlertDialog` pattern. State is managed in ChatUiState with `showXxxPanel: Boolean` + `setShowXxxPanel()` setter. Panel routing is in ChatScreen's `onOpenPanel` lambda.

## Memory Tables System

The memory tables system mirrors the web version's TABLE_MANAGER. It provides a closed loop: AI outputs `<STATE>` blocks → parsed into tables → tables converted to Markdown → injected into system prompt.

### Architecture

- **`TableManager`** (`ui/tables/TableManager.kt`): Singleton object managing table cache, server sync, STATE parsing, Markdown conversion. Uses `tableVersion: StateFlow<Int>` for reactive UI updates.
- **`TableEditorPanel`** (`ui/panels/TableEditorPanel.kt`): Bottom sheet with tab-based editor for all tables.
- **Server sync**: `GET/POST /api/tables` with `character` param. Debounced save (600ms). Uses `__meta` key for table descriptions.

### Preset Tables (10)

| Table | Key | Fields | Source |
|---|---|---|---|
| 人物 | `npcs` | name, present, affinity, body, outfit | STATE block |
| 事件 | `events` | time, type, summary, actors | STATE block |
| 物品 | `inventory` | name, count, desc | STATE block |
| 关系 | `relations` | from, to, type, label | STATE block |
| 场景 | `scene` | world, location, time, weather, env | STATE block |
| 伏笔 | `hooks` | id, content, plantedAt, status | STATE block |
| 主角 | `player` | name, body, outfit | STATE block |
| 备忘 | `memory` | key, value | STATE block + manual |
| 小总结 | `small_summary` | summary | STATE block (每次回复 1-2 句) |
| 大总结 | `big_summary` | summary | System auto-merge (不暴露给 AI) |

### STATE Block Flow

1. AI回复末尾输出 `<STATE>{json}</STATE>`
2. `parseStateBlock()` 解析 JSON
3. `TableManager.applyStateData()` 更新缓存
4. 小总结超过阈值时自动合并为大总结（`checkAutoMergeSummaries()`）
5. `TableManager.scheduleSave()` 持久化到服务器
6. `stripStateBlock()` 移除 STATE 块，不显示给用户
7. 下次对话时 `toMarkdown()` 注入 system prompt

### System Prompt Injection Order

1. **全局铁律** (IRON RULE) — 最高优先级，从 `/api/config` 读取 `tavern_global_iron_rule`
2. **记忆表格** (TABLES) — 所有预设表的 Markdown 表格 + 空表占位
3. **输出格式要求** — STATE 块格式说明 + 字段定义
4. 角色描述 + 角色名称
5. 玩家身份 (PLAYER)
6. 长期记忆 (MEMORY)
7. 背景知识 (LORE)
8. 替换库 (LEARN)
9. 玩家偏好 (PREFERENCES)

### Table Data → Status Panels

`TableManager.toGameState()` converts table cache to `GameState` object. ChatViewModel observes `tableVersion` and updates `mergedState` (prefers `/data` state, falls back to table data). All status panels (NPCs, inventory, events, hooks, relations) read from `mergedState`.

## Global Iron Rule

- Stored in server config (`/api/config`, key `tavern_global_iron_rule`), shared with web version
- Edited via SettingsPanel → "全局铁律" button (only when API enabled)
- Injected at top of system prompt, highest priority
- Max 10,000 characters

## Panels (all in `ui/panels/`)

| Panel | File | Purpose |
|---|---|---|
| StatusPanel | `StatusPanel.kt` | +按钮打开：世界/位置/时间/NPC身体服装/物品栏 |
| FloorPanel | `FloorPanel.kt` | 楼层管理器：编号消息列表，点击跳转/删除 |
| NpcProfilePanel | `NpcProfilePanel.kt` | NPC详情：好感度/身体部位/服装穿着状态 |
| InventoryPanel | `InventoryPanel.kt` | 物品栏 |
| EventTimelinePanel | `EventTimelinePanel.kt` | 事件时间线 |
| HookPanel | `HookPanel.kt` | 伏笔管理 |
| RelationPanel | `RelationPanel.kt` | 关系网 |
| LorePanel | `LorePanel.kt` | 背景知识浏览（目录→文件→内容） |
| LoreActivePanel | `LoreActivePanel.kt` | 当前注入背景文件列表+完整内容 |
| ChatHistoryPanel | `ChatHistoryPanel.kt` | 聊天记录：当前对话+归档列表+恢复 |
| ContextStatsPanel | `ContextStatsPanel.kt` | 上下文用量统计 |
| StylePanel | `StylePanel.kt` | 文风设置 |
| PlayerPanel | `PlayerPanel.kt` | 玩家档案：切换/新增/重命名/删除 |
| SettingsPanel | `SettingsPanel.kt` | 偏好设置+API开关+全局铁律入口 |
| ModelPanel | `ModelPanel.kt` | 模型切换+外部API源管理 |
| ArchivePanel | `ArchivePanel.kt` | 归档管理 |
| SearchPanel | `SearchPanel.kt` | 全文搜索 |
| CardEditorPanel | `CardEditorPanel.kt` | 角色卡编辑：名称/描述/开场白/设定 |
| MemoryPanel | `MemoryPanel.kt` | 长期记忆查看（Markdown渲染） |
| LearnPanel | `LearnPanel.kt` | 写作学习：learn.md 替换库+成长档案 |
| TableEditorPanel | `TableEditorPanel.kt` | 记忆表格编辑：标签切换/新增行/编辑/删除/总结设置 |

## Data Models (`data/model/`)

| File | Key Classes |
|---|---|
| `StateModels.kt` | GameState, Npc, BodyPart, OutfitSlot, Event, Hook, Relation, InventoryItem |
| `CharacterModels.kt` | Character, CharacterCard |
| `MessageModels.kt` | Message, GameResponse |
| `SettingsModels.kt` | AppSettings, ApiSource, ConfigResponse, UpdateConfigRequest |
| `TableModels.kt` | TablesResponse, SaveTablesRequest |
| `PlayerModels.kt` | PlayerProfile |
| `ArchiveModels.kt` | ArchiveInfo |
| `CommonModels.kt` | GenericResponse |
| `ForumModels.kt` | ForumPost, ForumConfigResponse, etc. |

## Common Issues

| Symptom | Cause | Fix |
|---------|-------|-----|
| "malformed JSON" on all requests | Auth cookie not sent | Ensure all ViewModels use `ApiClient.getInstance()` |
| Build: `Unresolved reference: context` | ViewModel extends `ViewModel` not `AndroidViewModel` | Change to `AndroidViewModel(application)` |
| Missing icons | `material-icons-extended` not in deps | Already in build.gradle.kts |
| Gradle daemon OOM | Default heap too small | `org.gradle.jvmargs=-Xmx1536m` in gradle.properties |
| Status bar shows no data | Table data not loaded or `notifyChanged()` missing | Check `TableManager.loadFromServer()` calls `notifyChanged()` |
| AI not outputting STATE blocks | Prompt format too vague | Check `toStateFormatString()` includes all tables with field names |

## Network Security

The app communicates over HTTP (not HTTPS) with the VPS. `AndroidManifest.xml` has `android:usesCleartextTraffic="true"` and `network_security_config.xml` allows cleartext traffic.

## Default Config

- Server URL: `http://68.64.177.40:8848`
- API Key: persisted in DataStore, entered on login screen
- Big summary threshold: 10 (configurable in TableEditorPanel settings)
