package com.example.data.demo

import com.example.data.model.CameraMode
import com.example.data.model.ControlScheme
import com.example.data.model.EnvironmentData
import com.example.data.model.GameGenre
import com.example.data.model.GameProject
import com.example.data.model.GameSettings
import com.example.data.model.GameType
import com.example.data.model.GameplaySystem
import com.example.data.model.MaterialData
import com.example.data.model.ObjectType
import com.example.data.model.PlayerConfig
import com.example.data.model.ProjectOrigin
import com.example.data.model.QualityLevel
import com.example.data.model.SceneData
import com.example.data.model.SceneObject
import com.example.data.model.ScriptFile
import com.example.data.model.ScriptLanguage
import com.example.data.model.TargetPlatform
import com.example.data.model.Vec3
import com.example.data.model.VisualStyle
import java.util.UUID

object ForestAdventureDemoFactory {
    const val DEMO_PROJECT_ID = "demo_forest_adventure"

    fun createForestAdventureDemo(): GameProject {
        val objects = mutableListOf<SceneObject>()

        // Ground & rolling meadow terrain
        objects.add(
            SceneObject(
                id = "ground_main",
                name = "Valley Ground",
                type = ObjectType.GROUND,
                position = Vec3(0f, 0f, 0f),
                scale = Vec3(90f, 1f, 90f),
                material = MaterialData("Meadow Grass", "#4D8C46", roughness = 0.92f, metalness = 0f),
            )
        )

        // Procedural gentle hills & green mountains framing the valley
        val mountains = listOf(
            Triple("North Peak", Vec3(-14f, 0f, -24f), Vec3(18f, 14f, 16f)),
            Triple("Emerald Ridge", Vec3(12f, 0f, -26f), Vec3(22f, 17f, 18f)),
            Triple("West Hill", Vec3(-24f, 0f, -6f), Vec3(15f, 8.5f, 15f)),
            Triple("East Bluff", Vec3(26f, 0f, -10f), Vec3(16f, 10.5f, 16f)),
            Triple("Mossy Mound", Vec3(-16f, 0f, 14f), Vec3(11f, 4.2f, 10f)),
        )
        mountains.forEachIndexed { idx, (name, pos, scale) ->
            objects.add(
                SceneObject(
                    id = "mtn_$idx",
                    name = name,
                    type = if (scale.y >= 10f) ObjectType.MOUNTAIN else ObjectType.HILL,
                    position = pos,
                    scale = scale,
                    material = MaterialData(
                        if (scale.y >= 10f) "Alpine Green" else "Mossy Hill",
                        if (scale.y >= 10f) "#3A7243" else "#4C8F4B",
                        roughness = 0.94f
                    ),
                    heightData = listOf(0.2f, 0.55f, 0.9f, 1.0f, 0.72f, 0.4f),
                    metadataTag = "terrain_range"
                )
            )
        }

        // Winding river & wooden bridge
        objects.add(
            SceneObject(
                id = "river_main",
                name = "Silver River",
                type = ObjectType.WATER,
                position = Vec3(0f, 0.08f, -2f),
                rotation = Vec3(0f, 12f, 0f),
                scale = Vec3(6.2f, 0.25f, 54f),
                material = MaterialData("Crystal River", "#2695C9", roughness = 0.12f, metalness = 0.25f, opacity = 0.84f),
                isCollidable = false,
                metadataTag = "river"
            )
        )
        objects.add(
            SceneObject(
                id = "bridge_oak",
                name = "Oak Footbridge",
                type = ObjectType.BRIDGE,
                position = Vec3(-0.3f, 0.32f, 2.5f),
                rotation = Vec3(0f, 12f, 0f),
                scale = Vec3(7.4f, 0.4f, 3.2f),
                material = MaterialData("Timber Oak", "#8B5E3C", roughness = 0.85f),
            )
        )

        // Dirt road path across bridge to village
        objects.add(
            SceneObject(
                id = "road_main",
                name = "Village Trail",
                type = ObjectType.ROAD,
                position = Vec3(0.2f, 0.04f, 6.5f),
                rotation = Vec3(0f, 8f, 0f),
                scale = Vec3(2.8f, 0.08f, 20f),
                material = MaterialData("Packed Earth", "#B89A72", roughness = 0.96f),
                isCollidable = false
            )
        )

        // Cozy forest village (3 small houses)
        val houses = listOf(
            Triple("Ranger Cottage", Vec3(9.5f, 0f, 3.0f), -18f),
            Triple("Timber Mill House", Vec3(13.5f, 0f, -3.5f), -42f),
            Triple("Meadow Cabin", Vec3(8.0f, 0f, -9.5f), 25f),
        )
        houses.forEachIndexed { idx, (name, pos, rotY) ->
            objects.add(
                SceneObject(
                    id = "house_$idx",
                    name = name,
                    type = ObjectType.HOUSE,
                    position = pos,
                    rotation = Vec3(0f, rotY, 0f),
                    scale = Vec3(3.2f, 2.8f, 2.8f),
                    material = MaterialData("Plaster & Roof", "#E6DCCB", roughness = 0.86f),
                    metadataTag = "village"
                )
            )
        }

        // Dense perimeter forest (18 varied low-poly trees)
        val treeCoords = listOf(
            Vec3(-7.5f, 0f, 5.5f), Vec3(-10.5f, 0f, 1.5f), Vec3(-8.5f, 0f, -4.5f),
            Vec3(-12.5f, 0f, -9.5f), Vec3(-6.2f, 0f, -12.0f), Vec3(-15.2f, 0f, -1.5f),
            Vec3(-11.0f, 0f, 9.5f), Vec3(-6.5f, 0f, 12.2f), Vec3(-14.0f, 0f, 6.2f),
            Vec3(6.8f, 0f, 9.2f), Vec3(11.8f, 0f, 9.8f), Vec3(16.0f, 0f, 5.5f),
            Vec3(17.2f, 0f, -1.2f), Vec3(14.8f, 0f, -10.5f), Vec3(5.2f, 0f, -14.5f),
            Vec3(10.5f, 0f, -15.8f), Vec3(19.5f, 0f, -6.5f), Vec3(-5.8f, 0f, -1.8f),
        )
        treeCoords.forEachIndexed { i, pos ->
            val hScale = 0.85f + ((i * 37) % 50) / 100f
            objects.add(
                SceneObject(
                    id = "tree_$i",
                    name = "Pine Tree ${i + 1}",
                    type = ObjectType.TREE,
                    position = pos,
                    rotation = Vec3(0f, (i * 47f) % 360f, 0f),
                    scale = Vec3(hScale, hScale * 1.15f, hScale),
                    material = MaterialData(
                        if (i % 3 == 0) "Cedar Green" else "Forest Pine",
                        if (i % 3 == 0) "#357A4F" else "#265E42",
                        roughness = 0.88f
                    ),
                    metadataTag = "forest"
                )
            )
        }

        // Scattered boulders & grass patches
        val rocks = listOf(
            Vec3(-4.2f, 0f, 4.2f) to 0.9f,
            Vec3(4.5f, 0f, -1.2f) to 1.15f,
            Vec3(-5.0f, 0f, -7.8f) to 1.35f,
            Vec3(4.8f, 0f, -10.2f) to 0.85f,
            Vec3(11.2f, 0f, 6.2f) to 0.7f,
            Vec3(-9.2f, 0f, 6.8f) to 1.0f,
        )
        rocks.forEachIndexed { i, (pos, s) ->
            objects.add(
                SceneObject(
                    id = "rock_$i",
                    name = "Granite Rock ${i + 1}",
                    type = ObjectType.ROCK,
                    position = pos,
                    rotation = Vec3(0f, i * 63f, 0f),
                    scale = Vec3(s * 1.2f, s * 0.8f, s),
                    material = MaterialData("Granite Rock", "#737D8C", roughness = 0.93f),
                )
            )
        }

        val grassPatches = listOf(
            Vec3(-3.8f, 0f, 7.5f), Vec3(3.6f, 0f, 7.2f), Vec3(5.8f, 0f, 1.8f), Vec3(-4.8f, 0f, -2.5f)
        )
        grassPatches.forEachIndexed { i, pos ->
            objects.add(
                SceneObject(
                    id = "grass_$i",
                    name = "Grass Patch ${i + 1}",
                    type = ObjectType.GRASS,
                    position = pos,
                    scale = Vec3(1.4f, 0.7f, 1.4f),
                    material = MaterialData("Bright Fern", "#62A94C", roughness = 0.9f),
                    isCollidable = false
                )
            )
        }

        // Player spawn, third-person camera, directional sunlight
        objects.add(
            SceneObject(
                id = "player_spawn",
                name = "Adventurer Spawn",
                type = ObjectType.PLAYER_SPAWN,
                position = Vec3(-2.5f, 0.1f, 11.5f),
                rotation = Vec3(0f, 180f, 0f),
                scale = Vec3(1f, 1f, 1f),
                material = MaterialData("Hero Tunic", "#8B5CF6", roughness = 0.55f, metalness = 0.15f),
            )
        )
        objects.add(
            SceneObject(
                id = "camera_main",
                name = "Third-Person Camera",
                type = ObjectType.CAMERA,
                position = Vec3(-2.5f, 4.5f, 19f),
                rotation = Vec3(-18f, 0f, 0f),
                scale = Vec3(1f, 1f, 1f),
                material = MaterialData("Camera Rig", "#38BDF8", roughness = 0.3f, metalness = 0.6f),
            )
        )
        objects.add(
            SceneObject(
                id = "light_sun",
                name = "Sun Directional Light",
                type = ObjectType.LIGHT,
                position = Vec3(18f, 24f, 12f),
                rotation = Vec3(-45f, 35f, 0f),
                scale = Vec3(1f, 1f, 1f),
                material = MaterialData("Warm Sunlight", "#FFF5CC", roughness = 0.1f, emissiveHex = "#FDE68A"),
            )
        )

        val scripts = listOf(
            ScriptFile(
                id = "scr_player_gd",
                fileName = "player_controller.gd",
                language = ScriptLanguage.GDSCRIPT,
                content = """extends CharacterBody3D

@export var move_speed: float = 6.5
@export var sprint_multiplier: float = 1.65
@export var jump_force: float = 8.5
@export var gravity: float = 20.0

var is_sprinting: bool = false

func _physics_process(delta: float) -> void:
\tif not is_on_floor():
\t\tvelocity.y -= gravity * delta

\tif Input.is_action_just_pressed("ui_accept") and is_on_floor():
\t\tvelocity.y = jump_force

\tvar input_dir := Input.get_vector("move_left", "move_right", "move_forward", "move_back")
\tvar direction := (transform.basis * Vector3(input_dir.x, 0, input_dir.y)).normalized()
\tvar speed := move_speed * (sprint_multiplier if is_sprinting else 1.0)

\tif direction:
\t\tvelocity.x = direction.x * speed
\t\tvelocity.z = direction.z * speed
\telse:
\t\tvelocity.x = move_toward(velocity.x, 0, speed)
\t\tvelocity.z = move_toward(velocity.z, 0, speed)

\tmove_and_slide()
"""
            ),
            ScriptFile(
                id = "scr_world_js",
                fileName = "world_manager.js",
                language = ScriptLanguage.JAVASCRIPT,
                content = """// Forest Adventure Demo — Runtime World Manager (Three.js / WebGL compatible)
export const WORLD_CONFIG = {
  title: "Forest Adventure Demo",
  dayNightCycle: false,
  riverFlowSpeed: 0.45,
  fogDensity: 0.011,
  mobileControls: true,
};

export function updateRiverShimmer(riverMesh, elapsedSec) {
  if (!riverMesh) return;
  const wave = Math.sin(elapsedSec * WORLD_CONFIG.riverFlowSpeed * 2.0) * 0.03;
  riverMesh.position.y = 0.08 + wave;
}

export function clampPlayerToValley(pos, limit = 40) {
  pos.x = Math.max(-limit, Math.min(limit, pos.x));
  pos.z = Math.max(-limit, Math.min(limit, pos.z));
  return pos;
}
"""
            ),
            ScriptFile(
                id = "scr_camera_gd",
                fileName = "third_person_camera.gd",
                language = ScriptLanguage.GDSCRIPT,
                content = """extends SpringArm3D

@export var follow_speed: float = 8.0
@export var target_path: NodePath
@export var offset: Vector3 = Vector3(0, 3.6, 0)

var _target: Node3D

func _ready() -> void:
\t_target = get_node_or_null(target_path)
\tspring_length = 7.5

func _process(delta: float) -> void:
\tif _target:
\t\tglobal_position = global_position.lerp(_target.global_position + offset, follow_speed * delta)
"""
            ),
        )

        return GameProject(
            id = DEMO_PROJECT_ID,
            name = "Forest Adventure Demo",
            description = "Playable offline 3D valley featuring green mountains, pine forest, Silver River, oak footbridge, timber village, third-person camera, and mobile touch controls.",
            origin = ProjectOrigin.SAMPLE_DEMO,
            settings = GameSettings(
                gameType = GameType.THREE_D,
                genre = GameGenre.ADVENTURE,
                cameraMode = CameraMode.THIRD_PERSON,
                visualStyle = VisualStyle.LOW_POLY,
                targetPlatform = TargetPlatform.ANDROID,
                quality = QualityLevel.MEDIUM,
                controls = ControlScheme.TOUCH,
                templateId = "forest_demo",
            ),
            scenes = listOf(
                SceneData(
                    id = "scene_valley",
                    name = "Emerald Valley",
                    objects = objects,
                    environment = EnvironmentData(
                        skyTopHex = "#1E6FD9",
                        skyBottomHex = "#BBE6FF",
                        fogHex = "#C4E2F5",
                        fogDensity = 0.011f,
                        ambientColorHex = "#E2EDF7",
                        ambientIntensity = 0.68f,
                        sunColorHex = "#FFF3C7",
                        sunIntensity = 1.3f,
                        sunDirection = Vec3(0.65f, 0.85f, 0.45f),
                        enableShadows = true,
                        showGrid = true,
                        timeOfDay = "Morning",
                    ),
                )
            ),
            player = PlayerConfig(
                moveSpeed = 6.5f,
                sprintMultiplier = 1.65f,
                jumpForce = 8.5f,
                gravity = 20f,
                spawnPosition = Vec3(-2.5f, 0.1f, 11.5f),
                colorHex = "#8B5CF6",
                accentHex = "#38BDF8",
            ),
            gameplaySystems = listOf(
                GameplaySystem("sys_move", "Third-Person Movement", "Smooth joystick locomotion with jump and sprint toggle."),
                GameplaySystem("sys_cam", "Orbit Follow Camera", "Touch-drag look around player with perspective depth."),
                GameplaySystem("sys_env", "Atmospheric Valley", "Procedural hills, animated river shimmer, fog, and shadows."),
            ),
            scripts = scripts,
            originalPrompt = "Offline bundled sample: third-person forest adventure with green mountains, river, footbridge, small village, and mobile controls.",
        )
    }

    fun createBlank3D(name: String = "Untitled 3D Game"): GameProject {
        return GameProject(
            id = "proj_${UUID.randomUUID().toString().take(10)}",
            name = name,
            description = "Blank 3D workspace ready for objects, terrain, lights, and AI edits.",
            origin = ProjectOrigin.USER_CREATED,
            settings = GameSettings(gameType = GameType.THREE_D, genre = GameGenre.CUSTOM, cameraMode = CameraMode.THIRD_PERSON),
            scenes = listOf(
                SceneData(
                    id = "scene_main",
                    name = "Main Scene",
                    objects = listOf(
                        SceneObject("ground_0", "Ground Plane", ObjectType.GROUND, Vec3(0f, 0f, 0f), scale = Vec3(40f, 1f, 40f), material = MaterialData("Slate Grid", "#334155", 0.88f)),
                        SceneObject("light_0", "Key Light", ObjectType.LIGHT, Vec3(8f, 14f, 6f), material = MaterialData("Sun", "#FFF5D6", emissiveHex = "#FDE68A")),
                        SceneObject("player_0", "Player Spawn", ObjectType.PLAYER_SPAWN, Vec3(0f, 0.1f, 4f), material = MaterialData("Player", "#8B5CF6")),
                        SceneObject("cam_0", "Main Camera", ObjectType.CAMERA, Vec3(0f, 4f, 12f), material = MaterialData("Camera", "#38BDF8")),
                    ),
                    environment = EnvironmentData(skyTopHex = "#1E293B", skyBottomHex = "#3B4F78", fogHex = "#273552", fogDensity = 0.01f, timeOfDay = "Studio"),
                )
            ),
            scripts = listOf(
                ScriptFile(
                    fileName = "main.gd",
                    language = ScriptLanguage.GDSCRIPT,
                    content = "extends Node3D\n\nfunc _ready() -> void:\n\tprint(\"GameForge Studio scene ready!\")\n"
                )
            )
        )
    }

    fun create2DTemplate(templateId: String): GameProject {
        val id = "proj_${UUID.randomUUID().toString().take(10)}"
        return when (templateId) {
            "platformer_2d" -> GameProject(
                id = id,
                name = "Skyline Hop (2D)",
                description = "Editable 2D platformer with jumping, platforms, floating coins, and a hazard.",
                origin = ProjectOrigin.TEMPLATE,
                settings = GameSettings(GameType.TWO_D, GameGenre.PLATFORMER, CameraMode.SIDE_VIEW, VisualStyle.STYLIZED, templateId = "platformer_2d"),
                scenes = listOf(
                    SceneData(
                        id = "scene_level1",
                        name = "Level 1 — Rooftops",
                        environment = EnvironmentData(skyTopHex = "#1D1B4B", skyBottomHex = "#3B3782", timeOfDay = "Dusk"),
                        objects = listOf(
                            SceneObject("p_floor", "Start Ground", ObjectType.PLATFORM, Vec3(0f, 0f, 0f), scale = Vec3(14f, 1.2f, 1f), material = MaterialData("Brick", "#334155")),
                            SceneObject("p_1", "Step Platform", ObjectType.PLATFORM, Vec3(6f, 2.2f, 0f), scale = Vec3(4.5f, 0.8f, 1f), material = MaterialData("Purple Steel", "#6366F1")),
                            SceneObject("p_2", "High Ledge", ObjectType.PLATFORM, Vec3(12f, 4.0f, 0f), scale = Vec3(5f, 0.8f, 1f), material = MaterialData("Electric Cyan", "#0EA5E9")),
                            SceneObject("p_3", "Bridge Pad", ObjectType.PLATFORM, Vec3(-6f, 2.0f, 0f), scale = Vec3(4.2f, 0.8f, 1f), material = MaterialData("Purple Steel", "#6366F1")),
                            SceneObject("coin_1", "Gem 1", ObjectType.COIN, Vec3(6f, 3.6f, 0f), scale = Vec3(0.7f, 0.7f, 1f), material = MaterialData("Gold", "#FBBF24"), isCollidable = false),
                            SceneObject("coin_2", "Gem 2", ObjectType.COIN, Vec3(12f, 5.5f, 0f), scale = Vec3(0.7f, 0.7f, 1f), material = MaterialData("Gold", "#FBBF24"), isCollidable = false),
                            SceneObject("coin_3", "Gem 3", ObjectType.COIN, Vec3(-6f, 3.5f, 0f), scale = Vec3(0.7f, 0.7f, 1f), material = MaterialData("Gold", "#FBBF24"), isCollidable = false),
                            SceneObject("enemy_1", "Drone Hazard", ObjectType.ENEMY, Vec3(3.5f, 1.2f, 0f), scale = Vec3(0.9f, 0.9f, 1f), material = MaterialData("Coral", "#EF4444")),
                            SceneObject("txt_1", "Goal Text", ObjectType.TEXT, Vec3(0f, 6.2f, 0f), textContent = "Collect all gems!", material = MaterialData("Label", "#E2E8F0"), isCollidable = false),
                            SceneObject("player_2d", "Runner Spawn", ObjectType.PLAYER_SPAWN, Vec3(-2f, 1.4f, 0f), material = MaterialData("Hero", "#8B5CF6")),
                        )
                    )
                ),
                player = PlayerConfig(moveSpeed = 7.5f, jumpForce = 12.5f, gravity = 26f, spawnPosition = Vec3(-2f, 1.4f, 0f)),
                scripts = listOf(
                    ScriptFile(fileName = "platformer_player.gd", language = ScriptLanguage.GDSCRIPT, content = "extends CharacterBody2D\n\nconst SPEED = 280.0\nconst JUMP_VELOCITY = -460.0\n\nfunc _physics_process(delta):\n\tif not is_on_floor():\n\t\tvelocity += get_gravity() * delta\n\tif Input.is_action_just_pressed(\"ui_accept\") and is_on_floor():\n\t\tvelocity.y = JUMP_VELOCITY\n\tvar dir = Input.get_axis(\"ui_left\", \"ui_right\")\n\tvelocity.x = dir * SPEED\n\tmove_and_slide()\n"),
                    ScriptFile(fileName = "platformer_logic.js", language = ScriptLanguage.JAVASCRIPT, content = "export function onCollectGem(state) {\n  state.score += 10;\n  return state;\n}\n"),
                )
            )

            "topdown_2d" -> GameProject(
                id = id,
                name = "Emerald Ruins (2D)",
                description = "Top-down 2D adventure template with 4-way movement, stone walls, and relics.",
                origin = ProjectOrigin.TEMPLATE,
                settings = GameSettings(GameType.TWO_D, GameGenre.ADVENTURE, CameraMode.TOP_DOWN, VisualStyle.PIXEL_ART, templateId = "topdown_2d"),
                scenes = listOf(
                    SceneData(
                        id = "scene_ruins",
                        name = "Courtyard",
                        environment = EnvironmentData(skyTopHex = "#14532D", skyBottomHex = "#166534", timeOfDay = "Forest"),
                        objects = listOf(
                            SceneObject("wall_n", "North Wall", ObjectType.PLATFORM, Vec3(0f, 6f, 0f), scale = Vec3(18f, 1.2f, 1f), material = MaterialData("Stone", "#64748B")),
                            SceneObject("wall_s", "South Wall", ObjectType.PLATFORM, Vec3(0f, -6f, 0f), scale = Vec3(18f, 1.2f, 1f), material = MaterialData("Stone", "#64748B")),
                            SceneObject("wall_w", "West Pillar", ObjectType.ROCK, Vec3(-5f, 1.5f, 0f), scale = Vec3(2f, 2f, 1f), material = MaterialData("Moss Stone", "#6B7280")),
                            SceneObject("wall_e", "East Pillar", ObjectType.ROCK, Vec3(5f, -1.5f, 0f), scale = Vec3(2f, 2f, 1f), material = MaterialData("Moss Stone", "#6B7280")),
                            SceneObject("relic_1", "Sun Relic", ObjectType.COIN, Vec3(-6f, -3f, 0f), scale = Vec3(0.8f, 0.8f, 1f), material = MaterialData("Gold", "#FBBF24"), isCollidable = false),
                            SceneObject("relic_2", "Sky Relic", ObjectType.COIN, Vec3(6f, 3f, 0f), scale = Vec3(0.8f, 0.8f, 1f), material = MaterialData("Cyan", "#38BDF8"), isCollidable = false),
                            SceneObject("npc_1", "Guard Slime", ObjectType.ENEMY, Vec3(0f, 3f, 0f), scale = Vec3(1f, 1f, 1f), material = MaterialData("Slime", "#F43F5E")),
                            SceneObject("player_td", "Explorer Spawn", ObjectType.PLAYER_SPAWN, Vec3(0f, -2f, 0f), material = MaterialData("Hero", "#8B5CF6")),
                        )
                    )
                ),
                player = PlayerConfig(moveSpeed = 6.8f, jumpForce = 0f, gravity = 0f, spawnPosition = Vec3(0f, -2f, 0f)),
                scripts = listOf(
                    ScriptFile(fileName = "topdown_move.gd", language = ScriptLanguage.GDSCRIPT, content = "extends CharacterBody2D\n\n@export var speed = 220.0\n\nfunc _physics_process(_delta):\n\tvar vec = Input.get_vector(\"ui_left\", \"ui_right\", \"ui_up\", \"ui_down\")\n\tvelocity = vec * speed\n\tmove_and_slide()\n")
                )
            )

            "runner_2d" -> GameProject(
                id = id,
                name = "Neon Dash (2D)",
                description = "Fast-paced endless runner with scrolling hazards, energy orbs, and jump timing.",
                origin = ProjectOrigin.TEMPLATE,
                settings = GameSettings(GameType.TWO_D, GameGenre.RACING, CameraMode.SIDE_VIEW, VisualStyle.CARTOON, templateId = "runner_2d"),
                scenes = listOf(
                    SceneData(
                        id = "scene_track",
                        name = "Synth Track",
                        environment = EnvironmentData(skyTopHex = "#090D24", skyBottomHex = "#312E81", timeOfDay = "Night"),
                        objects = listOf(
                            SceneObject("run_ground", "Neon Floor", ObjectType.PLATFORM, Vec3(0f, 0f, 0f), scale = Vec3(40f, 1.2f, 1f), material = MaterialData("Grid Floor", "#1E293B")),
                            SceneObject("hurdle_1", "Barrier A", ObjectType.ENEMY, Vec3(6f, 1.2f, 0f), scale = Vec3(1f, 1.3f, 1f), material = MaterialData("Laser Red", "#F43F5E")),
                            SceneObject("hurdle_2", "Barrier B", ObjectType.ENEMY, Vec3(13f, 1.2f, 0f), scale = Vec3(1f, 1.5f, 1f), material = MaterialData("Laser Red", "#F43F5E")),
                            SceneObject("orb_1", "Boost Orb 1", ObjectType.COIN, Vec3(6f, 3.3f, 0f), scale = Vec3(0.7f, 0.7f, 1f), material = MaterialData("Cyan", "#38BDF8"), isCollidable = false),
                            SceneObject("orb_2", "Boost Orb 2", ObjectType.COIN, Vec3(13f, 3.6f, 0f), scale = Vec3(0.7f, 0.7f, 1f), material = MaterialData("Cyan", "#38BDF8"), isCollidable = false),
                            SceneObject("player_run", "Sprinter", ObjectType.PLAYER_SPAWN, Vec3(-4f, 1.3f, 0f), material = MaterialData("Sprinter", "#38BDF8")),
                        )
                    )
                ),
                player = PlayerConfig(moveSpeed = 8.5f, jumpForce = 13.5f, gravity = 30f, spawnPosition = Vec3(-4f, 1.3f, 0f)),
                scripts = listOf(
                    ScriptFile(fileName = "runner_loop.js", language = ScriptLanguage.JAVASCRIPT, content = "export let runSpeed = 8.5;\nexport function tickRunner(dt) {\n  runSpeed = Math.min(18, runSpeed + dt * 0.25);\n}\n")
                )
            )

            "puzzle_2d" -> GameProject(
                id = id,
                name = "Rune Sokoban (2D)",
                description = "Block-and-rune puzzle arena designed for touch directional moves.",
                origin = ProjectOrigin.TEMPLATE,
                settings = GameSettings(GameType.TWO_D, GameGenre.PUZZLE, CameraMode.TOP_DOWN, VisualStyle.LOW_POLY, templateId = "puzzle_2d"),
                scenes = listOf(
                    SceneData(
                        id = "scene_puzzle",
                        name = "Chamber 1",
                        environment = EnvironmentData(skyTopHex = "#1E1B4B", skyBottomHex = "#0F172A", timeOfDay = "Mystic"),
                        objects = listOf(
                            SceneObject("pw_1", "North Border", ObjectType.PLATFORM, Vec3(0f, 5f, 0f), scale = Vec3(14f, 1f, 1f), material = MaterialData("Obsidian", "#334155")),
                            SceneObject("pw_2", "South Border", ObjectType.PLATFORM, Vec3(0f, -5f, 0f), scale = Vec3(14f, 1f, 1f), material = MaterialData("Obsidian", "#334155")),
                            SceneObject("box_1", "Rune Crate A", ObjectType.BOX, Vec3(-2f, 0f, 0f), scale = Vec3(1.2f, 1.2f, 1f), material = MaterialData("Amber", "#F59E0B")),
                            SceneObject("box_2", "Rune Crate B", ObjectType.BOX, Vec3(2f, 1f, 0f), scale = Vec3(1.2f, 1.2f, 1f), material = MaterialData("Amber", "#F59E0B")),
                            SceneObject("goal_1", "Altar 1", ObjectType.COIN, Vec3(-4f, 2f, 0f), scale = Vec3(0.9f, 0.9f, 1f), material = MaterialData("Mint", "#34D399"), isCollidable = false),
                            SceneObject("goal_2", "Altar 2", ObjectType.COIN, Vec3(4f, 2f, 0f), scale = Vec3(0.9f, 0.9f, 1f), material = MaterialData("Mint", "#34D399"), isCollidable = false),
                            SceneObject("player_pz", "Solver", ObjectType.PLAYER_SPAWN, Vec3(0f, -2f, 0f), material = MaterialData("Mage", "#A78BFA")),
                        )
                    )
                ),
                player = PlayerConfig(moveSpeed = 5.5f, jumpForce = 0f, gravity = 0f, spawnPosition = Vec3(0f, -2f, 0f)),
                scripts = listOf(
                    ScriptFile(fileName = "puzzle_rules.gd", language = ScriptLanguage.GDSCRIPT, content = "extends Node2D\n\nvar moves: int = 0\nfunc check_win(crates, altars) -> bool:\n\treturn crates.all(func(c): return c in altars)\n")
                )
            )

            else -> createBlank2D()
        }
    }

    fun createBlank2D(name: String = "Untitled 2D Game"): GameProject {
        return GameProject(
            id = "proj_${UUID.randomUUID().toString().take(10)}",
            name = name,
            description = "Blank 2D canvas project ready for sprites, platforms, and scripts.",
            origin = ProjectOrigin.USER_CREATED,
            settings = GameSettings(GameType.TWO_D, GameGenre.CUSTOM, CameraMode.SIDE_VIEW),
            scenes = listOf(
                SceneData(
                    id = "scene_2d",
                    name = "Stage 1",
                    environment = EnvironmentData(skyTopHex = "#0F172A", skyBottomHex = "#1E293B", timeOfDay = "Dark"),
                    objects = listOf(
                        SceneObject("floor_2d", "Ground Platform", ObjectType.PLATFORM, Vec3(0f, 0f, 0f), scale = Vec3(14f, 1f, 1f), material = MaterialData("Slate", "#475569")),
                        SceneObject("player_2d", "Player Spawn", ObjectType.PLAYER_SPAWN, Vec3(0f, 1.5f, 0f), material = MaterialData("Player", "#8B5CF6")),
                    )
                )
            ),
            player = PlayerConfig(moveSpeed = 7f, jumpForce = 12f, gravity = 24f, spawnPosition = Vec3(0f, 1.5f, 0f)),
            scripts = listOf(
                ScriptFile(fileName = "stage.js", language = ScriptLanguage.JAVASCRIPT, content = "// 2D Stage logic\nexport function onStart() {\n  console.log('Stage ready');\n}\n")
            )
        )
    }

    /**
     * Clearly-labelled local procedural demo template generator.
     * NEVER disguised as Gemini AI output.
     */
    fun createLocalDemoFromPrompt(prompt: String, settings: GameSettings): GameProject {
        val lower = prompt.lowercase()
        val is2D = settings.gameType == GameType.TWO_D
        if (is2D) {
            val tmpl = when (settings.genre) {
                GameGenre.ADVENTURE, GameGenre.RPG, GameGenre.SURVIVAL -> "topdown_2d"
                GameGenre.RACING -> "runner_2d"
                GameGenre.PUZZLE -> "puzzle_2d"
                else -> "platformer_2d"
            }
            return create2DTemplate(tmpl).copy(
                name = buildShortName(prompt, settings.genre.label + " 2D"),
                description = "[Offline Demo Template] Generated locally without AI from prompt: \"${prompt.take(120)}\"",
                origin = ProjectOrigin.DEMO_GENERATED,
                settings = settings,
                originalPrompt = prompt,
            )
        }

        val isSunset = lower.contains("sunset") || lower.contains("orange") || lower.contains("evening") || lower.contains("dusk")
        val isNight = lower.contains("night") || lower.contains("cyber") || lower.contains("neon") || lower.contains("space") || lower.contains("sci-fi")
        val isDesert = lower.contains("desert") || lower.contains("sand") || lower.contains("dune")
        val isSnow = lower.contains("snow") || lower.contains("ice") || lower.contains("winter") || lower.contains("tundra")

        val env = when {
            isSunset -> EnvironmentData("#3B1D5E", "#F97316", "#FB923C", 0.013f, "#FDE68A", 0.6f, "#FDBA74", 1.35f, timeOfDay = "Sunset")
            isNight -> EnvironmentData("#050816", "#1E1B4B", "#0F172A", 0.016f, "#6366F1", 0.45f, "#38BDF8", 0.9f, timeOfDay = "Night")
            isDesert -> EnvironmentData("#2563EB", "#FDE68A", "#FCD34D", 0.01f, "#FEF3C7", 0.72f, "#FFF7ED", 1.45f, timeOfDay = "Desert Noon")
            isSnow -> EnvironmentData("#334155", "#E2E8F0", "#CBD5E1", 0.015f, "#F1F5F9", 0.78f, "#E0F2FE", 1.2f, timeOfDay = "Frosty")
            else -> EnvironmentData("#1D4ED8", "#93C5FD", "#BFDBFE", 0.011f, "#E2E8F0", 0.68f, "#FFFBEB", 1.3f, timeOfDay = "Day")
        }

        val groundColor = when {
            isDesert -> "#D9B97E"
            isSnow -> "#DCE7F0"
            isNight -> "#1E293B"
            else -> "#4D8C46"
        }

        val objs = mutableListOf(
            SceneObject("ground_gen", "World Ground", ObjectType.GROUND, Vec3(0f, 0f, 0f), scale = Vec3(80f, 1f, 80f), material = MaterialData("Terrain", groundColor, 0.92f)),
            SceneObject("player_gen", "Player Spawn", ObjectType.PLAYER_SPAWN, Vec3(0f, 0.1f, 10f), material = MaterialData("Player", "#8B5CF6")),
            SceneObject("cam_gen", "Main Camera", ObjectType.CAMERA, Vec3(0f, 4.5f, 18f), material = MaterialData("Camera", "#38BDF8")),
            SceneObject("light_gen", "Directional Sun", ObjectType.LIGHT, Vec3(14f, 22f, 10f), material = MaterialData("Light", env.sunColorHex, emissiveHex = env.sunColorHex)),
        )

        if (lower.contains("river") || lower.contains("water") || lower.contains("lake") || lower.contains("ocean")) {
            objs.add(SceneObject("water_gen", "Waterway", ObjectType.WATER, Vec3(0f, 0.08f, -4f), scale = Vec3(6f, 0.25f, 48f), material = MaterialData("Water", "#0284C7", 0.15f, 0.25f, opacity = 0.85f), isCollidable = false))
            objs.add(SceneObject("bridge_gen", "Crossing Bridge", ObjectType.BRIDGE, Vec3(0f, 0.3f, 2f), scale = Vec3(7f, 0.35f, 3f), material = MaterialData("Wood", "#8B5E3C")))
        }
        if (lower.contains("mountain") || lower.contains("hill") || lower.contains("open") || settings.genre == GameGenre.ADVENTURE) {
            objs.add(SceneObject("mtn_a", "West Peak", ObjectType.MOUNTAIN, Vec3(-16f, 0f, -20f), scale = Vec3(16f, 12f, 14f), material = MaterialData("Peak", if (isDesert) "#C2955A" else if (isSnow) "#94A3B8" else "#3A7243")))
            objs.add(SceneObject("mtn_b", "East Peak", ObjectType.MOUNTAIN, Vec3(16f, 0f, -22f), scale = Vec3(18f, 14f, 15f), material = MaterialData("Peak", if (isDesert) "#B4834E" else if (isSnow) "#CBD5E1" else "#2F6638")))
        }
        if (lower.contains("village") || lower.contains("house") || lower.contains("city") || lower.contains("town") || lower.contains("building")) {
            val type = if (isNight || lower.contains("city")) ObjectType.BUILDING else ObjectType.HOUSE
            listOf(Vec3(-9f, 0f, 1f), Vec3(9f, 0f, 0f), Vec3(11f, 0f, -7f)).forEachIndexed { idx, p ->
                objs.add(SceneObject("bldg_$idx", if (type == ObjectType.BUILDING) "Tower ${idx + 1}" else "House ${idx + 1}", type, p, scale = Vec3(3.2f, if (type == ObjectType.BUILDING) 7f + idx * 2f else 2.8f, 3f), material = MaterialData("Structure", if (isNight) "#334155" else "#E6DCCB")))
            }
        }
        if (!isDesert || lower.contains("tree") || lower.contains("forest")) {
            listOf(Vec3(-7f, 0f, 8f), Vec3(-12f, 0f, -6f), Vec3(7f, 0f, 7f), Vec3(13f, 0f, -12f), Vec3(-6f, 0f, -13f)).forEachIndexed { i, p ->
                objs.add(SceneObject("tree_g$i", "Tree ${i + 1}", ObjectType.TREE, p, scale = Vec3(1f, 1.15f, 1f), material = MaterialData("Foliage", if (isSnow) "#475569" else "#265E42")))
            }
        }
        if (settings.genre == GameGenre.RACING || lower.contains("road") || lower.contains("track")) {
            objs.add(SceneObject("road_g", "Main Track", ObjectType.ROAD, Vec3(0f, 0.05f, 0f), scale = Vec3(7f, 0.08f, 52f), material = MaterialData("Asphalt", "#334155"), isCollidable = false))
        }

        return GameProject(
            id = "proj_${UUID.randomUUID().toString().take(10)}",
            name = buildShortName(prompt, "${settings.genre.label} World"),
            description = "[Offline Demo Template] Procedural fallback built locally without Gemini AI.",
            origin = ProjectOrigin.DEMO_GENERATED,
            settings = settings,
            scenes = listOf(SceneData("scene_demo", "Generated Valley", objs, env)),
            player = PlayerConfig(spawnPosition = Vec3(0f, 0.1f, 10f)),
            gameplaySystems = listOf(
                GameplaySystem("sys_demo", "Procedural Demo Scene", "Local offline fallback — connect Gemini via Firebase AI Logic for custom AI worlds.")
            ),
            scripts = listOf(
                ScriptFile(fileName = "controller.gd", language = ScriptLanguage.GDSCRIPT, content = "extends CharacterBody3D\n@export var speed = 6.5\n# Generated via GameForge Offline Demo Template\n"),
                ScriptFile(fileName = "scene.js", language = ScriptLanguage.JAVASCRIPT, content = "// Offline Demo Template scene script\nexport const gameTitle = \"${buildShortName(prompt, "Demo Game")}\";\n"),
            ),
            originalPrompt = prompt,
        )
    }

    private fun buildShortName(prompt: String, fallback: String): String {
        val cleaned = prompt
            .replace(Regex("^(create|build|make|generate)\\s+(a|an|the)?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleaned.isEmpty()) return fallback
        return cleaned.split(Regex("\\s+")).take(4).joinToString(" ")
            .replaceFirstChar { it.uppercase() }
            .take(36)
    }
}
