package com.tavern.ui.home

import com.tavern.ui.theme.LocalTavernColors

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tavern.data.model.CharacterListItem
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    onCharacterSelected: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val columns = when {
        configuration.screenWidthDp >= 1024 -> 3
        configuration.screenWidthDp >= 640 -> 2
        else -> 1
    }

    var showDeleteDialog by remember { mutableStateOf<CharacterListItem?>(null) }
    var showToast by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.importCharacter(context, it) }
    }

    LaunchedEffect(Unit) {
        viewModel.loadCharacters()
    }

    LaunchedEffect(uiState.navigateToChat) {
        if (uiState.navigateToChat) {
            onCharacterSelected()
            viewModel.onNavigated()
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let {
            showToast = true
            delay(3000)
            showToast = false
            viewModel.clearToast()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            viewModel.showToast(it, "err")
            viewModel.clearError()
        }
    }

    val filteredChars = remember(uiState.characters, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.characters
        else uiState.characters.filter {
            it.name.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalTavernColors.current.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Header(onMenuClick = { /* TODO: open sidebar */ })

            // Scrollable content
            if (uiState.isLoading && uiState.characters.isEmpty()) {
                LoadingState(columns = columns)
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 80.dp)
                ) {
                    // Hero
                    HeroSection(charCount = filteredChars.size)

                    // Search
                    SearchBox(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::onSearchChange
                    )

                    // Bento Grid
                    BentoGrid(
                        columns = columns,
                        characters = filteredChars,
                        onImportClick = { filePicker.launch("*/*") },
                        onCharacterClick = { viewModel.selectCharacter(it.id) },
                        onDeleteClick = { showDeleteDialog = it }
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Toast
        if (showToast && uiState.toastMessage != null) {
            Toast(
                message = uiState.toastMessage!!,
                type = uiState.toastType,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp)
            )
        }

        // Delete Dialog
        showDeleteDialog?.let { char ->
            DeleteDialog(
                characterName = char.name,
                onDismiss = { showDeleteDialog = null },
                onConfirm = {
                    viewModel.deleteCharacter(char.id)
                    showDeleteDialog = null
                }
            )
        }

        // Tab Bar
        TabBar(
            selectedTab = "home",
            onHomeClick = { /* already home */ },
            onMeClick = onNavigateToAdmin,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun Header(onMenuClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "菜单",
                modifier = Modifier.size(22.dp),
                tint = LocalTavernColors.current.text
            )
        }
        Text(
            text = "Tavern",
            fontFamily = FontFamily.Serif,
            fontSize = 17.sp,
            color = LocalTavernColors.current.text
        )
        Box(modifier = Modifier.size(40.dp))
    }
}

@Composable
private fun HeroSection(charCount: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StarIcon(modifier = Modifier.size(48.dp), tint = LocalTavernColors.current.accent)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "选择一个角色\n开启你的故事",
            fontFamily = FontFamily.Serif,
            fontSize = 28.sp,
            color = LocalTavernColors.current.text,
            textAlign = TextAlign.Center,
            lineHeight = 36.sp,
            letterSpacing = (-0.3).sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "$charCount 个角色",
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = LocalTavernColors.current.textTertiary,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(LocalTavernColors.current.borderLight)
                .padding(horizontal = 14.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SearchBox(query: String, onQueryChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(LocalTavernColors.current.card)
            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = LocalTavernColors.current.textTertiary
        )
        Spacer(modifier = Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            textStyle = LocalTextStyle.current.copy(
                fontSize = 14.sp,
                color = LocalTavernColors.current.text
            ),
            singleLine = true,
            cursorBrush = SolidColor(LocalTavernColors.current.accent),
            decorationBox = { innerTextField ->
                if (query.isEmpty()) {
                    Text(
                        text = "搜索角色...",
                        fontSize = 14.sp,
                        color = LocalTavernColors.current.textTertiary
                    )
                }
                innerTextField()
            }
        )
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "清除",
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onQueryChange("") }
                    .padding(2.dp),
                tint = LocalTavernColors.current.textTertiary
            )
        }
    }
}

@Composable
private fun BentoGrid(
    columns: Int,
    characters: List<CharacterListItem>,
    onImportClick: () -> Unit,
    onCharacterClick: (CharacterListItem) -> Unit,
    onDeleteClick: (CharacterListItem) -> Unit
) {
    if (characters.isEmpty()) {
        EmptyState(onImport = onImportClick)
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 10000.dp),
        contentPadding = PaddingValues(horizontal = if (columns == 1) 14.dp else 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(if (columns == 1) 14.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (columns == 1) 14.dp else 16.dp)
    ) {
        item {
            ImportCard(onClick = onImportClick)
        }
        itemsIndexed(characters) { index, char ->
            val isRecent = index == 0
            CharacterCard(
                character = char,
                isRecent = isRecent,
                onClick = { onCharacterClick(char) },
                onDelete = { onDeleteClick(char) }
            )
        }
    }
}

@Composable
private fun ImportCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.8f)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
            .background(LocalTavernColors.current.card)
            .clickable(onClick = onClick)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(LocalTavernColors.current.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = LocalTavernColors.current.accent
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "导入角色卡",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalTavernColors.current.text
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "点击或拖拽 PNG / JSON 文件",
            fontSize = 12.sp,
            color = LocalTavernColors.current.textTertiary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CharacterCard(
    character: CharacterListItem,
    isRecent: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
            .background(LocalTavernColors.current.card)
            .clickable(onClick = onClick)
    ) {
        // Cover area with first letter fallback (no image)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .background(LocalTavernColors.current.borderLight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = character.name.take(1).uppercase(),
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = LocalTavernColors.current.textTertiary
            )
            // Badge
            Text(
                text = if (isRecent) "最近游玩" else "角色",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }

        // Info
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                text = character.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = LocalTavernColors.current.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = character.id.take(120),
                fontSize = 13.sp,
                color = LocalTavernColors.current.textSecondary,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "进入酒馆",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = LocalTavernColors.current.accentDark,
                    letterSpacing = 0.5.sp
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.5.dp, LocalTavernColors.current.border, RoundedCornerShape(999.dp))
                        .background(LocalTavernColors.current.card)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🗑",
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(onImport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(LocalTavernColors.current.borderLight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "🍷",
                fontSize = 48.sp
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "酒馆空空如也",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalTavernColors.current.text
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "还没有角色卡，导入一张开始你的故事吧",
            fontSize = 14.sp,
            color = LocalTavernColors.current.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(LocalTavernColors.current.accent)
                .clickable(onClick = onImport)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "导入角色卡",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun LoadingState(columns: Int) {
    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.8f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LocalTavernColors.current.card)
                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .background(LocalTavernColors.current.borderLight)
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(LocalTavernColors.current.borderLight)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(LocalTavernColors.current.borderLight)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DeleteDialog(
    characterName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(LocalTavernColors.current.card)
                .padding(24.dp)
        ) {
            Text(
                text = "删除角色",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = LocalTavernColors.current.text
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "确定删除角色 $characterName？\n此操作不可恢复。",
                fontSize = 14.sp,
                color = LocalTavernColors.current.textSecondary,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "取消",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalTavernColors.current.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(LocalTavernColors.current.danger)
                        .clickable(onClick = onConfirm)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "删除",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun Toast(
    message: String,
    type: String,
    modifier: Modifier = Modifier
) {
    val bgColor = if (type == "err") LocalTavernColors.current.danger else LocalTavernColors.current.success
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(
            text = message,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
    }
}

@Composable
private fun TabBar(
    selectedTab: String,
    onHomeClick: () -> Unit,
    onMeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(LocalTavernColors.current.card)
            .border(1.dp, LocalTavernColors.current.border)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TabItem(
            icon = Icons.Default.Home,
            label = "首页",
            isSelected = selectedTab == "home",
            onClick = onHomeClick
        )
        TabItem(
            icon = Icons.Default.Person,
            label = "我的",
            isSelected = selectedTab == "me",
            onClick = onMeClick
        )
    }
}

@Composable
private fun TabItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(22.dp),
            tint = if (isSelected) LocalTavernColors.current.accent else LocalTavernColors.current.textTertiary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSelected) LocalTavernColors.current.accent else LocalTavernColors.current.textTertiary
        )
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
