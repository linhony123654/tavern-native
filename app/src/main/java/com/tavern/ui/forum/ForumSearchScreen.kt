package com.tavern.ui.forum

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tavern.data.model.ForumPost
import com.tavern.ui.theme.*

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ForumSearchScreen(
    onNavigateBack: () -> Unit,
    onPostClick: (String) -> Unit,
    viewModel: ForumViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var hasSearched by remember { mutableStateOf(false) }

    // Search results from local mock data
    val results by remember(query, uiState.posts) {
        derivedStateOf {
            if (query.isBlank()) emptyList()
            else uiState.posts.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true) ||
                it.tags.any { t -> t.contains(query, ignoreCase = true) } ||
                it.author.name.contains(query, ignoreCase = true)
            }
        }
    }

    val recentSearches = remember { mutableStateListOf("足球", "DeepSeek", "咖啡") }
    val hotSearches = listOf("苏超", "AI", "旅行", "职场", "流浪猫", "江苏")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalTavernColors.current.bg)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
    ) {
        // Search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = "返回", tint = LocalTavernColors.current.text, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = {
                    query = it
                    hasSearched = it.isNotBlank()
                },
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(LocalTavernColors.current.card)
                    .border(1.dp, LocalTavernColors.current.border, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = LocalTavernColors.current.text),
                singleLine = true,
                decorationBox = { innerTextField ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = LocalTavernColors.current.textTertiary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text("搜索帖子、用户、话题...", fontSize = 15.sp, color = LocalTavernColors.current.textTertiary)
                            }
                            innerTextField()
                        }
                        if (query.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "清除",
                                tint = LocalTavernColors.current.textTertiary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { query = ""; hasSearched = false }
                            )
                        }
                    }
                }
            )
        }

        if (!hasSearched || query.isBlank()) {
            // Suggestions
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        SectionHeader(title = "历史搜索", onClear = { recentSearches.clear() })
                    }
                    items(recentSearches) { term ->
                        SearchSuggestionItem(
                            text = term,
                            onClick = {
                                query = term
                                hasSearched = true
                                if (!recentSearches.contains(term)) recentSearches.add(0, term)
                            },
                            onDelete = { recentSearches.remove(term) }
                        )
                    }
                }

                item {
                    SectionHeader(title = "热门搜索", onClear = null)
                }
                item {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        hotSearches.forEach { term ->
                            HotSearchChip(
                                text = term,
                                onClick = {
                                    query = term
                                    hasSearched = true
                                    if (!recentSearches.contains(term)) recentSearches.add(0, term)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // Results
            if (results.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("没有找到相关帖子", fontSize = 16.sp, color = LocalTavernColors.current.textSecondary)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(results, key = { it.id }) { post ->
                        SearchResultItem(post = post, onClick = { onPostClick(post.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, onClear: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = LocalTavernColors.current.textSecondary)
        onClear?.let {
            Text(
                text = "清除",
                fontSize = 13.sp,
                color = LocalTavernColors.current.accent,
                modifier = Modifier.clickable(onClick = it)
            )
        }
    }
}

@Composable
private fun SearchSuggestionItem(text: String, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, contentDescription = null, tint = LocalTavernColors.current.textTertiary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = text, fontSize = 15.sp, color = LocalTavernColors.current.text)
        }
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "删除",
            tint = LocalTavernColors.current.textTertiary,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onDelete)
        )
    }
}

@Composable
private fun HotSearchChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(LocalTavernColors.current.borderLight)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text = text, fontSize = 13.sp, color = LocalTavernColors.current.textSecondary)
    }
}

@Composable
private fun SearchResultItem(post: ForumPost, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Text cover mini
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(LocalTavernColors.current.accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = post.title.take(1).uppercase(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = LocalTavernColors.current.accent
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = LocalTavernColors.current.text,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = post.author.name,
                    fontSize = 12.sp,
                    color = LocalTavernColors.current.textTertiary
                )
                Spacer(modifier = Modifier.width(4.dp))
                UserRoleBadge(role = post.author.role)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "♥ ${post.likes}",
                    fontSize = 12.sp,
                    color = LocalTavernColors.current.textTertiary
                )
            }
        }
    }
}
