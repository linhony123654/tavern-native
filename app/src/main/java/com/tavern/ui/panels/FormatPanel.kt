package com.tavern.ui.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tavern.data.api.TextFormat
import com.tavern.ui.theme.LocalTavernColors

@Composable
fun FormatPanel(
    textFormat: TextFormat,
    onTextFormatChange: (TextFormat) -> Unit,
    onDismiss: () -> Unit
) {
    var visible by remember { mutableStateOf(true) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var localFormat by remember(textFormat) { mutableStateOf(textFormat) }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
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
                color = LocalTavernColors.current.card,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .width(32.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(LocalTavernColors.current.textTertiary.copy(alpha = 0.4f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "正文格式",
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

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        FormatSliderRow(
                            label = "字号",
                            value = localFormat.fontSize,
                            range = 12f..22f,
                            display = "${localFormat.fontSize.toInt()}sp",
                            onValueChange = {
                                localFormat = localFormat.copy(fontSize = it)
                                onTextFormatChange(localFormat)
                            }
                        )

                        FormatSliderRow(
                            label = "行间距",
                            value = localFormat.lineHeightMultiplier,
                            range = 1.2f..2.2f,
                            display = String.format("%.1fx", localFormat.lineHeightMultiplier),
                            onValueChange = {
                                localFormat = localFormat.copy(lineHeightMultiplier = it)
                                onTextFormatChange(localFormat)
                            }
                        )

                        FormatSliderRow(
                            label = "段间距",
                            value = localFormat.paragraphSpacing,
                            range = 0f..32f,
                            display = "${localFormat.paragraphSpacing.toInt()}dp",
                            onValueChange = {
                                localFormat = localFormat.copy(paragraphSpacing = it)
                                onTextFormatChange(localFormat)
                            }
                        )

                        FormatSliderRow(
                            label = "字间距",
                            value = localFormat.letterSpacing,
                            range = -0.5f..2f,
                            display = String.format("%.1fsp", localFormat.letterSpacing),
                            onValueChange = {
                                localFormat = localFormat.copy(letterSpacing = it)
                                onTextFormatChange(localFormat)
                            }
                        )

                        FormatSliderRow(
                            label = "左右间距",
                            value = localFormat.horizontalPadding,
                            range = 8f..48f,
                            display = "${localFormat.horizontalPadding.toInt()}dp",
                            onValueChange = {
                                localFormat = localFormat.copy(horizontalPadding = it)
                                onTextFormatChange(localFormat)
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            "字体",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = LocalTavernColors.current.textTertiary,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FontFamilyChip(
                                label = "衬线",
                                selected = localFormat.fontFamilyName == "serif",
                                fontFamily = FontFamily.Serif,
                                onClick = {
                                    localFormat = localFormat.copy(fontFamilyName = "serif")
                                    onTextFormatChange(localFormat)
                                }
                            )
                            FontFamilyChip(
                                label = "无衬线",
                                selected = localFormat.fontFamilyName == "sans",
                                fontFamily = FontFamily.SansSerif,
                                onClick = {
                                    localFormat = localFormat.copy(fontFamilyName = "sans")
                                    onTextFormatChange(localFormat)
                                }
                            )
                            FontFamilyChip(
                                label = "等宽",
                                selected = localFormat.fontFamilyName == "monospace",
                                fontFamily = FontFamily.Monospace,
                                onClick = {
                                    localFormat = localFormat.copy(fontFamilyName = "monospace")
                                    onTextFormatChange(localFormat)
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(
                            color = LocalTavernColors.current.border.copy(alpha = 0.3f),
                            thickness = 0.5.dp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            "预览",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalTavernColors.current.textTertiary,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LocalTavernColors.current.bg)
                                .padding(16.dp)
                        ) {
                            val previewFont = when (localFormat.fontFamilyName) {
                                "monospace" -> FontFamily.Monospace
                                "sans" -> FontFamily.SansSerif
                                else -> FontFamily.Serif
                            }
                            val previewStyle = androidx.compose.ui.text.TextStyle(
                                fontSize = localFormat.fontSize.sp,
                                lineHeight = (localFormat.fontSize * localFormat.lineHeightMultiplier).sp,
                                letterSpacing = localFormat.letterSpacing.sp,
                                fontFamily = previewFont,
                                color = LocalTavernColors.current.text
                            )
                            Column {
                                Text(
                                    text = "风急天高猿啸哀，渚清沙白鸟飞回。",
                                    style = previewStyle
                                )
                                if (localFormat.paragraphSpacing > 0) {
                                    Spacer(modifier = Modifier.height(localFormat.paragraphSpacing.dp))
                                }
                                Text(
                                    text = "无边落木萧萧下，不尽长江滚滚来。",
                                    style = previewStyle
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                fontSize = 14.sp,
                color = LocalTavernColors.current.textSecondary
            )
            Text(
                display,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = LocalTavernColors.current.accent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = LocalTavernColors.current.accent,
                activeTrackColor = LocalTavernColors.current.accent,
                inactiveTrackColor = LocalTavernColors.current.border.copy(alpha = 0.4f)
            ),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun FontFamilyChip(
    label: String,
    selected: Boolean,
    fontFamily: FontFamily,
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
            fontFamily = fontFamily,
            color = if (selected) LocalTavernColors.current.accent else LocalTavernColors.current.textSecondary,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}
