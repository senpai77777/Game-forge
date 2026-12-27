package com.example.data.repository

import android.content.Context
import com.example.data.demo.ForestAdventureDemoFactory
import com.example.data.local.ActivityDao
import com.example.data.local.ActivityEntity
import com.example.data.local.ChatDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.StudioPreferences
import com.example.data.model.ActivityEntry
import com.example.data.model.AiChatMessage
import com.example.data.model.GameProject
import com.example.data.model.ProjectJsonCodec
import com.example.data.model.ProjectOrigin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ProjectSummary(
    val id: String,
    val name: String,
    val description: String,
    val gameType: String,
    val genre: String,
    val origin: ProjectOrigin,
    val skyTopHex: String,
    val skyBottomHex: String,
    val groundHex: String,
    val objectCount: Int,
    val scriptCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

class ProjectRepository(
    private val context: Context,
    private val projectDao: ProjectDao,
    private val chatDao: ChatDao,
    private val activityDao: ActivityDao,
    private val prefs: StudioPreferences,
) {
    val summariesFlow: Flow<List<ProjectSummary>> = projectDao.observeAll().map { list ->
        list.map { it.toSummary() }
    }

    val recentActivityFlow: Flow<List<ActivityEntry>> = activityDao.observeRecent().map { list ->
        list.map {
            ActivityEntry(it.id, it.title, it.subtitle, it.projectId, it.timestamp)
        }
    }

    fun observeChat(projectId: String): Flow<List<AiChatMessage>> =
        chatDao.observeForProject(projectId).map { list ->
            list.map { AiChatMessage(it.id, it.projectId, it.role, it.text, it.appliedSummary, it.timestamp) }
        }

    suspend fun ensureDemoSeeded() = withContext(Dispatchers.IO) {
        if (!prefs.isDemoSeeded()) {
            val existing = projectDao.getById(ForestAdventureDemoFactory.DEMO_PROJECT_ID)
            if (existing == null) {
                val demo = ForestAdventureDemoFactory.createForestAdventureDemo()
                saveProjectInternal(demo)
                logActivity("Demo Ready", "Loaded Forest Adventure Demo (offline playable)", demo.id)
            }
            prefs.setDemoSeeded(true)
        }
    }

    suspend fun restoreDemoProject(): GameProject = withContext(Dispatchers.IO) {
        val demo = ForestAdventureDemoFactory.createForestAdventureDemo()
        saveProjectInternal(demo)
        logActivity("Restored Demo", "Forest Adventure Demo reset to default", demo.id)
        demo
    }

    suspend fun getProject(id: String): GameProject? = withContext(Dispatchers.IO) {
        val entity = projectDao.getById(id) ?: return@withContext null
        ProjectJsonCodec.fromJson(entity.projectJson)
    }

    suspend fun saveProject(project: GameProject, activityTitle: String? = null) = withContext(Dispatchers.IO) {
        val updated = project.copy(updatedAt = System.currentTimeMillis())
        saveProjectInternal(updated)
        if (activityTitle != null) {
            logActivity(activityTitle, updated.name, updated.id)
        }
    }

    private suspend fun saveProjectInternal(project: GameProject) {
        val active = project.activeScene
        val groundColor = active.objects.firstOrNull {
            it.type == com.example.data.model.ObjectType.GROUND || it.type == com.example.data.model.ObjectType.PLATFORM
        }?.material?.colorHex ?: "#334155"

        val entity = ProjectEntity(
            id = project.id,
            name = project.name,
            description = project.description,
            gameType = project.settings.gameType.label,
            genre = project.settings.genre.label,
            origin = project.origin.name,
            skyTopHex = active.environment.skyTopHex,
            skyBottomHex = active.environment.skyBottomHex,
            groundHex = groundColor,
            objectCount = project.totalObjectCount,
            scriptCount = project.scripts.size,
            projectJson = ProjectJsonCodec.toJson(project),
            createdAt = project.createdAt,
            updatedAt = project.updatedAt,
        )
        projectDao.upsert(entity)
    }

    suspend fun renameProject(id: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        val clean = newName.trim().take(64)
        if (clean.isEmpty()) return@withContext false
        val project = getProject(id) ?: return@withContext false
        saveProject(project.copy(name = clean), activityTitle = "Renamed Project")
        true
    }

    suspend fun duplicateProject(id: String): GameProject? = withContext(Dispatchers.IO) {
        val source = getProject(id) ?: return@withContext null
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = "proj_${UUID.randomUUID().toString().take(10)}",
            name = "${source.name} Copy".take(64),
            origin = if (source.origin == ProjectOrigin.SAMPLE_DEMO) ProjectOrigin.USER_CREATED else source.origin,
            createdAt = now,
            updatedAt = now,
        )
        saveProject(copy, activityTitle = "Duplicated Project")
        copy
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        val project = projectDao.getById(id)
        projectDao.deleteById(id)
        chatDao.deleteForProject(id)
        if (project != null) {
            logActivity("Deleted Project", project.name, null)
        }
    }

    suspend fun addChatMessage(message: AiChatMessage) = withContext(Dispatchers.IO) {
        chatDao.insert(
            ChatMessageEntity(
                id = message.id,
                projectId = message.projectId,
                role = message.role,
                text = message.text,
                appliedSummary = message.appliedSummary,
                timestamp = message.timestamp,
            )
        )
    }

    suspend fun clearChatForProject(projectId: String) = withContext(Dispatchers.IO) {
        chatDao.deleteForProject(projectId)
    }

    suspend fun logActivity(title: String, subtitle: String, projectId: String? = null) = withContext(Dispatchers.IO) {
        activityDao.insert(
            ActivityEntity(
                id = "act_${UUID.randomUUID().toString().take(8)}",
                title = title,
                subtitle = subtitle,
                projectId = projectId,
                timestamp = System.currentTimeMillis(),
            )
        )
    }

    suspend fun computeDatabaseBytes(): Long = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath("gameforge_studio.db")
        val walFile = File(dbFile.path + "-wal")
        val shmFile = File(dbFile.path + "-shm")
        (if (dbFile.exists()) dbFile.length() else 0L) +
            (if (walFile.exists()) walFile.length() else 0L) +
            (if (shmFile.exists()) shmFile.length() else 0L)
    }

    suspend fun computeCacheBytes(): Long = withContext(Dispatchers.IO) {
        directorySize(context.cacheDir)
    }

    suspend fun clearCache(): Long = withContext(Dispatchers.IO) {
        val before = directorySize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        logActivity("Cleared Cache", "Freed temporary preview & export cache", null)
        before
    }

    suspend fun deleteAllLocalData() = withContext(Dispatchers.IO) {
        projectDao.deleteAll()
        chatDao.deleteAll()
        activityDao.deleteAll()
        prefs.setDemoSeeded(false)
    }

    private fun directorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun ProjectEntity.toSummary() = ProjectSummary(
        id = id,
        name = name,
        description = description,
        gameType = gameType,
        genre = genre,
        origin = ProjectOrigin.parse(origin),
        skyTopHex = skyTopHex,
        skyBottomHex = skyBottomHex,
        groundHex = groundHex,
        objectCount = objectCount,
        scriptCount = scriptCount,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
