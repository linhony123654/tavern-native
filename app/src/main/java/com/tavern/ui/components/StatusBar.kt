package com.tavern.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tavern.data.model.GameState
import com.tavern.data.model.Npc

@Composable
fun StatusBar(
    state: GameState?,
    onNpcClick: (Npc) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state == null) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp)
    ) {
        // Info cards row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.world?.let {
                InfoChip(label = "世界", value = it, modifier = Modifier.weight(1f))
            }
            state.location?.let {
                InfoChip(label = "位置", value = it, modifier = Modifier.weight(1f))
            }
            state.time?.let {
                InfoChip(label = "时间", value = it, modifier = Modifier.weight(1f))
            }
        }

        if (state.weather != null || state.temp != null) {
            Spacer(modifier = Modifier.height(4.dp))
            val weatherText = buildString {
                state.weather?.let { append(it) }
                state.temp?.let { append(" $it") }
            }
            InfoChip(label = "天气", value = weatherText, modifier = Modifier.fillMaxWidth(0.5f))
        }

        // NPC tags
        val presentNpcs = state.npcs.filter { it.present == true && it.gone == null }
        if (presentNpcs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(presentNpcs, key = { it.name }) { npc ->
                    NpcTagChip(
                        npc = npc,
                        onClick = { onNpcClick(npc) }
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NpcTagChip(
    npc: Npc,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (npc.important == true) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = npc.name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        npc.affinity?.let {
            Text(
                text = it.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
