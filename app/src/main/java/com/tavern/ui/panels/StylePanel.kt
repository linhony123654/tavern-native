package com.tavern.ui.panels

import com.tavern.ui.theme.LocalTavernColors

import android.app.Application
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tavern.data.api.ApiClient
import com.tavern.data.model.SetActiveStyleRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Composable
fun StylePanel(
    characterName: String,
    onDismiss: () -> Unit,
    viewModel: StylePanelViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var visible by remember { mutableStateOf(true) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        viewModel.loadStyles()
    }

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
                            "文风",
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
                        // Auto-adaptation option
                        val isAuto = uiState.activeStyle.isNullOrBlank()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectStyle("") }
                                .padding(vertical = 12.dp),
                            color = Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isAuto) LocalTavernColors.current.accent else LocalTavernColors.current.textTertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "自动适配",
                                            fontSize = 15.sp,
                                            color = if (isAuto) LocalTavernColors.current.accent else LocalTavernColors.current.text,
                                            fontWeight = if (isAuto) FontWeight.Medium else FontWeight.Normal
                                        )
                                        Text(
                                            text = "根据角色卡和剧情自动选择文风",
                                            fontSize = 12.sp,
                                            color = LocalTavernColors.current.textTertiary
                                        )
                                    }
                                }
                                if (isAuto) {
                                    Box(
                                        modifier = Modifier
                                            .width(6.dp)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(LocalTavernColors.current.accent)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = LocalTavernColors.current.border.copy(alpha = 0.3f),
                            thickness = 0.5.dp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            "手动选择",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalTavernColors.current.textTertiary,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        if (uiState.styles.isEmpty()) {
                            Text(
                                "暂无文风文件",
                                modifier = Modifier.padding(vertical = 16.dp),
                                color = LocalTavernColors.current.textTertiary,
                                fontSize = 14.sp
                            )
                        } else {
                            Column {
                                uiState.styles.forEach { style ->
                                    StyleListItem(
                                        style = style,
                                        isActive = style == uiState.activeStyle,
                                        onClick = { viewModel.selectStyle(style) }
                                    )
                                }
                            }
                        }

                        if (uiState.suggestedStyle != null && uiState.suggestedStyle !in uiState.styles) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "建议为「${characterName}」添加「${uiState.suggestedStyle}」文风",
                                fontSize = 12.sp,
                                color = LocalTavernColors.current.textTertiary
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleListItem(
    style: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = style,
            fontSize = 15.sp,
            color = if (isActive) LocalTavernColors.current.accent else LocalTavernColors.current.text,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal
        )
        if (isActive) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(LocalTavernColors.current.accent)
            )
        }
    }
    HorizontalDivider(color = LocalTavernColors.current.border.copy(alpha = 0.2f), thickness = 0.5.dp)
}

data class StylePanelUiState(
    val styles: List<String> = emptyList(),
    val activeStyle: String? = null,
    val suggestedStyle: String? = null
)

class StylePanelViewModel(application: Application) : AndroidViewModel(application) {
    private val apiClient = ApiClient.getInstance(application)
    private val _uiState = MutableStateFlow(StylePanelUiState())
    val uiState: StateFlow<StylePanelUiState> = _uiState.asStateFlow()

    fun loadStyles() {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val stylesResp = api.getStyles()
                val activeResp = api.getActiveStyle()
                val styles = stylesResp.body()?.styles ?: emptyList()
                val active = activeResp.body()?.style
                // Simple heuristic: suggest style matching active character name
                val suggested = suggestStyle(styles)
                _uiState.value = StylePanelUiState(
                    styles = styles,
                    activeStyle = active,
                    suggestedStyle = suggested
                )
            } catch (_: Exception) {}
        }
    }

    fun selectStyle(style: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.setActiveStyle(SetActiveStyleRequest(style))
                _uiState.value = _uiState.value.copy(activeStyle = style.ifBlank { null })
            } catch (_: Exception) {}
        }
    }

    private fun suggestStyle(styles: List<String>): String? {
        return null
    }
}
