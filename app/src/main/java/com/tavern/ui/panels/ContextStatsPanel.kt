package com.tavern.ui.panels

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tavern.data.model.ContextStats

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContextStatsPanel(
    stats: ContextStats?,
    shouldArchive: Boolean,
    onArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("上下文统计", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭")
                }
            }

            if (stats == null) {
                Text("加载中...", modifier = Modifier.padding(vertical = 24.dp))
            } else {
                StatRow("消息总数", "${stats.messages_total}")
                StatRow("消息字符", "${stats.messages_chars}")
                StatRow("消息 Token", "${stats.messages_est_tokens}")
                StatRow("State Token", "${stats.state_est_tokens}")
                StatRow("总估算 Token", "${stats.total_est_tokens}")
                StatRow("模型上限", "${stats.model_limit}")

                stats.warning?.let {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (stats.total_est_tokens ?: 0 > (stats.red_threshold ?: 0))
                                MaterialTheme.colorScheme.errorContainer
                            else
                                MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Text(
                            it,
                            modifier = Modifier.padding(12.dp),
                            color = if (stats.total_est_tokens ?: 0 > (stats.red_threshold ?: 0))
                                MaterialTheme.colorScheme.onErrorContainer
                            else
                                MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                if (shouldArchive) {
                    Button(
                        onClick = onArchive,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Text("归档旧消息")
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}
