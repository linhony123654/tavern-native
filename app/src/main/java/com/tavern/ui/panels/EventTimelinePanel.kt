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
import com.tavern.data.model.Event

@Composable
fun EventTimelinePanel(
    events: List<Event>,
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
                                "事件",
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

                        if (events.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "暂无事件",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalTavernColors.current.textTertiary
                                )
                            }
                        } else {
                            LazyColumn {
                                itemsIndexed(events.asReversed()) { index, event ->
                                    StaggerItem(index = index) {
                                        EventItem(event = event)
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
private fun EventItem(event: Event) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        // Time + type tag row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                event.time,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                ),
                color = LocalTavernColors.current.textTertiary
            )
            if (event.type.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .background(
                            LocalTavernColors.current.accent.copy(alpha = 0.1f),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        event.type,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp
                        ),
                        color = LocalTavernColors.current.accent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            event.summary,
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 22.sp
            ),
            color = LocalTavernColors.current.text
        )

        if (event.actors.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                event.actors.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = LocalTavernColors.current.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(
            color = LocalTavernColors.current.border.copy(alpha = 0.3f),
            thickness = 0.5.dp
        )
    }
}
