package com.tavern.ui.forum

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.absoluteValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tavern.data.model.ForumPost
import com.tavern.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun ForumHomeScreen(
    onPostClick: (String) -> Unit,
    onMessagesClick: () -> Unit,
    onProfileClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onPublishClick: () -> Unit,
    onConfigClick: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: ForumViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    var selectedTab by remember { mutableStateOf("home") }

    LaunchedEffect(Unit) {
        if (uiState.posts.isEmpty()) viewModel.loadPosts(refresh = true)
    }

    // Load more on scroll
    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 4 && uiState.hasMorePosts && !uiState.isLoadingPosts
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            delay(200)
            viewModel.loadPosts()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalTavernColors.current.bg)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            ForumHeader(
                onBackClick = onNavigateBack,
                onSearchClick = onSearchClick
            )

            // Tags
            TagChips(
                selectedTag = uiState.selectedTag,
                onTagSelected = { viewModel.selectTag(it) }
            )

            // Content
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.posts.isEmpty() && uiState.isLoadingPosts) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = LocalTavernColors.current.accent, modifier = Modifier.size(32.dp), strokeWidth = 2.dp)
                    }
                } else if (uiState.posts.isEmpty()) {
                    EmptyForumState(onGenerate = { viewModel.generatePosts() })
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.posts, key = { it.id }) { post ->
                            PostCard(post = post, onClick = { onPostClick(post.id) })
                        }
                        if (uiState.isLoadingPosts) {
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = LocalTavernColors.current.accent, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Tab Bar
            ForumTabBar(
                selectedTab = selectedTab,
                unreadCount = uiState.unreadCount,
                onHomeClick = { selectedTab = "home" },
                onMarketClick = onConfigClick,
                onCreateClick = onPublishClick,
                onMessagesClick = onMessagesClick,
                onProfileClick = { onProfileClick("me") }
            )
        }

        // Toast
        uiState.toastMessage?.let { msg ->
            LaunchedEffect(msg) {
                delay(2000)
                viewModel.clearToast()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LocalTavernColors.current.card)
                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(text = msg, fontSize = 14.sp, color = LocalTavernColors.current.text)
            }
        }
    }
}

@Composable
private fun ForumHeader(
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "返回",
                tint = LocalTavernColors.current.text,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = "发现",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalTavernColors.current.text
        )
        IconButton(onClick = onSearchClick, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "搜索",
                tint = LocalTavernColors.current.text,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun TagChips(
    selectedTag: String?,
    onTagSelected: (String?) -> Unit
) {
    val tags = listOf("全部", "足球", "科技", "美食", "旅行", "生活", "游戏")
    val selected = selectedTag ?: "全部"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tags.forEach { tag ->
            val isSelected = tag == selected || (tag == "全部" && selectedTag == null)
            val displayTag = if (tag == "全部") null else tag
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) LocalTavernColors.current.accent else LocalTavernColors.current.borderLight)
                    .clickable { onTagSelected(displayTag) }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = tag,
                    fontSize = 13.sp,
                    color = if (isSelected) Color.White else LocalTavernColors.current.textSecondary,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun PostCard(post: ForumPost, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LocalTavernColors.current.card)
            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        // Text Cover: 一句话描述图片内容（作为封面）
        TextCover(
            title = post.title,
            postId = post.id,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
        )

        // Content
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = post.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = LocalTavernColors.current.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(LocalTavernColors.current.borderLight)
                    ) {
                        if (post.author.avatar.isNotBlank()) {
                            AsyncImage(
                                model = post.author.avatar,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = post.author.name,
                        fontSize = 11.sp,
                        color = LocalTavernColors.current.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 60.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    UserRoleBadge(role = post.author.role)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "♥", fontSize = 11.sp, color = LocalTavernColors.current.danger)
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = formatCount(post.likes),
                        fontSize = 11.sp,
                        color = LocalTavernColors.current.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun TextCover(title: String, postId: String, modifier: Modifier = Modifier) {
    val gradient = remember(postId) { postGradient(postId) }
    Box(
        modifier = modifier.background(gradient),
        contentAlignment = Alignment.Center
    ) {
        // Bottom fade for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.3f)),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                )
        )
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 24.sp,
            modifier = Modifier.padding(16.dp)
        )
    }
}

private fun postGradient(postId: String): Brush {
    val gradients = listOf(
        Brush.verticalGradient(listOf(Color(0xFF667eea), Color(0xFF764ba2))),
        Brush.verticalGradient(listOf(Color(0xFFf093fb), Color(0xFFf5576c))),
        Brush.verticalGradient(listOf(Color(0xFF4facfe), Color(0xFF00f2fe))),
        Brush.verticalGradient(listOf(Color(0xFF43e97b), Color(0xFF38f9d7))),
        Brush.verticalGradient(listOf(Color(0xFFfa709a), Color(0xFFfee140))),
        Brush.verticalGradient(listOf(Color(0xFF30cfd0), Color(0xFF330867))),
        Brush.verticalGradient(listOf(Color(0xFFa8edea), Color(0xFFfed6e3))),
        Brush.verticalGradient(listOf(Color(0xFFff9a9e), Color(0xFFfecfef)))
    )
    val index = postId.hashCode().absoluteValue % gradients.size
    return gradients[index]
}

@Composable
private fun ForumTabBar(
    selectedTab: String,
    unreadCount: Int,
    onHomeClick: () -> Unit,
    onMarketClick: () -> Unit,
    onCreateClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(LocalTavernColors.current.card)
            .border(1.dp, LocalTavernColors.current.border)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ForumTabItem(
            icon = Icons.Default.Home,
            label = "首页",
            isSelected = selectedTab == "home",
            onClick = onHomeClick
        )
        ForumTabItem(
            icon = Icons.Default.ShoppingCart,
            label = "市集",
            isSelected = selectedTab == "market",
            onClick = onMarketClick
        )
        // Center create button
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LocalTavernColors.current.accent)
                .clickable(onClick = onCreateClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "发布",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        ForumTabItem(
            icon = Icons.Default.Message,
            label = "消息",
            isSelected = selectedTab == "messages",
            badge = if (unreadCount > 0) unreadCount else null,
            onClick = onMessagesClick
        )
        ForumTabItem(
            icon = Icons.Default.Person,
            label = "我",
            isSelected = selectedTab == "profile",
            onClick = onProfileClick
        )
    }
}

@Composable
private fun ForumTabItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    badge: Int? = null,
    onClick: () -> Unit
) {
    Box(modifier = Modifier.clickable(onClick = onClick)) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(22.dp),
                tint = if (isSelected) LocalTavernColors.current.accent else LocalTavernColors.current.textTertiary
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = if (isSelected) LocalTavernColors.current.accent else LocalTavernColors.current.textTertiary
            )
        }
        if (badge != null) {
            Badge(
                containerColor = LocalTavernColors.current.danger,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Text(text = if (badge > 99) "99+" else "$badge", fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun EmptyForumState(onGenerate: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "📝",
            fontSize = 48.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "还没有帖子",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalTavernColors.current.text
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "让 AI 为你生成一些有趣的讨论吧",
            fontSize = 14.sp,
            color = LocalTavernColors.current.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onGenerate,
            colors = ButtonDefaults.buttonColors(containerColor = LocalTavernColors.current.accent),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("AI 生成帖子", fontSize = 14.sp, color = Color.White)
        }
    }
}

private fun formatCount(count: Int): String {
    return when {
        count >= 10000 -> "${count / 10000}w"
        count >= 1000 -> "${count / 1000}k"
        else -> "$count"
    }
}


