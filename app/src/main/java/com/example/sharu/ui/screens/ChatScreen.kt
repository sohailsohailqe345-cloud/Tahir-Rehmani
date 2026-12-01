package com.example.sharu.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.ChatMessage
import com.example.sharu.model.ChatRole
import com.example.sharu.ui.components.LanguageSelectorRow
import com.example.sharu.ui.components.SharuFirebaseNoticeBanner
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.GoldContainerDark
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SharuGold
import com.example.ui.theme.WarningAmber
import com.example.sharu.voice.VoiceUiState

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    selectedLanguage: AgentLanguage,
    voiceState: VoiceUiState,
    voiceConversationMode: Boolean,
    autoSpeakResponses: Boolean,
    pendingClarification: String?,
    onSelectLanguage: (AgentLanguage) -> Unit,
    onSendChat: (String) -> Unit,
    onRunAsTask: (String) -> Unit,
    onSubmitClarification: (String) -> Unit,
    onStartVoiceInput: () -> Unit,
    onStopVoiceInput: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleVoiceConversationMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var micNotice by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micNotice = null
            onStartVoiceInput()
        } else {
            micNotice = "RECORD_AUDIO permission denied. Please allow microphone access to use Voice Agent."
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Voice & Language Header
        Surface(
            color = CharcoalElevated,
            border = BorderStroke(1.dp, GoldBorderSubtle)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_sharu_avatar),
                            contentDescription = "Sharu AI Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Sharu Agent Chat • بات چیت", style = MaterialTheme.typography.titleMedium, color = SharuGold)
                            Text(
                                text = voiceState.setupStatusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedGoldText
                            )
                        }
                    }
                    if (voiceState.isSpeaking) {
                        IconButton(onClick = onStopSpeaking) {
                            Icon(Icons.Default.VolumeOff, contentDescription = "Stop Voice Output", tint = WarningAmber)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LanguageSelectorRow(selected = selectedLanguage, onSelect = onSelectLanguage)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Voice Mode", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(
                            checked = voiceConversationMode,
                            onCheckedChange = onToggleVoiceConversationMode,
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = SharuGold)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto TTS", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(
                            checked = autoSpeakResponses,
                            onCheckedChange = onToggleAutoSpeak,
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = SharuGold)
                        )
                    }
                }
            }
        }

        SharuFirebaseNoticeBanner(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            compact = true
        )

        if (pendingClarification != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = GoldContainerDark),
                border = BorderStroke(1.dp, SharuGold)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Clarification Needed • وضاحت درکار ہے", style = MaterialTheme.typography.labelLarge, color = SharuGold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(pendingClarification, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == ChatRole.USER
                val containerColor = when (msg.role) {
                    ChatRole.USER -> GoldContainerDark
                    ChatRole.CLARIFICATION -> WarningAmber.copy(alpha = 0.14f)
                    ChatRole.SYSTEM -> CharcoalElevated
                    ChatRole.AGENT -> CharcoalCard
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.9f),
                        colors = CardDefaults.cardColors(containerColor = containerColor),
                        border = BorderStroke(
                            1.dp,
                            if (isUser) SharuGold.copy(alpha = 0.6f) else GoldBorderSubtle
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (msg.role) {
                                        ChatRole.USER -> "You • آپ"
                                        ChatRole.AGENT -> "Sharu Agent • شارو"
                                        ChatRole.CLARIFICATION -> "Clarification • وضاحت"
                                        ChatRole.SYSTEM -> "System"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SharuGold
                                )
                                if (!isUser) {
                                    IconButton(
                                        onClick = { onSpeakText(msg.content) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "Speak Response",
                                            tint = SharuGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(msg.content, style = MaterialTheme.typography.bodyLarge)
                            if (msg.isSampleAiOutput) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Sample Mode AI Output (Requires Firebase AI Logic)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            }
                            if (msg.attachedFiles.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Files: ${msg.attachedFiles.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SharuGold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (micNotice != null) {
            Text(
                text = micNotice!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        if (voiceState.isListening) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = SharuGold)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Listening (${selectedLanguage.displayName}): ${voiceState.partialTranscript}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SharuGold
                )
            }
        }

        // Bottom Input Bar
        Surface(
            color = CharcoalElevated,
            border = BorderStroke(1.dp, GoldBorderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        if (voiceState.isListening) {
                            onStopVoiceInput()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoiceInput()
                            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_mic_button")
                ) {
                    Icon(
                        imageVector = if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Voice Microphone",
                        tint = if (voiceState.isListening) WarningAmber else SharuGold
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    placeholder = {
                        Text(
                            if (pendingClarification != null) "Reply to clarify..."
                            else "Message or task..."
                        )
                    },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SharuGold,
                        unfocusedBorderColor = GoldBorderSubtle
                    )
                )

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            if (pendingClarification != null) {
                                onSubmitClarification(inputText)
                            } else {
                                onSendChat(inputText)
                            }
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Message",
                        tint = SharuGold
                    )
                }

                Button(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onRunAsTask(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_start_task_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SharuGold,
                        contentColor = ObsidianBlack
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Run as Task", modifier = Modifier.size(18.dp))
                    Text("Task")
                }
            }
        }
    }
}
