package com.tavern.ui.panels

import com.tavern.ui.theme.LocalTavernColors

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tavern.data.model.AppSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPanel(
    settings: AppSettings?,
    themeMode: String = "auto",
    onThemeModeChange: (String) -> Unit = {},
    onToggleApi: () -> Unit,
    onToggleStream: () -> Unit,
    onToggleForum: () -> Unit = {},
    onToggleFilterTags: () -> Unit = {},
    onRoleChange: (String) -> Unit = {},
    onEditIronRule: () -> Unit = {},
    ironRule: String? = null,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("设置 / SETTINGS", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭")
                }
            }

            if (settings == null) {
                Text("加载中...", modifier = Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn {
                    item {
                        ListItem(
                            headlineContent = { Text("Web 模式") },
                            trailingContent = {
                                Switch(
                                    checked = settings.webMode ?: true,
                                    onCheckedChange = null
                                )
                            }
                        )
                    }
                    item {
                        ListItem(
                            headlineContent = { Text("上帝视角") },
                            trailingContent = {
                                Switch(
                                    checked = settings.godView ?: false,
                                    onCheckedChange = null
                                )
                            }
                        )
                    }
                    item {
                        val apiEnabled = settings.apiEnabled == true
                        val activeSource = settings.apiSources.find { it.id == settings.apiActive }
                        ListItem(
                            headlineContent = { Text("外部 API") },
                            supportingContent = {
                                if (apiEnabled && activeSource != null) {
                                    Text("${activeSource.name} (${activeSource.model})")
                                } else {
                                    Text("本地后端")
                                }
                            },
                            trailingContent = {
                                Switch(
                                    checked = apiEnabled,
                                    onCheckedChange = { onToggleApi() }
                                )
                            },
                            modifier = Modifier.clickable { onToggleApi() }
                        )
                    }
                    if (settings.apiEnabled == true) {
                        item {
                            Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)) {
                                Text(
                                    text = "全局铁律 / IRON RULE",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LocalTavernColors.current.text
                                )
                                Text(
                                    text = "优先级最高，仅 API 模式生效。内容将插入到 System Prompt 最顶部。",
                                    fontSize = 11.sp,
                                    color = LocalTavernColors.current.textTertiary,
                                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                                )
                                OutlinedButton(
                                    onClick = onEditIronRule,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (ironRule.isNullOrBlank()) "编辑全局铁律" else "编辑全局铁律（已设置 ${ironRule.length} 字）"
                                    )
                                }
                            }
                        }
                    }
                    item {
                        ListItem(
                            headlineContent = { Text("流式输出") },
                            supportingContent = { Text("实时逐字显示 AI 回复") },
                            trailingContent = {
                                Switch(
                                    checked = settings.streamOutput == true,
                                    onCheckedChange = { onToggleStream() }
                                )
                            },
                            modifier = Modifier.clickable { onToggleStream() }
                        )
                    }
                    item {
                        ListItem(
                            headlineContent = { Text("模型上下文限制") },
                            supportingContent = { Text("${settings.modelContextLimit ?: 200000} tokens") }
                        )
                    }
                    item {
                        ListItem(
                            headlineContent = { Text("过滤标签") },
                            supportingContent = { Text("移除消息正文中的 HTML 标签") },
                            trailingContent = {
                                Switch(
                                    checked = settings.filterTags == true,
                                    onCheckedChange = { onToggleFilterTags() }
                                )
                            },
                            modifier = Modifier.clickable { onToggleFilterTags() }
                        )
                    }
                    item {
                        ListItem(
                            headlineContent = { Text("论坛功能") },
                            supportingContent = { Text("在菜单中显示论坛入口") },
                            trailingContent = {
                                Switch(
                                    checked = settings.forumEnabled == true,
                                    onCheckedChange = { onToggleForum() }
                                )
                            },
                            modifier = Modifier.clickable { onToggleForum() }
                        )
                    }
                    item {
                        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp)) {
                            Text(
                                text = "论坛角色",
                                fontSize = 14.sp,
                                color = LocalTavernColors.current.textSecondary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val roles = listOf("普通用户", "会员", "超级会员", "管理员")
                                roles.forEach { role ->
                                    val selected = settings.forumRole == role
                                    RoleChip(
                                        label = role,
                                        selected = selected,
                                        onClick = { onRoleChange(role) }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        // Theme mode selector
                        Column(modifier = Modifier.padding(vertical = 12.dp)) {
                            Text(
                                text = "外观",
                                fontSize = 14.sp,
                                color = LocalTavernColors.current.textSecondary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeChip(
                                    label = "跟随系统",
                                    selected = themeMode == "auto",
                                    onClick = { onThemeModeChange("auto") }
                                )
                                ThemeChip(
                                    label = "白昼",
                                    selected = themeMode == "light",
                                    onClick = { onThemeModeChange("light") }
                                )
                                ThemeChip(
                                    label = "黑夜",
                                    selected = themeMode == "dark",
                                    onClick = { onThemeModeChange("dark") }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun RoleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val (textColor, bgColor) = when (label) {
        "普通用户" -> Pair(Color(0xFF757575), Color(0xFFEEEEEE))
        "会员" -> Pair(Color(0xFFF57C00), Color(0xFFFFF3E0))
        "超级会员" -> Pair(Color(0xFF7B1FA2), Color(0xFFF3E5F5))
        "管理员" -> Pair(Color(0xFFC62828), Color(0xFFFFEBEE))
        else -> Pair(LocalTavernColors.current.textSecondary, LocalTavernColors.current.border.copy(alpha = 0.15f))
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) bgColor else LocalTavernColors.current.border.copy(alpha = 0.15f))
            .border(1.dp, if (selected) textColor else LocalTavernColors.current.border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            fontSize = 12.sp,
            color = if (selected) textColor else LocalTavernColors.current.textSecondary,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun ThemeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) LocalTavernColors.current.accent.copy(alpha = 0.12f)
                else LocalTavernColors.current.border.copy(alpha = 0.15f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            fontSize = 13.sp,
            color = if (selected) LocalTavernColors.current.accent else LocalTavernColors.current.textSecondary,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}
