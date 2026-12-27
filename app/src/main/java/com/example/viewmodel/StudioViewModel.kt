package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiResult
import com.example.app.AppContainer
import com.example.app.NetworkStatus
import com.example.app.lastAppCheckStatus
import com.example.data.demo.ForestAdventureDemoFactory
import com.example.data.model.ActivityEntry
import com.example.data.model.AssetItem
import com.example.data.model.GameProject
import com.example.data.model.GameSettings
import com.example.data.repository.ProjectSummary
import com.example.export.ExportReport
import com.example.export.ProjectExporter
import com.example.ui.theme.StudioThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Working(val status: String) : GenerationUiState
    data class Success(val project: GameProject, val note: String) : GenerationUiState
    data class Error(val message: String, val preservedPrompt: String) : GenerationUiState
}

data class StorageStats(
    val databaseBytes: Long = 0L,
    val assetsBytes: Long = 0L,
    val cacheBytes: Long = 0L,
) {
    val totalBytes: Long get() = databaseBytes + assetsBytes + cacheBytes
}

class StudioViewModel(private val container: AppContainer) : ViewModel() {

    val projects: StateFlow<List<ProjectSummary>> = container.projectRepository.summariesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assets: StateFlow<List<AssetItem>> = container.assetRepository.assetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentActivity: StateFlow<List<ActivityEntry>> = container.projectRepository.recentActivityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<StudioThemeMode> = container.preferences.themeMode
    val autosaveEnabled: StateFlow<Boolean> = container.preferences.autosaveEnabled
    val networkStatus: StateFlow<NetworkStatus> = container.networkMonitor.status

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            container.projectRepository.ensureDemoSeeded()
            refreshStorageStats()
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    fun setThemeMode(mode: StudioThemeMode) = container.preferences.setThemeMode(mode)
    fun setAutosaveEnabled(enabled: Boolean) = container.preferences.setAutosaveEnabled(enabled)
    fun refreshNetwork() = container.networkMonitor.refresh()
    fun appCheckStatus() = lastAppCheckStatus

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = StorageStats(
                databaseBytes = container.projectRepository.computeDatabaseBytes(),
                assetsBytes = container.assetRepository.computeAssetsBytes(),
                cacheBytes = container.projectRepository.computeCacheBytes(),
            )
        }
    }

    fun createBlank3D(name: String, onReady: (GameProject) -> Unit) {
        viewModelScope.launch {
            val project = ForestAdventureDemoFactory.createBlank3D(name.ifBlank { "Untitled 3D Game" })
            container.projectRepository.saveProject(project, "Created 3D Project")
            refreshStorageStats()
            onReady(project)
        }
    }

    fun createBlank2D(name: String, onReady: (GameProject) -> Unit) {
        viewModelScope.launch {
            val project = ForestAdventureDemoFactory.createBlank2D(name.ifBlank { "Untitled 2D Game" })
            container.projectRepository.saveProject(project, "Created 2D Project")
            refreshStorageStats()
            onReady(project)
        }
    }

    fun createFrom2DTemplate(templateId: String, onReady: (GameProject) -> Unit) {
        viewModelScope.launch {
            val project = ForestAdventureDemoFactory.create2DTemplate(templateId)
            container.projectRepository.saveProject(project, "Created 2D Template")
            refreshStorageStats()
            onReady(project)
        }
    }

    fun openForestDemo(onReady: (GameProject) -> Unit) {
        viewModelScope.launch {
            val existing = container.projectRepository.getProject(ForestAdventureDemoFactory.DEMO_PROJECT_ID)
                ?: container.projectRepository.restoreDemoProject()
            onReady(existing)
        }
    }

    fun restoreForestDemo() {
        viewModelScope.launch {
            container.projectRepository.restoreDemoProject()
            refreshStorageStats()
            postToast("Forest Adventure Demo restored.")
        }
    }

    fun openProject(id: String, onReady: (GameProject) -> Unit) {
        viewModelScope.launch {
            val project = container.projectRepository.getProject(id)
            if (project != null) onReady(project) else postToast("Could not load project.")
        }
    }

    fun renameProject(id: String, newName: String) {
        viewModelScope.launch {
            if (container.projectRepository.renameProject(id, newName)) {
                postToast("Project renamed.")
            }
        }
    }

    fun duplicateProject(id: String) {
        viewModelScope.launch {
            val copy = container.projectRepository.duplicateProject(id)
            if (copy != null) {
                refreshStorageStats()
                postToast("Created copy: ${copy.name}")
            }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            container.projectRepository.deleteProject(id)
            refreshStorageStats()
            postToast("Project deleted.")
        }
    }

    fun generateWithGemini(prompt: String, settings: GameSettings) {
        viewModelScope.launch {
            _generationState.value = GenerationUiState.Working("Validating prompt...")
            when (
                val result = container.geminiGameService.generateProject(
                    prompt = prompt,
                    settings = settings,
                    onStatus = { status -> _generationState.value = GenerationUiState.Working(status) }
                )
            ) {
                is AiResult.Success -> {
                    container.projectRepository.saveProject(result.data, "AI Generated Game")
                    refreshStorageStats()
                    _generationState.value = GenerationUiState.Success(result.data, result.note)
                }
                is AiResult.Failure -> {
                    _generationState.value = GenerationUiState.Error(result.message, prompt)
                }
            }
        }
    }

    fun generateOfflineDemo(prompt: String, settings: GameSettings) {
        viewModelScope.launch {
            val clean = prompt.trim()
            if (clean.length < 4) {
                _generationState.value = GenerationUiState.Error("Please enter a short game idea first.", prompt)
                return@launch
            }
            val demoProject = ForestAdventureDemoFactory.createLocalDemoFromPrompt(clean, settings)
            container.projectRepository.saveProject(demoProject, "Offline Demo Generated")
            refreshStorageStats()
            _generationState.value = GenerationUiState.Success(
                demoProject,
                "Created locally using Offline Demo Template (no AI call used)."
            )
        }
    }

    fun resetGenerationState() {
        _generationState.value = GenerationUiState.Idle
    }

    fun importAsset(uri: Uri) {
        viewModelScope.launch {
            val res = container.assetRepository.importFromUri(uri)
            res.onSuccess {
                refreshStorageStats()
                container.projectRepository.logActivity("Imported Asset", it.name, null)
                postToast("Imported ${it.name}")
            }.onFailure {
                postToast("Import failed: ${it.localizedMessage}")
            }
        }
    }

    fun renameAsset(id: String, name: String) {
        viewModelScope.launch {
            container.assetRepository.renameAsset(id, name)
            postToast("Asset renamed.")
        }
    }

    fun deleteAsset(id: String) {
        viewModelScope.launch {
            container.assetRepository.deleteAsset(id)
            refreshStorageStats()
            postToast("Asset deleted.")
        }
    }

    fun exportProjectZip(project: GameProject, outStream: OutputStream, onDone: (ExportReport) -> Unit) {
        viewModelScope.launch {
            try {
                val report = withContext(Dispatchers.IO) {
                    val allAssets = container.assetRepository.getAllAssetsOnce()
                    ProjectExporter.writeProjectZip(project, allAssets, outStream)
                }
                container.projectRepository.logActivity("Exported ZIP", "${project.name} (${report.entriesWritten.size} files)", project.id)
                onDone(report)
            } catch (e: Exception) {
                postToast("Export failed: ${e.localizedMessage}")
            }
        }
    }

    fun exportGameSourceZip(project: GameProject, outStream: OutputStream, onDone: (ExportReport) -> Unit) {
        viewModelScope.launch {
            try {
                val report = withContext(Dispatchers.IO) {
                    ProjectExporter.writeGameSourceZip(project, outStream)
                }
                container.projectRepository.logActivity("Exported Source", project.name, project.id)
                onDone(report)
            } catch (e: Exception) {
                postToast("Source export failed: ${e.localizedMessage}")
            }
        }
    }

    fun exportPreviewHtml(project: GameProject, outStream: OutputStream, onDone: (ExportReport) -> Unit) {
        viewModelScope.launch {
            try {
                val report = withContext(Dispatchers.IO) {
                    ProjectExporter.writePreviewHtml(project, outStream)
                }
                container.projectRepository.logActivity("Exported Preview", project.name, project.id)
                onDone(report)
            } catch (e: Exception) {
                postToast("Preview export failed: ${e.localizedMessage}")
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val freed = container.projectRepository.clearCache()
            refreshStorageStats()
            postToast("Cache cleared (${com.example.ui.components.formatBytes(freed)} freed).")
        }
    }

    fun deleteAllLocalData() {
        viewModelScope.launch {
            container.projectRepository.deleteAllLocalData()
            container.assetRepository.deleteAllAssets()
            container.projectRepository.ensureDemoSeeded()
            refreshStorageStats()
            postToast("Local data cleared. Forest Adventure Demo restored.")
        }
    }
}
