package com.example.sharu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.sharu.model.AiConnectionStatus
import com.example.sharu.model.AiProviderConfig
import com.example.sharu.ui.AgentSettingsState
import com.example.sharu.ui.UserProfileState
import com.example.sharu.ui.components.LanguageSelectorRow
import com.example.sharu.ui.components.SimpleConfirmDialog
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SharuGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    userProfile: UserProfileState,
    settings: AgentSettingsState,
    providerConfig: AiProviderConfig,
    onSelectLanguage: (com.example.sharu.model.AgentLanguage) -> Unit,
    onToggleSafetyConfirmation: (Boolean) -> Unit,
    onToggleVoiceMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onUpdateAccount: (String, String) -> Unit,
    onSaveProviderConfig: (String, String, String, String, Int) -> Unit,
    onTestProviderConnection: (String, String, String, String, Int) -> Unit,
    onClearHistoryAndMemory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayName by rememberSaveable(userProfile.displayName) { mutableStateOf(userProfile.displayName) }
    var email by rememberSaveable(userProfile.email) { mutableStateOf(userProfile.email) }
    var providerId by rememberSaveable(providerConfig.providerId) { mutableStateOf(providerConfig.providerId) }
    var endpointUrl by rememberSaveable(providerConfig.endpointUrl) { mutableStateOf(providerConfig.endpointUrl) }
    var selectedModel by rememberSaveable(providerConfig.selectedModel) { mutableStateOf(providerConfig.selectedModel) }
    var dailyLimitText by rememberSaveable(providerConfig.dailyLimit) { mutableStateOf(providerConfig.dailyLimit.toString()) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    if (showClearDialog) {
        SimpleConfirmDialog(
            title = "Clear History & Session Memory?",
            body = "All stored task history, chat messages, and session memory will be deleted locally.",
            confirmLabel = "Clear",
            isDestructive = true,
            onConfirm = {
                showClearDialog = false
                onClearHistoryAndMemory()
            },
            onDismiss = { showClearDialog = false }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Studio Settings & AI Provider", style = MaterialTheme.typography.headlineSmall, color = SharuGold)
            Text("ایجنٹ سیٹنگز، ماڈل کنفیگریشن اور سکیورٹی", style = MaterialTheme.typography.bodyMedium, color = MutedGoldText)
        }

        // 1. AI Provider & Model Configuration
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                border = BorderStroke(1.dp, GoldBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI Model Connection • اے آئی کنکشن", style = MaterialTheme.typography.titleMedium, color = SharuGold)

                    val statusColor = when (providerConfig.connectionStatus) {
                        AiConnectionStatus.CONNECTED -> SuccessEmerald
                        AiConnectionStatus.SAMPLE_MODE -> WarningAmber
                        AiConnectionStatus.ERROR -> ErrorCrimson
                        else -> MutedGoldText
                    }
                    Text(
                        text = "Status: ${providerConfig.connectionStatus.label} (${providerConfig.connectionStatus.urduLabel})",
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor
                    )
                    Text(
                        text = providerConfig.lastTestMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedGoldText
                    )

                    Text("Select Provider", style = MaterialTheme.typography.labelSmall, color = MutedGoldText)
                    val providers = listOf(
                        "sharu_sample" to "Sharu Sample Engine",
                        "firebase_ai_logic" to "Firebase AI Logic (Requires Setup)",
                        "custom_https_proxy" to "Custom HTTPS Backend Proxy"
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        providers.forEach { (id, label) ->
                            FilterChip(
                                selected = providerId == id,
                                onClick = { providerId = id },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SharuGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = CharcoalElevated
                                )
                            )
                        }
                    }

                    Text("Select Model", style = MaterialTheme.typography.labelSmall, color = MutedGoldText)
                    val models = listOf(
                        "gemini-3.8-flash (Firebase Required)",
                        "gemini-4-argon (Firebase Blaze)",
                        "compatible-backend-model"
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        models.forEach { model ->
                            FilterChip(
                                selected = selectedModel == model,
                                onClick = { selectedModel = model },
                                label = { Text(model) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SharuGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = CharcoalElevated
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = endpointUrl,
                        onValueChange = { endpointUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("HTTPS Backend Proxy URL (optional)") },
                        placeholder = { Text("https://your-backend.example.com/health") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SharuGold)
                    )

                    OutlinedTextField(
                        value = dailyLimitText,
                        onValueChange = { dailyLimitText = it.filter { ch -> ch.isDigit() } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Daily Request Limit") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SharuGold)
                    )

                    Text(
                        text = "Usage Tracking: ${providerConfig.requestsUsed} / ${providerConfig.dailyLimit} requests • ~${providerConfig.tokensEstimated} tokens",
                        style = MaterialTheme.typography.labelSmall,
                        color = SharuGold
                    )
                    Text(
                        text = "Secrets Policy: API keys must stay in backend environment variables or AI Studio Secrets (.env.example holds placeholders only—never in frontend code).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedGoldText
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val limit = dailyLimitText.toIntOrNull() ?: 50
                                val providerName = providers.firstOrNull { it.first == providerId }?.second ?: providerId
                                onSaveProviderConfig(providerId, providerName, endpointUrl, selectedModel, limit)
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SharuGold)
                        ) {
                            Text("Save Config", color = SharuGold)
                        }
                        Button(
                            onClick = {
                                val limit = dailyLimitText.toIntOrNull() ?: 50
                                val providerName = providers.firstOrNull { it.first == providerId }?.second ?: providerId
                                onTestProviderConnection(providerId, providerName, endpointUrl, selectedModel, limit)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_connection_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SharuGold, contentColor = ObsidianBlack)
                        ) {
                            Text("Test Connection")
                        }
                    }
                }
            }
        }

        // 2. Agent Language, Safety & Voice Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                border = BorderStroke(1.dp, GoldBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Agent Behavior & Safety • حفاظت", style = MaterialTheme.typography.titleMedium, color = SharuGold)
                    LanguageSelectorRow(selected = settings.preferredLanguage, onSelect = onSelectLanguage)
                    SettingSwitchRow(
                        label = "Require approval before sensitive/destructive actions",
                        checked = settings.requireApprovalForSensitiveActions,
                        onCheckedChange = onToggleSafetyConfirmation
                    )
                    SettingSwitchRow(
                        label = "Voice conversation mode",
                        checked = settings.voiceConversationMode,
                        onCheckedChange = onToggleVoiceMode
                    )
                    SettingSwitchRow(
                        label = "Auto-speak agent replies (TTS)",
                        checked = settings.autoSpeakResponses,
                        onCheckedChange = onToggleAutoSpeak
                    )
                }
            }
        }

        // 3. Local User Account & Database Status
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                border = BorderStroke(1.dp, GoldBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("User Account & Database • اکاؤنٹ اور ڈیٹا بیس", style = MaterialTheme.typography.titleMedium, color = SharuGold)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Display Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SharuGold)
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Email") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SharuGold)
                    )
                    Button(
                        onClick = { onUpdateAccount(displayName, email) },
                        colors = ButtonDefaults.buttonColors(containerColor = SharuGold, contentColor = ObsidianBlack)
                    ) {
                        Text("Update Account Profile")
                    }
                    Text(
                        text = "Active Database: Room SQLite (sharu_ai_studio.db) — tables: user_accounts, agent_tasks, chat_messages, session_memory, workspace_files, tool_configs, agent_settings. Cloud Firestore & Gemini can be connected later by enabling Firebase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedGoldText
                    )
                }
            }
        }

        // 4. Memory Reset
        item {
            OutlinedButton(
                onClick = { showClearDialog = true },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, ErrorCrimson)
            ) {
                Text("Clear Task History & Session Memory • میموری صاف کریں", color = ErrorCrimson)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = SharuGold)
        )
    }
}
