package com.example.sharu.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AgentTask
import com.example.sharu.model.AgentToolInfo
import com.example.sharu.model.AiProviderConfig
import com.example.sharu.model.SessionMemoryState
import com.example.sharu.model.ToolAvailability
import com.example.sharu.model.WorkspaceFile
import com.example.sharu.ui.components.ActiveTaskControlCard
import com.example.sharu.ui.components.LanguageSelectorRow
import com.example.sharu.ui.components.SharuFirebaseNoticeBanner
import com.example.sharu.ui.components.ToolAvailabilityBadge
import com.example.sharu.voice.VoiceUiState
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SharuGold
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    selectedLanguage: AgentLanguage,
    activeTask: AgentTask?,
    taskHistory: List<AgentTask>,
    tools: List<AgentToolInfo>,
    workspaceFiles: List<WorkspaceFile>,
    sessionMemory: SessionMemoryState,
    providerConfig: AiProviderConfig,
    voiceState: VoiceUiState,
    onSelectLanguage: (AgentLanguage) -> Unit,
    onStartTask: (String) -> Unit,
    onPauseTask: () -> Unit,
    onResumeTask: () -> Unit,
    onStopTask: () -> Unit,
    onStartVoiceTask: () -> Unit,
    onStopVoice: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToTools: () -> Unit,
    onNavigateToFiles: () -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var taskInput by rememberSaveable { mutableStateOf("") }
    var micDeniedMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedMessage = null
            onStartVoiceTask()
        } else {
            micDeniedMessage = "Microphone permission is required for voice commands."
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            // Luxury Black & Gold Hero Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, GoldBorderSubtle),
                colors = CardDefaults.cardColors(containerColor = CharcoalCard)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sharu_hero_banner),
                        contentDescription = "Sharu AI Studio Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianBlack.copy(alpha = 0.92f),
                                        ObsidianBlack.copy(alpha = 0.65f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_sharu_avatar),
                            contentDescription = "Sharu Agent Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SHARU AI STUDIO",
                                style = MaterialTheme.typography.titleLarge,
                                color = SharuGold
                            )
                            Text(
                                text = "ایجنٹ ڈیش بورڈ • Autonomous Agent",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ObsidianBlack.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, GoldBorderSubtle)
                            ) {
                                Text(
                                    text = "${providerConfig.connectionStatus.label} • ${tools.count { it.availability == ToolAvailability.ACTIVE }} Active Tools",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SharuGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SharuFirebaseNoticeBanner()
        }

        item {
            // Task Command Center
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                border = BorderStroke(1.dp, GoldBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Task Command Center • نیا ٹاسک شروع کریں",
                        style = MaterialTheme.typography.titleMedium,
                        color = SharuGold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LanguageSelectorRow(selected = selectedLanguage, onSelect = onSelectLanguage)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = taskInput,
                        onValueChange = { taskInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_task_input"),
                        label = {
                            Text(
                                if (selectedLanguage == AgentLanguage.URDU) {
                                    "اردو یا انگریزی میں ہدایت لکھیں"
                                } else {
                                    "Enter instruction (English / Urdu / Roman Urdu)"
                                }
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SharuGold,
                            unfocusedBorderColor = GoldBorderSubtle,
                            focusedLabelColor = SharuGold
                        )
                    )
                    if (micDeniedMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = micDeniedMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (voiceState.isListening) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Listening... ${voiceState.partialTranscript}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SharuGold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (taskInput.isNotBlank()) {
                                    onStartTask(taskInput)
                                    taskInput = ""
                                }
                            },
                            enabled = taskInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("start_task_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SharuGold,
                                contentColor = ObsidianBlack
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Task • شروع کریں", fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (voiceState.isListening) SharuGold else CharcoalCard,
                            border = BorderStroke(1.dp, SharuGold)
                        ) {
                            IconButton(
                                onClick = {
                                    if (voiceState.isListening) {
                                        onStopVoice()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onStartVoiceTask()
                                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dashboard_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Voice Task Input",
                                    tint = if (voiceState.isListening) ObsidianBlack else SharuGold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Quick Prompts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGoldText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val presets = listOf(
                        "Analyze data: 14, 28, 42, 65, 91 and create report",
                        "Review workspace files and summarize",
                        "پروجیکٹ پلان بنائیں اور فائل محفوظ کریں",
                        "Mera project plan aur code review karo"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            AssistChip(
                                onClick = { taskInput = preset },
                                label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ObsidianBlack,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }

        if (activeTask != null) {
            item {
                ActiveTaskControlCard(
                    task = activeTask,
                    onPause = onPauseTask,
                    onResume = onResumeTask,
                    onStop = onStopTask
                )
            }
        }

        // Session Memory Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                border = BorderStroke(1.dp, GoldBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = SharuGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Session Memory • سیشن میموری", style = MaterialTheme.typography.titleMedium, color = SharuGold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (sessionMemory.currentInstruction.isBlank()) {
                            "No active session task context yet."
                        } else {
                            "Current Context: ${sessionMemory.currentInstruction}"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Steps recorded: ${sessionMemory.previousSteps.size} • Files created: ${sessionMemory.createdFiles.size} • Corrections: ${sessionMemory.userCorrections.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGoldText
                    )
                }
            }
        }

        // Connected Tools Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = SharuGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Connected Tools • ٹولز", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = onNavigateToTools) {
                    Text("All (${tools.size})", color = SharuGold)
                }
            }
        }

        items(tools.take(5), key = { it.id }) { tool ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToTools() },
                colors = CardDefaults.cardColors(containerColor = CharcoalCard)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tool.nameEn} • ${tool.nameUr}", style = MaterialTheme.typography.labelLarge)
                        Text(tool.statusMessage, style = MaterialTheme.typography.bodyMedium, color = MutedGoldText)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ToolAvailabilityBadge(tool.availability)
                }
            }
        }

        // Results & Generated Files Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = SharuGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Workspace Files • نتائج اور فائلز", style = MaterialTheme.typography.titleMedium)
                }
                Row {
                    TextButton(onClick = onNavigateToTasks) {
                        Text("Tasks (${taskHistory.size})", color = SharuGold)
                    }
                    TextButton(onClick = onNavigateToFiles) {
                        Text("Files (${workspaceFiles.size})", color = SharuGold)
                    }
                }
            }
        }

        items(workspaceFiles.take(4), key = { it.id }) { file ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFile(file) },
                colors = CardDefaults.cardColors(containerColor = CharcoalCard)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file.name, style = MaterialTheme.typography.labelLarge, color = SharuGold)
                        Text(
                            text = "${file.sizeBytes} bytes • ${file.mimeType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGoldText
                        )
                    }
                    if (file.isProtected) {
                        Text("Protected", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                    }
                }
            }
        }
    }
}
