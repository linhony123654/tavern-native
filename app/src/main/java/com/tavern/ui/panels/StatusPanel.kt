package com.tavern.ui.panels

import com.tavern.ui.theme.LocalTavernColors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tavern.data.model.GameState
import com.tavern.data.model.Npc

@Composable
fun StatusPanel(
    state: GameState?,
    onNpcClick: (Npc) -> Unit,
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

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        item { EditorialHeader(onDismiss = { visible = false; onDismiss() }) }

                        item { SectionRule() }

                        item {
                            InfoStrip(
                                world = state?.world,
                                location = state?.location,
                                time = state?.time
                            )
                        }

                        state?.intimacy?.let { intimacy ->
                            if (intimacy.isNotEmpty()) {
                                item { SectionRule() }
                                item {
                                    Column(modifier = Modifier.padding(vertical = 16.dp)) {
                                        Text(
                                            "亲密状态",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 1.5.sp
                                            ),
                                            color = LocalTavernColors.current.textTertiary
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        intimacy.entries.toList().forEachIndexed { index, (key, value) ->
                                            val num = when (value) {
                                                is Number -> value.toFloat()
                                                else -> 0f
                                            }
                                            StaggerItem(index = index) {
                                                IntimacyArc(label = key, value = num)
                                            }
                                            Spacer(modifier = Modifier.height(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        val presentNpcs = state?.npcs?.filter { it.present == true && it.gone == null } ?: emptyList()
                        if (presentNpcs.isNotEmpty()) {
                            item { SectionRule() }
                            item {
                                Text(
                                    "在场人物",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 1.5.sp
                                    ),
                                    color = LocalTavernColors.current.textTertiary,
                                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                                )
                            }
                            itemsIndexed(presentNpcs, key = { _, npc -> npc.name }) { index, npc ->
                                StaggerItem(index = index) {
                                    EditorialNpcCard(npc = npc, onClick = { onNpcClick(npc) })
                                }
                            }
                        }

                        val inventory = state?.inventory ?: emptyList()
                        if (inventory.isNotEmpty()) {
                            item { SectionRule() }
                            item {
                                Text(
                                    "物品栏",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 1.5.sp
                                    ),
                                    color = LocalTavernColors.current.textTertiary,
                                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                                )
                            }
                            itemsIndexed(inventory, key = { _, item -> item.name }) { index, item ->
                                StaggerItem(index = index) {
                                    InventoryListItem(item = item)
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(40.dp)) }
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
private fun EditorialHeader(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "状态",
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
                .clickable { onDismiss() }
                .padding(8.dp)
        )
    }
}

@Composable
private fun InfoStrip(world: String?, location: String?, time: String?) {
    if (world == null && location == null && time == null) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        InfoCell(label = "世界", value = world, modifier = Modifier.weight(1f))
        if (world != null && (location != null || time != null)) {
            VerticalDivider()
        }
        InfoCell(label = "位置", value = location, modifier = Modifier.weight(1.2f))
        if (location != null && time != null) {
            VerticalDivider()
        }
        InfoCell(label = "时间", value = time, modifier = Modifier.weight(0.8f))
    }
}

@Composable
private fun InfoCell(label: String, value: String?, modifier: Modifier = Modifier) {
    if (value == null) return
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                letterSpacing = 1.2.sp
            ),
            color = LocalTavernColors.current.textTertiary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp
            ),
            color = LocalTavernColors.current.text,
            maxLines = 2
        )
    }
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(32.dp)
            .background(LocalTavernColors.current.border.copy(alpha = 0.5f))
    )
}

@Composable
private fun IntimacyArc(label: String, value: Float) {
    val clamped = value.coerceIn(0f, 100f)
    val arcColor = when {
        clamped >= 80 -> Color(0xFFC57E62)
        clamped >= 50 -> Color(0xFF8A9A7B)
        else -> Color(0xFFB88A8A)
    }

    val animatedValue by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "intimacy_arc"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val borderLightColor = LocalTavernColors.current.borderLight
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 5.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = borderLightColor,
                    startAngle = -225f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                drawArc(
                    color = arcColor,
                    startAngle = -225f,
                    sweepAngle = 270f * (animatedValue / 100f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Text(
                "${animatedValue.toInt()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = LocalTavernColors.current.text
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = LocalTavernColors.current.text
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(LocalTavernColors.current.borderLight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedValue / 100f)
                        .height(2.dp)
                        .background(arcColor)
                )
            }
        }
    }
}

@Composable
private fun EditorialNpcCard(npc: Npc, onClick: () -> Unit) {
    val accentColor = when {
        npc.affinity == null -> LocalTavernColors.current.border
        npc.affinity >= 80 -> LocalTavernColors.current.accent
        npc.affinity >= 50 -> Color(0xFF8A9A7B)
        else -> Color(0xFFB88A8A)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    npc.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = LocalTavernColors.current.text
                )
                npc.affinity?.let { affinity ->
                    Text(
                        "$affinity",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = accentColor
                    )
                }
            }

            if (npc.body.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    npc.body.joinToString(" · ") { "${it.part}: ${it.status}" },
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineHeight = 16.sp
                    ),
                    color = LocalTavernColors.current.textSecondary,
                    maxLines = 1
                )
            }

            if (npc.outfit.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                val wornCount = npc.outfit.count { it.worn }
                val totalCount = npc.outfit.size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "穿着 $wornCount / $totalCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalTavernColors.current.textTertiary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        npc.outfit.take(6).forEach { slot ->
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(
                                        if (slot.worn) accentColor.copy(alpha = 0.6f)
                                        else LocalTavernColors.current.borderLight
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(accentColor.copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
private fun InventoryListItem(item: com.tavern.data.model.InventoryItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "●",
            style = MaterialTheme.typography.bodySmall,
            color = LocalTavernColors.current.accent.copy(alpha = 0.7f)
        )
        Text(
            item.name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Normal
            ),
            color = LocalTavernColors.current.text,
            modifier = Modifier.weight(1f)
        )
        item.desc?.let { desc ->
            Text(
                desc,
                style = MaterialTheme.typography.labelSmall,
                color = LocalTavernColors.current.textTertiary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            "×${item.count ?: 1}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium
            ),
            color = LocalTavernColors.current.textSecondary,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun SectionRule() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = LocalTavernColors.current.border.copy(alpha = 0.4f),
        thickness = 0.5.dp
    )
}
