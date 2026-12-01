package com.example.sharu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AgentTask
import com.example.sharu.model.PendingApproval
import com.example.sharu.model.TaskStatus
import com.example.sharu.model.ToolAvailability
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.GoldContainerDark
import com.example.ui.theme.InfoSky
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SharuGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun SharuFirebaseNoticeBanner(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = GoldContainerDark.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, GoldBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Sample AI Notice",
                tint = SharuGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Sample Mode: Cloud Gemini AI features require Firebase. Local tools, workspace, voice & task engine are active.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageSelectorRow(
    selected: AgentLanguage,
    onSelect: (AgentLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AgentLanguage.entries.forEach { lang ->
            val isSelected = lang == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(lang) },
                modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}"),
                label = { Text(lang.displayName) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SharuGold,
                    selectedLabelColor = ObsidianBlack,
                    containerColor = CharcoalElevated,
                    labelColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
fun TaskStatusBadge(status: TaskStatus) {
    val (bg, fg) = when (status) {
        TaskStatus.COMPLETED -> SuccessEmerald.copy(alpha = 0.16f) to SuccessEmerald
        TaskStatus.RUNNING, TaskStatus.PLANNING -> SharuGold.copy(alpha = 0.2f) to SharuGold
        TaskStatus.PAUSED, TaskStatus.AWAITING_APPROVAL, TaskStatus.AWAITING_CLARIFICATION ->
            WarningAmber.copy(alpha = 0.18f) to WarningAmber
        TaskStatus.FAILED -> ErrorCrimson.copy(alpha = 0.18f) to ErrorCrimson
        TaskStatus.CANCELLED -> Color.Gray.copy(alpha = 0.2f) to MutedGoldText
        TaskStatus.PENDING -> InfoSky.copy(alpha = 0.18f) to InfoSky
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = "${status.label} • ${status.urduLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ToolAvailabilityBadge(availability: ToolAvailability) {
    val (bg, fg) = when (availability) {
        ToolAvailability.ACTIVE -> SuccessEmerald.copy(alpha = 0.16f) to SuccessEmerald
        ToolAvailability.SAMPLE_MODE_FIREBASE_REQUIRED -> WarningAmber.copy(alpha = 0.16f) to WarningAmber
        ToolAvailability.NOT_CONFIGURED -> ErrorCrimson.copy(alpha = 0.16f) to ErrorCrimson
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Text(
            text = availability.badgeEn,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ActiveTaskControlCard(
    task: AgentTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CharcoalCard),
        border = BorderStroke(1.dp, GoldBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = SharuGold
                )
                TaskStatusBadge(status = task.status)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = task.instruction,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val activeStepTitle = task.planSteps.getOrNull(task.currentStepIndex)?.title
                    ?: if (task.status == TaskStatus.PLANNING) "Planning steps..." else "Ready"
                Text(
                    text = activeStepTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedGoldText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${task.progressPercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = SharuGold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (task.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = SharuGold,
                trackColor = ObsidianBlack
            )

            if (!task.status.isTerminal) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (task.status == TaskStatus.PAUSED) {
                        Button(
                            onClick = onResume,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("resume_task_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SharuGold,
                                contentColor = ObsidianBlack
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume Task", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Resume")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPause,
                            enabled = task.status == TaskStatus.RUNNING || task.status == TaskStatus.PLANNING,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pause_task_button"),
                            border = BorderStroke(1.dp, SharuGold)
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause Task", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pause", color = SharuGold)
                        }
                    }
                    OutlinedButton(
                        onClick = onStop,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stop_task_button"),
                        border = BorderStroke(1.dp, ErrorCrimson)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop Task", tint = ErrorCrimson, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop", color = ErrorCrimson)
                    }
                }
            }
        }
    }
}

@Composable
fun SafetyApprovalDialog(
    approval: PendingApproval,
    onApprove: () -> Unit,
    onDeny: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDeny,
        containerColor = CharcoalCard,
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = "Permission Check",
                tint = WarningAmber,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "${approval.actionType.titleEn} • ${approval.actionType.titleUr}",
                style = MaterialTheme.typography.titleLarge,
                color = SharuGold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = approval.actionType.descriptionEn,
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, GoldBorderSubtle)
                ) {
                    Text(
                        text = approval.details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "Task ID: ${approval.taskId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedGoldText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                modifier = Modifier.testTag("approve_action_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SharuGold, contentColor = ObsidianBlack)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Approve", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDeny,
                modifier = Modifier.testTag("deny_action_button")
            ) {
                Icon(Icons.Default.Cancel, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Deny", color = ErrorCrimson)
            }
        }
    )
}

@Composable
fun SimpleConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalCard,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Confirmation",
                tint = if (isDestructive) ErrorCrimson else WarningAmber
            )
        },
        title = { Text(title, color = SharuGold) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) ErrorCrimson else SharuGold,
                    contentColor = ObsidianBlack
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
