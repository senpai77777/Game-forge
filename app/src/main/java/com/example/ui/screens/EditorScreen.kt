package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiAssistantMode
import com.example.data.model.AssetItem
import com.example.data.model.GameProject
import com.example.data.model.GameType
import com.example.data.model.ObjectType
import com.example.data.model.PresetMaterials
import com.example.data.model.ProjectJsonCodec
import com.example.data.model.SceneObject
import com.example.data.model.Vec3
import com.example.export.ExportReport
import com.example.export.ProjectExporter
import com.example.preview.Preview2DController
import com.example.preview.Preview2DEngine
import com.example.preview.Preview3DController
import com.example.preview.Preview3DHudInfo
import com.example.preview.Preview3DWebView
import com.example.ui.components.GradientActionButton
import com.example.ui.components.OriginBadge
import com.example.ui.components.StudioBadge
import com.example.ui.components.formatBytes
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AmberForge
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.viewmodel.EditorTab
import com.example.viewmodel.EditorViewModel
import java.io.OutputStream

private val AI_SUGGESTED_COMMANDS = listOf(
    "Add five trees around the river",
    "Make the mountains taller",
    "Change the sky to sunset",
    "Add a third-person camera",
    "Make the player move faster",
    "Add a village with small houses",
)

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    assets: List<AssetItem>,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPlay: (GameProject) -> Unit,
    onExportProjectZip: (GameProject, OutputStream, (ExportReport) -> Unit) -> Unit,
    onExportSourceZip: (GameProject, OutputStream, (ExportReport) -> Unit) -> Unit,
    onExportHtml: (GameProject, OutputStream, (ExportReport) -> Unit) -> Unit,
    onToast: (String) -> Unit,
) {
    val project by viewModel.project.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedObjectId.collectAsStateWithLifecycle()
    val showGrid by viewModel.showGrid.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val aiStreaming by viewModel.aiStreamingText.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val selectedScriptId by viewModel.selectedScriptId.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.saveNow()
        onBack()
    }

    val currentProject = project ?: return
    val selectedObj = currentProject.activeScene.objects.firstOrNull { it.id == selectedId }
    var renameDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("editor_screen")
    ) {
        // Top Editor Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.saveNow(); onBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { renameDialog = true }
                ) {
                    Text(
                        currentProject.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "$saveStatus · ${currentProject.settings.gameType.label} · ${currentProject.totalObjectCount} obj",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (saveStatus == "Saved") NeonMint else AmberForge
                    )
                }
                IconButton(onClick = { viewModel.undo() }, enabled = canUndo) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = { viewModel.redo() }, enabled = canRedo) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                }
                IconButton(onClick = {
                    viewModel.saveNow()
                    onToast("Project saved locally.")
                }) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save", tint = ElectricBlue)
                }
                Button(
                    onClick = {
                        viewModel.saveNow()
                        onPlay(currentProject)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = Color(0xFF022C22)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(40.dp)
                        .testTag("editor_play_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Play", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Workspace Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditorTab.entries.forEach { tab ->
                FilterChip(
                    selected = tab == activeTab,
                    onClick = { viewModel.selectTab(tab) },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("editor_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Workspace Body
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                EditorTab.SCENE -> SceneViewportTab(
                    project = currentProject,
                    selectedObj = selectedObj,
                    showGrid = showGrid,
                    onToggleGrid = { viewModel.toggleGrid() },
                    onSelectObject = { viewModel.selectObject(it) },
                    onAddObject = { viewModel.addObject(it) },
                    onInspectSelected = { viewModel.selectTab(EditorTab.INSPECTOR) },
                )

                EditorTab.HIERARCHY -> HierarchyTab(
                    project = currentProject,
                    selectedId = selectedId,
                    onSelect = {
                        viewModel.selectObject(it)
                        viewModel.selectTab(EditorTab.INSPECTOR)
                    },
                    onToggleVisibility = { obj -> viewModel.updateObject(obj.copy(visible = !obj.visible)) },
                    onDuplicate = { viewModel.duplicateObject(it) },
                    onDelete = { viewModel.deleteObject(it) },
                    onOpenScript = {
                        viewModel.selectScript(it)
                        viewModel.selectTab(EditorTab.CODE)
                    },
                    onAddObject = { viewModel.addObject(it) },
                )

                EditorTab.INSPECTOR -> InspectorTab(
                    project = currentProject,
                    selectedObj = selectedObj,
                    assets = assets,
                    onUpdateObject = { viewModel.updateObject(it) },
                    onDuplicateObject = { viewModel.duplicateObject(it) },
                    onDeleteObject = { viewModel.deleteObject(it) },
                    onUpdateEnv = { viewModel.updateEnvironment(it) },
                    onUpdatePlayer = { viewModel.updatePlayerConfig(it) },
                )

                EditorTab.AI -> AiPanelTab(
                    messages = chatMessages,
                    isLoading = aiLoading,
                    streamingText = aiStreaming,
                    errorText = aiError,
                    isOnline = isOnline,
                    onSend = { prompt, mode, offlineDemo ->
                        viewModel.sendAiPrompt(prompt, mode, offlineDemo)
                    },
                    onClearError = { viewModel.clearAiError() },
                    onClearHistory = { viewModel.clearChatHistory() },
                    onUndo = { viewModel.undo() },
                    canUndo = canUndo,
                )

                EditorTab.CODE -> CodeEditorPanel(
                    scripts = currentProject.scripts,
                    selectedScriptId = selectedScriptId,
                    onSelectScript = { viewModel.selectScript(it) },
                    onUpdateContent = { id, content -> viewModel.updateScriptContent(id, content) },
                    onAddScript = { name, lang -> viewModel.addScript(name, lang) },
                    onDeleteScript = { viewModel.deleteScript(it) },
                    onSaveNow = { viewModel.saveNow("Saved Script") },
                    onToast = onToast,
                )

                EditorTab.EXPORT -> ExportTab(
                    project = currentProject,
                    onExportProjectZip = onExportProjectZip,
                    onExportSourceZip = onExportSourceZip,
                    onExportHtml = onExportHtml,
                    onToast = onToast,
                )
            }
        }
    }

    if (renameDialog) {
        var input by remember { mutableStateOf(currentProject.name) }
        AlertDialog(
            onDismissRequest = { renameDialog = false },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameCurrentProject(input)
                    renameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SceneViewportTab(
    project: GameProject,
    selectedObj: SceneObject?,
    showGrid: Boolean,
    onToggleGrid: () -> Unit,
    onSelectObject: (String) -> Unit,
    onAddObject: (ObjectType) -> Unit,
    onInspectSelected: () -> Unit,
) {
    val controller3D = remember { Preview3DController() }
    val controller2D = remember { Preview2DController() }
    var hud by remember { mutableStateOf(Preview3DHudInfo()) }
    var engineErr by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (project.settings.gameType == GameType.THREE_D) {
                Preview3DWebView(
                    project = project,
                    selectedObjectId = selectedObj?.id,
                    showGrid = showGrid,
                    playMode = false,
                    paused = false,
                    controller = controller3D,
                    onObjectSelected = onSelectObject,
                    onHudUpdate = { hud = it },
                    onError = { engineErr = it },
                )
            } else {
                Preview2DEngine(
                    project = project,
                    selectedObjectId = selectedObj?.id,
                    showGrid = showGrid,
                    playMode = false,
                    paused = false,
                    controller = controller2D,
                    onObjectSelected = onSelectObject,
                )
            }

            // Viewport HUD top-left
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioBadge(
                    if (project.settings.gameType == GameType.THREE_D) "FORGEGL ${hud.renderMode.uppercase()}" else "2D CANVAS",
                    ElectricBlue
                )
                if (project.settings.gameType == GameType.THREE_D && hud.fps > 0) {
                    StudioBadge("${hud.fps} FPS", NeonMint)
                }
            }

            // Viewport Controls top-right
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(shape = CircleShape, color = Color(0xAA0F172A)) {
                    IconButton(onClick = onToggleGrid) {
                        Icon(Icons.Rounded.GridOn, contentDescription = "Toggle Grid", tint = if (showGrid) ElectricBlue else Color.White)
                    }
                }
                if (project.settings.gameType == GameType.THREE_D) {
                    Surface(shape = CircleShape, color = Color(0xAA0F172A)) {
                        IconButton(onClick = { controller3D.resetCamera() }) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset Camera", tint = Color.White)
                        }
                    }
                    Surface(shape = CircleShape, color = Color(0xAA0F172A)) {
                        IconButton(onClick = { controller3D.zoom(-4f) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Zoom In", tint = Color.White)
                        }
                    }
                    Surface(shape = CircleShape, color = Color(0xAA0F172A)) {
                        IconButton(onClick = { controller3D.zoom(4f) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Zoom Out", tint = Color.White)
                        }
                    }
                }
            }

            engineErr?.let { err ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp),
                    color = AmberForge.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(err, style = MaterialTheme.typography.labelSmall, color = AmberForge, modifier = Modifier.padding(8.dp))
                }
            }
        }

        // Bottom Quick-Add Bar + Selected Object Chip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedObj != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Selected: ${selectedObj.name}", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(
                                "Pos (${"%.1f".format(selectedObj.position.x)}, ${"%.1f".format(selectedObj.position.y)}, ${"%.1f".format(selectedObj.position.z)}) · ${selectedObj.type.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onInspectSelected) { Text("Inspect") }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickTypes = if (project.settings.gameType == GameType.THREE_D) {
                        listOf(
                            ObjectType.TREE, ObjectType.ROCK, ObjectType.MOUNTAIN, ObjectType.HILL,
                            ObjectType.WATER, ObjectType.HOUSE, ObjectType.BUILDING, ObjectType.BRIDGE,
                            ObjectType.ROAD, ObjectType.GRASS, ObjectType.COIN, ObjectType.LIGHT,
                            ObjectType.CAMERA, ObjectType.PLAYER_SPAWN
                        )
                    } else {
                        listOf(
                            ObjectType.PLATFORM, ObjectType.COIN, ObjectType.ENEMY,
                            ObjectType.BOX, ObjectType.TEXT, ObjectType.PLAYER_SPAWN
                        )
                    }
                    quickTypes.forEach { t ->
                        FilterChip(
                            selected = false,
                            onClick = { onAddObject(t) },
                            label = { Text("+ ${t.label}") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HierarchyTab(
    project: GameProject,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onToggleVisibility: (SceneObject) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onOpenScript: (String) -> Unit,
    onAddObject: (ObjectType) -> Unit,
) {
    var categoryFilter by remember { mutableStateOf("All") }
    var deleteTarget by remember { mutableStateOf<SceneObject?>(null) }
    val scene = project.activeScene
    val categories = listOf("All", "Terrain", "Environment", "Buildings", "Gameplay", "Characters", "Cameras", "Lights")

    val objects = scene.objects.filter { categoryFilter == "All" || it.type.category == categoryFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    FilterChip(selected = cat == categoryFilter, onClick = { categoryFilter = cat }, label = { Text(cat) })
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Scene: ${scene.name} (${objects.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onAddObject(ObjectType.BOX) }) { Text("+ Add Prop") }
            }
        }
        items(objects, key = { it.id }) { obj ->
            val selected = obj.id == selectedId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(obj.id) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) ElectricPurple.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (selected) ElectricPurple else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(obj.material.colorHex))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(obj.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(obj.type.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onToggleVisibility(obj) }) {
                        Icon(
                            if (obj.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = "Toggle visibility"
                        )
                    }
                    IconButton(onClick = { onDuplicate(obj.id) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate")
                    }
                    IconButton(onClick = { deleteTarget = obj }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CoralError)
                    }
                }
            }
        }
        if (project.scripts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("Scripts (${project.scripts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(project.scripts, key = { it.id }) { sc ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenScript(sc.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = ElectricBlue)
                        Spacer(Modifier.width(10.dp))
                        Text(sc.fileName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StudioBadge(sc.language.label.uppercase(), ElectricBlue)
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("Remove this object from the scene? (You can Undo this change.)") },
            confirmButton = {
                TextButton(onClick = { onDelete(target.id); deleteTarget = null }) { Text("Delete", color = CoralError) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun InspectorTab(
    project: GameProject,
    selectedObj: SceneObject?,
    assets: List<AssetItem>,
    onUpdateObject: (SceneObject) -> Unit,
    onDuplicateObject: (String) -> Unit,
    onDeleteObject: (String) -> Unit,
    onUpdateEnv: ((com.example.data.model.EnvironmentData) -> com.example.data.model.EnvironmentData) -> Unit,
    onUpdatePlayer: ((com.example.data.model.PlayerConfig) -> com.example.data.model.PlayerConfig) -> Unit,
) {
    val env = project.activeScene.environment
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (selectedObj != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Object Inspector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StudioBadge(selectedObj.type.label.uppercase(), ElectricPurple)
                    }
                    OutlinedTextField(
                        value = selectedObj.name,
                        onValueChange = { onUpdateObject(selectedObj.copy(name = it)) },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("inspector_name_input")
                    )
                    if (selectedObj.type == ObjectType.TEXT) {
                        OutlinedTextField(
                            value = selectedObj.textContent,
                            onValueChange = { onUpdateObject(selectedObj.copy(textContent = it)) },
                            label = { Text("Text Content") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Visible in Viewport & Play", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = selectedObj.visible, onCheckedChange = { onUpdateObject(selectedObj.copy(visible = it)) })
                    }

                    Vec3SliderGroup("Position", selectedObj.position, -35f..35f) {
                        onUpdateObject(selectedObj.copy(position = it))
                    }
                    Vec3SliderGroup("Rotation (deg)", selectedObj.rotation, -180f..180f) {
                        onUpdateObject(selectedObj.copy(rotation = it))
                    }
                    Vec3SliderGroup("Scale", selectedObj.scale, 0.2f..40f) {
                        onUpdateObject(selectedObj.copy(scale = it))
                    }

                    // Material swatches
                    Text("Material Color (${selectedObj.material.colorHex})", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PresetMaterials.all.forEach { preset ->
                            val isSel = selectedObj.material.colorHex.equals(preset.hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(preset.hex))
                                    .clickable {
                                        onUpdateObject(
                                            selectedObj.copy(
                                                material = selectedObj.material.copy(
                                                    name = preset.name,
                                                    colorHex = preset.hex,
                                                    roughness = preset.roughness,
                                                    metalness = preset.metalness
                                                )
                                            )
                                        )
                                    }
                            ) {
                                if (isSel) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(Color.Transparent)
                                    )
                                }
                            }
                        }
                    }

                    if (assets.isNotEmpty()) {
                        Text("Attach Imported Asset", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedObj.assetRefId == null,
                                onClick = { onUpdateObject(selectedObj.copy(assetRefId = null)) },
                                label = { Text("None") }
                            )
                            assets.forEach { a ->
                                FilterChip(
                                    selected = selectedObj.assetRefId == a.id,
                                    onClick = { onUpdateObject(selectedObj.copy(assetRefId = a.id)) },
                                    label = { Text(a.name.take(18)) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onDuplicateObject(selectedObj.id) }, modifier = Modifier.weight(1f)) {
                            Text("Duplicate")
                        }
                        OutlinedButton(
                            onClick = { onDeleteObject(selectedObj.id) },
                            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Delete", color = CoralError)
                        }
                    }
                }
            }
        } else {
            Text("Select an object in Scene or Hierarchy to inspect its properties.", style = MaterialTheme.typography.bodyMedium)
        }

        // World Environment & Player Settings
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("World Lighting & Sky (${env.timeOfDay})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = env.timeOfDay.equals("Day", true) || env.timeOfDay.equals("Morning", true),
                        onClick = { onUpdateEnv { it.copy(skyTopHex = "#1E6FD9", skyBottomHex = "#BBE6FF", fogHex = "#C4E2F5", sunIntensity = 1.3f, ambientIntensity = 0.68f, timeOfDay = "Day") } },
                        label = { Text("Day") }
                    )
                    FilterChip(
                        selected = env.timeOfDay.equals("Sunset", true),
                        onClick = { onUpdateEnv { it.copy(skyTopHex = "#3B1D5E", skyBottomHex = "#F97316", fogHex = "#FB923C", sunIntensity = 1.4f, ambientIntensity = 0.58f, timeOfDay = "Sunset") } },
                        label = { Text("Sunset") }
                    )
                    FilterChip(
                        selected = env.timeOfDay.equals("Night", true),
                        onClick = { onUpdateEnv { it.copy(skyTopHex = "#050816", skyBottomHex = "#1E1B4B", fogHex = "#0F172A", sunIntensity = 0.6f, ambientIntensity = 0.42f, timeOfDay = "Night") } },
                        label = { Text("Night") }
                    )
                }
                LabeledSlider("Sun Intensity", env.sunIntensity, 0.2f..2.5f) { v -> onUpdateEnv { it.copy(sunIntensity = v) } }
                LabeledSlider("Fog Density", env.fogDensity, 0f..0.05f) { v -> onUpdateEnv { it.copy(fogDensity = v) } }
                LabeledSlider("Player Move Speed", project.player.moveSpeed, 2f..20f) { v -> onUpdatePlayer { it.copy(moveSpeed = v) } }
                LabeledSlider("Player Jump Force", project.player.jumpForce, 0f..22f) { v -> onUpdatePlayer { it.copy(jumpForce = v) } }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Vec3SliderGroup(title: String, v: Vec3, range: ClosedFloatingPointRange<Float>, onChange: (Vec3) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LabeledSlider("X", v.x, range) { onChange(v.copy(x = it)) }
        LabeledSlider("Y", v.y, range) { onChange(v.copy(y = it)) }
        LabeledSlider("Z", v.z, range) { onChange(v.copy(z = it)) }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(100.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
        Text(
            if (range.endInclusive < 1f) "%.3f".format(value) else "%.1f".format(value),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(44.dp)
        )
    }
}

@Composable
private fun AiPanelTab(
    messages: List<com.example.data.model.AiChatMessage>,
    isLoading: Boolean,
    streamingText: String,
    errorText: String?,
    isOnline: Boolean,
    onSend: (String, AiAssistantMode, Boolean) -> Unit,
    onClearError: () -> Unit,
    onClearHistory: () -> Unit,
    onUndo: () -> Unit,
    canUndo: Boolean,
) {
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(AiAssistantMode.EDIT_SCENE) }
    var offlineDemo by remember(isOnline) { mutableStateOf(!isOnline) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Mode chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiAssistantMode.entries.forEach { m ->
                FilterChip(selected = m == mode, onClick = { mode = m }, label = { Text(m.label) })
            }
        }

        // Offline Demo toggle (transparent labeling)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioBadge(if (offlineDemo) "OFFLINE DEMO PARSER" else "GEMINI AI", if (offlineDemo) AmberForge else ElectricPurple)
                if (canUndo) {
                    TextButton(onClick = onUndo) { Text("Undo Last") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Demo", style = MaterialTheme.typography.labelSmall)
                Switch(checked = offlineDemo, onCheckedChange = { offlineDemo = it })
                TextButton(onClick = onClearHistory) { Text("Clear") }
            }
        }

        // Chat History
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty() && !isLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Natural-Language Scene Editing", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Ask Gemini AI to edit your scene directly (or enable Demo for offline rule-based commands). Changes support Undo/Redo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                val accent = when (msg.role) {
                    "error" -> CoralError
                    "demo" -> AmberForge
                    "model" -> ElectricPurple
                    else -> ElectricBlue
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isUser) ElectricBlue.copy(alpha = 0.14f) else accent.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            when (msg.role) {
                                "user" -> "YOU"
                                "demo" -> "OFFLINE DEMO PARSER"
                                "error" -> "ERROR"
                                else -> "GEMINI AI"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(msg.text, style = MaterialTheme.typography.bodySmall)
                        if (msg.appliedSummary.isNotBlank()) {
                            StudioBadge("Applied: ${msg.appliedSummary}", NeonMint)
                        }
                    }
                }
            }
            if (isLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ElectricPurple)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (streamingText.isNotEmpty()) streamingText.take(240) else "Thinking...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        if (errorText != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CoralError.copy(alpha = 0.15f),
                modifier = Modifier.fillMaxWidth().clickable { onClearError() }
            ) {
                Text("$errorText (tap to dismiss)", style = MaterialTheme.typography.labelSmall, color = CoralError, modifier = Modifier.padding(8.dp))
            }
        }

        // Suggested command chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AI_SUGGESTED_COMMANDS.forEach { cmd ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { input = cmd }
                ) {
                    Text(cmd, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
        }

        // Prompt bar
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(mode.hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("editor_ai_input")
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElectricPurple
            ) {
                IconButton(
                    enabled = !isLoading && input.isNotBlank(),
                    onClick = {
                        onSend(input, mode, offlineDemo)
                        input = ""
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send AI Command", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ExportTab(
    project: GameProject,
    onExportProjectZip: (GameProject, OutputStream, (ExportReport) -> Unit) -> Unit,
    onExportSourceZip: (GameProject, OutputStream, (ExportReport) -> Unit) -> Unit,
    onExportHtml: (GameProject, OutputStream, (ExportReport) -> Unit) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var lastReport by remember { mutableStateOf<ExportReport?>(null) }
    var showJson by remember { mutableStateOf(false) }

    val safeBase = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "gameforge_project" }

    val zipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.openOutputStream(uri) }.getOrNull()?.let { os ->
                onExportProjectZip(project, os) { report ->
                    lastReport = report
                    onToast("Exported ${report.entriesWritten.size} files (${formatBytes(report.totalBytes)})")
                }
            } ?: onToast("Could not open export destination.")
        }
    }
    val sourceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.openOutputStream(uri) }.getOrNull()?.let { os ->
                onExportSourceZip(project, os) { report ->
                    lastReport = report
                    onToast("Exported source (${report.entriesWritten.size} files)")
                }
            }
        }
    }
    val htmlLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.openOutputStream(uri) }.getOrNull()?.let { os ->
                onExportHtml(project, os) { report ->
                    lastReport = report
                    onToast("Exported standalone HTML preview")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Export & Build Info", style = MaterialTheme.typography.headlineMedium)

        GradientActionButton(
            text = "Export Project ZIP (SAF)",
            icon = Icons.Rounded.Archive,
            onClick = { zipLauncher.launch("${safeBase}_project.zip") },
            modifier = Modifier.fillMaxWidth().testTag("export_zip_button")
        )
        OutlinedButton(
            onClick = { sourceLauncher.launch("${safeBase}_source.zip") },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Code, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Export Game Source (Godot 4 + Web)")
        }
        OutlinedButton(
            onClick = { htmlLauncher.launch("${safeBase}_preview.html") },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Export Standalone 2D/3D HTML Preview")
        }

        lastReport?.let { rep ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NeonMint.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${rep.formatLabel} Saved", style = MaterialTheme.typography.titleSmall, color = NeonMint)
                    Text("${rep.entriesWritten.size} entries · ${formatBytes(rep.totalBytes)}", style = MaterialTheme.typography.labelSmall)
                    Text(rep.entriesWritten.joinToString("\n"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Honest Android Game APK Info (no fake APK button)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, AmberForge.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberForge)
                    Text("Android game export — setup required", style = MaterialTheme.typography.titleSmall, color = AmberForge)
                }
                Text(
                    ProjectExporter.ANDROID_BUILD_GUIDE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedButton(onClick = { showJson = !showJson }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showJson) "Hide Documented Project JSON" else "Inspect Documented Project JSON")
        }
        if (showJson) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF090C14),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    ProjectJsonCodec.toJson(project, pretty = true).take(12_000),
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
