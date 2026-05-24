package com.tavern.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tavern.ui.components.*
import com.tavern.ui.panels.*
import com.tavern.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToForum: () -> Unit = {},
    onThemeModeChange: (String) -> Unit = {},
    viewModel: ChatViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSidebar by remember { mutableStateOf(false) }
    var showActionMenu by remember { mutableStateOf(false) }
    val showScrollFab by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            if (total <= 5) return@derivedStateOf false
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
            if (lastVisible == null || lastVisible.index < total - 1) return@derivedStateOf true
            // 最后一项可见，检查是否完全可见（底部在视口内）
            val viewportEnd = layoutInfo.viewportEndOffset
            val lastItemBottom = lastVisible.offset + lastVisible.size
            lastItemBottom > viewportEnd + 20
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    // 新消息到达时自动滚到最后一条的顶部（但用户正在手动滚动时不打断）
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty() && !listState.isScrollInProgress) {
            listState.scrollToItem(uiState.messages.size - 1, scrollOffset = 0)
        }
    }

    // 流式输出时跟随滚动到最后一条的顶部（messages.size 不变但内容在变）
    // 只在用户已经在底部且没有手动滚动时才跟随
    LaunchedEffect(uiState.messages.lastOrNull()?.content, uiState.isSending) {
        if (uiState.messages.isNotEmpty() && uiState.isSending && !listState.isScrollInProgress && !showScrollFab) {
            listState.scrollToItem(uiState.messages.size - 1, scrollOffset = 0)
        }
    }

    // Main layout: Box with header/content + floating input bar overlay
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalTavernColors.current.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            ChatHeader(
                onMenuClick = { showSidebar = true },
                onMoreClick = { showActionMenu = true },
                onModelClick = { viewModel.setShowModelPanel(true) },
                modelName = uiState.apiModel?.name ?: "模型"
            )

            // Promo banner (Claude-style, shown when no messages)
            if (uiState.messages.isEmpty()) {
                PromoBanner()
            }

            // Messages or Hero
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.messages.isEmpty() && uiState.isLoading) {
                    ShimmerSkeleton()
                } else if (uiState.messages.isEmpty()) {
                    ChatHero(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 24.dp)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 160.dp)
                    ) {
                        itemsIndexed(uiState.messages, key = { idx, _ -> idx }) { idx, message ->
                            AnimatedMessageBubble(
                                message = message,
                                npcs = uiState.state?.npcs ?: emptyList(),
                                textFormat = uiState.textFormat,
                                isLast = idx == uiState.messages.size - 1,
                                onNpcClick = { npc -> viewModel.selectNpc(npc) },
                                onRegenerate = { viewModel.regenerateLast() },
                                filterTags = uiState.settings?.filterTags == true
                            )
                        }
                        if (uiState.isSending) {
                            item { TypingIndicator() }
                        }
                        item {
                            ChatFooter()
                        }
                    }
                }

                // Top fade gradient - messages fade into header area
                val bgColor = LocalTavernColors.current.bg
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to bgColor,
                                    0.35f to bgColor.copy(alpha = 0.85f),
                                    0.7f to bgColor.copy(alpha = 0.4f),
                                    1.0f to Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        // Input Bar floats at bottom, overlaying messages
        ChatInputBarWeb(
            modifier = Modifier.align(Alignment.BottomCenter),
            inputText = uiState.inputText,
            onInputChange = viewModel::onInputChange,
            onSend = viewModel::sendMessage,
            isSending = uiState.isSending,
            onPlusClick = { viewModel.setShowFloorPanel(true) }
        )

        // Scroll FAB — centered above input bar with shadow
        AnimatedVisibility(
            visible = showScrollFab,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 148.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = LocalTavernColors.current.card,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(40.dp)
                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(999.dp))
                    .clickable {
                        scope.launch {
                            listState.scrollToItem(uiState.messages.size - 1, scrollOffset = 999_999)
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "跳转到最新",
                        modifier = Modifier.size(20.dp),
                        tint = LocalTavernColors.current.textSecondary
                    )
                }
            }
        }

        // Send paper plane animation dot
        if (uiState.sendAnimationActive) {
            val sendProgress by animateFloatAsState(
                targetValue = 1f,
                animationSpec = tween(600, easing = FastOutSlowInEasing),
                label = "send"
            )
            LaunchedEffect(uiState.sendAnimationActive) {
                if (uiState.sendAnimationActive) {
                    kotlinx.coroutines.delay(600)
                    viewModel.clearSendAnimation()
                }
            }
            // Bezier curve: start from bottom-center (input area) to upper-center (message area)
            val startY = 0.85f
            val endY = 0.35f
            val ctrlX = 0.7f
            val ctrlY = 0.6f
            val t = sendProgress
            val x = (1 - t) * (1 - t) * 0.5f + 2 * (1 - t) * t * ctrlX + t * t * 0.5f
            val y = (1 - t) * (1 - t) * startY + 2 * (1 - t) * t * ctrlY + t * t * endY

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .offset(
                            x = ((x - 0.5f) * 200).dp,
                            y = ((y - 0.5f) * 800).dp
                        )
                        .size((8f * (1f - t) + 4f * t).dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(LocalTavernColors.current.accent.copy(alpha = 1f - t * 0.6f))
                )
            }
        }
    }

    // Sidebar Overlay
    if (showSidebar) {
        SidebarOverlay(
            onDismiss = { showSidebar = false },
            characterName = uiState.characterName,
            username = uiState.username,
            onNewChat = { showSidebar = false; viewModel.newChat() },
            onOpenChats = { showSidebar = false; viewModel.setShowHistoryPanel(true) },
            onSwitchCharacter = { showSidebar = false; onNavigateBack() },
            onRecentClick = { id ->
                showSidebar = false
                viewModel.switchCharacter(id)
            },
            onOpenLore = { showSidebar = false; viewModel.setShowLorePanel(true) },
            onOpenSettings = { showSidebar = false; viewModel.setShowSettingsPanel(true) }
        )
    }

    // Action Menu Overlay
    if (showActionMenu) {
        ActionMenuOverlay(
            forumEnabled = uiState.settings?.forumEnabled == true,
            apiEnabled = uiState.settings?.apiEnabled == true,
            onDismiss = { showActionMenu = false },
            onOpenPanel = { panel ->
                showActionMenu = false
                when (panel) {
                    "status" -> viewModel.setShowStatusPanel(true)
                    "inventory" -> viewModel.setShowInventoryPanel(true)
                    "events" -> viewModel.setShowEventsPanel(true)
                    "hooks" -> viewModel.setShowHooksPanel(true)
                    "relations" -> viewModel.setShowRelationsPanel(true)
                    "lore" -> viewModel.setShowLorePanel(true)
                    "settings" -> viewModel.setShowSettingsPanel(true)
                    "history" -> viewModel.setShowHistoryPanel(true)
                    "context" -> viewModel.setShowContextPanel(true)
                    "style" -> viewModel.setShowStylePanel(true)
                    "format" -> viewModel.setShowFormatPanel(true)
                    "player" -> viewModel.setShowPlayerPanel(true)
                    "search" -> viewModel.setShowSearchPanel(true)
                    "archive" -> viewModel.setShowArchivePanel(true)
                    "card" -> viewModel.setShowCardEditor(true)
                    "memory" -> viewModel.setShowMemoryPanel(true)
                    "learn" -> viewModel.setShowLearnPanel(true)
                    "loreActive" -> viewModel.setShowLoreActivePanel(true)
                    "model" -> viewModel.setShowModelPanel(true)
                    "tables" -> viewModel.setShowTablesPanel(true)
                    "promptViewer" -> viewModel.setShowPromptViewer(true)
                    "newChat" -> viewModel.newChat()
                    "regenerate" -> viewModel.regenerateLast()
                    "triggerArchive" -> viewModel.triggerArchive()
                    "forum" -> onNavigateToForum()
                }
            },
            onNavigateToAdmin = {
                showActionMenu = false
                onNavigateToAdmin()
            },
            onNavigateBack = {
                showActionMenu = false
                onNavigateBack()
            }
        )
    }

    // Panels — mergedState 优先用 /data 返回的 state，为空时回退到表格数据
    val mergedState = uiState.mergedState

    uiState.selectedNpc?.let { npc ->
        NpcProfilePanel(npc = npc, onDismiss = { viewModel.selectNpc(null) })
    }
    if (uiState.showStatusPanel) {
        StatusPanel(
            state = mergedState,
            onNpcClick = { npc -> viewModel.selectNpc(npc); viewModel.setShowStatusPanel(false) },
            onDismiss = { viewModel.setShowStatusPanel(false) }
        )
    }
    if (uiState.showInventoryPanel) {
        InventoryPanel(items = mergedState?.inventory ?: emptyList(), onDismiss = { viewModel.setShowInventoryPanel(false) })
    }
    if (uiState.showEventsPanel) {
        EventTimelinePanel(events = mergedState?.events ?: emptyList(), onDismiss = { viewModel.setShowEventsPanel(false) })
    }
    if (uiState.showHooksPanel) {
        HookPanel(hooks = mergedState?.hooks ?: emptyList(), onDismiss = { viewModel.setShowHooksPanel(false) })
    }
    if (uiState.showRelationsPanel) {
        RelationPanel(relations = mergedState?.relations ?: emptyList(), onDismiss = { viewModel.setShowRelationsPanel(false) })
    }
    if (uiState.showLorePanel) {
        LorePanel(onDismiss = { viewModel.setShowLorePanel(false) })
    }
    if (uiState.showSettingsPanel) {
        SettingsPanel(
            settings = uiState.settings,
            themeMode = uiState.themeMode,
            onThemeModeChange = { mode ->
                viewModel.saveThemeMode(mode)
                onThemeModeChange(mode)
            },
            onToggleApi = { viewModel.toggleApi() },
            onToggleStream = { viewModel.toggleStreamOutput() },
            onToggleForum = { viewModel.toggleForumEnabled() },
            onToggleFilterTags = { viewModel.toggleFilterTags() },
            onRoleChange = { role -> viewModel.setForumRole(role) },
            onEditIronRule = { viewModel.setShowIronRuleEditor(true) },
            ironRule = uiState.ironRule,
            onDismiss = { viewModel.setShowSettingsPanel(false) }
        )
    }
    if (uiState.showFloorPanel) {
        FloorPanel(
            messages = uiState.messages,
            onDelete = { idx -> viewModel.deleteMessage(idx) },
            onDismiss = { viewModel.setShowFloorPanel(false) }
        )
    }
    if (uiState.showHistoryPanel) {
        ChatHistoryPanel(
            messageCount = uiState.messages.size,
            archives = uiState.archives,
            archiveDetail = uiState.archiveDetail,
            onNewChat = { viewModel.newChat(); viewModel.setShowHistoryPanel(false) },
            onDeleteChat = { viewModel.deleteCurrentChat(); viewModel.setShowHistoryPanel(false) },
            onRestore = { id -> viewModel.restoreArchive(id); viewModel.setShowHistoryPanel(false) },
            onDeleteArchive = { id -> viewModel.deleteArchive(id) },
            onViewArchive = { id -> viewModel.loadArchiveDetail(id) },
            onClearAllHistory = { viewModel.clearAllHistory() },
            onDismissArchiveDetail = { viewModel.clearArchiveDetail() },
            onDismiss = { viewModel.setShowHistoryPanel(false) }
        )
    }
    if (uiState.showModelPanel) {
        com.tavern.ui.panels.ModelPanel(
            settings = uiState.settings,
            onLoadConfig = { viewModel.loadApiConfig() },
            onSwitchModel = { id ->
                viewModel.setShowModelPanel(false)
                viewModel.switchModel(id)
            },
            onAddApiSource = { name, model, baseUrl, apiKey ->
                viewModel.addApiSource(name, model, baseUrl, apiKey)
            },
            onUpdateApiSource = { source ->
                viewModel.updateApiSource(source)
            },
            onDeleteApiSource = { id ->
                viewModel.deleteApiSource(id)
            },
            onFetchModels = { baseUrl, apiKey ->
                viewModel.fetchModelsFromUpstream(baseUrl, apiKey)
            },
            onDismiss = { viewModel.setShowModelPanel(false) }
        )
    }
    if (uiState.showContextPanel) {
        ContextStatsPanel(
            stats = uiState.contextStats,
            shouldArchive = uiState.shouldArchive,
            onArchive = { viewModel.triggerArchive(); viewModel.setShowContextPanel(false) },
            onDismiss = { viewModel.setShowContextPanel(false) }
        )
    }
    if (uiState.showStylePanel) {
        StylePanel(
            characterName = uiState.characterName,
            onDismiss = { viewModel.setShowStylePanel(false) }
        )
    }
    if (uiState.showFormatPanel) {
        FormatPanel(
            textFormat = uiState.textFormat,
            onTextFormatChange = { viewModel.saveTextFormat(it) },
            onDismiss = { viewModel.setShowFormatPanel(false) }
        )
    }
    if (uiState.showPlayerPanel) {
        PlayerPanel(
            profiles = uiState.playerProfiles,
            onSwitch = { viewModel.switchPlayer(it) },
            onNew = { viewModel.newPlayer(it) },
            onUpdate = { id, name -> viewModel.updatePlayerName(id, name) },
            onDelete = { viewModel.deletePlayer(it) },
            onDismiss = { viewModel.setShowPlayerPanel(false) }
        )
    }
    if (uiState.showSearchPanel) {
        SearchPanel(onDismiss = { viewModel.setShowSearchPanel(false) })
    }
    if (uiState.showArchivePanel) {
        ArchivePanel(
            onTriggerArchive = { viewModel.triggerArchive(); viewModel.setShowArchivePanel(false) },
            onDismiss = { viewModel.setShowArchivePanel(false) }
        )
    }
    if (uiState.showCardEditor) {
        CardEditorPanel(
            card = uiState.cardEditorData,
            isLoading = uiState.cardEditorLoading,
            onSave = { viewModel.saveCardEditor(it) },
            onDismiss = { viewModel.setShowCardEditor(false) }
        )
    }
    if (uiState.showMemoryPanel) {
        MemoryPanel(
            memory = uiState.memory,
            onDismiss = { viewModel.setShowMemoryPanel(false) }
        )
    }
    if (uiState.showTablesPanel) {
        val context = LocalContext.current
        val api = remember { com.tavern.data.api.ApiClient.getInstance(context).getApi() }
        TableEditorPanel(
            api = api,
            onDismiss = { viewModel.setShowTablesPanel(false) }
        )
    }
    if (uiState.showLearnPanel) {
        LearnPanel(
            learn = uiState.learn,
            onDismiss = { viewModel.setShowLearnPanel(false) }
        )
    }
    if (uiState.showLoreActivePanel) {
        LoreActivePanel(
            loreContext = uiState.loreContext,
            loreFiles = uiState.loreFiles,
            onDismiss = { viewModel.setShowLoreActivePanel(false) }
        )
    }
    if (uiState.showPromptViewer) {
        val clipboardManager = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { viewModel.setShowPromptViewer(false) },
            title = { Text("系统提示词") },
            text = {
                Box(modifier = Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        text = uiState.lastSystemPrompt ?: "暂无提示词（发送消息后生成）",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    uiState.lastSystemPrompt?.let {
                        clipboardManager.setText(AnnotatedString(it))
                    }
                }) { Text("复制") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowPromptViewer(false) }) { Text("关闭") }
            }
        )
    }
    if (uiState.showIronRuleEditor) {
        var ruleText by remember(uiState.ironRule) { mutableStateOf(uiState.ironRule ?: "") }
        AlertDialog(
            onDismissRequest = { viewModel.setShowIronRuleEditor(false) },
            title = { Text("全局铁律 / IRON RULE") },
            text = {
                Column {
                    Text(
                        "优先级最高，仅 API 模式生效。内容将插入到 System Prompt 最顶部。",
                        fontSize = 12.sp,
                        color = LocalTavernColors.current.textTertiary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = ruleText,
                        onValueChange = { if (it.length <= 10000) ruleText = it },
                        modifier = Modifier.heightIn(min = 200.dp, max = 400.dp).fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                        label = { Text("铁律内容") }
                    )
                    Text(
                        "${ruleText.length} / 10000",
                        fontSize = 11.sp,
                        color = LocalTavernColors.current.textTertiary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.saveIronRule(ruleText) }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowIronRuleEditor(false) }) { Text("取消") }
            }
        )
    }

    // Magazine-style Snackbar for feedback messages
    Box(modifier = Modifier.fillMaxSize()) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp),
            snackbar = { data ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LocalTavernColors.current.card,
                    tonalElevation = 2.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .background(LocalTavernColors.current.accent, RoundedCornerShape(2.dp))
                        )
                        Text(
                            data.visuals.message,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = LocalTavernColors.current.text
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun ChatHeader(
    onMenuClick: () -> Unit,
    onMoreClick: () -> Unit,
    onModelClick: () -> Unit,
    modelName: String = "模型"
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LocalTavernColors.current.bg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Menu button - minimal three lines
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable(onClick = onMenuClick)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                HamburgerIcon(
                    modifier = Modifier.size(20.dp),
                    tint = LocalTavernColors.current.text
                )
            }

            // Model selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable(onClick = onModelClick)
            ) {
                Text(
                    text = modelName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalTavernColors.current.text,
                    letterSpacing = 0.3.sp
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = LocalTavernColors.current.textTertiary
                )
            }

            // More button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable(onClick = onMoreClick)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                DotsIcon(
                    modifier = Modifier.size(20.dp),
                    tint = LocalTavernColors.current.text
                )
            }
        }
        // No divider — fade gradient handles the transition
    }
}

@Composable
private fun ChatHero(modifier: Modifier = Modifier) {
    // Match web: .chat-hero { flex:1; align-items:center; justify-content:center; padding: 70px 24px 100px; }
    Column(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StarIcon(modifier = Modifier.size(64.dp), tint = LocalTavernColors.current.accent)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "How can I help you\nthis morning?",
            fontFamily = FontFamily.Serif,
            fontSize = 28.sp,
            color = LocalTavernColors.current.text,
            textAlign = TextAlign.Center,
            lineHeight = 36.sp
        )
    }
}

@Composable
private fun ChatFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlowerIcon(modifier = Modifier.size(40.dp), tint = LocalTavernColors.current.accent.copy(alpha = 0.7f))
        Text(
            text = "Every reply is a door.\nTavern — where characters come alive.",
            fontSize = 13.sp,
            color = LocalTavernColors.current.textTertiary,
            lineHeight = 20.sp,
            textAlign = TextAlign.Right
        )
    }
}

@Composable
private fun ChatInputBarWeb(
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    isSending: Boolean,
    onPlusClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }
    val cardScale by animateFloatAsState(
        targetValue = if (isFocused) 1.015f else 1f,
        animationSpec = tween(250),
        label = "inputScale"
    )
    val cardElevation by animateFloatAsState(
        targetValue = if (isFocused) 10f else 6f,
        animationSpec = tween(250),
        label = "inputElevation"
    )

    // Claude-style input bar
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .scale(cardScale)
    ) {
        // White card with rounded corners, shadow, no border
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = LocalTavernColors.current.card,
            shadowElevation = cardElevation.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)
            ) {
                // Textarea
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 36.dp, max = 140.dp)
                        .onFocusChanged { isFocused = it.isFocused },
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 15.sp,
                        color = LocalTavernColors.current.text,
                        lineHeight = 22.sp
                    ),
                    decorationBox = { innerTextField ->
                        if (inputText.isEmpty()) {
                            Text(
                                text = "Chat with Tavern...",
                                fontSize = 15.sp,
                                color = LocalTavernColors.current.textTertiary.copy(alpha = 0.5f)
                            )
                        }
                        innerTextField()
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(onSend = {
                        keyboardController?.hide()
                        onSend()
                    }),
                    cursorBrush = SolidColor(LocalTavernColors.current.accent)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Actions row - Claude style
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: + button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPlusClick() }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "楼层",
                            modifier = Modifier.size(20.dp),
                            tint = LocalTavernColors.current.textTertiary
                        )
                    }

                    // Right: mic + send
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { /* TODO: voice input */ }
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "语音",
                                modifier = Modifier.size(20.dp),
                                tint = LocalTavernColors.current.textTertiary
                            )
                        }

                        // Send button - black circle with waveform icon (Claude style)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (inputText.isBlank() || isSending) Color(0xFF1A1A1A).copy(alpha = 0.3f)
                                    else Color(0xFF1A1A1A)
                                )
                                .clickable(enabled = inputText.isNotBlank() && !isSending) {
                                    keyboardController?.hide()
                                    onSend()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                WaveformIcon(
                                    modifier = Modifier.size(20.dp),
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
            .background(LocalTavernColors.current.card)
            .clickable { }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Get more with Tavern Pro",
            fontSize = 14.sp,
            color = LocalTavernColors.current.text
        )
        Text(
            text = "Upgrade",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF4A90D9)
        )
    }
}

@Composable
private fun ActionMenuOverlay(
    forumEnabled: Boolean,
    apiEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onOpenPanel: (String) -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp * 0.88).dp

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + slideInVertically(tween(350)) { it },
        exit = fadeOut(tween(200)) + slideOutVertically(tween(300)) { it }
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable { visible = false; onDismiss() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .heightIn(max = maxSheetHeight)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(LocalTavernColors.current.card)
                .clickable(enabled = false) { }
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(bottom = 16.dp)
        ) {
            // Drag handle (Claude-style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(LocalTavernColors.current.border)
                )
            }

            // Title
            Text(
                text = "菜单",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = LocalTavernColors.current.text,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )

            // Scrollable content - vertical list like Claude
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
            ) {
                // 角色
                MenuSection(title = "角色") {
                    MenuListItem(
                        icon = Icons.Default.AddCircle,
                        label = "新对话",
                        tint = LocalTavernColors.current.accent,
                        onClick = { onOpenPanel("newChat") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Edit,
                        label = "编辑角色卡",
                        onClick = { onOpenPanel("card") }
                    )
                    MenuListItem(
                        icon = Icons.Default.People,
                        label = "切换角色",
                        onClick = { onDismiss(); onNavigateBack() }
                    )
                }

                MenuDivider()

                // 剧情
                MenuSection(title = "剧情") {
                    MenuListItem(
                        icon = Icons.Default.Search,
                        label = "搜索",
                        onClick = { onOpenPanel("search") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Assessment,
                        label = "状态栏",
                        onClick = { onOpenPanel("status") }
                    )
                    MenuListItem(
                        icon = Icons.Default.CalendarToday,
                        label = "事件时间线",
                        onClick = { onOpenPanel("events") }
                    )
                    MenuListItem(
                        icon = Icons.Default.MenuBook,
                        label = "背景设定",
                        onClick = { onOpenPanel("lore") }
                    )
                    MenuListItem(
                        icon = Icons.Default.AutoStories,
                        label = "当前注入背景",
                        onClick = { onOpenPanel("loreActive") }
                    )
                    MenuListItem(
                        icon = Icons.Default.AccountTree,
                        label = "关系网",
                        onClick = { onOpenPanel("relations") }
                    )
                }

                MenuDivider()

                // 工具
                MenuSection(title = "工具") {
                    MenuListItem(
                        icon = Icons.Default.History,
                        label = "聊天记录",
                        onClick = { onOpenPanel("history") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Palette,
                        label = "文风设置",
                        onClick = { onOpenPanel("style") }
                    )
                    MenuListItem(
                        icon = Icons.Default.FormatAlignLeft,
                        label = "正文格式",
                        onClick = { onOpenPanel("format") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Tune,
                        label = "偏好设置",
                        onClick = { onOpenPanel("settings") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Memory,
                        label = "模型设置",
                        onClick = { onOpenPanel("model") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Star,
                        label = "长期记忆",
                        onClick = { onOpenPanel("memory") }
                    )
                    MenuListItem(
                        icon = Icons.Default.School,
                        label = "写作学习",
                        onClick = { onOpenPanel("learn") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Person,
                        label = "玩家档案",
                        onClick = { onOpenPanel("player") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Code,
                        label = "查看提示词",
                        onClick = { onOpenPanel("promptViewer") }
                    )
                }

                MenuDivider()

                // 导航
                MenuSection(title = "导航") {
                    MenuListItem(
                        icon = Icons.Default.Shield,
                        label = "后台管理",
                        onClick = { onNavigateToAdmin() }
                    )
                    if (forumEnabled) {
                        MenuListItem(
                            icon = Icons.Default.Forum,
                            label = "论坛",
                            onClick = { onOpenPanel("forum") }
                        )
                    }
                }

                MenuDivider()

                // 数据（仅外部 API 模式）
                if (apiEnabled) {
                    MenuSection(title = "数据") {
                        MenuListItem(
                            icon = Icons.Default.TableChart,
                            label = "记忆表格",
                            onClick = { onOpenPanel("tables") }
                        )
                    }
                    MenuDivider()
                }

                // 格式
                MenuSection(title = "格式") {
                    MenuListItem(
                        icon = Icons.Default.FormatAlignLeft,
                        label = "正文格式",
                        onClick = { onOpenPanel("format") }
                    )
                    MenuListItem(
                        icon = Icons.Default.Palette,
                        label = "文风设置",
                        onClick = { onOpenPanel("style") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
    }
}

@Composable
private fun MenuSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = LocalTavernColors.current.textTertiary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
        Column {
            content()
        }
    }
}

@Composable
private fun MenuListItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = LocalTavernColors.current.textSecondary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(22.dp),
            tint = tint
        )
        Text(
            text = label,
            fontSize = 15.sp,
            color = if (tint == LocalTavernColors.current.accent) tint else LocalTavernColors.current.text,
            fontWeight = if (tint == LocalTavernColors.current.accent) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun MenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(1.dp)
            .background(LocalTavernColors.current.border)
    )
}

@Composable
private fun SidebarOverlay(
    onDismiss: () -> Unit,
    characterName: String,
    username: String = "",
    onNewChat: () -> Unit,
    onOpenChats: () -> Unit,
    onSwitchCharacter: () -> Unit,
    onRecentClick: (String) -> Unit,
    onOpenLore: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var recents by remember { mutableStateOf<List<com.tavern.data.model.RecentMessage>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            val api = com.tavern.data.api.ApiClient.getInstance(context).getApi()
            val response = api.getRecentMessages(limit = 100)
            val msgs = response.body()?.messages ?: emptyList()
            // Deduplicate by characterId: prefer most-recent AI reply, fallback to user message
            val seen = mutableSetOf<String>()
            recents = msgs.filter { !it.characterId.isNullOrBlank() && seen.add(it.characterId!!) }
                .map { msg ->
                    // For this character, find the most recent AI reply among all its messages
                    val charMsgs = msgs.filter { it.characterId == msg.characterId }
                    charMsgs.find { it.role != "user" } ?: msg
                }
                .take(8)
        } catch (_: Exception) { }
    }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(250)) + slideInHorizontally(tween(350)) { -it },
        exit = fadeOut(tween(200)) + slideOutHorizontally(tween(300)) { -it }
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Dark overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable { visible = false; onDismiss() }
        )

        // Sidebar panel (slides from left)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(360.dp)
                .background(LocalTavernColors.current.bg)
                .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                .padding(vertical = 20.dp)
        ) {
            // Brand
            Text(
                text = "Tavern",
                fontFamily = FontFamily.Serif,
                fontSize = 28.sp,
                color = LocalTavernColors.current.text,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Nav
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
            ) {
                // New chat (primary)
                SidebarNavButton(
                    icon = Icons.Default.AddCircle,
                    label = "New chat",
                    isPrimary = true,
                    onClick = onNewChat
                )

                Spacer(modifier = Modifier.height(4.dp))

                SidebarNavButton(
                    icon = Icons.Default.Message,
                    label = "Chats",
                    onClick = onOpenChats
                )

                Spacer(modifier = Modifier.height(4.dp))

                SidebarNavButton(
                    icon = Icons.Default.Folder,
                    label = "Projects",
                    onClick = onSwitchCharacter
                )

                Spacer(modifier = Modifier.height(4.dp))

                SidebarNavButton(
                    icon = Icons.Default.Book,
                    label = "Artifacts",
                    onClick = onOpenLore
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(1.dp)
                        .background(LocalTavernColors.current.border)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Recents",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalTavernColors.current.textTertiary,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )

                // Show recent messages directly (same as web: no grouping, each message is an entry)
                recents.take(8).forEachIndexed { index, msg ->
                    if (index > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    val cleanContent = (msg.content ?: "").replace(Regex("<[^>]+>"), "").replace(Regex("\\s+"), " ").trim()
                    val title = if (cleanContent.isNotBlank()) {
                        val short = cleanContent.take(24)
                        if (cleanContent.length > 24) "$short…" else short
                    } else {
                        msg.charName?.takeIf { it.isNotBlank() } ?: "新对话"
                    }
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = LocalTavernColors.current.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onDismiss()
                                msg.characterId?.let { onRecentClick(it) }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(LocalTavernColors.current.border)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Avatar — first char of username
                    val displayName = username.ifBlank { "User" }
                    val avatarChar = displayName.firstOrNull()?.toString() ?: "?"
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(LocalTavernColors.current.text),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = avatarChar,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalTavernColors.current.bg
                        )
                    }
                    Text(
                        text = displayName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = LocalTavernColors.current.text,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "设置",
                            modifier = Modifier.size(20.dp),
                            tint = LocalTavernColors.current.textTertiary
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun SidebarNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    isPrimary: Boolean = false
) {
    val textColor = if (isPrimary) LocalTavernColors.current.accent else LocalTavernColors.current.textSecondary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp),
            tint = textColor
        )
        Text(
            text = label,
            fontSize = 15.sp,
            color = textColor,
            fontWeight = if (isPrimary) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun HamburgerIcon(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier = modifier) {
        val lineWidth = size.width * 0.75f
        val lineHeight = size.height * 0.075f
        val startX = (size.width - lineWidth) / 2
        val corner = lineHeight / 2
        for (i in 0..2) {
            val y = size.height * (0.28f + i * 0.22f)
            drawRoundRect(
                color = tint,
                topLeft = Offset(startX, y - lineHeight / 2),
                size = Size(lineWidth, lineHeight),
                cornerRadius = CornerRadius(corner, corner)
            )
        }
    }
}

@Composable
private fun AnimatedMessageBubble(
    message: com.tavern.data.model.Message,
    npcs: List<com.tavern.data.model.Npc>,
    textFormat: com.tavern.data.api.TextFormat,
    isLast: Boolean,
    onNpcClick: (com.tavern.data.model.Npc) -> Unit,
    onRegenerate: () -> Unit,
    filterTags: Boolean = false
) {
    MessageBubble(
        message = message,
        npcs = npcs,
        onNpcClick = onNpcClick,
        onRegenerate = if (isLast) onRegenerate else {{}},
        textFormat = textFormat,
        filterTags = filterTags
    )
}

@Composable
private fun DotsIcon(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier = modifier) {
        val dotRadius = size.width * 0.09f
        val positions = listOf(0.25f, 0.5f, 0.75f)
        positions.forEach { py ->
            drawCircle(
                color = tint,
                radius = dotRadius,
                center = Offset(size.width / 2, size.height * py)
            )
        }
    }
}

@Composable
private fun WaveformIcon(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier = modifier) {
        val barCount = 4
        val barWidth = size.width * 0.13f
        val gap = size.width * 0.08f
        val startX = (size.width - (barCount * barWidth + (barCount - 1) * gap)) / 2
        val heights = listOf(0.45f, 0.75f, 0.55f, 0.9f)
        for (i in 0 until barCount) {
            val h = size.height * heights[i]
            val x = startX + i * (barWidth + gap)
            val y = (size.height - h) / 2
            drawRoundRect(
                color = tint,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
            )
        }
    }
}

@Composable
private fun StarIcon(modifier: Modifier = Modifier, tint: Color) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val cx = size.width / 2
        val cy = size.height / 2
        val outer = size.width * 0.5f
        val inner = outer * 0.4f
        val path = androidx.compose.ui.graphics.Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outer else inner
            val a = kotlin.math.PI * i / 5 - kotlin.math.PI / 2
            val x = cx + r * kotlin.math.cos(a).toFloat()
            val y = cy + r * kotlin.math.sin(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = tint)
    }
}

@Composable
private fun FlowerIcon(modifier: Modifier = Modifier, tint: Color) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val cx = size.width / 2
        val cy = size.height / 2
        for (i in 0 until 12) {
            val angle = kotlin.math.PI * i / 6
            drawOval(
                color = tint,
                topLeft = androidx.compose.ui.geometry.Offset(
                    cx - size.width * 0.03f + kotlin.math.cos(angle).toFloat() * size.width * 0.15f,
                    cy - size.height * 0.2f + kotlin.math.sin(angle).toFloat() * size.height * 0.15f
                ),
                size = androidx.compose.ui.geometry.Size(size.width * 0.06f, size.height * 0.4f)
            )
        }
        drawCircle(
            color = tint,
            radius = size.width * 0.1f,
            center = androidx.compose.ui.geometry.Offset(cx, cy)
        )
    }
}

@Composable
private fun TypingIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "typing")
    val dotAlphas = List(3) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(index * 150)
            ),
            label = "dot$index"
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            "对方正在输入",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.5.sp
            ),
            color = LocalTavernColors.current.textTertiary
        )
        dotAlphas.forEach { alpha ->
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(LocalTavernColors.current.textTertiary.copy(alpha = alpha.value))
            )
        }
    }
}

@Composable
private fun ShimmerSkeleton() {
    val shimmerColors = listOf(
        LocalTavernColors.current.borderLight,
        LocalTavernColors.current.borderLight.copy(alpha = 0.4f),
        LocalTavernColors.current.borderLight
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )
    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim.value - 500, 0f),
        end = Offset(translateAnim.value, 0f)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(4) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Name line
                Box(
                    modifier = Modifier
                        .width(80.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
                // Content lines
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (it < 2) 0.9f else 0.6f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                }
            }
        }
    }
}
