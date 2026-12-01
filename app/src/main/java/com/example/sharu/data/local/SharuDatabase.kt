package com.example.sharu.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserAccountEntity::class,
        AgentTaskEntity::class,
        ChatMessageEntity::class,
        SessionMemoryEntity::class,
        WorkspaceFileEntity::class,
        ToolConfigEntity::class,
        AgentSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SharuDatabase : RoomDatabase() {
    abstract fun userAccountDao(): UserAccountDao
    abstract fun agentTaskDao(): AgentTaskDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun sessionMemoryDao(): SessionMemoryDao
    abstract fun workspaceFileDao(): WorkspaceFileDao
    abstract fun toolConfigDao(): ToolConfigDao
    abstract fun agentSettingsDao(): AgentSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: SharuDatabase? = null

        fun getInstance(context: Context): SharuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SharuDatabase::class.java,
                    "sharu_ai_studio.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
