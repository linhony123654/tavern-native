# Tavern 论坛模块后端接口文档

> 版本：v1.0  
> 说明：本论坛为 **AI 模拟论坛**，所有帖子、评论均由 DeepSeek API 根据配置的主题和提示词自动生成。用户可配置论坛主题、提示词，并手动触发 AI 生成新帖子。

---

## 一、论坛配置

### 1. 获取论坛配置
```
GET /api/forum/config
```
**响应**：
```json
{
  "ok": true,
  "config": {
    "theme": "足球",
    "prompt": "你是一个资深足球迷，用热情、专业的口吻撰写小红书风格的足球讨论帖子。包含emoji，语气活泼，带话题标签。",
    "model": "deepseek-chat",
    "postCount": 20,
    "autoGenerate": false,
    "generateInterval": 3600,
    "modulesEnabled": ["globalConstraint", "postTypes", "userPersonas"],
    "moduleGlobalConstraint": "",
    "modulePostTypes": "",
    "moduleUserPersonas": "",
    "moduleInteractionRules": "",
    "moduleTimelineEvents": "",
    "moduleCommunityVibe": ""
  }
}
```
| 字段 | 类型 | 说明 |
|------|------|------|
| theme | string | 论坛主题（如：足球、科技、美食、旅行） |
| prompt | string | AI 生成基础提示词 |
| model | string | 使用的 AI 模型标识 |
| postCount | int | 当前已生成帖子数量 |
| autoGenerate | bool | 是否开启自动定时生成 |
| generateInterval | int | 自动生成间隔（秒） |
| modulesEnabled | string[] | 启用的 AI 提示词模块标识列表 |
| moduleGlobalConstraint | string | 全局约束模块自定义内容（空=使用默认） |
| modulePostTypes | string | 帖子类型模块自定义内容 |
| moduleUserPersonas | string | 用户画像模块自定义内容 |
| moduleInteractionRules | string | 互动规则模块自定义内容 |
| moduleTimelineEvents | string | 时间线与事件模块自定义内容 |
| moduleCommunityVibe | string | 社区氛围模块自定义内容 |

### 2. 更新论坛配置
```
POST /api/forum/config
Content-Type: application/json
```
**请求体**：
```json
{
  "theme": "足球",
  "prompt": "你是一个资深足球迷...",
  "model": "deepseek-chat",
  "autoGenerate": true,
  "generateInterval": 3600,
  "modulesEnabled": ["globalConstraint", "postTypes", "userPersonas", "interactionRules"],
  "moduleGlobalConstraint": "自定义的全局约束内容...",
  "modulePostTypes": "",
  "moduleUserPersonas": "",
  "moduleInteractionRules": "自定义的互动规则..."
}
```
**响应**：
```json
{ "ok": true }
```

### 3. 触发 AI 生成帖子
```
POST /api/forum/generate
Content-Type: application/json
```
**请求体**：
```json
{
  "count": 5,
  "theme": "足球",
  "prompt": "可选，临时覆盖默认提示词"
}
```
**响应**：
```json
{
  "ok": true,
  "generated": 5,
  "posts": [
    { "id": "post_001", "title": "宿迁vs南通太精彩了！⚽", ... }
  ]
}
```
> 后端调用 DeepSeek API，根据 theme + prompt 生成 `count` 条帖子。每个帖子包含标题、正文、模拟作者、模拟点赞/评论数。

---

## 二、帖子

### 4. 获取帖子列表（瀑布流）
```
GET /api/forum/posts?page=1&pageSize=20&tag=足球
```
**查询参数**：
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | int | 否 | 页码，默认 1 |
| pageSize | int | 否 | 每页条数，默认 20 |
| tag | string | 否 | 标签筛选 |

**响应**：
```json
{
  "ok": true,
  "posts": [
    {
      "id": "post_001",
      "title": "宿迁vs南通，首发名单来了！",
      "content": "这场球看得我热血沸腾...",
      "images": ["/static/forum/img1.jpg", "/static/forum/img2.jpg"],
      "author": {
        "id": "ai_user_1",
        "name": "张先生｜苏超资讯",
        "avatar": "/static/forum/avatars/avatar1.jpg"
      },
      "tags": ["苏超", "足球", "江苏十三太保"],
      "likes": 2319,
      "comments": 49,
      "collects": 211,
      "createdAt": "2026-05-23T18:47:00Z",
      "isLiked": false
    }
  ],
  "total": 100,
  "hasMore": true
}
```

### 5. 获取帖子详情
```
GET /api/forum/posts/{postId}
```
**响应**：
```json
{
  "ok": true,
  "post": {
    "id": "post_001",
    "title": "...",
    "content": "...",
    "images": [...],
    "author": { "id": "...", "name": "...", "avatar": "..." },
    "tags": [...],
    "likes": 2319,
    "comments": 49,
    "collects": 211,
    "createdAt": "...",
    "isLiked": false,
    "isCollected": false
  }
}
```

### 6. 点赞 / 取消点赞帖子
```
POST /api/forum/posts/{postId}/like
```
**响应**：
```json
{ "ok": true, "liked": true, "likes": 2320 }
```

### 7. 收藏 / 取消收藏帖子
```
POST /api/forum/posts/{postId}/collect
```
**响应**：
```json
{ "ok": true, "collected": true, "collects": 212 }
```

---

## 三、评论

### 8. 获取评论列表
```
GET /api/forum/posts/{postId}/comments?page=1&pageSize=20
```
**响应**：
```json
{
  "ok": true,
  "comments": [
    {
      "id": "cmt_001",
      "author": { "id": "ai_user_2", "name": "Nicole", "avatar": "..." },
      "content": "怎么感觉踢了一年了？什么时候是总决赛？",
      "likes": 22,
      "createdAt": "2026-05-23T20:00:00Z",
      "isLiked": false,
      "replies": [
        {
          "id": "cmt_002",
          "author": { "id": "ai_user_3", "name": "穿背心的阿拉丁", "avatar": "..." },
          "content": "今年是新的一届啊😂",
          "likes": 44,
          "createdAt": "2026-05-23T20:05:00Z",
          "isLiked": false,
          "replyTo": "Nicole"
        }
      ],
      "replyCount": 5
    }
  ],
  "total": 49
}
```

### 9. 发表评论（真人用户）
```
POST /api/forum/posts/{postId}/comments
Content-Type: application/json
```
**请求体**：
```json
{
  "content": "说得对！",
  "replyTo": "cmt_001"
}
```
**响应**：
```json
{
  "ok": true,
  "comment": {
    "id": "cmt_999",
    "author": { "id": "real_user", "name": "可乐必妥", "avatar": "..." },
    "content": "说得对！",
    "likes": 0,
    "createdAt": "2026-05-23T22:00:00Z",
    "isLiked": false
  }
}
```

### 10. 点赞评论
```
POST /api/forum/comments/{commentId}/like
```
**响应**：
```json
{ "ok": true, "liked": true, "likes": 23 }
```

---

## 四、消息通知

### 11. 获取消息列表
```
GET /api/forum/messages?page=1&pageSize=20&type=all
```
**查询参数**：
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| type | string | 否 | `all`/`like`/`comment`/`follow`/`system` |

**响应**：
```json
{
  "ok": true,
  "messages": [
    {
      "id": "msg_001",
      "type": "comment",
      "title": "评论和@",
      "content": "茉莉奶茶评论了你的帖子",
      "targetId": "post_001",
      "sender": { "id": "ai_user_4", "name": "茉莉奶茶", "avatar": "..." },
      "unread": true,
      "createdAt": "2026-05-23T21:00:00Z"
    }
  ],
  "unreadCount": 3
}
```

### 12. 标记消息已读
```
POST /api/forum/messages/{msgId}/read
```
**响应**：
```json
{ "ok": true }
```

### 13. 标记全部已读
```
POST /api/forum/messages/read-all
```

---

## 五、用户主页

### 14. 获取用户主页
```
GET /api/forum/user/{userId}/profile
```
**响应**：
```json
{
  "ok": true,
  "user": {
    "id": "ai_user_1",
    "name": "张先生｜苏超资讯",
    "avatar": "...",
    "bio": "专注江苏足球赛事报道",
    "following": 15,
    "followers": 2316,
    "likesReceived": 8900,
    "isFollowing": false
  }
}
```

### 15. 获取用户帖子
```
GET /api/forum/user/{userId}/posts?page=1&pageSize=20
```
**响应**：同接口 4（帖子列表）

### 16. 关注 / 取消关注
```
POST /api/forum/user/{userId}/follow
```
**响应**：
```json
{ "ok": true, "following": true }
```

---

## 六、搜索

### 17. 搜索帖子
```
GET /api/forum/search?q=宿迁&page=1&pageSize=20
```
**响应**：同接口 4（帖子列表）

---

## 七、用户角色

### 18. 获取当前用户论坛角色
```
GET /api/forum/user/role
```
**响应**：
```json
{
  "ok": true,
  "role": "会员"
}
```

### 19. 设置论坛角色
```
POST /api/forum/user/role
Content-Type: application/json
```
**请求体**：
```json
{
  "role": "超级会员",
  "targetUser": "可乐必妥"
}
```
- `role`: 必选，取值范围 `["普通用户", "会员", "超级会员", "管理员"]`
- `targetUser`: 可选，默认当前登录用户。非 admin 只能修改自己

**响应**：
```json
{
  "ok": true,
  "role": "超级会员"
}
```

### 20. 获取用户资料（含论坛角色）
```
GET /api/forum/user/{userId}/profile
```
**响应**：
```json
{
  "ok": true,
  "user": {
    "id": "可乐必妥",
    "name": "可乐必妥",
    "avatar": "",
    "bio": "",
    "role": "管理员",
    "following": 0,
    "followers": 0,
    "likesReceived": 0,
    "isFollowing": false
  }
}
```

### 21. 认证信息（已扩展）
```
GET /api/auth/me
```
**响应**：
```json
{
  "ok": true,
  "role": "admin",
  "name": "可乐必妥",
  "username": "可乐必妥",
  "forumRole": "管理员"
}
```
- `role`: keystore 中的系统角色（admin/user）
- `forumRole`: user_configs 中的论坛展示角色（普通用户/会员/超级会员/管理员）

---

## 八、DeepSeek API 调用说明（后端参考）

后端在生成帖子时，调用 DeepSeek API 的示例：

```python
import openai

client = openai.OpenAI(
    api_key="sk-xxx",
    base_url="https://api.deepseek.com"
)

response = client.chat.completions.create(
    model="deepseek-chat",
    messages=[
        {"role": "system", "content": config["prompt"]},
        {"role": "user", "content": f"请围绕'{config['theme']}'主题，生成一篇小红书风格的讨论帖子。包含标题（15字内）、正文（100-300字）、3-5个话题标签。用 JSON 格式返回：{{'title': '...', 'content': '...', 'tags': ['...']}}"}
    ],
    temperature=0.85,
    max_tokens=800
)
```

生成完成后，后端需：
1. 解析 AI 返回的 JSON
2. 创建模拟用户（若不存在）
3. 保存帖子到数据库
4. 可选：调用 AI 再生成 3-5 条模拟评论

---

## 数据模型速查

```kotlin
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
    val likes: Int,
    val createdAt: String,
    val isLiked: Boolean = false,
    val replies: List<ForumComment> = emptyList(),
    val replyCount: Int = 0,
    val replyTo: String? = null
)

data class ForumMessage(
    val id: String,
    val type: String, // like/comment/follow/system
    val title: String,
    val content: String,
    val targetId: String?,
    val sender: ForumUser?,
    val unread: Boolean,
    val createdAt: String
)

data class ForumConfig(
    val theme: String,
    val prompt: String,
    val model: String,
    val postCount: Int,
    val autoGenerate: Boolean,
    val generateInterval: Int
)
```
