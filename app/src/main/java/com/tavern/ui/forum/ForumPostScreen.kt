@file:OptIn(ExperimentalFoundationApi::class)
package com.tavern.ui.forum

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tavern.data.model.ForumComment
import com.tavern.data.model.ForumPost
import com.tavern.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ForumPostScreen(
    postId: String,
    onNavigateBack: () -> Unit,
    onUserClick: (String) -> Unit,
    viewModel: ForumViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val posts = uiState.posts
    val initialIndex = posts.indexOfFirst { it.id == postId }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { posts.size.coerceAtLeast(1) })

    // Load initial post detail
    LaunchedEffect(postId) {
        if (posts.isEmpty()) viewModel.loadPostDetail(postId)
        else viewModel.loadPostDetail(posts.getOrNull(initialIndex)?.id ?: postId)
    }

    // Load detail when page changes
    LaunchedEffect(pagerState.currentPage) {
        val currentPost = posts.getOrNull(pagerState.currentPage)
        currentPost?.let { viewModel.loadPostDetail(it.id) }
    }

    val post = uiState.currentPost

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalTavernColors.current.bg)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
    ) {
        if (posts.isEmpty() && post == null && uiState.isLoadingPosts) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LocalTavernColors.current.accent, modifier = Modifier.size(32.dp), strokeWidth = 2.dp)
            }
        } else if (posts.isEmpty() && post == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("帖子不存在", fontSize = 16.sp, color = LocalTavernColors.current.textSecondary)
            }
        } else {
            HorizontalPager(
                state = pagerState,
                beyondBoundsPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pagePost = posts.getOrNull(page) ?: post
                if (pagePost != null) {
                    PostDetailPage(
                        post = pagePost,
                        comments = if (page == pagerState.currentPage) uiState.comments else emptyList(),
                        commentText = if (page == pagerState.currentPage) uiState.commentText else "",
                        replyToAuthorName = if (page == pagerState.currentPage) uiState.replyToAuthorName else null,
                        onBackClick = onNavigateBack,
                        onUserClick = onUserClick,
                        onCommentChange = if (page == pagerState.currentPage) viewModel::onCommentTextChange else {{}},
                        onLikeClick = { viewModel.likePost(pagePost.id) },
                        onCollectClick = { viewModel.collectPost(pagePost.id) },
                        onSubmitComment = { viewModel.submitComment(pagePost.id) },
                        onLikeComment = { cid -> viewModel.likeComment(cid) },
                        onReplyClick = { cid, name -> viewModel.setReplyTo(cid, name) }
                    )
                }
            }
        }

        // Toast (shared across pages)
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
private fun PostDetailPage(
    post: ForumPost,
    comments: List<ForumComment>,
    commentText: String,
    replyToAuthorName: String?,
    onBackClick: () -> Unit,
    onUserClick: (String) -> Unit,
    onCommentChange: (String) -> Unit,
    onLikeClick: () -> Unit,
    onCollectClick: () -> Unit,
    onSubmitComment: () -> Unit,
    onLikeComment: (String) -> Unit,
    onReplyClick: (String, String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        PostDetailHeader(
            author = post.author,
            isFollowing = false,
            onBackClick = onBackClick,
            onFollowClick = { /* TODO */ },
            onShareClick = { /* TODO */ },
            onUserClick = { onUserClick(post.author.id) }
        )

        // Content
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Image Descriptions Pager (swipe left/right like Xiaohongshu)
            if (post.imageDescriptions.isNotEmpty()) {
                item {
                    ImageDescriptionPager(descriptions = post.imageDescriptions)
                }
            }

            // Title & Content
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = post.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = LocalTavernColors.current.text,
                        lineHeight = 26.sp
                    )
                    if (post.content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = post.content,
                            fontSize = 15.sp,
                            color = LocalTavernColors.current.textSecondary,
                            lineHeight = 22.sp
                        )
                    }
                    if (post.tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            post.tags.forEach { tag ->
                                Text(
                                    text = "#$tag",
                                    fontSize = 13.sp,
                                    color = LocalTavernColors.current.accent,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = post.createdAt,
                        fontSize = 12.sp,
                        color = LocalTavernColors.current.textTertiary
                    )
                }
            }

            // Stats
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    StatItem(count = post.likes, label = "赞")
                    StatItem(count = post.collects, label = "收藏")
                    StatItem(count = post.comments, label = "评论")
                }
            }

            // Divider
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(LocalTavernColors.current.border))
            }

            // Comments header
            item {
                Text(
                    text = "共 ${comments.size} 条评论",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = LocalTavernColors.current.text,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            // Comments
            items(comments, key = { it.id }) { comment ->
                CommentItem(
                    comment = comment,
                    onLikeClick = { onLikeComment(comment.id) },
                    onReplyClick = { onReplyClick(comment.id, comment.author.name) }
                )
            }
        }

        // Bottom Action Bar
        PostActionBar(
            post = post,
            commentText = commentText,
            replyToAuthorName = replyToAuthorName,
            onCommentChange = onCommentChange,
            onLikeClick = onLikeClick,
            onCollectClick = onCollectClick,
            onSubmitComment = onSubmitComment,
            onClearReply = { onReplyClick("", "") }
        )
    }
}

@Composable
private fun PostDetailHeader(
    author: com.tavern.data.model.ForumUser,
    isFollowing: Boolean,
    onBackClick: () -> Unit,
    onFollowClick: () -> Unit,
    onShareClick: () -> Unit,
    onUserClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Close, contentDescription = "返回", tint = LocalTavernColors.current.text, modifier = Modifier.size(22.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).clickable(onClick = onUserClick)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(LocalTavernColors.current.borderLight)
            ) {
                if (author.avatar.isNotBlank()) {
                    AsyncImage(
                        model = author.avatar,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = author.name.take(1).uppercase(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = LocalTavernColors.current.textTertiary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = author.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = LocalTavernColors.current.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            UserRoleBadge(role = author.role)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, LocalTavernColors.current.accent, RoundedCornerShape(999.dp))
                    .clickable(onClick = onFollowClick)
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isFollowing) "已关注" else "关注",
                    fontSize = 12.sp,
                    color = LocalTavernColors.current.accent,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onShareClick, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Share, contentDescription = "分享", tint = LocalTavernColors.current.text, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun ImageDescriptionPager(descriptions: List<String>) {
    val pagerState = rememberPagerState(pageCount = { descriptions.size })
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .padding(vertical = 8.dp)
        ) { page ->
            val index = page + 1
            val description = descriptions[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(LocalTavernColors.current.card)
                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(16.dp))
                    .padding(20.dp)
            ) {
                // Top label
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LocalTavernColors.current.accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$index",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LocalTavernColors.current.accent
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "图 $index / ${descriptions.size}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = LocalTavernColors.current.textSecondary
                        )
                    }
                    Text(
                        text = "🖼",
                        fontSize = 20.sp
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                // Description text
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopStart
                ) {
                    Text(
                        text = description,
                        fontSize = 16.sp,
                        color = LocalTavernColors.current.text,
                        lineHeight = 24.sp
                    )
                }
            }
        }
        // Page indicator dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(descriptions.size) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (isSelected) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) LocalTavernColors.current.accent else LocalTavernColors.current.border)
                )
            }
        }
    }
}

@Composable
private fun StatItem(count: Int, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$count",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalTavernColors.current.text
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            color = LocalTavernColors.current.textSecondary
        )
    }
}

@Composable
private fun CommentItem(
    comment: ForumComment,
    onLikeClick: () -> Unit,
    onReplyClick: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(LocalTavernColors.current.borderLight)
            ) {
                if (comment.author.avatar.isNotBlank()) {
                    AsyncImage(
                        model = comment.author.avatar,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = comment.author.name.take(1).uppercase(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = LocalTavernColors.current.textTertiary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.author.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = LocalTavernColors.current.textSecondary
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    UserRoleBadge(role = comment.author.role)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = comment.content,
                    fontSize = 14.sp,
                    color = LocalTavernColors.current.text,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.createdAt,
                        fontSize = 12.sp,
                        color = LocalTavernColors.current.textTertiary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "回复",
                        fontSize = 12.sp,
                        color = LocalTavernColors.current.textTertiary,
                        modifier = Modifier.clickable(onClick = onReplyClick)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (comment.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "点赞",
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onLikeClick),
                    tint = if (comment.isLiked) LocalTavernColors.current.danger else LocalTavernColors.current.textTertiary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${comment.likes}",
                    fontSize = 11.sp,
                    color = LocalTavernColors.current.textTertiary
                )
            }
        }

        // Replies
        if (comment.replies.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            comment.replies.forEach { reply ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 46.dp, top = 6.dp)
                ) {
                    Text(
                        text = reply.author.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = LocalTavernColors.current.textSecondary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    UserRoleBadge(role = reply.author.role)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "回复",
                        fontSize = 13.sp,
                        color = LocalTavernColors.current.textTertiary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = reply.replyTo ?: "",
                        fontSize = 13.sp,
                        color = LocalTavernColors.current.accent
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = reply.content,
                        fontSize = 13.sp,
                        color = LocalTavernColors.current.text,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        if (comment.replyCount > comment.replies.size) {
            Text(
                text = "—— 展开 ${comment.replyCount} 条回复",
                fontSize = 13.sp,
                color = LocalTavernColors.current.accent,
                modifier = Modifier.padding(start = 46.dp, top = 6.dp).clickable { onReplyClick() }
            )
        }
    }
}

@Composable
private fun PostActionBar(
    post: ForumPost,
    commentText: String,
    replyToAuthorName: String?,
    onCommentChange: (String) -> Unit,
    onLikeClick: () -> Unit,
    onCollectClick: () -> Unit,
    onSubmitComment: () -> Unit,
    onClearReply: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LocalTavernColors.current.card)
            .border(1.dp, LocalTavernColors.current.border)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Reply target indicator
        if (!replyToAuthorName.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "回复 @${replyToAuthorName}",
                    fontSize = 12.sp,
                    color = LocalTavernColors.current.accent,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "取消",
                    fontSize = 12.sp,
                    color = LocalTavernColors.current.textTertiary,
                    modifier = Modifier.clickable(onClick = onClearReply)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Comment input
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(LocalTavernColors.current.borderLight)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = commentText,
                    onValueChange = onCommentChange,
                    modifier = Modifier.weight(1f),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = LocalTavernColors.current.text),
                    singleLine = true,
                    cursorBrush = SolidColor(LocalTavernColors.current.accent),
                    decorationBox = { innerTextField ->
                        if (commentText.isEmpty()) {
                            val hint = if (!replyToAuthorName.isNullOrBlank()) "回复 @${replyToAuthorName}..." else "说点什么..."
                            Text(hint, fontSize = 14.sp, color = LocalTavernColors.current.textTertiary)
                        }
                        innerTextField()
                    }
                )
                if (commentText.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "发送",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = LocalTavernColors.current.accent,
                        modifier = Modifier.clickable(onClick = onSubmitComment)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Like
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (post.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "点赞",
                    modifier = Modifier.size(24.dp).clickable(onClick = onLikeClick),
                    tint = if (post.isLiked) LocalTavernColors.current.danger else LocalTavernColors.current.textSecondary
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(text = formatCount(post.likes), fontSize = 12.sp, color = LocalTavernColors.current.textSecondary)
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Collect
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (post.isCollected) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "收藏",
                    modifier = Modifier.size(24.dp).clickable(onClick = onCollectClick),
                    tint = if (post.isCollected) LocalTavernColors.current.accent else LocalTavernColors.current.textSecondary
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(text = formatCount(post.collects), fontSize = 12.sp, color = LocalTavernColors.current.textSecondary)
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Comment count
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = "评论",
                    modifier = Modifier.size(22.dp),
                    tint = LocalTavernColors.current.textSecondary
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(text = formatCount(post.comments), fontSize = 12.sp, color = LocalTavernColors.current.textSecondary)
            }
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
