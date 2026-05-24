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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tavern.data.model.Npc

@Composable
fun NpcProfilePanel(
    npc: Npc,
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
                    .fillMaxHeight(0.92f)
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
                            .verticalScroll(rememberScrollState())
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
                            Column {
                                Text(
                                    npc.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = LocalTavernColors.current.text
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    npc.present?.let { present ->
                                        StatusTag(
                                            text = if (present) "在场" else "离场",
                                            color = if (present) Color(0xFF8A9A7B) else LocalTavernColors.current.textTertiary
                                        )
                                    }
                                    npc.important?.let { important ->
                                        if (important) {
                                            StatusTag(
                                                text = "重要",
                                                color = LocalTavernColors.current.accent
                                            )
                                        }
                                    }
                                    npc.gone?.let { gone ->
                                        val goneText = when (gone) {
                                            is String -> gone
                                            else -> "已离开"
                                        }
                                        StatusTag(
                                            text = goneText,
                                            color = Color(0xFFB88A8A)
                                        )
                                    }
                                }
                            }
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

                        // Affinity arc
                        npc.affinity?.let { affinity ->
                            SectionRule()
                            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                                Text(
                                    "好感度",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 1.5.sp
                                    ),
                                    color = LocalTavernColors.current.textTertiary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                AffinityArc(value = affinity.toFloat())
                            }
                        }

                        // Body parts
                        if (npc.body.isNotEmpty()) {
                            SectionRule()
                            Text(
                                "身体状态",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.5.sp
                                ),
                                color = LocalTavernColors.current.textTertiary,
                                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                            )
                            npc.body.forEachIndexed { index, part ->
                                StaggerItem(index = index) {
                                    BodyPartRow(part = part.part, status = part.status)
                                }
                                if (index < npc.body.size - 1) {
                                    HorizontalDivider(
                                        color = LocalTavernColors.current.border.copy(alpha = 0.25f),
                                        thickness = 0.5.dp
                                    )
                                }
                            }
                        }

                        // Outfit
                        if (npc.outfit.isNotEmpty()) {
                            SectionRule()
                            Text(
                                "服装",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.5.sp
                                ),
                                color = LocalTavernColors.current.textTertiary,
                                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                            )
                            npc.outfit.forEachIndexed { index, slot ->
                                StaggerItem(index = index) {
                                    OutfitRow(
                                        slot = slot.slot,
                                        worn = slot.worn,
                                        item = slot.item
                                    )
                                }
                                if (index < npc.outfit.size - 1) {
                                    HorizontalDivider(
                                        color = LocalTavernColors.current.border.copy(alpha = 0.25f),
                                        thickness = 0.5.dp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(40.dp))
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
private fun AffinityArc(value: Float) {
    val clamped = value.coerceIn(0f, 100f)
    val arcColor = when {
        clamped >= 80 -> Color(0xFFC57E62)
        clamped >= 50 -> Color(0xFF8A9A7B)
        else -> Color(0xFFB88A8A)
    }

    val animatedValue by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "affinity_arc"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val borderLightColor = LocalTavernColors.current.borderLight
        Box(
            modifier = Modifier.size(80.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 6.dp.toPx()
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${animatedValue.toInt()}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = LocalTavernColors.current.text
                )
                Text(
                    "/100",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp
                    ),
                    color = LocalTavernColors.current.textTertiary
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(LocalTavernColors.current.borderLight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedValue / 100f)
                        .height(3.dp)
                        .background(arcColor)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                when {
                    animatedValue >= 80 -> "关系亲密"
                    animatedValue >= 50 -> "关系尚可"
                    else -> "关系冷淡"
                },
                style = MaterialTheme.typography.labelSmall,
                color = arcColor
            )
        }
    }
}

@Composable
private fun BodyPartRow(part: String, status: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "●",
                style = MaterialTheme.typography.bodySmall,
                color = LocalTavernColors.current.accent.copy(alpha = 0.5f)
            )
            Text(
                part,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = LocalTavernColors.current.text
            )
        }
        Text(
            status,
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 20.sp
            ),
            color = LocalTavernColors.current.accent
        )
    }
}

@Composable
private fun OutfitRow(slot: String, worn: Boolean, item: String?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 7.dp)
                    .size(5.dp)
                    .background(
                        if (worn) LocalTavernColors.current.accent.copy(alpha = 0.6f)
                        else LocalTavernColors.current.borderLight
                    )
            )
            Column {
                Text(
                    slot,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (!worn) TextDecoration.LineThrough else null
                    ),
                    color = if (worn) LocalTavernColors.current.text else LocalTavernColors.current.textTertiary
                )
                item?.let {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall.copy(
                            lineHeight = 16.sp
                        ),
                        color = LocalTavernColors.current.textSecondary
                    )
                }
            }
        }
        Text(
            if (worn) "穿着" else "未穿",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium
            ),
            color = if (worn) LocalTavernColors.current.accent else LocalTavernColors.current.textTertiary,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun StatusTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp
            ),
            color = color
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
