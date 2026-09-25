package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuraPrimary
import com.example.ui.theme.AuraSecondary
import com.example.ui.theme.AuraSubtext

@Composable
fun SettingsDialog(
    isMemoryEnabled: Boolean,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onClearMemories: () -> Unit,
    onResetAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var confirmTitle by remember { mutableStateOf("") }
    var confirmMessage by remember { mutableStateOf("") }

    if (confirmAction != null) {
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            icon = {
                Icon(
                    Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = AuraSecondary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text(confirmTitle) },
            text = { Text(confirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmAction?.invoke()
                        confirmAction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Proceed")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AuraPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        tint = AuraPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Aura Settings & Controls",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Memory Toggle Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Default.Memory,
                                contentDescription = null,
                                tint = AuraPrimary,
                                modifier = Modifier.size(22.dp).padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Long-Term Memory System",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isMemoryEnabled)
                                        "Aura recalls your approved reflections to tailor support."
                                    else
                                        "Memory disabled. No personal memories will be saved or referenced.",
                                    fontSize = 11.5.sp,
                                    color = AuraSubtext
                                )
                            }
                        }

                        Switch(
                            checked = isMemoryEnabled,
                            onCheckedChange = onToggleMemoryEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AuraPrimary,
                                checkedTrackColor = AuraPrimary.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("memory_system_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Data Management",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Clear Chat History
                OutlinedButton(
                    onClick = {
                        confirmTitle = "Clear Chat History?"
                        confirmMessage = "All conversation messages will be deleted from your local device. This action cannot be undone."
                        confirmAction = onClearHistory
                    },
                    modifier = Modifier.fillMaxWidth().testTag("clear_history_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear Chat History", fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Clear Memories
                OutlinedButton(
                    onClick = {
                        confirmTitle = "Clear All Memories?"
                        confirmMessage = "All saved insights and pending memory candidates will be erased from your local database."
                        confirmAction = onClearMemories
                    },
                    modifier = Modifier.fillMaxWidth().testTag("clear_memories_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear All Memory Insights", fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Reset All
                Button(
                    onClick = {
                        confirmTitle = "Reset All Local Data?"
                        confirmMessage = "Both chat messages and memory insights will be permanently deleted from this device."
                        confirmAction = onResetAllData
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)),
                    modifier = Modifier.fillMaxWidth().testTag("reset_all_data_button")
                ) {
                    Text("Reset All Local Data", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = AuraPrimary)
            ) {
                Text("Done")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("settings_dialog")
    )
}
