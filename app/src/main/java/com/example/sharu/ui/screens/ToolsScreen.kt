package com.example.sharu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.sharu.model.AgentToolInfo
import com.example.sharu.model.ToolAvailability
import com.example.sharu.ui.components.SharuFirebaseNoticeBanner
import com.example.sharu.ui.components.ToolAvailabilityBadge
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SharuGold

@Composable
fun ToolsScreen(
    tools: List<AgentToolInfo>,
    onToggleEnabled: (String, Boolean) -> Unit,
    onToggleConfirmation: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Agent Tool Modules", style = MaterialTheme.typography.headlineSmall, color = SharuGold)
            Text("ایجنٹ ٹولز اور اجازتیں", style = MaterialTheme.typography.bodyMedium, color = MutedGoldText)
            Spacer(modifier = Modifier.height(8.dp))
            SharuFirebaseNoticeBanner(compact = true)
        }

        items(tools, key = { it.id }) { tool ->
            val isUnconfigured = tool.availability == ToolAvailability.NOT_CONFIGURED
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                border = BorderStroke(1.dp, GoldBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${tool.nameEn} • ${tool.nameUr}", style = MaterialTheme.typography.titleMedium, color = SharuGold)
                            Text(tool.category.label, style = MaterialTheme.typography.labelSmall, color = MutedGoldText)
                        }
                        ToolAvailabilityBadge(tool.availability)
                    }

                    Text(tool.description, style = MaterialTheme.typography.bodyMedium)

                    Text(
                        text = if (isUnconfigured) "Tool not configured yet." else tool.statusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnconfigured) ErrorCrimson else MutedGoldText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = tool.requiresConfirmation,
                                onCheckedChange = { onToggleConfirmation(tool.id, it) },
                                colors = CheckboxDefaults.colors(checkedColor = SharuGold, checkmarkColor = ObsidianBlack)
                            )
                            Text("Ask Confirmation", style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Runs: ${tool.usageCount}  ", style = MaterialTheme.typography.labelSmall, color = MutedGoldText)
                            Switch(
                                checked = tool.isEnabled,
                                enabled = !isUnconfigured,
                                onCheckedChange = { onToggleEnabled(tool.id, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = SharuGold)
                            )
                        }
                    }
                }
            }
        }
    }
}
