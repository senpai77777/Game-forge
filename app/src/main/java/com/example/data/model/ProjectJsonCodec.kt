package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ValidationResult(
    val isValid: Boolean,
    val project: GameProject? = null,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
)

object ProjectJsonCodec {
    private val HEX_COLOR_REGEX = Regex("^#?[0-9A-Fa-f]{6}$")
    const val MAX_OBJECTS_PER_SCENE = 180
    const val MAX_SCENES = 8
    const val MAX_SCRIPTS = 32
    const val MAX_HEIGHT_SAMPLES = 256

    fun normalizeHex(input: String?, fallback: String): String {
        val trimmed = input?.trim().orEmpty()
        return if (HEX_COLOR_REGEX.matches(trimmed)) {
            if (trimmed.startsWith("#")) trimmed.uppercase() else "#${trimmed.uppercase()}"
        } else {
            fallback
        }
    }

    fun toJson(project: GameProject, pretty: Boolean = false): String {
        val root = JSONObject()
        root.put("schemaVersion", project.schemaVersion)
        root.put("id", project.id)
        root.put("name", project.name)
        root.put("description", project.description)
        root.put("origin", project.origin.name)
        root.put("activeSceneIndex", project.activeSceneIndex)
        root.put("createdAt", project.createdAt)
        root.put("updatedAt", project.updatedAt)
        root.put("originalPrompt", project.originalPrompt)

        root.put("settings", JSONObject().apply {
            put("gameType", project.settings.gameType.name)
            put("genre", project.settings.genre.name)
            put("cameraMode", project.settings.cameraMode.name)
            put("visualStyle", project.settings.visualStyle.name)
            put("targetPlatform", project.settings.targetPlatform.name)
            put("quality", project.settings.quality.name)
            put("controls", project.settings.controls.name)
            put("templateId", project.settings.templateId)
        })

        root.put("player", JSONObject().apply {
            put("moveSpeed", project.player.moveSpeed.toDouble())
            put("sprintMultiplier", project.player.sprintMultiplier.toDouble())
            put("jumpForce", project.player.jumpForce.toDouble())
            put("gravity", project.player.gravity.toDouble())
            put("height", project.player.height.toDouble())
            put("colorHex", project.player.colorHex)
            put("accentHex", project.player.accentHex)
            put("spawnPosition", vecToJson(project.player.spawnPosition))
        })

        root.put("scenes", JSONArray().apply {
            project.scenes.forEach { scene ->
                put(sceneToJson(scene))
            }
        })

        root.put("inputMappings", JSONArray().apply {
            project.inputMappings.forEach { mapping ->
                put(JSONObject().apply {
                    put("action", mapping.action)
                    put("touchControl", mapping.touchControl)
                    put("keyboardKey", mapping.keyboardKey)
                    put("gamepadButton", mapping.gamepadButton)
                })
            }
        })

        root.put("gameplaySystems", JSONArray().apply {
            project.gameplaySystems.forEach { sys ->
                put(JSONObject().apply {
                    put("id", sys.id)
                    put("name", sys.name)
                    put("description", sys.description)
                    put("enabled", sys.enabled)
                })
            }
        })

        root.put("scripts", JSONArray().apply {
            project.scripts.forEach { script ->
                put(JSONObject().apply {
                    put("id", script.id)
                    put("fileName", script.fileName)
                    put("language", script.language.name)
                    put("content", script.content)
                })
            }
        })

        root.put("assetRefIds", JSONArray().apply {
            project.assetRefIds.forEach { put(it) }
        })

        return if (pretty) root.toString(2) else root.toString()
    }

    fun sceneToJson(scene: SceneData): JSONObject = JSONObject().apply {
        put("id", scene.id)
        put("name", scene.name)
        put("environment", JSONObject().apply {
            put("skyTopHex", scene.environment.skyTopHex)
            put("skyBottomHex", scene.environment.skyBottomHex)
            put("fogHex", scene.environment.fogHex)
            put("fogDensity", scene.environment.fogDensity.toDouble())
            put("ambientColorHex", scene.environment.ambientColorHex)
            put("ambientIntensity", scene.environment.ambientIntensity.toDouble())
            put("sunColorHex", scene.environment.sunColorHex)
            put("sunIntensity", scene.environment.sunIntensity.toDouble())
            put("sunDirection", vecToJson(scene.environment.sunDirection))
            put("enableShadows", scene.environment.enableShadows)
            put("showGrid", scene.environment.showGrid)
            put("timeOfDay", scene.environment.timeOfDay)
        })
        put("objects", JSONArray().apply {
            scene.objects.forEach { obj ->
                put(objectToJson(obj))
            }
        })
    }

    fun objectToJson(obj: SceneObject): JSONObject = JSONObject().apply {
        put("id", obj.id)
        put("name", obj.name)
        put("type", obj.type.name)
        put("position", vecToJson(obj.position))
        put("rotation", vecToJson(obj.rotation))
        put("scale", vecToJson(obj.scale))
        put("visible", obj.visible)
        put("isCollidable", obj.isCollidable)
        if (!obj.assetRefId.isNullOrBlank()) put("assetRefId", obj.assetRefId)
        if (obj.textContent.isNotEmpty()) put("textContent", obj.textContent)
        if (obj.metadataTag.isNotEmpty()) put("metadataTag", obj.metadataTag)
        if (obj.heightData.isNotEmpty()) {
            put("heightData", JSONArray().apply {
                obj.heightData.take(MAX_HEIGHT_SAMPLES).forEach { put(it.toDouble()) }
            })
        }
        put("material", JSONObject().apply {
            put("name", obj.material.name)
            put("colorHex", obj.material.colorHex)
            put("roughness", obj.material.roughness.toDouble())
            put("metalness", obj.material.metalness.toDouble())
            put("emissiveHex", obj.material.emissiveHex)
            put("opacity", obj.material.opacity.toDouble())
        })
    }

    private fun vecToJson(v: Vec3): JSONObject = JSONObject().apply {
        put("x", round3(v.x))
        put("y", round3(v.y))
        put("z", round3(v.z))
    }

    private fun round3(v: Float): Double = kotlin.math.round(v * 1000.0) / 1000.0

    fun fromJson(rawJson: String): GameProject? = parseAndValidate(rawJson).project

    fun parseAndValidate(
        rawJson: String,
        overrideOrigin: ProjectOrigin? = null,
        originalPrompt: String? = null,
        fallbackSettings: GameSettings? = null,
    ): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (rawJson.isBlank()) {
            return ValidationResult(false, null, listOf("Project JSON is empty."))
        }

        val root = try {
            JSONObject(rawJson.trim())
        } catch (e: Exception) {
            return ValidationResult(false, null, listOf("Invalid JSON syntax: ${e.message}"))
        }

        val name = root.optString("name", "").trim()
        if (name.isEmpty()) {
            errors.add("Missing required field: 'name'.")
        }
        val safeName = if (name.isEmpty()) "Untitled Game" else name.take(64)
        val description = root.optString("description", "").trim().take(400)
        val id = root.optString("id", "").trim().ifEmpty { "proj_${UUID.randomUUID().toString().take(10)}" }
        val origin = overrideOrigin ?: ProjectOrigin.parse(root.optString("origin", ProjectOrigin.USER_CREATED.name))

        val settingsJson = root.optJSONObject("settings")
        val settings = if (settingsJson != null) {
            GameSettings(
                gameType = GameType.parse(settingsJson.optString("gameType", fallbackSettings?.gameType?.name)),
                genre = GameGenre.parse(settingsJson.optString("genre", fallbackSettings?.genre?.name)),
                cameraMode = CameraMode.parse(settingsJson.optString("cameraMode", fallbackSettings?.cameraMode?.name)),
                visualStyle = VisualStyle.parse(settingsJson.optString("visualStyle", fallbackSettings?.visualStyle?.name)),
                targetPlatform = TargetPlatform.parse(settingsJson.optString("targetPlatform", fallbackSettings?.targetPlatform?.name)),
                quality = QualityLevel.parse(settingsJson.optString("quality", fallbackSettings?.quality?.name)),
                controls = ControlScheme.parse(settingsJson.optString("controls", fallbackSettings?.controls?.name)),
                templateId = settingsJson.optString("templateId", fallbackSettings?.templateId ?: "custom"),
            )
        } else {
            fallbackSettings ?: GameSettings()
        }

        val playerJson = root.optJSONObject("player")
        val player = if (playerJson != null) {
            PlayerConfig(
                moveSpeed = safeFloat(playerJson, "moveSpeed", 6.5f, 0.5f, 30f),
                sprintMultiplier = safeFloat(playerJson, "sprintMultiplier", 1.65f, 1.0f, 3.5f),
                jumpForce = safeFloat(playerJson, "jumpForce", 8.5f, 1.0f, 25f),
                gravity = safeFloat(playerJson, "gravity", 20f, 1f, 60f),
                height = safeFloat(playerJson, "height", 1.75f, 0.5f, 4f),
                colorHex = normalizeHex(playerJson.optString("colorHex"), "#8B5CF6"),
                accentHex = normalizeHex(playerJson.optString("accentHex"), "#38BDF8"),
                spawnPosition = parseVec(playerJson.optJSONObject("spawnPosition"), Vec3(0f, 0.5f, 8f)),
            )
        } else {
            PlayerConfig()
        }

        val scenesArray = root.optJSONArray("scenes")
        val scenes = mutableListOf<SceneData>()
        if (scenesArray == null || scenesArray.length() == 0) {
            errors.add("Project must contain at least one scene in 'scenes'.")
        } else {
            val sceneCount = scenesArray.length().coerceAtMost(MAX_SCENES)
            if (scenesArray.length() > MAX_SCENES) {
                warnings.add("Scene count capped at $MAX_SCENES for mobile performance.")
            }
            for (i in 0 until sceneCount) {
                val sObj = scenesArray.optJSONObject(i) ?: continue
                scenes.add(parseScene(sObj, i, warnings))
            }
        }

        if (scenes.isEmpty()) {
            errors.add("No valid scene objects could be parsed.")
        }

        if (errors.isNotEmpty()) {
            return ValidationResult(false, null, errors, warnings)
        }

        val scripts = mutableListOf<ScriptFile>()
        val scriptsArr = root.optJSONArray("scripts")
        if (scriptsArr != null) {
            for (i in 0 until scriptsArr.length().coerceAtMost(MAX_SCRIPTS)) {
                val sc = scriptsArr.optJSONObject(i) ?: continue
                val fileName = sc.optString("fileName", "script_$i.gd").trim().ifEmpty { "script_$i.gd" }
                val lang = ScriptLanguage.parse(sc.optString("language", fileName.substringAfterLast(".", "gd")))
                val content = sc.optString("content", "")
                if (content.length > 60_000) {
                    warnings.add("Script $fileName was truncated to 60KB for memory safety.")
                }
                scripts.add(
                    ScriptFile(
                        id = sc.optString("id", "").ifEmpty { "scr_${UUID.randomUUID().toString().take(8)}" },
                        fileName = fileName.take(80),
                        language = lang,
                        content = content.take(60_000),
                    )
                )
            }
        }

        val systems = mutableListOf<GameplaySystem>()
        val sysArr = root.optJSONArray("gameplaySystems")
        if (sysArr != null) {
            for (i in 0 until sysArr.length().coerceAtMost(24)) {
                val sy = sysArr.optJSONObject(i) ?: continue
                val sName = sy.optString("name", "").trim()
                if (sName.isNotEmpty()) {
                    systems.add(
                        GameplaySystem(
                            id = sy.optString("id", "sys_$i"),
                            name = sName.take(64),
                            description = sy.optString("description", "").take(220),
                            enabled = sy.optBoolean("enabled", true),
                        )
                    )
                }
            }
        }

        val mappings = mutableListOf<InputMapping>()
        val mapArr = root.optJSONArray("inputMappings")
        if (mapArr != null && mapArr.length() > 0) {
            for (i in 0 until mapArr.length().coerceAtMost(20)) {
                val m = mapArr.optJSONObject(i) ?: continue
                mappings.add(
                    InputMapping(
                        action = m.optString("action", "Action"),
                        touchControl = m.optString("touchControl", "Button"),
                        keyboardKey = m.optString("keyboardKey", ""),
                        gamepadButton = m.optString("gamepadButton", ""),
                    )
                )
            }
        }

        val assetIds = mutableListOf<String>()
        val assetArr = root.optJSONArray("assetRefIds")
        if (assetArr != null) {
            for (i in 0 until assetArr.length()) {
                val aId = assetArr.optString(i, "").trim()
                if (aId.isNotEmpty()) assetIds.add(aId)
            }
        }

        val project = GameProject(
            id = id,
            schemaVersion = root.optInt("schemaVersion", 1),
            name = safeName,
            description = description,
            origin = origin,
            settings = settings,
            scenes = scenes,
            activeSceneIndex = root.optInt("activeSceneIndex", 0).coerceIn(0, scenes.lastIndex),
            player = player,
            inputMappings = mappings.ifEmpty { defaultInputMappings() },
            gameplaySystems = systems,
            scripts = scripts,
            assetRefIds = assetIds,
            createdAt = root.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = root.optLong("updatedAt", System.currentTimeMillis()),
            originalPrompt = originalPrompt ?: root.optString("originalPrompt", ""),
        )

        return ValidationResult(true, project, emptyList(), warnings)
    }

    private fun parseScene(sObj: JSONObject, index: Int, warnings: MutableList<String>): SceneData {
        val envJson = sObj.optJSONObject("environment")
        val env = if (envJson != null) {
            EnvironmentData(
                skyTopHex = normalizeHex(envJson.optString("skyTopHex"), "#2563EB"),
                skyBottomHex = normalizeHex(envJson.optString("skyBottomHex"), "#BAE6FD"),
                fogHex = normalizeHex(envJson.optString("fogHex"), "#CBD5E1"),
                fogDensity = safeFloat(envJson, "fogDensity", 0.012f, 0f, 0.1f),
                ambientColorHex = normalizeHex(envJson.optString("ambientColorHex"), "#D8E4F0"),
                ambientIntensity = safeFloat(envJson, "ambientIntensity", 0.65f, 0.1f, 2f),
                sunColorHex = normalizeHex(envJson.optString("sunColorHex"), "#FFF5E0"),
                sunIntensity = safeFloat(envJson, "sunIntensity", 1.25f, 0.1f, 3f),
                sunDirection = parseVec(envJson.optJSONObject("sunDirection"), Vec3(0.6f, 0.9f, 0.4f)),
                enableShadows = envJson.optBoolean("enableShadows", true),
                showGrid = envJson.optBoolean("showGrid", true),
                timeOfDay = envJson.optString("timeOfDay", "Day").take(32),
            )
        } else {
            EnvironmentData()
        }

        val objsArr = sObj.optJSONArray("objects")
        val objs = mutableListOf<SceneObject>()
        if (objsArr != null) {
            val limit = objsArr.length().coerceAtMost(MAX_OBJECTS_PER_SCENE)
            if (objsArr.length() > MAX_OBJECTS_PER_SCENE) {
                warnings.add("Scene '${sObj.optString("name", "Scene $index")}' capped at $MAX_OBJECTS_PER_SCENE objects.")
            }
            for (i in 0 until limit) {
                val o = objsArr.optJSONObject(i) ?: continue
                objs.add(parseObject(o, i))
            }
        }

        return SceneData(
            id = sObj.optString("id", "").ifEmpty { "scene_$index" },
            name = sObj.optString("name", "Scene ${index + 1}").take(64),
            objects = objs,
            environment = env,
        )
    }

    fun parseObject(o: JSONObject, fallbackIdx: Int = 0): SceneObject {
        val matJson = o.optJSONObject("material")
        val mat = if (matJson != null) {
            MaterialData(
                name = matJson.optString("name", "Material").take(48),
                colorHex = normalizeHex(matJson.optString("colorHex"), "#64748B"),
                roughness = safeFloat(matJson, "roughness", 0.7f, 0f, 1f),
                metalness = safeFloat(matJson, "metalness", 0.1f, 0f, 1f),
                emissiveHex = normalizeHex(matJson.optString("emissiveHex"), "#000000"),
                opacity = safeFloat(matJson, "opacity", 1f, 0.05f, 1f),
            )
        } else {
            MaterialData(colorHex = normalizeHex(o.optString("colorHex"), "#64748B"))
        }

        val hd = mutableListOf<Float>()
        val hdArr = o.optJSONArray("heightData")
        if (hdArr != null) {
            for (i in 0 until hdArr.length().coerceAtMost(MAX_HEIGHT_SAMPLES)) {
                val v = hdArr.optDouble(i, 0.0).toFloat()
                hd.add(if (v.isFinite()) v.coerceIn(-20f, 40f) else 0f)
            }
        }

        val scale = parseVec(o.optJSONObject("scale"), Vec3(1f, 1f, 1f)).let {
            Vec3(
                it.x.coerceIn(0.05f, 200f),
                it.y.coerceIn(0.05f, 200f),
                it.z.coerceIn(0.05f, 200f),
            )
        }

        return SceneObject(
            id = o.optString("id", "").trim().ifEmpty { "obj_${UUID.randomUUID().toString().take(8)}" },
            name = o.optString("name", "Object_$fallbackIdx").trim().ifEmpty { "Object_$fallbackIdx" }.take(64),
            type = ObjectType.parse(o.optString("type", "BOX")),
            position = parseVec(o.optJSONObject("position"), Vec3()).clamped(400f),
            rotation = parseVec(o.optJSONObject("rotation"), Vec3()).clamped(360f),
            scale = scale,
            material = mat,
            visible = o.optBoolean("visible", true),
            isCollidable = o.optBoolean("isCollidable", true),
            assetRefId = o.optString("assetRefId", "").ifBlank { null },
            textContent = o.optString("textContent", "").take(160),
            heightData = hd,
            metadataTag = o.optString("metadataTag", "").take(48),
        )
    }

    private fun parseVec(obj: JSONObject?, fallback: Vec3): Vec3 {
        if (obj == null) return fallback
        return Vec3(
            x = safeFloat(obj, "x", fallback.x, -500f, 500f),
            y = safeFloat(obj, "y", fallback.y, -500f, 500f),
            z = safeFloat(obj, "z", fallback.z, -500f, 500f),
        )
    }

    private fun safeFloat(obj: JSONObject, key: String, fallback: Float, min: Float, max: Float): Float {
        val d = obj.optDouble(key, fallback.toDouble())
        val f = d.toFloat()
        return if (f.isFinite()) f.coerceIn(min, max) else fallback
    }
}
