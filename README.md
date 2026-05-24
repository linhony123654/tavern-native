# Tavern Native / 酒馆安卓客户端

Tavern 的纯原生 Android 客户端，使用 Jetpack Compose 构建，连接 Flask 后端提供完整的角色扮演聊天体验。

## 功能

- **角色选择与切换**：浏览角色卡网格，长按删除，支持 PNG/JSON 导入
- **实时聊天**：收发消息，支持网页/终端双通道输入监听
- **侧滑面板**：NPC 资料、事件时间线、物品栏、关系网、伏笔追踪、背景知识浏览
- **记忆表格**：人物 / 事件 / 物品 / 关系 / 小总结 / 大总结 / 任务 / 地点 / 秘密 / 情感，AI 通过 `<STATE>` 块回写更新
- **文风管理**：内置多种文风，支持自定义编辑与激活
- **玩家档案**：多身份切换，全局生效
- **聊天记录管理**：当前对话 + 历史归档，支持恢复 / 删除 / 清空全部
- **API 聊天模式**：支持外部 OpenAI 兼容 API（Gemini / DeepSeek 等），多源配置、模型获取、SSE 流式输出
- **设置面板**：主题切换、字体大小、消息数量限制、全局铁律、Token 计价、论坛配置
- **后台管理**：服务器状态监控、数据库查询、用量统计
- **论坛系统**：内置社区论坛，支持 AI 生成主题帖与评论
- **场景图生成**：根据对话内容自动生成场景插画

## 技术栈

- **语言**：Kotlin
- **UI**：Jetpack Compose (Material 3)
- **导航**：Jetpack Navigation Compose
- **网络**：Retrofit 2 + OkHttp + Gson
- **本地存储**：DataStore Preferences
- **异步**：Kotlin Coroutines + Flow
- **构建**：Gradle (Kotlin DSL)

## 构建

```bash
export JAVA_HOME=/home/kelebituo/jdk
/home/kelebituo/gradle/bin/gradle assembleDebug
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

## 配置

- **默认服务器**：`http://68.64.177.40:8848`
- **认证**：登录时输入 API Key，后端验证后保存到 DataStore，后续请求通过 Cookie 发送
- **网络**：HTTP 明文通信（`android:usesCleartextTraffic="true"`）

## 项目结构

```
app/src/main/java/com/tavern/
├── MainActivity.kt              # 入口，NavHost 设置
├── TavernApplication.kt         # Application 类
├── data/
│   ├── api/
│   │   ├── TavernApi.kt         # Retrofit 接口
│   │   └── ApiClient.kt         # OkHttp 单例 + 认证拦截器
│   └── model/                   # 数据类
└── ui/
    ├── navigation/              # 路由定义
    ├── login/                   # 登录页
    ├── home/                    # 角色网格
    ├── chat/                    # 聊天页 + ViewModel
    ├── components/              # 消息气泡、状态栏
    ├── panels/                  # 底部面板（模型/历史/设置等）
    ├── tables/                  # 记忆表格管理
    ├── theme/                   # 颜色、主题、字体
    ├── admin/                   # 后台仪表盘
    └── forum/                   # 论坛
```

## 关键设计

- **ApiClient 单例**：所有 ViewModel 必须通过 `ApiClient.getInstance(context)` 获取实例，禁止直接 `new ApiClient()`，否则认证状态丢失
- **状态管理**：`StateFlow<ChatUiState>` + `collectAsStateWithLifecycle()`
- **轮询**：聊天页每 2 秒轮询 `/data` 同步消息与状态
- **外部 API**：开启后绕过本地后端，直接连接 OpenAI 兼容接口，配置持久化到服务器
- **记忆表格**：系统提示词顶部自动注入 Markdown 表格，AI 每轮回写 `<STATE>` 更新
