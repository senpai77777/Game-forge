package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val gameType: String,
    val genre: String,
    val origin: String,
    val skyTopHex: String,
    val skyBottomHex: String,
    val groundHex: String,
    val objectCount: Int,
    val scriptCount: Int,
    val projectJson: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val mimeType: String,
    val localPath: String,
    val sizeBytes: Long,
    val addedAt: Long,
)

@Entity(tableName = "ai_chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val role: String,
    val text: String,
    val appliedSummary: String,
    val timestamp: Long,
)

@Entity(tableName = "activity_log")
data class ActivityEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val projectId: String?,
    val timestamp: Long,
)

@Database(
    entities = [
        ProjectEntity::class,
        AssetEntity::class,
        ChatMessageEntity::class,
        ActivityEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class GameForgeDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun assetDao(): AssetDao
    abstract fun chatDao(): ChatDao
    abstract fun activityDao(): ActivityDao

    companion object {
        @Volatile
        private var INSTANCE: GameForgeDatabase? = null

        fun getInstance(context: Context): GameForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameForgeDatabase::class.java,
                    "gameforge_studio.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
