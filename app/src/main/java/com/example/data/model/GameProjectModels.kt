package com.example.data.model

import java.util.UUID

enum class GameType(val label: String) {
    THREE_D("3D"),
    TWO_D("2D");

    companion object {
        fun parse(value: String?): GameType = when (value?.uppercase()?.trim()) {
            "2D", "TWO_D" -> TWO_D
            else -> THREE_D
        }
    }
}

enum class GameGenre(val label: String) {
    ADVENTURE("Adventure"),
    RACING("Racing"),
    PLATFORMER("Platformer"),
    PUZZLE("Puzzle"),
    SIMULATION("Simulation"),
    RPG("RPG"),
    SURVIVAL("Survival"),
    CUSTOM("Custom");

    companion object {
        fun parse(value: String?): GameGenre =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) || it.label.equals(value?.trim(), ignoreCase = true) }
                ?: ADVENTURE
    }
}

enum class CameraMode(val label: String) {
    FIRST_PERSON("First Person"),
    THIRD_PERSON("Third Person"),
    TOP_DOWN("Top Down"),
    SIDE_VIEW("Side View"),
    CUSTOM("Custom");

    companion object {
        fun parse(value: String?): CameraMode =
            entries.firstOrNull {
                it.name.equals(value?.trim()?.replace(" ", "_"), ignoreCase = true) ||
                    it.label.equals(value?.trim(), ignoreCase = true)
            } ?: THIRD_PERSON
    }
}

enum class VisualStyle(val label: String) {
    REALISTIC("Realistic"),
    STYLIZED("Stylized"),
    CARTOON("Cartoon"),
    LOW_POLY("Low Poly"),
    PIXEL_ART("Pixel Art");

    companion object {
        fun parse(value: String?): VisualStyle =
            entries.firstOrNull {
                it.name.equals(value?.trim()?.replace(" ", "_"), ignoreCase = true) ||
                    it.label.equals(value?.trim(), ignoreCase = true)
            } ?: STYLIZED
    }
}

enum class TargetPlatform(val label: String) {
    ANDROID("Android"),
    DESKTOP("Desktop"),
    WEB("Web");

    companion object {
        fun parse(value: String?): TargetPlatform =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) || it.label.equals(value?.trim(), ignoreCase = true) }
                ?: ANDROID
    }
}

enum class QualityLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun parse(value: String?): QualityLevel =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) || it.label.equals(value?.trim(), ignoreCase = true) }
                ?: MEDIUM
    }
}

enum class ControlScheme(val label: String) {
    TOUCH("Touch"),
    KEYBOARD("Keyboard"),
    GAMEPAD("Gamepad");

    companion object {
        fun parse(value: String?): ControlScheme =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) || it.label.equals(value?.trim(), ignoreCase = true) }
                ?: TOUCH
    }
}

enum class ObjectType(val label: String, val category: String) {
    GROUND("Ground", "Terrain"),
    TERRAIN("Terrain", "Terrain"),
    HILL("Hill", "Terrain"),
    MOUNTAIN("Mountain", "Terrain"),
    TREE("Tree", "Environment"),
    GRASS("Grass Patch", "Environment"),
    ROCK("Rock", "Environment"),
    WATER("Water", "Environment"),
    HOUSE("House", "Buildings"),
    BUILDING("Building", "Buildings"),
    BRIDGE("Bridge", "Buildings"),
    ROAD("Road", "Buildings"),
    PLATFORM("Platform", "Gameplay"),
    BOX("Cube / Prop", "Props"),
    SPHERE("Sphere / Orb", "Props"),
    COIN("Collectible", "Gameplay"),
    ENEMY("Hazard / NPC", "Gameplay"),
    TEXT("Label / Text", "UI"),
    SPRITE("2D Sprite", "Characters"),
    PLAYER_SPAWN("Player Spawn", "Characters"),
    CAMERA("Camera", "Cameras"),
    LIGHT("Light", "Lights");

    companion object {
        fun parse(value: String?): ObjectType {
            val clean = value?.trim()?.uppercase()?.replace(" ", "_")?.replace("-", "_") ?: return BOX
            return entries.firstOrNull { it.name == clean } ?: when (clean) {
                "PLAYER", "CHARACTER", "HERO" -> PLAYER_SPAWN
                "RIVER", "LAKE", "OCEAN", "POND" -> WATER
                "CABIN", "COTTAGE", "HUT" -> HOUSE
                "TOWER", "CASTLE", "WALL" -> BUILDING
                "PATH", "STREET" -> ROAD
                "SUN", "LAMP", "DIRECTIONAL_LIGHT", "POINT_LIGHT" -> LIGHT
                "CUBE", "CRATE", "PROP" -> BOX
                "BOULDER", "STONE" -> ROCK
                "PINE", "OAK", "FOREST" -> TREE
                "GRASS_PATCH", "BUSH", "FOLIAGE" -> GRASS
                "GOAL", "STAR", "GEM", "PICKUP" -> COIN
                else -> BOX
            }
        }
    }
}

enum class ProjectOrigin(val label: String) {
    SAMPLE_DEMO("Offline Demo"),
    USER_CREATED("Manual"),
    TEMPLATE("Template"),
    AI_GENERATED("AI Generated"),
    DEMO_GENERATED("Demo Template");

    companion object {
        fun parse(value: String?): ProjectOrigin =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: USER_CREATED
    }
}

enum class ScriptLanguage(val label: String, val extension: String) {
    GDSCRIPT("GDScript", "gd"),
    JAVASCRIPT("JavaScript", "js"),
    TYPESCRIPT("TypeScript", "ts"),
    PYTHON("Python", "py"),
    JAVA("Java", "java"),
    KOTLIN("Kotlin", "kt"),
    CSHARP("C#", "cs"),
    CPP("C++", "cpp"),
    HTML("HTML", "html"),
    CSS("CSS", "css");

    companion object {
        fun parse(value: String?): ScriptLanguage =
            entries.firstOrNull {
                it.name.equals(value?.trim(), ignoreCase = true) ||
                    it.label.equals(value?.trim(), ignoreCase = true) ||
                    it.extension.equals(value?.trim()?.removePrefix("."), ignoreCase = true)
            } ?: GDSCRIPT
    }
}

enum class AssetType(val label: String) {
    IMAGE("Image"),
    AUDIO("Audio"),
    MODEL_3D("3D Model"),
    MATERIAL("Material");

    companion object {
        fun parse(value: String?): AssetType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: IMAGE
    }
}

data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
) {
    fun clamped(limit: Float = 500f): Vec3 = Vec3(
        x = x.coerceIn(-limit, limit).takeIf { it.isFinite() } ?: 0f,
        y = y.coerceIn(-limit, limit).takeIf { it.isFinite() } ?: 0f,
        z = z.coerceIn(-limit, limit).takeIf { it.isFinite() } ?: 0f,
    )
}

data class MaterialData(
    val name: String = "Default",
    val colorHex: String = "#64748B",
    val roughness: Float = 0.7f,
    val metalness: Float = 0.1f,
    val emissiveHex: String = "#000000",
    val opacity: Float = 1f,
)

data class SceneObject(
    val id: String = "obj_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val type: ObjectType,
    val position: Vec3 = Vec3(),
    val rotation: Vec3 = Vec3(),
    val scale: Vec3 = Vec3(1f, 1f, 1f),
    val material: MaterialData = MaterialData(),
    val visible: Boolean = true,
    val isCollidable: Boolean = true,
    val assetRefId: String? = null,
    val textContent: String = "",
    val heightData: List<Float> = emptyList(),
    val metadataTag: String = "",
)

data class EnvironmentData(
    val skyTopHex: String = "#2563EB",
    val skyBottomHex: String = "#BAE6FD",
    val fogHex: String = "#CBD5E1",
    val fogDensity: Float = 0.012f,
    val ambientColorHex: String = "#D8E4F0",
    val ambientIntensity: Float = 0.65f,
    val sunColorHex: String = "#FFF5E0",
    val sunIntensity: Float = 1.25f,
    val sunDirection: Vec3 = Vec3(0.6f, 0.9f, 0.4f),
    val enableShadows: Boolean = true,
    val showGrid: Boolean = true,
    val timeOfDay: String = "Day",
)

data class PlayerConfig(
    val moveSpeed: Float = 6.5f,
    val sprintMultiplier: Float = 1.65f,
    val jumpForce: Float = 8.5f,
    val gravity: Float = 20f,
    val height: Float = 1.75f,
    val colorHex: String = "#8B5CF6",
    val accentHex: String = "#38BDF8",
    val spawnPosition: Vec3 = Vec3(0f, 0.5f, 8f),
)

data class GameplaySystem(
    val id: String,
    val name: String,
    val description: String,
    val enabled: Boolean = true,
)

data class ScriptFile(
    val id: String = "scr_${UUID.randomUUID().toString().take(8)}",
    val fileName: String,
    val language: ScriptLanguage,
    val content: String,
)

data class GameSettings(
    val gameType: GameType = GameType.THREE_D,
    val genre: GameGenre = GameGenre.ADVENTURE,
    val cameraMode: CameraMode = CameraMode.THIRD_PERSON,
    val visualStyle: VisualStyle = VisualStyle.LOW_POLY,
    val targetPlatform: TargetPlatform = TargetPlatform.ANDROID,
    val quality: QualityLevel = QualityLevel.MEDIUM,
    val controls: ControlScheme = ControlScheme.TOUCH,
    val templateId: String = "custom",
)

data class InputMapping(
    val action: String,
    val touchControl: String,
    val keyboardKey: String,
    val gamepadButton: String,
)

data class SceneData(
    val id: String = "scene_main",
    val name: String = "Main Scene",
    val objects: List<SceneObject> = emptyList(),
    val environment: EnvironmentData = EnvironmentData(),
)

data class GameProject(
    val id: String = "proj_${UUID.randomUUID().toString().take(10)}",
    val schemaVersion: Int = 1,
    val name: String,
    val description: String,
    val origin: ProjectOrigin = ProjectOrigin.USER_CREATED,
    val settings: GameSettings = GameSettings(),
    val scenes: List<SceneData> = listOf(SceneData()),
    val activeSceneIndex: Int = 0,
    val player: PlayerConfig = PlayerConfig(),
    val inputMappings: List<InputMapping> = defaultInputMappings(),
    val gameplaySystems: List<GameplaySystem> = emptyList(),
    val scripts: List<ScriptFile> = emptyList(),
    val assetRefIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val originalPrompt: String = "",
) {
    val activeScene: SceneData
        get() = scenes.getOrElse(activeSceneIndex) { scenes.firstOrNull() ?: SceneData() }

    val totalObjectCount: Int
        get() = scenes.sumOf { it.objects.size }

    fun withUpdatedActiveScene(transform: (SceneData) -> SceneData): GameProject {
        val list = scenes.ifEmpty { listOf(SceneData()) }.toMutableList()
        val idx = activeSceneIndex.coerceIn(0, list.lastIndex)
        list[idx] = transform(list[idx])
        return copy(scenes = list, updatedAt = System.currentTimeMillis())
    }
}

fun defaultInputMappings(): List<InputMapping> = listOf(
    InputMapping("Move", "Virtual Joystick", "W A S D / Arrows", "Left Stick"),
    InputMapping("Look / Orbit", "Drag Viewport", "Mouse Move", "Right Stick"),
    InputMapping("Jump", "Jump Button", "Space", "Button A"),
    InputMapping("Sprint", "Run Toggle", "Shift", "Left Trigger"),
    InputMapping("Interact", "Action Button", "E", "Button X"),
)

data class AssetItem(
    val id: String = "asset_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val type: AssetType,
    val mimeType: String,
    val localPath: String,
    val sizeBytes: Long,
    val addedAt: Long = System.currentTimeMillis(),
)

data class AiChatMessage(
    val id: String = "msg_${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val role: String, // "user", "model", "error", "demo"
    val text: String,
    val appliedSummary: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

data class ActivityEntry(
    val id: String = "act_${UUID.randomUUID().toString().take(8)}",
    val title: String,
    val subtitle: String,
    val projectId: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
)

data class MaterialPreset(
    val name: String,
    val hex: String,
    val roughness: Float,
    val metalness: Float,
    val category: String,
)

object PresetMaterials {
    val all = listOf(
        MaterialPreset("Meadow Grass", "#4D8C46", 0.9f, 0.0f, "Nature"),
        MaterialPreset("Forest Pine", "#2D6A4F", 0.85f, 0.0f, "Nature"),
        MaterialPreset("Granite Rock", "#6B7280", 0.92f, 0.05f, "Nature"),
        MaterialPreset("River Water", "#2589BD", 0.15f, 0.2f, "Nature"),
        MaterialPreset("Timber Oak", "#8B5E3C", 0.82f, 0.0f, "Build"),
        MaterialPreset("Terracotta Roof", "#B55239", 0.78f, 0.0f, "Build"),
        MaterialPreset("Warm Plaster", "#E6DCCB", 0.88f, 0.0f, "Build"),
        MaterialPreset("Snow Peak", "#EEF4F8", 0.75f, 0.0f, "Nature"),
        MaterialPreset("Sand Dune", "#D9B97E", 0.95f, 0.0f, "Nature"),
        MaterialPreset("Electric Violet", "#8B5CF6", 0.35f, 0.45f, "Sci-Fi"),
        MaterialPreset("Neon Cyan", "#38BDF8", 0.25f, 0.6f, "Sci-Fi"),
        MaterialPreset("Obsidian Steel", "#1E293B", 0.3f, 0.85f, "Sci-Fi"),
        MaterialPreset("Sunset Gold", "#F59E0B", 0.32f, 0.7f, "Accent"),
        MaterialPreset("Coral Brick", "#DC2626", 0.65f, 0.1f, "Accent"),
    )
}

data class TutorialItem(
    val id: String,
    val title: String,
    val duration: String,
    val level: String,
    val summary: String,
    val steps: List<String>,
)

object BuiltInTutorials {
    val items = listOf(
        TutorialItem(
            id = "tut_prompt_to_3d",
            title = "Generate Your First 3D World",
            duration = "2 min",
            level = "Beginner",
            summary = "Describe a game idea in plain English and inspect the generated scene hierarchy, lighting, and scripts.",
            steps = listOf(
                "Tap the glowing Create button in the bottom bar.",
                "Describe your world, camera, player actions, and atmosphere—or tap an example chip.",
                "Pick 3D, genre, camera, visual style, quality, and touch controls.",
                "Tap Generate with Gemini (requires network & Firebase AI Logic) or try Offline Demo Template.",
                "Inspect the created objects in the Editor, drag to orbit the viewport, and press Play to test movement."
            )
        ),
        TutorialItem(
            id = "tut_edit_scene",
            title = "Sculpt Scenes & AI Editing",
            duration = "3 min",
            level = "Beginner",
            summary = "Use the Hierarchy, Inspector, and AI panel together with full Undo/Redo safety.",
            steps = listOf(
                "Tap any object directly in the 3D viewport or select it from the Hierarchy tab.",
                "Open Inspector to tweak Name, Position/Rotation/Scale X/Y/Z, Material Color, or Visibility.",
                "Switch to AI Panel and try: \"Add five trees around the river\" or \"Change the sky to sunset\".",
                "Use the top Undo and Redo arrows anytime you want to revert or reapply a change.",
                "Autosave keeps your edits persisted on device across app restarts."
            )
        ),
        TutorialItem(
            id = "tut_2d_templates",
            title = "Build 2D Playable Templates",
            duration = "2 min",
            level = "Beginner",
            summary = "Launch editable Platformer, Top-Down Adventure, Endless Runner, or Puzzle games.",
            steps = listOf(
                "Open Create and switch to the 2D Templates section.",
                "Choose Skyline Hop (Platformer), Emerald Ruins (Top-Down), Neon Dash (Runner), or Rune Sokoban (Puzzle).",
                "Edit platform positions, player speed, gravity, and colors right in the Inspector.",
                "Tap Play to run real 60fps AABB collision physics with on-screen mobile controls."
            )
        ),
        TutorialItem(
            id = "tut_export_zip",
            title = "Export Source & Playable ZIP",
            duration = "2 min",
            level = "Intermediate",
            summary = "Bundle scenes, scripts, assets, standalone WebGL preview, and Godot export notes via SAF.",
            steps = listOf(
                "Open your project and tap Export in the top bar (or open the Export tab).",
                "Choose Export Project ZIP to save metadata, scene JSON, scripts, imported assets, and a standalone HTML preview.",
                "Choose Export Game Source for Godot 4 (.gd + project.godot) or Web HTML5 starter files.",
                "Read Android Build Info for accurate next steps to compile a standalone APK outside the mobile editor."
            )
        )
    )
}
