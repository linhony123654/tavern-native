package com.tavern.ui.forum

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tavern.data.model.ForumMessage
import com.tavern.ui.theme.*

@Composable
fun ForumMessageScreen(
    onNavigateBack: () -> Unit,
    onMessageClick: (ForumMessage) -> Unit,
    viewModel: ForumViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadMessages()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalTavernColors.current.bg)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
    ) {
        // Header
        MessageHeader(
            onBackClick = onNavigateBack,
            onSearchClick = { /* TODO */ },
            onAddClick = { /* TODO */ }
        )

        // Quick actions
        QuickActionRow(
            unreadLike = 0,
            unreadFollow = 0,
            unreadComment = uiState.unreadCount,
            onLikeClick = { viewModel.setMessageType("like") },
            onFollowClick = { viewModel.setMessageType("follow") },
            onCommentClick = { viewModel.setMessageType("comment") }
        )

        // Filter chips
        MessageFilterChips(
            selectedType = uiState.messageType,
            onTypeSelected = { viewModel.setMessageType(it) }
        )

        // Message list
        if (uiState.isLoadingMessages && uiState.messages.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LocalTavernColors.current.accent, modifier = Modifier.size(32.dp), strokeWidth = 2.dp)
            }
        } else if (uiState.messages.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Text("暂无消息", fontSize = 16.sp, color = LocalTavernColors.current.textSecondary)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(uiState.messages, key = { it.id }) { message ->
                    MessageListItem(
                        message = message,
                        onClick = {
                            if (message.unread) viewModel.readMessage(message.id)
                            onMessageClick(message)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageHeader(
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Close, contentDescription = "返回", tint = LocalTavernColors.current.text, modifier = Modifier.size(22.dp))
        }
        Text(
            text = "消息",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalTavernColors.current.text
        )
        Row {
            IconButton(onClick = onSearchClick, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Search, contentDescription = "搜索", tint = LocalTavernColors.current.text, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = onAddClick, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Add, contentDescription = "添加", tint = LocalTavernColors.current.text, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    unreadLike: Int,
    unreadFollow: Int,
    unreadComment: Int,
    onLikeClick: () -> Unit,
    onFollowClick: () -> Unit,
    onCommentClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        QuickActionItem(
            icon = Icons.Default.Favorite,
            label = "赞和收藏",
            badge = unreadLike,
            iconBg = Color(0xFFFFE4E1),
            iconTint = LocalTavernColors.current.danger,
            onClick = onLikeClick
        )
        QuickActionItem(
            icon = Icons.Default.PersonAdd,
            label = "新增关注",
            badge = unreadFollow,
            iconBg = Color(0xFFE3F2FD),
            iconTint = Color(0xFF4A90D9),
            onClick = onFollowClick
        )
        QuickActionItem(
            icon = Icons.Default.ChatBubble,
            label = "评论和@",
            badge = unreadComment,
            iconBg = Color(0xFFE8F5E9),
            iconTint = LocalTavernColors.current.success,
            onClick = onCommentClick
        )
    }
}

@Composable
private fun QuickActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    badge: Int,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.size(52.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(26.dp))
            }
            if (badge > 0) {
                Badge(
                    containerColor = LocalTavernColors.current.danger,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(text = if (badge > 99) "99+" else "$badge", fontSize = 9.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, fontSize = 12.sp, color = LocalTavernColors.current.text)
    }
}

@Composable
private fun MessageFilterChips(
    selectedType: String,
    onTypeSelected: (String) -> Unit
) {
    val filters = listOf(
        "all" to "全部",
        "like" to "赞和收藏",
        "comment" to "评论",
        "follow" to "关注",
        "system" to "系统通知"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filters.forEach { (key, label) ->
            val isSelected = selectedType == key
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) LocalTavernColors.current.accent else LocalTavernColors.current.borderLight)
                    .clickable { onTypeSelected(key) }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    color = if (isSelected) Color.White else LocalTavernColors.current.textSecondary,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun MessageListItem(
    message: ForumMessage,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar or icon
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    when (message.type) {
                        "like" -> Color(0xFFFFE4E1)
                        "follow" -> Color(0xFFE3F2FD)
                        "comment" -> Color(0xFFE8F5E9)
                        else -> LocalTavernColors.current.borderLight
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (message.sender?.avatar?.isNotBlank() == true) {
                AsyncImage(
                    model = message.sender.avatar,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                val icon = when (message.type) {
                    "like" -> Icons.Default.Favorite
                    "follow" -> Icons.Default.PersonAdd
                    "comment" -> Icons.Default.ChatBubble
                    else -> Icons.Default.Notifications
                }
                val tint = when (message.type) {
                    "like" -> LocalTavernColors.current.danger
                    "follow" -> Color(0xFF4A90D9)
                    "comment" -> LocalTavernColors.current.success
                    else -> LocalTavernColors.current.textTertiary
                }
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = LocalTavernColors.current.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (message.unread) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(LocalTavernColors.current.danger)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = message.content,
                fontSize = 13.sp,
                color = LocalTavernColors.current.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = message.createdAt.substring(11, 16),
            fontSize = 12.sp,
            color = LocalTavernColors.current.textTertiary
        )
    }
}
