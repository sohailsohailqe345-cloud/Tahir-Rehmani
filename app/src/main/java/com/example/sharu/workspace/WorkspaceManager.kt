package com.example.sharu.workspace

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.sharu.data.local.WorkspaceFileDao
import com.example.sharu.data.local.WorkspaceFileEntity
import com.example.sharu.model.WorkspaceFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class WorkspaceManager(
    private val context: Context?,
    private val workspaceFileDao: WorkspaceFileDao,
    private val customRootDir: File? = null
) {
    private val workspaceDir: File by lazy {
        val dir = customRootDir ?: File(
            requireNotNull(context) { "Context or customRootDir must be provided" }.filesDir,
            "workspace"
        )
        dir.apply { if (!exists()) mkdirs() }
    }

    fun observeFiles(): Flow<List<WorkspaceFile>> =
        workspaceFileDao.observeFiles().map { entities ->
            entities.map { entity ->
                WorkspaceFile(
                    id = entity.id,
                    name = entity.name,
                    relativePath = entity.relativePath,
                    mimeType = entity.mimeType,
                    sizeBytes = entity.sizeBytes,
                    contentPreview = entity.contentPreview,
                    createdByTaskId = entity.createdByTaskId,
                    isProtected = entity.isProtected,
                    updatedAt = entity.updatedAt
                )
            }
        }

    suspend fun ensureStarterReadme() = withContext(Dispatchers.IO) {
        val starter = File(workspaceDir, "SHARU_WORKSPACE_GUIDE.md")
        if (!starter.exists()) {
            val content = """
                # Sharu AI Studio — Project Workspace
                
                Welcome to your Sharu AI Studio local project workspace.
                
                - Generated reports, Kotlin snippets, summaries, and data analyses are saved here.
                - Files marked **Protected** require explicit confirmation before modification or deletion.
                - You can upload local files, edit workspace documents, or export any file via Android Share.
            """.trimIndent()
            starter.writeText(content)
            workspaceFileDao.upsertFile(
                WorkspaceFileEntity(
                    id = "starter_guide",
                    name = starter.name,
                    relativePath = "workspace/${starter.name}",
                    mimeType = "text/markdown",
                    sizeBytes = starter.length(),
                    contentPreview = content.take(280),
                    createdByTaskId = null,
                    isProtected = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun createOrSaveFile(
        fileName: String,
        content: String,
        mimeType: String = inferMimeType(fileName),
        taskId: String? = null,
        isProtected: Boolean = false
    ): Result<WorkspaceFile> = withContext(Dispatchers.IO) {
        try {
            val sanitizedName = sanitizeFileName(fileName)
            val target = File(workspaceDir, sanitizedName)
            target.writeText(content)
            val now = System.currentTimeMillis()
            val id = sanitizedName.lowercase().replace(Regex("[^a-z0-9_]"), "_")
            val entity = WorkspaceFileEntity(
                id = id,
                name = sanitizedName,
                relativePath = "workspace/$sanitizedName",
                mimeType = mimeType,
                sizeBytes = target.length(),
                contentPreview = content.take(320),
                createdByTaskId = taskId,
                isProtected = isProtected,
                updatedAt = now
            )
            workspaceFileDao.upsertFile(entity)
            Result.success(
                WorkspaceFile(
                    id = entity.id,
                    name = entity.name,
                    relativePath = entity.relativePath,
                    mimeType = entity.mimeType,
                    sizeBytes = entity.sizeBytes,
                    contentPreview = entity.contentPreview,
                    createdByTaskId = entity.createdByTaskId,
                    isProtected = entity.isProtected,
                    updatedAt = entity.updatedAt
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readFileContent(fileId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val entity = workspaceFileDao.getFileById(fileId)
                ?: return@withContext Result.failure(IllegalArgumentException("File record not found."))
            val target = File(workspaceDir, entity.name)
            if (!target.exists()) {
                return@withContext Result.failure(IllegalStateException("File missing on disk: ${entity.name}"))
            }
            Result.success(target.readText())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFromUri(uri: Uri): Result<WorkspaceFile> = withContext(Dispatchers.IO) {
        try {
            val ctx = context ?: return@withContext Result.failure(IllegalStateException("Context unavailable."))
            val displayName = resolveDisplayName(uri) ?: "uploaded_${System.currentTimeMillis()}.txt"
            val mimeType = ctx.contentResolver.getType(uri) ?: inferMimeType(displayName)
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file."))
            val maxBytes = 2 * 1024 * 1024
            if (bytes.size > maxBytes) {
                return@withContext Result.failure(IllegalArgumentException("File exceeds 2 MB workspace limit."))
            }
            val textContent = bytes.decodeToString()
            createOrSaveFile(
                fileName = displayName,
                content = textContent,
                mimeType = mimeType,
                taskId = null,
                isProtected = false
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteFile(fileId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val entity = workspaceFileDao.getFileById(fileId)
                ?: return@withContext Result.failure(IllegalArgumentException("File not found."))
            val target = File(workspaceDir, entity.name)
            if (target.exists()) {
                target.delete()
            }
            workspaceFileDao.deleteFile(fileId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearGeneratedFiles(keepProtected: Boolean = true) = withContext(Dispatchers.IO) {
        workspaceDir.listFiles()?.forEach { file ->
            val id = file.name.lowercase().replace(Regex("[^a-z0-9_]"), "_")
            val entity = workspaceFileDao.getFileById(id)
            if (!keepProtected || entity?.isProtected != true) {
                file.delete()
                if (entity != null) workspaceFileDao.deleteFile(entity.id)
            }
        }
    }

    fun buildShareIntent(fileName: String, mimeType: String): Intent? {
        val ctx = context ?: return null
        val target = File(workspaceDir, sanitizeFileName(fileName))
        if (!target.exists()) return null
        val uri = FileProvider.getUriForFile(
            ctx,
            "${ctx.packageName}.fileprovider",
            target
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "text/plain" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        val ctx = context
        if (uri.scheme == "content" && ctx != null) {
            ctx.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    return cursor.getString(nameIndex)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        return if (cleaned.isBlank()) "artifact_${UUID.randomUUID().toString().take(6)}.txt" else cleaned
    }

    private fun inferMimeType(fileName: String): String = when {
        fileName.endsWith(".md", ignoreCase = true) -> "text/markdown"
        fileName.endsWith(".kt", ignoreCase = true) -> "text/x-kotlin"
        fileName.endsWith(".json", ignoreCase = true) -> "application/json"
        fileName.endsWith(".csv", ignoreCase = true) -> "text/csv"
        else -> "text/plain"
    }
}
