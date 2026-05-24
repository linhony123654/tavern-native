package com.tavern.ui.forum

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tavern.data.model.ForumPost
import com.tavern.data.model.ForumUser
import com.tavern.ui.theme.*

@Composable
fun ForumProfileScreen(
    userId: String,
    onNavigateBack: () -> Unit,
    onEditProfile: () -> Unit,
    onPostClick: (String) -> Unit,
    viewModel: ForumViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val user = uiState.profileUser
    var selectedTab by remember { mutableStateOf("notes") }

    LaunchedEffect(userId) {
        viewModel.loadUserProfile(userId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalTavernColors.current.bg)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
    ) {
        if (uiState.isLoadingProfile) {
            Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LocalTavernColors.current.accent, modifier = Modifier.size(32.dp), strokeWidth = 2.dp)
            }
        } else if (user == null) {
            Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Text("用户不存在", fontSize = 16.sp, color = LocalTavernColors.current.textSecondary)
            }
        } else {
            // Header background
            ProfileHeader(
                user = user,
                onBackClick = onNavigateBack,
                onEditClick = onEditProfile,
                onFollowClick = { viewModel.followUser(userId) }
            )

            // Quick cards
            QuickCardsRow()

            // Tabs
            ProfileTabs(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )

            // Content
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    "notes" -> UserPostsGrid(
                        posts = uiState.userPosts,
                        onPostClick = onPostClick,
                        onCreateClick = { /* TODO */ }
                    )
                    else -> EmptyTabContent(tab = selectedTab)
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(
    user: ForumUser,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onFollowClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF2C3E50))
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = "返回", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            if (user.id == "me") {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .clickable(onClick = onEditClick)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("编辑主页", fontSize = 12.sp, color = Color.White)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Avatar & Info
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(LocalTavernColors.current.borderLight)
                    .border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            ) {
                if (user.avatar.isNotBlank()) {
                    AsyncImage(
                        model = user.avatar,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = user.name.take(1).uppercase(),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = user.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    UserRoleBadge(role = user.role)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = user.bio ?: "点击这里，填写简介",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            StatColumn(count = user.following, label = "关注")
            StatColumn(count = user.followers, label = "粉丝")
            StatColumn(count = user.likesReceived, label = "获赞与收藏")
        }

        // Follow button (if viewing other user)
        if (user.id != "me") {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (user.isFollowing) Color.White.copy(alpha = 0.15f) else Color.White)
                    .clickable(onClick = onFollowClick)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (user.isFollowing) "已关注" else "关注",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (user.isFollowing) Color.White else Color(0xFF2C3E50)
                )
            }
        }
    }
}

@Composable
private fun StatColumn(count: Int, label: String) {
    Column {
        Text(
            text = "$count",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun QuickCardsRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickCard(icon = Icons.Default.History, title = "浏览记录", subtitle = "看过的笔记", modifier = Modifier.weight(1f))
        QuickCard(icon = Icons.Default.EmojiEvents, title = "创作大赛", subtitle = "为新生代好作品助力", modifier = Modifier.weight(1f))
        QuickCard(icon = Icons.Default.Groups, title = "群聊", subtitle = "查看详情", modifier = Modifier.weight(1f))
    }
}

@Composable
private fun QuickCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LocalTavernColors.current.card)
            .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
            .clickable { }
            .padding(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = LocalTavernColors.current.accent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = LocalTavernColors.current.text)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = subtitle, fontSize = 11.sp, color = LocalTavernColors.current.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ProfileTabs(
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    val tabs = listOf(
        "notes" to "笔记",
        "comments" to "评论",
        "collects" to "收藏",
        "likes" to "赞过"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        tabs.forEach { (key, label) ->
            val isSelected = selectedTab == key
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onTabSelected(key) }
            ) {
                Text(
                    text = label,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) LocalTavernColors.current.text else LocalTavernColors.current.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(LocalTavernColors.current.accent)
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(LocalTavernColors.current.border))
}

@Composable
private fun UserPostsGrid(
    posts: List<ForumPost>,
    onPostClick: (String) -> Unit,
    onCreateClick: () -> Unit
) {
    if (posts.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("📝", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "是时候发笔记了",
                fontSize = 16.sp,
                color = LocalTavernColors.current.textSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(999.dp))
                    .clickable(onClick = onCreateClick)
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text("去发布", fontSize = 14.sp, color = LocalTavernColors.current.text)
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(posts, key = { it.id }) { post ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.85f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LocalTavernColors.current.card)
                        .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(12.dp))
                        .clickable { onPostClick(post.id) }
                ) {
                    if (post.images.isNotEmpty()) {
                        AsyncImage(
                            model = post.images.first(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(LocalTavernColors.current.borderLight), contentAlignment = Alignment.Center) {
                            Text(post.title.take(1).uppercase(), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = LocalTavernColors.current.textTertiary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTabContent(tab: String) {
    val message = when (tab) {
        "comments" -> "还没有评论"
        "collects" -> "还没有收藏"
        "likes" -> "还没有赞过"
        else -> "空空如也"
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = message, fontSize = 16.sp, color = LocalTavernColors.current.textSecondary)
    }
}
