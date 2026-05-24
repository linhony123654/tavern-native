package com.tavern.ui.panels

import com.tavern.ui.theme.LocalTavernColors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tavern.data.model.Relation

@Composable
fun RelationPanel(
    relations: List<Relation>,
    onDismiss: () -> Unit
) {
    var visible by remember { mutableStateOf(true) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable { visible = false; onDismiss() }
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffset > 200f) {
                                    visible = false; onDismiss()
                                }
                                dragOffset = 0f
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            if (dragAmount > 0) {
                                dragOffset += dragAmount
                                if (dragOffset > 350f) {
                                    visible = false; onDismiss()
                                }
                            }
                        }
                    },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color(0xFFFAF8F5),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(vertical = 10.dp)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(LocalTavernColors.current.textTertiary.copy(alpha = 0.3f))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "关系网",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = LocalTavernColors.current.text
                                )
                            )
                            Text(
                                "×",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = LocalTavernColors.current.textTertiary,
                                    fontWeight = FontWeight.Light
                                ),
                                modifier = Modifier
                                    .clickable { visible = false; onDismiss() }
                                    .padding(8.dp)
                            )
                        }

                        if (relations.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "暂无关系",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalTavernColors.current.textTertiary
                                )
                            }
                        } else {
                            LazyColumn {
                                itemsIndexed(relations) { index, rel ->
                                    StaggerItem(index = index) {
                                        RelationItem(rel = rel)
                                    }
                                }
                                item { Spacer(modifier = Modifier.height(32.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaggerItem(index: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(index * 50L + 100L)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 6 }
    ) {
        content()
    }
}

@Composable
private fun RelationItem(rel: Relation) {
    val accentColor = relationColor(rel.type)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        // From → To
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                rel.from,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = LocalTavernColors.current.text
            )
            Text(
                "  →  ",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalTavernColors.current.textTertiary
            )
            Text(
                rel.to,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = LocalTavernColors.current.text
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Type tag + label
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(accentColor.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    rel.type,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    ),
                    color = accentColor
                )
            }
            rel.label?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalTavernColors.current.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(
            color = LocalTavernColors.current.border.copy(alpha = 0.3f),
            thickness = 0.5.dp
        )
    }
}

@Composable
private fun relationColor(type: String): Color {
    return when {
        type.contains("夫妻") || type.contains("妻子") || type.contains("丈夫") -> Color(0xFFE91E63)
        type.contains("情人") || type.contains("恋人") || type.contains("情侣") -> Color(0xFFFF5722)
        type.contains("暧昧") || type.contains("心动") || type.contains("喜欢") -> Color(0xFFFF9800)
        type.contains("敌") || type.contains("仇") || type.contains("对立") -> Color(0xFFF44336)
        type.contains("父") || type.contains("母") || type.contains("兄") || type.contains("弟") || type.contains("姐") || type.contains("妹") || type.contains("亲") || type.contains("血缘") -> Color(0xFF2196F3)
        type.contains("同事") || type.contains("同僚") || type.contains("搭档") || type.contains("上司") || type.contains("下属") -> Color(0xFF607D8B)
        type.contains("朋友") || type.contains("友") || type.contains("闺蜜") -> Color(0xFF4CAF50)
        else -> LocalTavernColors.current.textTertiary
    }
}
