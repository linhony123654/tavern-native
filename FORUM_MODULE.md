# Tavern 论坛模块开发文档

> 记录人：Kimi Code CLI  
> 创建时间：2026-05-23  
> 状态：App 端全部 UI 与导航已完成（10 个页面），等待后端 API 实现  

---

## 一、模块概述

论坛是 Tavern App 的嵌入式子模块，**纯 AI 模拟论坛**：所有帖子、评论、用户均由 DeepSeek API 根据配置的主题和提示词自动生成。真人用户可以点赞、评论、收藏，也可以触发 AI 批量生成新帖子。

设计风格参考小红书：双列瀑布流、帖子详情页、消息通知中心、个人主页。

---

## 二、已完成的 App 端文件

### 新增文件（10 个）

| 文件路径 | 说明 |
|----------|------|
| `FORUM_API.md` | 后端接口详细文档（17 个接口 + DeepSeek 调用示例） |
| `app/src/main/java/com/tavern/data/model/ForumModels.kt` | 论坛数据模型（请求/响应/实体类） |
| `app/src/main/java/com/tavern/ui/forum/ForumViewModel.kt` | 论坛 ViewModel，管理所有 UI 状态和业务逻辑 |
| `app/src/main/java/com/tavern/ui/forum/ForumHomeScreen.kt` | 论坛首页：顶部标题 + 标签筛选 + 双列瀑布流 + 底部 Tab Bar |
| `app/src/main/java/com/tavern/ui/forum/ForumPostScreen.kt` | 帖子详情：作者信息/图片轮播/正文/标签/评论列表/底部互动栏 |
| `app/src/main/java/com/tavern/ui/forum/ForumMessageScreen.kt` | 消息列表：快捷入口（赞/关注/评论）+ 类型筛选 + 消息列表 |
| `app/src/main/java/com/tavern/ui/forum/ForumProfileScreen.kt` | 个人主页：深色头部/统计/快捷卡片/Tab切换（笔记/评论/收藏/赞过） |
| `app/src/main/java/com/tavern/ui/forum/ForumSearchScreen.kt` | 搜索页：搜索栏 + 历史记录 + 热门搜索 + 结果列表 |
| `app/src/main/java/com/tavern/ui/forum/ForumPublishScreen.kt` | 发布页：标题/正文/图片描述/标签输入 + 发布按钮 |
| `app/src/main/java/com/tavern/ui/forum/ForumConfigScreen.kt` | 论坛配置页：基础配置 + 6 个 AI 提示词模块开关与编辑器 |
| `app/src/main/java/com/tavern/ui/forum/ForumPromptDefaults.kt` | 8 个模块的默认 prompt 内容常量（含自动回复+输出格式规范） |
| `app/src/main/java/com/tavern/ui/forum/UserRoleBadge.kt` | 用户角色标签组件：4 种角色 + 独立配色 |

### 修改文件（4 个）

| 文件路径 | 修改内容 |
|----------|---------|
| `app/src/main/java/com/tavern/ui/navigation/Screen.kt` | 新增 5 个论坛路由：`ForumHome`、`ForumPost`、`ForumMessages`、`ForumProfile`、`ForumConfig` |
| `app/src/main/java/com/tavern/ui/navigation/TavernNavHost.kt` | 接入全部论坛页面导航；ForumHome 搜索/发布/配置按钮接入对应页面 |
| `app/src/main/java/com/tavern/data/api/TavernApi.kt` | 追加 17 个论坛 Retrofit 接口 |
| `app/src/main/java/com/tavern/ui/chat/ChatScreen.kt` | 论坛按钮点击从 `onNavigateBack()` 改为 `onNavigateToForum()` |

---

## 三、数据模型速查

```kotlin
// 核心实体
data class ForumPost(
    val id: String,
    val title: String,
    val content: String,
    val images: List<String>,
    val author: ForumUser,
    val tags: List<String>,
    val likes: Int,
    val comments: Int,
    val collects: Int,
    val createdAt: String,
    val isLiked: Boolean = false,
    val isCollected: Boolean = false
)

data class ForumUser(
    val id: String,
    val name: String,
    val avatar: String,
    val bio: String? = null,
    val following: Int = 0,
    val followers: Int = 0,
    val likesReceived: Int = 0,
    val isFollowing: Boolean = false
)

data class ForumComment(
    val id: String,
    val author: ForumUser,
    val content: String,
    val likes: Int = 0,
    val createdAt: String,
    val isLiked: Boolean = false,
    val replies: List<ForumComment> = emptyList(),
    val replyCount: Int = 0,
    val replyTo: String? = null
)

data class ForumMessage(
    val id: String,
    val type: String,      // like / comment / follow / system
    val title: String,
    val content: String,
    val targetId: String? = null,
    val sender: ForumUser? = null,
    val unread: Boolean = true,
    val createdAt: String
)

data class ForumConfig(
    val theme: String = "",
    val prompt: String = "",
    val model: String = "deepseek-chat",
    val postCount: Int = 0,
    val autoGenerate: Boolean = false,
    val generateInterval: Int = 3600
)
```

---

## 四、导航结构

```
ChatScreen（菜单）
  └── 点击「论坛」→ ForumHome
        ├── 点击帖子卡片 → ForumPost（参数: postId）
        │       └── 点击作者头像 → ForumProfile（参数: userId）
        ├── 点击顶部「搜索」→ ForumSearch
        ├── 点击底部「市集」→ ForumConfig
        ├── 点击底部「+」→ ForumPublish
        ├── 点击底部「消息」→ ForumMessages
        └── 点击底部「我」→ ForumProfile（参数: "me"）
```

路由定义：
- `forum/home` → ForumHome
- `forum/post/{postId}` → ForumPost
- `forum/messages` → ForumMessages
- `forum/profile/{userId}` → ForumProfile
- `forum/config` → ForumConfig
- `forum/search` → ForumSearch
- `forum/publish` → ForumPublish

---

## 五、页面功能说明

### ForumHomeScreen（首页）
- **Header**：返回按钮 + "发现"标题 + 搜索按钮
- **TagChips**：横向滚动标签栏（全部/足球/科技/美食/旅行/生活/游戏），点击筛选帖子
- **瀑布流**：`LazyVerticalGrid(2列)`，无限滚动加载（距底部 4 项时触发下一页）
- **帖子卡片**：封面图（或首字母占位）+ 标题 + 作者头像/名字 + 点赞数
- **底部 Tab Bar**：首页 / 市集 / +发布 / 消息（带未读角标）/ 我
- **空状态**：显示「AI 生成帖子」按钮

### ForumPostScreen（帖子详情）
- **Header**：返回 + 作者头像/名字 + 关注按钮 + 分享
- **图片区**：横向滚动的图片列表（多张时）
- **内容区**：标题 + 正文 + 话题标签 + 发布时间
- **统计栏**：赞 / 收藏 / 评论 数量
- **评论列表**：头像 + 昵称 + 内容 + 时间 + 回复按钮 + 点赞 + 展开子回复
- **底部互动栏**：评论输入框（带发送按钮）+ 点赞/收藏/评论数

### ForumMessageScreen（消息）
- **Header**：返回 + "消息"标题 + 搜索/添加按钮
- **快捷入口**：赞和收藏 / 新增关注 / 评论和@（带未读角标）
- **筛选栏**：全部 / 赞和收藏 / 评论 / 关注 / 系统通知
- **消息列表**：头像/图标 + 标题 + 内容摘要 + 时间 + 未读红点

### ForumProfileScreen（个人主页）
- **头部**：深色背景 + 返回/编辑按钮 + 大头像 + 昵称 + 简介
- **统计栏**：关注数 / 粉丝数 / 获赞与收藏数
- **快捷卡片**：浏览记录 / 创作大赛 / 群聊
- **Tab 栏**：笔记 / 评论 / 收藏 / 赞过
- **笔记网格**：双列图片瀑布流，空状态时显示「去发布」按钮

### ForumSearchScreen（搜索）
- **搜索栏**：返回按钮 + 圆角搜索输入框（支持清除）
- **历史搜索**：本地缓存的最近搜索词，可逐条删除或一键清空
- **热门搜索**：预置热门话题标签（苏超/AI/旅行/职场/流浪猫/江苏）
- **搜索结果**：从当前帖子列表中本地过滤（标题/正文/标签/作者匹配），显示缩略卡片
- **空状态**：放大镜图标 + "没有找到相关帖子"

### ForumPublishScreen（发布笔记）
- **标题输入**：大字标题框，占位提示"填写标题会有更多赞哦~"
- **正文输入**：多行文本框，占位提示"添加正文"
- **图片描述**：支持添加最多 9 条图片描述（每张配序号 + 删除按钮），纯文字模拟图片
- **话题标签**：输入框 + 添加按钮，标签以 Chip 形式展示，支持删除
- **发布按钮**：右上角，标题和正文均非空时高亮可点击
- **放弃提示**：编辑状态下返回时弹出确认对话框

### ForumConfigScreen（论坛配置）
- **基础配置**：主题、AI 提示词、模型选择（deepseek-chat 等）、自动生成开关、生成间隔
- **AI 提示词模块**：6 个可开关的模块卡片
  - 每个模块有启用 Switch + 编辑按钮
  - 展开后显示多行文本编辑器，可自由修改 prompt 内容
  - 支持"恢复默认"一键还原
  - 已自定义的模块显示"已自定义"标签
- **AI 生成按钮**：手动触发 `POST /api/forum/generate`，生成新帖子
- **保存配置**：将完整配置（含模块）通过 `POST /api/forum/config` 提交到后端

---

## 六、后端 API 概览

完整文档见 `FORUM_API.md`。核心接口：

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/forum/config` | 获取论坛配置（主题/提示词/模型） |
| POST | `/api/forum/config` | 更新论坛配置 |
| POST | `/api/forum/generate` | **触发 AI 生成帖子**（调用 DeepSeek） |
| GET | `/api/forum/posts` | 帖子列表（分页+标签筛选） |
| GET | `/api/forum/posts/{id}` | 帖子详情 |
| POST | `/api/forum/posts/{id}/like` | 点赞帖子 |
| POST | `/api/forum/posts/{id}/collect` | 收藏帖子 |
| GET | `/api/forum/posts/{id}/comments` | 评论列表 |
| POST | `/api/forum/posts/{id}/comments` | 发表评论 |
| POST | `/api/forum/comments/{id}/like` | 点赞评论 |
| GET | `/api/forum/messages` | 消息列表 |
| POST | `/api/forum/messages/read-all` | 全部已读 |
| GET | `/api/forum/user/{id}/profile` | 用户主页 |
| POST | `/api/forum/user/{id}/follow` | 关注用户 |
| GET | `/api/forum/search` | 搜索帖子 |
| GET | `/api/forum/user/role` | 获取当前用户论坛角色 |
| POST | `/api/forum/user/role` | 设置当前用户论坛角色（admin 可设置任意用户） |

---

## 七、关键设计决策

### 1. 论坛开关与角色控制可见性
- 在 `AppSettings` 中添加 `forumEnabled: Boolean? = false` 和 `forumRole: String? = "普通用户"`
- **论坛角色**：普通用户 / 会员 / 超级会员 / 管理员，每个角色有独立的配色标签
- 角色存储在后端 `user_configs` 表的 `config_json.forumRole` 字段中
- `/api/auth/me` 现在额外返回 `forumRole`
- App 设置面板中可直接切换自己的论坛角色（Chip 组选择）
- 在 `SettingsPanel` 中新增「论坛功能」Switch
- 开关状态通过 `ApiClient` 的 DataStore 本地持久化（`FORUM_ENABLED_KEY`）
- 只有在设置中开启后，ChatScreen 的 ActionMenuOverlay 才显示「论坛」按钮

### 2. AI 生成流程
- App 端：用户在 ForumHome 空状态点击「AI 生成帖子」，或在配置页设置主题/提示词后触发
- **App 端直接调用 AI API**：ForumViewModel 读取用户在设置中配置的外部 API（apiKey + baseUrl + model），拼接 system prompt（8 个模块），调用 `/chat/completions`
- **Prompt 拼接顺序**：输出格式规范 → 全局约束 → 社区氛围 → 帖子类型 → 用户画像 → 互动规则 → 时间线 → 自动回复
- 解析 AI 返回的 JSON 数组，映射为 ForumPost 对象，插入帖子列表顶部
- 生成内容：标题（15字内）+ 正文（100-300字）+ 3-5 个话题标签 + 模拟作者 + 模拟点赞/评论数

### 3. 用户身份
- 论坛复用 Tavern 现有的登录态（`tavern_key` cookie）
- AI 生成的帖子使用模拟用户（`ai_user_N`），真人用户操作使用真实用户 ID
- 个人主页的 "me" 为特殊标识，表示当前登录用户自己

### 4. 图片处理
- 帖子图片由后端生成或托管，返回 URL 列表
- App 端使用 Coil (`AsyncImage`) 加载
- 无图片时显示首字母占位背景

---

## 八、待办事项

### App 端待办
- [x] **ForumConfigScreen**：论坛配置页面 UI（主题/提示词/模型/自动生成 + 6 个 AI 模块开关与编辑器）✅
- [x] **市集页面**：底部 Tab Bar 的「市集」已接入 ForumConfig ✅
- [x] **发布页面**：底部 Tab Bar 的「+」已接入 ForumPublish ✅
- [x] **搜索功能**：ForumHome 搜索按钮已接入 ForumSearch ✅
- [ ] **分享功能**：ForumPost 的分享按钮未实现
- [x] **评论回复**：点击评论「回复」→ 底部输入框显示"回复 @xxx" → 发送楼中楼评论 → AI 自动生成后续评论 ✅
- [ ] **图片上传**：真人用户发布帖子时的图片上传
- [x] **编译验证**：全部 Kotlin 编译通过，APK 19MB ✅

### 后端已完成 ✅
- [x] **论坛角色 API**：`GET/POST /api/forum/user/role`、`GET /api/forum/user/{id}/profile`、`/api/auth/me` 扩展 forumRole
- [x] **论坛配置 API**：`GET/POST /api/forum/config`（含 8 个 AI 模块字段）
- [x] **帖子 CRUD**：`GET /api/forum/posts`、`GET /api/forum/posts/{id}`、`POST /api/forum/posts/{id}/like`、`POST /api/forum/posts/{id}/collect`
- [x] **评论 CRUD**：`GET/POST /api/forum/posts/{id}/comments`、`POST /api/forum/comments/{id}/like`
- [x] **消息系统**：`GET /api/forum/messages`、`POST /api/forum/messages/{id}/read`、`POST /api/forum/messages/read-all`
- [x] **用户关注**：`GET /api/forum/user/{id}/posts`、`POST /api/forum/user/{id}/follow`
- [x] **搜索**：`GET /api/forum/search`
- [x] **Seed 接口**：`POST /api/forum/seed`（初始化示例数据）
- [x] **6 张数据库表**：`forum_posts`、`forum_comments`、`forum_likes`、`forum_collects`、`forum_follows`、`forum_messages`

### 后端待办
- [ ] App 端直接调用 DeepSeek/OpenAI API 生成帖子（已接入，等待用户配置 API Key）

---

## 九、快速参考：添加新论坛页面

1. 在 `Screen.kt` 添加新路由
2. 在 `TavernApi.kt` 添加新接口（如需要）
3. 在 `ForumModels.kt` 添加新数据类（如需要）
4. 在 `ForumViewModel.kt` 添加业务逻辑
5. 创建新的 `ForumXxxScreen.kt`
6. 在 `TavernNavHost.kt` 的 `composable` 块中注册页面

---

## 十、相关文件路径汇总

```
tavern-native/
├── FORUM_API.md                          # 后端接口文档
├── FORUM_MODULE.md                       # 本文档
├── app/src/main/java/com/tavern/
│   ├── data/
│   │   ├── api/TavernApi.kt              # 追加论坛 Retrofit 接口
│   │   └── model/
│   │       ├── SettingsModels.kt         # AppSettings 新增 forumEnabled
│   │       └── ForumModels.kt            # 论坛数据模型
│   └── ui/
│       ├── navigation/
│       │   ├── Screen.kt                 # 论坛路由定义
│       │   └── TavernNavHost.kt          # 导航接入
│       ├── chat/ChatScreen.kt            # 菜单论坛按钮跳转
│       └── forum/
│           ├── ForumViewModel.kt         # 业务逻辑
│           ├── ForumHomeScreen.kt        # 首页瀑布流
│           ├── ForumPostScreen.kt        # 帖子详情
│           ├── ForumMessageScreen.kt     # 消息列表
│           ├── ForumProfileScreen.kt     # 个人主页
│           ├── ForumSearchScreen.kt      # 搜索页
│           ├── ForumPublishScreen.kt     # 发布页
│           ├── ForumConfigScreen.kt      # 论坛配置页
│           └── UserRoleBadge.kt          # 用户角色标签
```
