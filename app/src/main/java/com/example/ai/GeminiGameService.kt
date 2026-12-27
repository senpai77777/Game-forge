package com.example.ai

import android.util.Log
import com.example.data.model.CameraMode
import com.example.data.model.EnvironmentData
import com.example.data.model.GameProject
import com.example.data.model.GameSettings
import com.example.data.model.MaterialData
import com.example.data.model.ObjectType
import com.example.data.model.ProjectJsonCodec
import com.example.data.model.ProjectOrigin
import com.example.data.model.SceneObject
import com.example.data.model.ScriptFile
import com.example.data.model.ScriptLanguage
import com.example.data.model.Vec3
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiGameService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

enum class AiAssistantMode(val label: String, val hint: String) {
    EDIT_SCENE("Edit Scene", "e.g. Add five trees around the river"),
    GENERATE_SCRIPT("Script", "e.g. Write a sprint stamina controller in GDScript"),
    EXPLAIN_BUG("Debug", "Paste code or describe a bug to diagnose"),
    ASSET_IDEAS("Assets", "Suggest materials, props, audio & textures"),
    DESIGN_IDEAS("Design", "Brainstorm mechanics, goals, progression & polish"),
}

sealed interface AiResult<out T> {
    data class Success<T>(val data: T, val note: String = "") : AiResult<T>
    data class Failure(val message: String, val isRepairAttempted: Boolean = false) : AiResult<Nothing>
}

data class SceneEditPatchResult(
    val updatedProject: GameProject,
    val summary: String,
    val replyText: String,
    val isDemoMode: Boolean = false,
)

class GeminiGameService {

    private val vecSchema = Schema.obj(
        properties = mapOf(
            "x" to Schema.double(),
            "y" to Schema.double(),
            "z" to Schema.double(),
        )
    )

    private val materialSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(),
            "colorHex" to Schema.string(description = "Hex color like #4D8C46"),
            "roughness" to Schema.double(),
            "metalness" to Schema.double(),
            "opacity" to Schema.double(),
        ),
        optionalProperties = listOf("roughness", "metalness", "opacity")
    )

    private val sceneObjectSchema = Schema.obj(
        properties = mapOf(
            "id" to Schema.string(),
            "name" to Schema.string(),
            "type" to Schema.enumeration(ObjectType.entries.map { it.name }),
            "position" to vecSchema,
            "rotation" to vecSchema,
            "scale" to vecSchema,
            "material" to materialSchema,
            "visible" to Schema.boolean(),
            "textContent" to Schema.string(),
        ),
        optionalProperties = listOf("rotation", "visible", "textContent")
    )

    private val projectSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(),
            "description" to Schema.string(),
            "player" to Schema.obj(
                properties = mapOf(
                    "moveSpeed" to Schema.double(),
                    "jumpForce" to Schema.double(),
                    "gravity" to Schema.double(),
                    "colorHex" to Schema.string(),
                    "spawnPosition" to vecSchema,
                )
            ),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(),
                        "name" to Schema.string(),
                        "environment" to Schema.obj(
                            properties = mapOf(
                                "skyTopHex" to Schema.string(),
                                "skyBottomHex" to Schema.string(),
                                "fogHex" to Schema.string(),
                                "fogDensity" to Schema.double(),
                                "ambientIntensity" to Schema.double(),
                                "sunColorHex" to Schema.string(),
                                "sunIntensity" to Schema.double(),
                                "timeOfDay" to Schema.string(),
                            )
                        ),
                        "objects" to Schema.array(items = sceneObjectSchema),
                    )
                )
            ),
            "scripts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "fileName" to Schema.string(),
                        "language" to Schema.enumeration(listOf("GDSCRIPT", "JAVASCRIPT")),
                        "content" to Schema.string(),
                    )
                )
            ),
            "gameplaySystems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(),
                        "name" to Schema.string(),
                        "description" to Schema.string(),
                    )
                )
            ),
        ),
        optionalProperties = listOf("scripts", "gameplaySystems")
    )

    private val scenePatchSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Brief explanation of changes applied"),
            "summary" to Schema.string(description = "Short 1-line summary of scene edits"),
            "setSkyTopHex" to Schema.string(),
            "setSkyBottomHex" to Schema.string(),
            "setFogHex" to Schema.string(),
            "setTimeOfDay" to Schema.string(),
            "setSunIntensity" to Schema.double(),
            "setCameraMode" to Schema.enumeration(CameraMode.entries.map { it.name }),
            "playerSpeedMultiplier" to Schema.double(),
            "scaleTypeTarget" to Schema.string(description = "ObjectType name like MOUNTAIN or TREE to scale"),
            "scaleTypeYFactor" to Schema.double(),
            "removeIds" to Schema.array(items = Schema.string()),
            "addObjects" to Schema.array(items = sceneObjectSchema),
            "addScript" to Schema.obj(
                properties = mapOf(
                    "fileName" to Schema.string(),
                    "language" to Schema.enumeration(listOf("GDSCRIPT", "JAVASCRIPT")),
                    "content" to Schema.string(),
                )
            ),
        ),
        optionalProperties = listOf(
            "setSkyTopHex", "setSkyBottomHex", "setFogHex", "setTimeOfDay", "setSunIntensity",
            "setCameraMode", "playerSpeedMultiplier", "scaleTypeTarget", "scaleTypeYFactor",
            "removeIds", "addObjects", "addScript"
        )
    )

    private fun buildJsonConfig(schema: Schema, maxTokens: Int, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryProjectModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildJsonConfig(projectSchema, 8192, ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are GameForge Studio's world & game generator. Return strictly valid JSON matching the schema. " +
                        "Build compact, mobile-friendly playable scenes with 12-30 well-positioned objects (ground/platform, terrain/hills, " +
                        "trees/rocks/houses/roads/water, player spawn, camera, light) plus concise GDScript and JavaScript scripts. " +
                        "Keep coordinates cleanly grounded (Y=0 for ground, Y=0.1 for player spawn in 3D). " +
                        "Use realistic, cohesive hex color palettes."
                )
            }
        )
    }

    private val fallbackProjectModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildJsonConfig(projectSchema, 8192, ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are GameForge Studio's world & game generator. Return strictly valid JSON matching the schema. " +
                        "Build compact mobile-friendly playable scenes with 10-22 objects plus concise GDScript/JavaScript scripts."
                )
            }
        )
    }

    private val primaryPatchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildJsonConfig(scenePatchSchema, 4096, ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are GameForge Studio's scene editor AI. Translate the user's editing request into structured JSON patches " +
                        "that modify the current game scene directly. Be concise and grounded in existing object coordinates."
                )
            }
        )
    }

    private val fallbackPatchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildJsonConfig(scenePatchSchema, 4096, ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text("You are GameForge Studio's scene editor AI. Translate the request into valid JSON scene patches.")
            }
        )
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content {
                text("You are GameForge Studio's game development mentor and engineer. Be practical, accurate, and concise.")
            }
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content {
                text("You are GameForge Studio's game development mentor and engineer. Be practical, accurate, and concise.")
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateProject(
        prompt: String,
        settings: GameSettings,
        onStatus: (String) -> Unit,
    ): AiResult<GameProject> {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.length < 6) {
            return AiResult.Failure("Please describe your game in at least a few words.")
        }

        val requestPrompt = buildString {
            appendLine("Create a playable ${settings.gameType.label} ${settings.genre.label} game project.")
            appendLine("Camera: ${settings.cameraMode.label}")
            appendLine("Visual Style: ${settings.visualStyle.label}")
            appendLine("Target: ${settings.targetPlatform.label} | Quality: ${settings.quality.label} | Controls: ${settings.controls.label}")
            appendLine("User Description: $cleanPrompt")
            if (settings.gameType.name == "TWO_D") {
                appendLine("Use PLATFORM, COIN, ENEMY, TEXT, SPRITE, and PLAYER_SPAWN objects with Z=0 and Y>=0.")
            } else {
                appendLine("Include a GROUND plane, terrain/mountains/hills, props matching the description, PLAYER_SPAWN, CAMERA, and LIGHT.")
            }
        }

        onStatus("Sending request to Gemini ($PRIMARY_MODEL)...")
        val firstRaw = try {
            runWithFallback(primaryProjectModel, fallbackProjectModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(requestPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onStatus("Streaming project schema (${sb.length} chars)...")
                    }
                }
                sb.toString()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Project generation timed out", e)
            return AiResult.Failure("AI request timed out. Check your connection or try Offline Demo Template.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            return AiResult.Failure(humanizeAiError(e))
        }

        onStatus("Validating generated project JSON...")
        val firstValidation = ProjectJsonCodec.parseAndValidate(
            rawJson = firstRaw,
            overrideOrigin = ProjectOrigin.AI_GENERATED,
            originalPrompt = cleanPrompt,
            fallbackSettings = settings,
        )
        if (firstValidation.isValid && firstValidation.project != null) {
            val warningText = if (firstValidation.warnings.isNotEmpty()) {
                " (${firstValidation.warnings.joinToString("; ")})"
            } else ""
            return AiResult.Success(firstValidation.project, "Generated via Gemini AI$warningText")
        }

        // Exactly ONE repair request on invalid JSON
        onStatus("Schema invalid — running 1 automatic JSON repair pass...")
        val repairPrompt = "Repair this invalid JSON so it strictly matches the required GameProject schema.\n" +
            "Errors: ${firstValidation.errors.joinToString("; ")}\n" +
            "Invalid output:\n${firstRaw.take(6000)}"
        val repairedRaw = try {
            runWithFallback(primaryProjectModel, fallbackProjectModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(repairPrompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Repair request failed", e)
            return AiResult.Failure("JSON validation failed (${firstValidation.errors.joinToString("; ")}) and repair failed: ${humanizeAiError(e)}", true)
        }

        val secondValidation = ProjectJsonCodec.parseAndValidate(
            rawJson = repairedRaw,
            overrideOrigin = ProjectOrigin.AI_GENERATED,
            originalPrompt = cleanPrompt,
            fallbackSettings = settings,
        )
        return if (secondValidation.isValid && secondValidation.project != null) {
            AiResult.Success(secondValidation.project, "Generated via Gemini AI (auto-repaired)")
        } else {
            AiResult.Failure(
                "Gemini returned invalid project data even after repair: ${secondValidation.errors.joinToString("; ")}. Your prompt has been preserved.",
                isRepairAttempted = true
            )
        }
    }

    suspend fun applySceneEdit(
        project: GameProject,
        command: String,
    ): AiResult<SceneEditPatchResult> {
        val scene = project.activeScene
        val objectSummary = scene.objects.take(36).joinToString("\n") {
            "- id=${it.id}, name='${it.name}', type=${it.type.name}, pos=(${it.position.x},${it.position.y},${it.position.z}), scale=(${it.scale.x},${it.scale.y},${it.scale.z})"
        }
        val prompt = buildString {
            appendLine("Project: ${project.name} (${project.settings.gameType.label}, ${project.settings.genre.label})")
            appendLine("Sky: ${scene.environment.skyTopHex} -> ${scene.environment.skyBottomHex}, Time: ${scene.environment.timeOfDay}")
            appendLine("Player speed: ${project.player.moveSpeed}")
            appendLine("Current objects:\n$objectSummary")
            appendLine("User command: $command")
            appendLine("Return ONLY a structured patch JSON.")
        }

        val raw = try {
            runWithFallback(primaryPatchModel, fallbackPatchModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
        } catch (e: TimeoutCancellationException) {
            return AiResult.Failure("AI edit request timed out. Try again or use Offline Command Mode.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI scene edit failed", e)
            return AiResult.Failure(humanizeAiError(e))
        }

        return try {
            val json = JSONObject(raw.trim())
            val patched = applyPatchJson(project, json)
            AiResult.Success(patched)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse AI patch JSON", e)
            AiResult.Failure("AI returned an invalid patch response: ${e.localizedMessage}")
        }
    }

    suspend fun askAssistant(
        project: GameProject,
        mode: AiAssistantMode,
        prompt: String,
        onChunk: (String) -> Unit = {},
    ): AiResult<String> {
        val fullPrompt = buildString {
            appendLine("Task Mode: ${mode.label}")
            appendLine("Project: ${project.name} (${project.settings.gameType.label}, ${project.settings.genre.label}, ${project.settings.visualStyle.label})")
            appendLine("Scene objects: ${project.totalObjectCount}, Scripts: ${project.scripts.joinToString { it.fileName }}")
            appendLine("User request: $prompt")
        }
        return try {
            val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onChunk(sb.toString())
                    }
                }
                sb.toString()
            }
            if (text.isBlank()) AiResult.Failure("AI returned an empty response.")
            else AiResult.Success(text)
        } catch (e: TimeoutCancellationException) {
            AiResult.Failure("Assistant request timed out.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI assistant failed", e)
            AiResult.Failure(humanizeAiError(e))
        }
    }

    private fun applyPatchJson(project: GameProject, json: JSONObject): SceneEditPatchResult {
        var updated = project
        val changes = mutableListOf<String>()

        updated = updated.withUpdatedActiveScene { scene ->
            var env: EnvironmentData = scene.environment
            if (json.has("setSkyTopHex")) {
                env = env.copy(skyTopHex = ProjectJsonCodec.normalizeHex(json.optString("setSkyTopHex"), env.skyTopHex))
                changes.add("sky top")
            }
            if (json.has("setSkyBottomHex")) {
                env = env.copy(skyBottomHex = ProjectJsonCodec.normalizeHex(json.optString("setSkyBottomHex"), env.skyBottomHex))
                changes.add("sky horizon")
            }
            if (json.has("setFogHex")) {
                env = env.copy(fogHex = ProjectJsonCodec.normalizeHex(json.optString("setFogHex"), env.fogHex))
            }
            if (json.has("setTimeOfDay")) {
                val tod = json.optString("setTimeOfDay").trim()
                if (tod.isNotEmpty()) env = env.copy(timeOfDay = tod.take(24))
            }
            if (json.has("setSunIntensity")) {
                val intensity = json.optDouble("setSunIntensity", env.sunIntensity.toDouble()).toFloat()
                if (intensity.isFinite()) env = env.copy(sunIntensity = intensity.coerceIn(0.2f, 3f))
            }

            val objects = scene.objects.toMutableList()
            val removeArr: JSONArray? = json.optJSONArray("removeIds")
            if (removeArr != null && removeArr.length() > 0) {
                val removeSet = (0 until removeArr.length()).map { removeArr.optString(it) }.toSet()
                val before = objects.size
                objects.removeAll { it.id in removeSet }
                val diff = before - objects.size
                if (diff > 0) changes.add("removed $diff object(s)")
            }

            if (json.has("scaleTypeTarget") && json.has("scaleTypeYFactor")) {
                val targetType = ObjectType.parse(json.optString("scaleTypeTarget"))
                val factor = json.optDouble("scaleTypeYFactor", 1.0).toFloat().coerceIn(0.25f, 3.0f)
                var count = 0
                for (i in objects.indices) {
                    if (objects[i].type == targetType) {
                        val s = objects[i].scale
                        objects[i] = objects[i].copy(scale = Vec3(s.x, (s.y * factor).coerceIn(0.2f, 60f), s.z))
                        count++
                    }
                }
                if (count > 0) changes.add("scaled $count ${targetType.label}(s)")
            }

            val addArr = json.optJSONArray("addObjects")
            if (addArr != null && addArr.length() > 0) {
                val room = (ProjectJsonCodec.MAX_OBJECTS_PER_SCENE - objects.size).coerceAtLeast(0)
                val addCount = addArr.length().coerceAtMost(room.coerceAtMost(30))
                for (i in 0 until addCount) {
                    val objJson = addArr.optJSONObject(i) ?: continue
                    val parsed = ProjectJsonCodec.parseObject(objJson, objects.size + i)
                    objects.add(parsed.copy(id = "ai_${UUID.randomUUID().toString().take(7)}"))
                }
                if (addCount > 0) changes.add("added $addCount object(s)")
            }

            scene.copy(environment = env, objects = objects)
        }

        if (json.has("setCameraMode")) {
            val cam = CameraMode.parse(json.optString("setCameraMode"))
            updated = updated.copy(settings = updated.settings.copy(cameraMode = cam))
            changes.add("camera=${cam.label}")
        }
        if (json.has("playerSpeedMultiplier")) {
            val mult = json.optDouble("playerSpeedMultiplier", 1.0).toFloat().coerceIn(0.4f, 2.5f)
            val newSpeed = (updated.player.moveSpeed * mult).coerceIn(1.5f, 25f)
            updated = updated.copy(player = updated.player.copy(moveSpeed = newSpeed))
            changes.add("playerSpeed=${"%.1f".format(newSpeed)}")
        }
        val scriptJson = json.optJSONObject("addScript")
        if (scriptJson != null) {
            val fileName = scriptJson.optString("fileName", "ai_script.gd").trim()
            val content = scriptJson.optString("content", "")
            if (fileName.isNotEmpty() && content.isNotBlank()) {
                val lang = ScriptLanguage.parse(scriptJson.optString("language", "GDSCRIPT"))
                val nextScripts = updated.scripts.toMutableList()
                nextScripts.add(ScriptFile(fileName = fileName.take(64), language = lang, content = content.take(20_000)))
                updated = updated.copy(scripts = nextScripts)
                changes.add("script $fileName")
            }
        }

        val reply = json.optString("reply", "Updated scene.").trim().ifEmpty { "Updated scene." }
        val summary = json.optString("summary", changes.joinToString(", ")).trim()
            .ifEmpty { changes.joinToString(", ").ifEmpty { "No scene changes needed" } }
        return SceneEditPatchResult(updated, summary, reply, isDemoMode = false)
    }

    private fun humanizeAiError(e: Exception): String {
        val msg = e.message.orEmpty()
        return when {
            msg.contains("403") || msg.contains("app check", ignoreCase = true) ->
                "Firebase App Check rejected the AI request (HTTP 403). Verify Firebase AI Logic is provisioned and launched with a valid debug token, or try Offline Demo Mode."
            e is QuotaExceededException || msg.contains("429") || msg.contains("quota", ignoreCase = true) ->
                "AI quota or rate limit reached (429). Please wait a moment and retry."
            msg.contains("Unable to resolve host", ignoreCase = true) || msg.contains("UnknownHost", ignoreCase = true) || msg.contains("network", ignoreCase = true) ->
                "No internet connection detected. You can continue editing offline or use Offline Demo Mode."
            else -> "AI request failed: ${e.localizedMessage ?: "Unknown service error"}"
        }
    }
}

/**
 * Explicit local rule-based scene command processor ONLY used when the user selects
 * Offline Demo Mode (never disguised as Gemini AI).
 */
object LocalSceneCommandEngine {
    fun applyLocalDemoCommand(project: GameProject, rawCommand: String): SceneEditPatchResult? {
        val cmd = rawCommand.lowercase().trim()
        var updated = project
        val notes = mutableListOf<String>()

        if (cmd.contains("sunset") || cmd.contains("orange sky") || cmd.contains("dusk")) {
            updated = updated.withUpdatedActiveScene {
                it.copy(
                    environment = it.environment.copy(
                        skyTopHex = "#3B1D5E",
                        skyBottomHex = "#F97316",
                        fogHex = "#FB923C",
                        sunColorHex = "#FDBA74",
                        sunIntensity = 1.4f,
                        timeOfDay = "Sunset"
                    )
                )
            }
            notes.add("Changed sky to Sunset")
        } else if (cmd.contains("night") || cmd.contains("dark sky") || cmd.contains("midnight")) {
            updated = updated.withUpdatedActiveScene {
                it.copy(
                    environment = it.environment.copy(
                        skyTopHex = "#050816",
                        skyBottomHex = "#1E1B4B",
                        fogHex = "#0F172A",
                        sunColorHex = "#93C5FD",
                        sunIntensity = 0.65f,
                        ambientIntensity = 0.45f,
                        timeOfDay = "Night"
                    )
                )
            }
            notes.add("Changed sky to Night")
        } else if (cmd.contains("day") || cmd.contains("morning") || cmd.contains("blue sky")) {
            updated = updated.withUpdatedActiveScene {
                it.copy(
                    environment = it.environment.copy(
                        skyTopHex = "#1E6FD9",
                        skyBottomHex = "#BBE6FF",
                        fogHex = "#C4E2F5",
                        sunColorHex = "#FFF3C7",
                        sunIntensity = 1.3f,
                        ambientIntensity = 0.68f,
                        timeOfDay = "Day"
                    )
                )
            }
            notes.add("Changed sky to Day")
        }

        if (cmd.contains("tree")) {
            val count = extractCount(cmd, default = 5).coerceIn(1, 12)
            updated = updated.withUpdatedActiveScene { scene ->
                val objs = scene.objects.toMutableList()
                val river = objs.firstOrNull { it.type == ObjectType.WATER }
                val baseX = river?.position?.x ?: 0f
                val baseZ = river?.position?.z ?: 0f
                repeat(count) { i ->
                    val side = if (i % 2 == 0) -1f else 1f
                    val spreadZ = -10f + i * 4.2f
                    objs.add(
                        SceneObject(
                            name = "Pine Tree (Demo ${i + 1})",
                            type = ObjectType.TREE,
                            position = Vec3(baseX + side * (4.5f + (i % 3) * 1.4f), 0f, baseZ + spreadZ),
                            scale = Vec3(1f, 1.1f + (i % 3) * 0.15f, 1f),
                            material = MaterialData("Forest Pine", "#265E42", 0.88f)
                        )
                    )
                }
                scene.copy(objects = objs)
            }
            notes.add("Added $count tree(s)")
        }

        if (cmd.contains("house") || cmd.contains("village") || cmd.contains("cabin")) {
            val count = if (cmd.contains("village")) 3 else extractCount(cmd, default = 2).coerceIn(1, 6)
            updated = updated.withUpdatedActiveScene { scene ->
                val objs = scene.objects.toMutableList()
                repeat(count) { i ->
                    objs.add(
                        SceneObject(
                            name = "Village House ${i + 1}",
                            type = ObjectType.HOUSE,
                            position = Vec3(8f + i * 5.2f, 0f, -2f - (i % 2) * 5.5f),
                            rotation = Vec3(0f, -15f + i * 18f, 0f),
                            scale = Vec3(3.1f, 2.7f, 2.8f),
                            material = MaterialData("Plaster & Roof", "#E6DCCB", 0.86f)
                        )
                    )
                }
                scene.copy(objects = objs)
            }
            notes.add("Added $count house(s)")
        }

        if (cmd.contains("rock") || cmd.contains("boulder")) {
            val count = extractCount(cmd, default = 3).coerceIn(1, 10)
            updated = updated.withUpdatedActiveScene { scene ->
                val objs = scene.objects.toMutableList()
                repeat(count) { i ->
                    objs.add(
                        SceneObject(
                            name = "Boulder ${i + 1}",
                            type = ObjectType.ROCK,
                            position = Vec3(-6f + i * 3.2f, 0f, 3f + (i % 2) * 2.5f),
                            scale = Vec3(1.1f, 0.8f, 1.0f),
                            material = MaterialData("Granite", "#737D8C", 0.92f)
                        )
                    )
                }
                scene.copy(objects = objs)
            }
            notes.add("Added $count rock(s)")
        }

        if (cmd.contains("mountain") && (cmd.contains("tall") || cmd.contains("big") || cmd.contains("high"))) {
            updated = updated.withUpdatedActiveScene { scene ->
                scene.copy(
                    objects = scene.objects.map {
                        if (it.type == ObjectType.MOUNTAIN || it.type == ObjectType.HILL) {
                            it.copy(scale = Vec3(it.scale.x, (it.scale.y * 1.35f).coerceAtMost(45f), it.scale.z))
                        } else it
                    }
                )
            }
            notes.add("Increased mountain/hill height by 35%")
        }

        if (cmd.contains("third-person") || cmd.contains("third person")) {
            updated = updated.copy(settings = updated.settings.copy(cameraMode = CameraMode.THIRD_PERSON))
            notes.add("Set camera to Third Person")
        } else if (cmd.contains("first-person") || cmd.contains("first person")) {
            updated = updated.copy(settings = updated.settings.copy(cameraMode = CameraMode.FIRST_PERSON))
            notes.add("Set camera to First Person")
        } else if (cmd.contains("top-down") || cmd.contains("top down") || cmd.contains("overhead")) {
            updated = updated.copy(settings = updated.settings.copy(cameraMode = CameraMode.TOP_DOWN))
            notes.add("Set camera to Top Down")
        }

        if (cmd.contains("faster") || cmd.contains("speed up")) {
            val next = (updated.player.moveSpeed * 1.3f).coerceAtMost(20f)
            updated = updated.copy(player = updated.player.copy(moveSpeed = next))
            notes.add("Increased player speed to ${"%.1f".format(next)}")
        } else if (cmd.contains("slower")) {
            val next = (updated.player.moveSpeed * 0.75f).coerceAtLeast(2f)
            updated = updated.copy(player = updated.player.copy(moveSpeed = next))
            notes.add("Decreased player speed to ${"%.1f".format(next)}")
        }

        if (notes.isEmpty()) return null
        val summary = notes.joinToString(" • ")
        return SceneEditPatchResult(
            updatedProject = updated,
            summary = summary,
            replyText = "[Offline Demo Parser] Applied locally without AI: $summary.",
            isDemoMode = true,
        )
    }

    private fun extractCount(cmd: String, default: Int): Int {
        Regex("\\b(\\d{1,2})\\b").find(cmd)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
        return when {
            cmd.contains("one") -> 1
            cmd.contains("two") -> 2
            cmd.contains("three") -> 3
            cmd.contains("four") -> 4
            cmd.contains("five") -> 5
            cmd.contains("six") -> 6
            cmd.contains("ten") -> 10
            else -> default
        }
    }
}
