package com.example.sharu.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts LIMIT 1")
    fun observeAccount(): Flow<UserAccountEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: UserAccountEntity)
}

@Dao
interface AgentTaskDao {
    @Query("SELECT * FROM agent_tasks ORDER BY startTime DESC")
    fun observeAllTasks(): Flow<List<AgentTaskEntity>>

    @Query("SELECT * FROM agent_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): AgentTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: AgentTaskEntity)

    @Query("DELETE FROM agent_tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Query("DELETE FROM agent_tasks")
    suspend fun clearAllTasks()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()
}

@Dao
interface SessionMemoryDao {
    @Query("SELECT * FROM session_memory WHERE id = 1 LIMIT 1")
    fun observeMemory(): Flow<SessionMemoryEntity?>

    @Query("SELECT * FROM session_memory WHERE id = 1 LIMIT 1")
    suspend fun getMemory(): SessionMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: SessionMemoryEntity)

    @Query("DELETE FROM session_memory")
    suspend fun clearMemory()
}

@Dao
interface WorkspaceFileDao {
    @Query("SELECT * FROM workspace_files ORDER BY updatedAt DESC")
    fun observeFiles(): Flow<List<WorkspaceFileEntity>>

    @Query("SELECT * FROM workspace_files WHERE id = :id LIMIT 1")
    suspend fun getFileById(id: String): WorkspaceFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFile(file: WorkspaceFileEntity)

    @Query("DELETE FROM workspace_files WHERE id = :id")
    suspend fun deleteFile(id: String)

    @Query("DELETE FROM workspace_files")
    suspend fun clearFiles()
}

@Dao
interface ToolConfigDao {
    @Query("SELECT * FROM tool_configs")
    fun observeConfigs(): Flow<List<ToolConfigEntity>>

    @Query("SELECT * FROM tool_configs WHERE id = :id LIMIT 1")
    suspend fun getConfig(id: String): ToolConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: ToolConfigEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingConfigs(configs: List<ToolConfigEntity>)
}

@Dao
interface AgentSettingsDao {
    @Query("SELECT * FROM agent_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AgentSettingsEntity?>

    @Query("SELECT * FROM agent_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): AgentSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AgentSettingsEntity)
}
