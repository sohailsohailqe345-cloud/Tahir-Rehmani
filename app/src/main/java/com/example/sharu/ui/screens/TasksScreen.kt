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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.sharu.model.AgentTask
import com.example.sharu.model.StepStatus
import com.example.sharu.model.TaskStatus
import com.example.sharu.ui.components.ActiveTaskControlCard
import com.example.sharu.ui.components.SimpleConfirmDialog
import com.example.sharu.ui.components.TaskStatusBadge
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SharuGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active / Paused"),
    COMPLETED("Completed"),
    ENDED("Cancelled / Failed")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    activeTask: AgentTask?,
    taskHistory: List<AgentTask>,
    onPauseTask: () -> Unit,
    onResumeTask: () -> Unit,
    onStopTask: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(TaskFilter.ALL) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var inspectedTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    val inspectedTask = remember(inspectedTaskId, taskHistory) {
        inspectedTaskId?.let { id -> taskHistory.firstOrNull { it.id == id } }
    }

    val filteredTasks = taskHistory.filter { task ->
        when (selectedFilter) {
            TaskFilter.ALL -> true
            TaskFilter.ACTIVE -> !task.status.isTerminal
            TaskFilter.COMPLETED -> task.status == TaskStatus.COMPLETED
            TaskFilter.ENDED -> task.status == TaskStatus.CANCELLED || task.status == TaskStatus.FAILED
        }
    }

    if (inspectedTask != null) {
        TaskDetailDialog(
            task = inspectedTask,
            onDismiss = { inspectedTaskId = null }
        )
    }

    if (showClearDialog) {
        SimpleConfirmDialog(
            title = "Clear Task History & Memory?",
            body = "This removes all saved task history, chat messages, and session memory from local storage.",
            confirmLabel = "Clear All",
            isDestructive = true,
            onConfirm = {
                showClearDialog = false
                onClearHistory()
            },
            onDismiss = { showClearDialog = false }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Task Execution & History", style = MaterialTheme.typography.headlineSmall, color = SharuGold)
                    Text("ٹاسک پروگریس اور ہسٹری", style = MaterialTheme.typography.bodyMedium, color = MutedGoldText)
                }
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("clear_history_button"),
                    border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear History", tint = ErrorCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear", color = ErrorCrimson)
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
            if (activeTask.planSteps.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                        border = BorderStroke(1.dp, GoldBorderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Live Step Plan (${activeTask.id})", style = MaterialTheme.typography.titleMedium, color = SharuGold)
                            activeTask.planSteps.forEach { step ->
                                val icon = when (step.status) {
                                    StepStatus.COMPLETED -> Icons.Default.CheckCircle to SuccessEmerald
                                    StepStatus.FAILED -> Icons.Default.Error to ErrorCrimson
                                    StepStatus.RETRYING -> Icons.Default.Refresh to WarningAmber
                                    StepStatus.SKIPPED -> Icons.Default.SkipNext to MutedGoldText
                                    StepStatus.RUNNING -> Icons.Default.HourglassTop to SharuGold
                                    StepStatus.PENDING -> Icons.Default.HourglassTop to MutedGoldText
                                }
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(icon.first, contentDescription = step.status.label, tint = icon.second, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${step.stepIndex + 1}. ${step.title} [${step.status.label}]", style = MaterialTheme.typography.labelLarge)
                                        if (step.retryCount > 0) {
                                            Text("Retries: ${step.retryCount}", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                                        }
                                        if (step.output.isNotBlank()) {
                                            Text(step.output.take(200), style = MaterialTheme.typography.bodyMedium, color = MutedGoldText)
                                        }
                                        if (!step.errorMessage.isNullOrBlank()) {
                                            Text(step.errorMessage, style = MaterialTheme.typography.bodyMedium, color = ErrorCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TaskFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SharuGold,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = CharcoalElevated
                        )
                    )
                }
            }
        }

        if (filteredTasks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CharcoalCard)
                ) {
                    Text(
                        text = "No tasks found for this filter. Start a new task from Home or Agent Chat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedGoldText,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                TaskHistoryCard(task = task, onClick = { inspectedTaskId = task.id })
            }
        }
    }
}

@Composable
private fun TaskHistoryCard(task: AgentTask, onClick: () -> Unit) {
    val formatter = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault())
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CharcoalCard),
        border = BorderStroke(1.dp, GoldBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(task.id, style = MaterialTheme.typography.labelSmall, color = SharuGold)
                TaskStatusBadge(status = task.status)
            }
            Text(task.instruction, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Started: ${formatter.format(Date(task.startTime))}" +
                    (task.completionTime?.let { " • Finished: ${formatter.format(Date(it))}" } ?: "") +
                    " • Progress: ${task.progressPercent}%",
                style = MaterialTheme.typography.labelSmall,
                color = MutedGoldText
            )
            if (!task.errorMessage.isNullOrBlank()) {
                Text("Error: ${task.errorMessage}", style = MaterialTheme.typography.bodyMedium, color = ErrorCrimson)
            }
            if (!task.finalResult.isNullOrBlank()) {
                Text(task.finalResult.take(260), style = MaterialTheme.typography.bodyMedium)
            }
            if (task.generatedFiles.isNotEmpty()) {
                Text(
                    text = "Generated Files: ${task.generatedFiles.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SharuGold
                )
            }
        }
    }
}

@Composable
private fun TaskDetailDialog(task: AgentTask, onDismiss: () -> Unit) {
    val formatter = SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault())
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalCard,
        title = { Text("${task.id} • ${task.status.label}", color = SharuGold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(task.instruction, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Language: ${task.language.displayName}\nStarted: ${formatter.format(Date(task.startTime))}" +
                        (task.completionTime?.let { "\nCompleted: ${formatter.format(Date(it))}" } ?: "") +
                        "\nProgress: ${task.progressPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedGoldText
                )
                if (!task.errorMessage.isNullOrBlank()) {
                    Text("Error: ${task.errorMessage}", style = MaterialTheme.typography.bodyMedium, color = ErrorCrimson)
                }
                if (task.planSteps.isNotEmpty()) {
                    HorizontalDivider(color = GoldBorderSubtle)
                    Text("Steps (${task.planSteps.size})", style = MaterialTheme.typography.labelLarge, color = SharuGold)
                    task.planSteps.forEach { step ->
                        Text(
                            text = "${step.stepIndex + 1}. ${step.title} [${step.status.label}]" +
                                if (step.retryCount > 0) " (Retries: ${step.retryCount})" else "",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (step.output.isNotBlank()) {
                            Text(step.output, style = MaterialTheme.typography.labelSmall, color = MutedGoldText)
                        }
                    }
                }
                if (!task.finalResult.isNullOrBlank()) {
                    HorizontalDivider(color = GoldBorderSubtle)
                    Text("Final Result", style = MaterialTheme.typography.labelLarge, color = SharuGold)
                    Text(task.finalResult, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SharuGold)
            }
        }
    )
}
