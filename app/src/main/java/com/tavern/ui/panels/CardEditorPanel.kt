package com.tavern.ui.panels

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tavern.data.model.CharacterCardData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditorPanel(
    card: CharacterCardData?,
    isLoading: Boolean,
    onSave: (CharacterCardData) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(card) { mutableStateOf(card?.name ?: "") }
    var description by remember(card) { mutableStateOf(card?.description ?: "") }
    var personality by remember(card) { mutableStateOf(card?.personality ?: "") }
    var scenario by remember(card) { mutableStateOf(card?.scenario ?: "") }
    var firstMes by remember(card) { mutableStateOf(card?.first_mes ?: "") }
    var mesExample by remember(card) { mutableStateOf(card?.mes_example ?: "") }
    var creatorNotes by remember(card) { mutableStateOf(card?.creator_notes ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("角色卡编辑", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭")
                }
            }

            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.padding(16.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("名称 *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = description, onValueChange = { description = it },
                    label = { Text("描述 / description") },
                    minLines = 4, maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = personality, onValueChange = { personality = it },
                    label = { Text("性格 / personality") },
                    minLines = 2, maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = scenario, onValueChange = { scenario = it },
                    label = { Text("场景 / scenario") },
                    minLines = 2, maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = firstMes, onValueChange = { firstMes = it },
                    label = { Text("开场白 / first_mes") },
                    minLines = 4, maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = mesExample, onValueChange = { mesExample = it },
                    label = { Text("对话示例 / mes_example") },
                    minLines = 2, maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = creatorNotes, onValueChange = { creatorNotes = it },
                    label = { Text("作者备注 / creator_notes") },
                    minLines = 2, maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        onSave(CharacterCardData(
                            name = name,
                            description = description.ifBlank { null },
                            personality = personality.ifBlank { null },
                            scenario = scenario.ifBlank { null },
                            first_mes = firstMes.ifBlank { null },
                            mes_example = mesExample.ifBlank { null },
                            creator_notes = creatorNotes.ifBlank { null }
                        ))
                    }) { Text("保存") }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
