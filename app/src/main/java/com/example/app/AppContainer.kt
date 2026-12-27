package com.example.app

import android.content.Context
import com.example.ai.GeminiGameService
import com.example.data.local.GameForgeDatabase
import com.example.data.local.StudioPreferences
import com.example.data.repository.AssetRepository
import com.example.data.repository.ProjectRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: GameForgeDatabase = GameForgeDatabase.getInstance(appContext)
    val preferences: StudioPreferences = StudioPreferences(appContext)
    val networkMonitor: NetworkMonitor = NetworkMonitor(appContext)
    val projectRepository: ProjectRepository = ProjectRepository(
        context = appContext,
        projectDao = database.projectDao(),
        chatDao = database.chatDao(),
        activityDao = database.activityDao(),
        prefs = preferences,
    )
    val assetRepository: AssetRepository = AssetRepository(
        context = appContext,
        assetDao = database.assetDao(),
    )
    val geminiGameService: GeminiGameService = GeminiGameService()
}
