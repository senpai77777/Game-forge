package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.app.AppContainer
import com.example.app.configureAppCheck
import com.example.data.model.GameProject
import com.example.data.model.ObjectType
import com.example.ui.screens.AssetsScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayModeScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GameForgeTheme
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.StudioViewModel

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    PROJECTS("Projects", Icons.Rounded.FolderOpen),
    CREATE("Create", Icons.Rounded.Add),
    ASSETS("Assets", Icons.Rounded.Layers),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

sealed interface AppScreen {
    data object MainTabs : AppScreen
    data object Editor : AppScreen
    data class Play(val project: GameProject) : AppScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory App Check init with launch intent BEFORE ViewModels/UI/Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable full edge-to-edge display
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val container = AppContainer(applicationContext)
        val studioViewModel = StudioViewModel(container)
        val editorViewModel = EditorViewModel(container)

        setContent {
            val themeMode by studioViewModel.themeMode.collectAsStateWithLifecycle()
            GameForgeTheme(themeMode = themeMode) {
                GameForgeRootApp(studioViewModel, editorViewModel)
            }
        }
    }
}

@Composable
fun GameForgeRootApp(
    studioViewModel: StudioViewModel,
    editorViewModel: EditorViewModel,
) {
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.MainTabs) }

    val projects by studioViewModel.projects.collectAsStateWithLifecycle()
    val assets by studioViewModel.assets.collectAsStateWithLifecycle()
    val activities by studioViewModel.recentActivity.collectAsStateWithLifecycle()
    val themeMode by studioViewModel.themeMode.collectAsStateWithLifecycle()
    val autosave by studioViewModel.autosaveEnabled.collectAsStateWithLifecycle()
    val networkStatus by studioViewModel.networkStatus.collectAsStateWithLifecycle()
    val storageStats by studioViewModel.storageStats.collectAsStateWithLifecycle()
    val generationState by studioViewModel.generationState.collectAsStateWithLifecycle()
    val toast by studioViewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHost = remember { SnackbarHostState() }
    LaunchedEffect(toast) {
        toast?.let {
            snackbarHost.showSnackbar(it)
            studioViewModel.consumeToast()
        }
    }

    fun openEditor(project: GameProject) {
        editorViewModel.loadProject(project)
        currentScreen = AppScreen.Editor
    }

    when (val screen = currentScreen) {
        is AppScreen.Play -> {
            PlayModeScreen(
                project = screen.project,
                onExit = { currentScreen = AppScreen.Editor },
                onAddPlayerAndEdit = {
                    editorViewModel.loadProject(screen.project)
                    editorViewModel.addObject(ObjectType.PLAYER_SPAWN)
                    editorViewModel.saveNow("Added Player Spawn")
                    currentScreen = AppScreen.Editor
                }
            )
        }

        AppScreen.Editor -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHost) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    EditorScreen(
                        viewModel = editorViewModel,
                        assets = assets,
                        isOnline = networkStatus.isConnected,
                        onBack = { currentScreen = AppScreen.MainTabs },
                        onPlay = { currentScreen = AppScreen.Play(it) },
                        onExportProjectZip = { p, os, cb -> studioViewModel.exportProjectZip(p, os, cb) },
                        onExportSourceZip = { p, os, cb -> studioViewModel.exportGameSourceZip(p, os, cb) },
                        onExportHtml = { p, os, cb -> studioViewModel.exportPreviewHtml(p, os, cb) },
                        onToast = { studioViewModel.postToast(it) },
                    )
                }
            }
        }

        AppScreen.MainTabs -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 700.dp

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHost) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!isWide) {
                            GameForgeBottomNav(
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWide) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                MainTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = tab == activeTab,
                                        onClick = { activeTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (activeTab) {
                                MainTab.HOME -> HomeScreen(
                                    projects = projects,
                                    activities = activities,
                                    isOnline = networkStatus.isConnected,
                                    onCreateClick = { activeTab = MainTab.CREATE },
                                    onOpenProjects = { activeTab = MainTab.PROJECTS },
                                    onOpenAssets = { activeTab = MainTab.ASSETS },
                                    onCreateBlank3D = { studioViewModel.createBlank3D("New 3D World") { openEditor(it) } },
                                    onCreateBlank2D = { studioViewModel.createBlank2D("New 2D Game") { openEditor(it) } },
                                    onOpenDemo = { studioViewModel.openForestDemo { openEditor(it) } },
                                    onPlayDemo = { studioViewModel.openForestDemo { editorViewModel.loadProject(it); currentScreen = AppScreen.Play(it) } },
                                    onOpenProject = { id -> studioViewModel.openProject(id) { openEditor(it) } },
                                )

                                MainTab.PROJECTS -> ProjectsScreen(
                                    projects = projects,
                                    onOpenProject = { id -> studioViewModel.openProject(id) { openEditor(it) } },
                                    onPlayProject = { id -> studioViewModel.openProject(id) { editorViewModel.loadProject(it); currentScreen = AppScreen.Play(it) } },
                                    onCreateBlank3D = { name -> studioViewModel.createBlank3D(name) { openEditor(it) } },
                                    onCreateBlank2D = { name -> studioViewModel.createBlank2D(name) { openEditor(it) } },
                                    onRenameProject = { id, name -> studioViewModel.renameProject(id, name) },
                                    onDuplicateProject = { id -> studioViewModel.duplicateProject(id) },
                                    onDeleteProject = { id -> studioViewModel.deleteProject(id) },
                                )

                                MainTab.CREATE -> CreateScreen(
                                    generationState = generationState,
                                    isOnline = networkStatus.isConnected,
                                    onGenerateGemini = { p, s -> studioViewModel.generateWithGemini(p, s) },
                                    onGenerateOfflineDemo = { p, s -> studioViewModel.generateOfflineDemo(p, s) },
                                    onOpen2DTemplate = { tmpl -> studioViewModel.createFrom2DTemplate(tmpl) { openEditor(it) } },
                                    onProjectGenerated = { openEditor(it) },
                                    onResetState = { studioViewModel.resetGenerationState() },
                                )

                                MainTab.ASSETS -> AssetsScreen(
                                    assets = assets,
                                    onImportUri = { studioViewModel.importAsset(it) },
                                    onRenameAsset = { id, name -> studioViewModel.renameAsset(id, name) },
                                    onDeleteAsset = { id -> studioViewModel.deleteAsset(id) },
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    themeMode = themeMode,
                                    autosaveEnabled = autosave,
                                    networkStatus = networkStatus,
                                    appCheckStatus = studioViewModel.appCheckStatus(),
                                    storageStats = storageStats,
                                    onSetTheme = { studioViewModel.setThemeMode(it) },
                                    onSetAutosave = { studioViewModel.setAutosaveEnabled(it) },
                                    onRefreshStatus = {
                                        studioViewModel.refreshNetwork()
                                        studioViewModel.refreshStorageStats()
                                    },
                                    onClearCache = { studioViewModel.clearCache() },
                                    onRestoreDemo = { studioViewModel.restoreForestDemo() },
                                    onDeleteAllData = { studioViewModel.deleteAllLocalData() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameForgeBottomNav(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == activeTab
                if (tab == MainTab.CREATE) {
                    // Prominent glowing center Create button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("nav_create")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(ElectricPurple, ElectricBlue))
                                )
                        ) {
                            Icon(tab.icon, contentDescription = tab.label, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("nav_${tab.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 48.dp, height = 28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) ElectricPurple.copy(alpha = 0.22f) else Color.Transparent)
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) ElectricPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
