package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistantMode
import com.example.ai.AiResult
import com.example.ai.LocalSceneCommandEngine
import com.example.app.AppContainer
import com.example.data.model.AiChatMessage
import com.example.data.model.EnvironmentData
import com.example.data.model.GameProject
import com.example.data.model.MaterialData
import com.example.data.model.ObjectType
import com.example.data.model.PlayerConfig
import com.example.data.model.SceneObject
import com.example.data.model.ScriptFile
import com.example.data.model.ScriptLanguage
import com.example.data.model.Vec3
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class EditorTab(val label: String) {
    SCENE("Scene"),
    HIERARCHY("Hierarchy"),
    INSPECTOR("Inspector"),
    AI("AI"),
    CODE("Code"),
    EXPORT("Export"),
}

class EditorViewModel(private val container: AppContainer) : ViewModel() {

    private val _project = MutableStateFlow<GameProject?>(null)
    val project: StateFlow<GameProject?> = _project.asStateFlow()

    private val _selectedObjectId = MutableStateFlow<String?>(null)
    val selectedObjectId: StateFlow<String?> = _selectedObjectId.asStateFlow()

    private val _activeTab = MutableStateFlow(EditorTab.SCENE)
    val activeTab: StateFlow<EditorTab> = _activeTab.asStateFlow()

    private val _showGrid = MutableStateFlow(true)
    val showGrid: StateFlow<Boolean> = _showGrid.asStateFlow()

    private val _saveStatus = MutableStateFlow("Saved")
    val saveStatus: StateFlow<String> = _saveStatus.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiStreamingText = MutableStateFlow("")
    val aiStreamingText: StateFlow<String> = _aiStreamingText.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _selectedScriptId = MutableStateFlow<String?>(null)
    val selectedScriptId: StateFlow<String?> = _selectedScriptId.asStateFlow()

    private val undoStack = ArrayDeque<GameProject>()
    private val redoStack = ArrayDeque<GameProject>()
    private var autosaveJob: Job? = null
    private var chatObserveJob: Job? = null

    fun loadProject(project: GameProject) {
        _project.value = project
        _selectedObjectId.value = project.activeScene.objects.firstOrNull { it.type != ObjectType.GROUND }?.id
            ?: project.activeScene.objects.firstOrNull()?.id
        _selectedScriptId.value = project.scripts.firstOrNull()?.id
        _activeTab.value = EditorTab.SCENE
        _showGrid.value = project.activeScene.environment.showGrid
        _saveStatus.value = "Saved"
        _aiError.value = null
        undoStack.clear()
        redoStack.clear()
        updateHistoryFlags()

        chatObserveJob?.cancel()
        chatObserveJob = viewModelScope.launch {
            container.projectRepository.observeChat(project.id).collect {
                _chatMessages.value = it
            }
        }
    }

    fun selectTab(tab: EditorTab) {
        _activeTab.value = tab
    }

    fun selectObject(id: String?) {
        _selectedObjectId.value = id
    }

    fun toggleGrid() {
        _showGrid.value = !_showGrid.value
    }

    fun selectScript(id: String) {
        _selectedScriptId.value = id
    }

    fun clearAiError() {
        _aiError.value = null
    }

    private fun updateHistoryFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    private fun pushUndoSnapshot(current: GameProject) {
        if (undoStack.size >= 30) undoStack.removeFirst()
        undoStack.addLast(current)
        redoStack.clear()
        updateHistoryFlags()
    }

    private fun applyChange(recordUndo: Boolean = true, mutator: (GameProject) -> GameProject) {
        val current = _project.value ?: return
        val next = mutator(current).copy(updatedAt = System.currentTimeMillis())
        if (recordUndo) pushUndoSnapshot(current)
        _project.value = next
        _saveStatus.value = "Unsaved"
        scheduleAutosave()
    }

    private fun scheduleAutosave() {
        if (!container.preferences.autosaveEnabled.value) return
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(1600L)
            saveNow()
        }
    }

    fun saveNow(activityTitle: String? = null) {
        val current = _project.value ?: return
        autosaveJob?.cancel()
        _saveStatus.value = "Saving..."
        viewModelScope.launch {
            container.projectRepository.saveProject(current, activityTitle)
            _saveStatus.value = "Saved"
        }
    }

    fun undo() {
        val current = _project.value ?: return
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        redoStack.addLast(current)
        _project.value = prev
        updateHistoryFlags()
        _saveStatus.value = "Unsaved"
        scheduleAutosave()
    }

    fun redo() {
        val current = _project.value ?: return
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        _project.value = next
        updateHistoryFlags()
        _saveStatus.value = "Unsaved"
        scheduleAutosave()
    }

    fun renameCurrentProject(newName: String) {
        val clean = newName.trim().take(64)
        if (clean.isEmpty()) return
        applyChange { it.copy(name = clean) }
        saveNow("Renamed Project")
    }

    fun addObject(type: ObjectType) {
        val defaultColor = when (type) {
            ObjectType.TREE -> "#265E42"
            ObjectType.GRASS -> "#5BA84B"
            ObjectType.ROCK -> "#737D8C"
            ObjectType.WATER -> "#2695C9"
            ObjectType.HOUSE -> "#E6DCCB"
            ObjectType.BUILDING -> "#334155"
            ObjectType.BRIDGE -> "#8B5E3C"
            ObjectType.ROAD -> "#B89A72"
            ObjectType.MOUNTAIN, ObjectType.HILL -> "#3A7243"
            ObjectType.COIN -> "#FBBF24"
            ObjectType.ENEMY -> "#EF4444"
            ObjectType.LIGHT -> "#FFF3C7"
            ObjectType.CAMERA -> "#38BDF8"
            ObjectType.PLAYER_SPAWN -> "#8B5CF6"
            ObjectType.PLATFORM -> "#4F46E5"
            else -> "#64748B"
        }
        val defaultScale = when (type) {
            ObjectType.GROUND -> Vec3(40f, 1f, 40f)
            ObjectType.WATER -> Vec3(8f, 0.25f, 20f)
            ObjectType.MOUNTAIN -> Vec3(14f, 12f, 14f)
            ObjectType.HILL -> Vec3(10f, 5f, 10f)
            ObjectType.HOUSE -> Vec3(3.2f, 2.8f, 2.8f)
            ObjectType.BUILDING -> Vec3(4f, 8f, 4f)
            ObjectType.BRIDGE -> Vec3(7f, 0.4f, 3f)
            ObjectType.ROAD -> Vec3(3f, 0.08f, 14f)
            ObjectType.PLATFORM -> Vec3(5f, 0.9f, 2f)
            else -> Vec3(1f, 1f, 1f)
        }
        val count = (_project.value?.activeScene?.objects?.count { it.type == type } ?: 0) + 1
        val newObj = SceneObject(
            name = "${type.label} $count",
            type = type,
            position = Vec3((count % 4 - 1.5f) * 2.5f, if (type == ObjectType.LIGHT) 10f else 0.5f, 0f),
            scale = defaultScale,
            material = MaterialData(type.label, defaultColor),
            isCollidable = type != ObjectType.WATER && type != ObjectType.ROAD && type != ObjectType.GRASS,
            textContent = if (type == ObjectType.TEXT) "New Label" else "",
        )
        applyChange { proj ->
            proj.withUpdatedActiveScene { scene ->
                scene.copy(objects = scene.objects + newObj)
            }
        }
        _selectedObjectId.value = newObj.id
    }

    fun updateObject(updated: SceneObject, recordUndo: Boolean = true) {
        applyChange(recordUndo = recordUndo) { proj ->
            proj.withUpdatedActiveScene { scene ->
                scene.copy(objects = scene.objects.map { if (it.id == updated.id) updated else it })
            }
        }
    }

    fun duplicateObject(id: String) {
        val current = _project.value ?: return
        val source = current.activeScene.objects.firstOrNull { it.id == id } ?: return
        val copy = source.copy(
            id = "obj_${java.util.UUID.randomUUID().toString().take(8)}",
            name = "${source.name} Copy",
            position = Vec3(source.position.x + 2f, source.position.y, source.position.z + 1.5f)
        )
        applyChange { proj ->
            proj.withUpdatedActiveScene { it.copy(objects = it.objects + copy) }
        }
        _selectedObjectId.value = copy.id
    }

    fun deleteObject(id: String) {
        applyChange { proj ->
            proj.withUpdatedActiveScene { scene ->
                scene.copy(objects = scene.objects.filterNot { it.id == id })
            }
        }
        if (_selectedObjectId.value == id) {
            _selectedObjectId.value = _project.value?.activeScene?.objects?.firstOrNull()?.id
        }
    }

    fun updateEnvironment(transform: (EnvironmentData) -> EnvironmentData) {
        applyChange { proj ->
            proj.withUpdatedActiveScene { scene ->
                scene.copy(environment = transform(scene.environment))
            }
        }
    }

    fun updatePlayerConfig(transform: (PlayerConfig) -> PlayerConfig) {
        applyChange { proj ->
            proj.copy(player = transform(proj.player))
        }
    }

    fun updateScriptContent(scriptId: String, newContent: String) {
        applyChange(recordUndo = false) { proj ->
            proj.copy(scripts = proj.scripts.map { if (it.id == scriptId) it.copy(content = newContent) else it })
        }
    }

    fun addScript(fileName: String, language: ScriptLanguage) {
        val safe = fileName.trim().ifEmpty { "script.${language.extension}" }.let {
            if (it.contains('.')) it else "$it.${language.extension}"
        }
        val starter = when (language) {
            ScriptLanguage.GDSCRIPT -> "extends Node\n\nfunc _ready() -> void:\n\tprint(\"Ready: $safe\")\n"
            ScriptLanguage.JAVASCRIPT, ScriptLanguage.TYPESCRIPT -> "// $safe\nexport function init() {\n  console.log('Ready');\n}\n"
            ScriptLanguage.PYTHON -> "# $safe\ndef update(dt: float):\n    pass\n"
            ScriptLanguage.KOTLIN -> "// $safe\nfun tick(dt: Float) {\n    // Game logic\n}\n"
            ScriptLanguage.JAVA -> "// $safe\npublic class Script {\n    public void tick(float dt) {}\n}\n"
            ScriptLanguage.CSHARP -> "// $safe\npublic class Script {\n    public void Update(float dt) {}\n}\n"
            ScriptLanguage.CPP -> "// $safe\nvoid update(float dt) {}\n"
            ScriptLanguage.HTML -> "<!doctype html>\n<html><body><h1>Game HUD</h1></body></html>\n"
            ScriptLanguage.CSS -> "/* $safe */\n.hud { color: #f1f5f9; font-family: sans-serif; }\n"
        }
        val script = ScriptFile(fileName = safe, language = language, content = starter)
        applyChange { it.copy(scripts = it.scripts + script) }
        _selectedScriptId.value = script.id
    }

    fun deleteScript(scriptId: String) {
        applyChange { it.copy(scripts = it.scripts.filterNot { s -> s.id == scriptId }) }
        if (_selectedScriptId.value == scriptId) {
            _selectedScriptId.value = _project.value?.scripts?.firstOrNull()?.id
        }
    }

    fun sendAiPrompt(
        prompt: String,
        mode: AiAssistantMode,
        useOfflineDemoMode: Boolean,
    ) {
        val current = _project.value ?: return
        val clean = prompt.trim()
        if (clean.isEmpty()) return

        _aiError.value = null
        _aiLoading.value = true
        _aiStreamingText.value = ""

        viewModelScope.launch {
            container.projectRepository.addChatMessage(
                AiChatMessage(projectId = current.id, role = "user", text = "[${mode.label}] $clean")
            )

            if (useOfflineDemoMode && mode == AiAssistantMode.EDIT_SCENE) {
                val localRes = LocalSceneCommandEngine.applyLocalDemoCommand(current, clean)
                _aiLoading.value = false
                if (localRes != null) {
                    applyChange { localRes.updatedProject }
                    saveNow("Demo Scene Edit")
                    container.projectRepository.addChatMessage(
                        AiChatMessage(
                            projectId = current.id,
                            role = "demo",
                            text = localRes.replyText,
                            appliedSummary = localRes.summary
                        )
                    )
                } else {
                    val msg = "Offline Demo Parser didn't recognize that command. Try: \"Add five trees around the river\", \"Make the mountains taller\", \"Change the sky to sunset\", \"Make the player move faster\", or \"Add a village with small houses\"."
                    _aiError.value = msg
                    container.projectRepository.addChatMessage(
                        AiChatMessage(projectId = current.id, role = "error", text = msg)
                    )
                }
                return@launch
            }

            if (mode == AiAssistantMode.EDIT_SCENE) {
                when (val result = container.geminiGameService.applySceneEdit(current, clean)) {
                    is AiResult.Success -> {
                        applyChange { result.data.updatedProject }
                        saveNow("AI Scene Edit")
                        container.projectRepository.addChatMessage(
                            AiChatMessage(
                                projectId = current.id,
                                role = "model",
                                text = result.data.replyText,
                                appliedSummary = result.data.summary,
                            )
                        )
                    }
                    is AiResult.Failure -> {
                        _aiError.value = result.message
                        container.projectRepository.addChatMessage(
                            AiChatMessage(projectId = current.id, role = "error", text = result.message)
                        )
                    }
                }
            } else {
                when (
                    val result = container.geminiGameService.askAssistant(
                        project = current,
                        mode = mode,
                        prompt = clean,
                        onChunk = { _aiStreamingText.value = it }
                    )
                ) {
                    is AiResult.Success -> {
                        container.projectRepository.addChatMessage(
                            AiChatMessage(projectId = current.id, role = "model", text = result.data)
                        )
                    }
                    is AiResult.Failure -> {
                        _aiError.value = result.message
                        container.projectRepository.addChatMessage(
                            AiChatMessage(projectId = current.id, role = "error", text = result.message)
                        )
                    }
                }
            }
            _aiStreamingText.value = ""
            _aiLoading.value = false
        }
    }

    fun clearChatHistory() {
        val id = _project.value?.id ?: return
        viewModelScope.launch {
            container.projectRepository.clearChatForProject(id)
        }
    }
}
