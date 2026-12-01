package com.example.sharu.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.sharu.model.WorkspaceFile
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SharuGold
import com.example.ui.theme.SuccessEmerald

@Composable
fun WorkspaceScreen(
    files: List<WorkspaceFile>,
    selectedFileContent: Pair<WorkspaceFile, String>?,
    onImportUri: (android.net.Uri) -> Unit,
    onCreateFile: (String, String) -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit,
    onCloseFile: () -> Unit,
    onSaveEditedFile: (WorkspaceFile, String) -> Unit,
    onDeleteFile: (WorkspaceFile) -> Unit,
    onBuildShareIntent: (WorkspaceFile) -> Intent?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var newFileName by rememberSaveable { mutableStateOf("project_notes.md") }
    var newFileContent by rememberSaveable { mutableStateOf("# Notes\n") }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportUri(uri)
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = CharcoalCard,
            title = { Text("Create Workspace File", color = SharuGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        label = { Text("File Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SharuGold)
                    )
                    OutlinedTextField(
                        value = newFileContent,
                        onValueChange = { newFileContent = it },
                        label = { Text("Content") },
                        minLines = 4,
                        maxLines = 8,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SharuGold)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFile(newFileName, newFileContent)
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SharuGold, contentColor = ObsidianBlack)
                ) {
                    Text("Save File")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (selectedFileContent != null) {
        val (file, initialText) = selectedFileContent
        var editedText by rememberSaveable(file.id, initialText) { mutableStateOf(initialText) }
        AlertDialog(
            onDismissRequest = onCloseFile,
            containerColor = CharcoalCard,
            title = { Text(file.name, color = SharuGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${file.relativePath} • ${file.sizeBytes} bytes" +
                            if (file.isProtected) " • Protected" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGoldText
                    )
                    OutlinedTextField(
                        value = editedText,
                        onValueChange = { editedText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 6,
                        maxLines = 12,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SharuGold)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSaveEditedFile(file, editedText) },
                    colors = ButtonDefaults.buttonColors(containerColor = SharuGold, contentColor = ObsidianBlack)
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = onCloseFile) { Text("Close") }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Project Workspace & Files", style = MaterialTheme.typography.headlineSmall, color = SharuGold)
            Text("پروجیکٹ ورک اسپیس اور فائلز", style = MaterialTheme.typography.bodyMedium, color = MutedGoldText)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_file_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SharuGold, contentColor = ObsidianBlack)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New File")
                }
                OutlinedButton(
                    onClick = { filePickerLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_file_button"),
                    border = BorderStroke(1.dp, SharuGold)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = SharuGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload", color = SharuGold)
                }
            }
        }

        items(files, key = { it.id }) { file ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFile(file) },
                colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                border = BorderStroke(1.dp, GoldBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = SharuGold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(file.name, style = MaterialTheme.typography.titleMedium, color = SharuGold)
                        }
                        if (file.isProtected) {
                            Icon(Icons.Default.Lock, contentDescription = "Protected File", tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = file.contentPreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedGoldText,
                        maxLines = 2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${file.sizeBytes} bytes • ${file.mimeType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGoldText
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    val shareIntent = onBuildShareIntent(file)
                                    if (shareIntent != null) {
                                        context.startActivity(Intent.createChooser(shareIntent, "Export ${file.name}"))
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Export File", tint = SharuGold)
                            }
                            IconButton(
                                onClick = { onDeleteFile(file) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete File", tint = ErrorCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}
