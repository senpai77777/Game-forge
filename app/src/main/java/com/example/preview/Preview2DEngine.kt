package com.example.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.data.model.CameraMode
import com.example.data.model.GameProject
import com.example.data.model.ObjectType
import com.example.ui.components.parseHexColor
import kotlin.math.abs

class Preview2DController {
    var moveX by mutableFloatStateOf(0f)
    var moveY by mutableFloatStateOf(0f)
    var jumpRequested by mutableStateOf(false)
    var restartToken by mutableIntStateOf(0)

    fun setInput(dx: Float, dy: Float) {
        moveX = dx.coerceIn(-1f, 1f)
        moveY = dy.coerceIn(-1f, 1f)
    }

    fun triggerJump() {
        jumpRequested = true
    }

    fun restart() {
        restartToken++
    }
}

@Composable
fun Preview2DEngine(
    project: GameProject,
    selectedObjectId: String?,
    showGrid: Boolean,
    playMode: Boolean,
    paused: Boolean,
    controller: Preview2DController,
    onObjectSelected: (String) -> Unit,
    onScoreChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scene = project.activeScene
    val isTopDown = project.settings.cameraMode == CameraMode.TOP_DOWN
    val textMeasurer = rememberTextMeasurer()

    val spawnObj = remember(project) {
        scene.objects.firstOrNull { it.type == ObjectType.PLAYER_SPAWN }
    }
    var px by remember(project, controller.restartToken) { mutableFloatStateOf(spawnObj?.position?.x ?: project.player.spawnPosition.x) }
    var py by remember(project, controller.restartToken) { mutableFloatStateOf(spawnObj?.position?.y ?: project.player.spawnPosition.y) }
    var vx by remember(project, controller.restartToken) { mutableFloatStateOf(0f) }
    var vy by remember(project, controller.restartToken) { mutableFloatStateOf(0f) }
    var grounded by remember(project, controller.restartToken) { mutableStateOf(false) }
    var collectedIds by remember(project, controller.restartToken) { mutableStateOf(setOf<String>()) }
    var score by remember(project, controller.restartToken) { mutableIntStateOf(0) }
    var pulse by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(playMode, paused, controller.restartToken) {
        if (!playMode || paused) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            last = now
            pulse += dt

            val speed = project.player.moveSpeed
            if (isTopDown) {
                px = (px + controller.moveX * speed * dt).coerceIn(-12f, 12f)
                py = (py - controller.moveY * speed * dt).coerceIn(-7f, 7f)
            } else {
                vx = controller.moveX * speed
                if (controller.jumpRequested && grounded) {
                    vy = project.player.jumpForce.coerceAtLeast(8f)
                    grounded = false
                }
                controller.jumpRequested = false
                vy -= project.player.gravity.coerceAtLeast(10f) * dt
                px = (px + vx * dt).coerceIn(-16f, 20f)
                py += vy * dt
                grounded = false

                // Simple AABB landing collision with platforms
                val platforms = scene.objects.filter { it.visible && (it.type == ObjectType.PLATFORM || it.type == ObjectType.GROUND) }
                for (plat in platforms) {
                    val halfW = plat.scale.x / 2f
                    val topY = plat.position.y + plat.scale.y / 2f
                    if (abs(px - plat.position.x) < halfW + 0.45f && vy <= 0f && py >= topY - 0.55f && py <= topY + 0.6f) {
                        py = topY + 0.5f
                        vy = 0f
                        grounded = true
                    }
                }
                if (py < -6f) {
                    px = spawnObj?.position?.x ?: 0f
                    py = spawnObj?.position?.y ?: 2f
                    vy = 0f
                }
            }

            // Collectibles pickup
            for (obj in scene.objects) {
                if (obj.type == ObjectType.COIN && obj.id !in collectedIds) {
                    if (abs(px - obj.position.x) < 1.1f && abs(py - obj.position.y) < 1.1f) {
                        collectedIds = collectedIds + obj.id
                        score += 10
                        onScoreChanged(score)
                    }
                }
            }
        }
    }

    var viewportSize by remember { mutableStateOf(Size(1f, 1f)) }
    val worldSpanX = 28f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(scene.objects, playMode) {
                if (!playMode) {
                    detectTapGestures { tap ->
                        val unit = viewportSize.width / worldSpanX
                        val cx = viewportSize.width / 2f
                        val cy = if (isTopDown) viewportSize.height / 2f else viewportSize.height * 0.72f
                        val wx = (tap.x - cx) / unit
                        val wy = (cy - tap.y) / unit
                        val hit = scene.objects.lastOrNull { obj ->
                            obj.visible &&
                                abs(wx - obj.position.x) <= (obj.scale.x / 2f).coerceAtLeast(0.9f) &&
                                abs(wy - obj.position.y) <= (obj.scale.y / 2f).coerceAtLeast(0.9f)
                        }
                        if (hit != null) onObjectSelected(hit.id)
                    }
                }
            }
    ) {
        viewportSize = size
        val unit = size.width / worldSpanX
        val camOffsetX = if (playMode && !isTopDown) px * 0.35f else 0f
        val cx = size.width / 2f - camOffsetX * unit
        val cy = if (isTopDown) size.height / 2f else size.height * 0.72f

        // Background sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    parseHexColor(scene.environment.skyTopHex, Color(0xFF1D1B4B)),
                    parseHexColor(scene.environment.skyBottomHex, Color(0xFF3B3782)),
                )
            )
        )

        // Subtle grid
        if (showGrid && !playMode) {
            val step = unit * 2f
            var x = cx % step
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = cy % step
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        // Scene Objects
        for (obj in scene.objects) {
            if (!obj.visible || obj.id in collectedIds) continue
            if (playMode && obj.type == ObjectType.PLAYER_SPAWN) continue

            val sx = cx + obj.position.x * unit
            val sy = cy - obj.position.y * unit
            val sw = (obj.scale.x * unit).coerceAtLeast(12f)
            val sh = (obj.scale.y * unit).coerceAtLeast(12f)
            val color = parseHexColor(obj.material.colorHex, Color(0xFF64748B))

            when (obj.type) {
                ObjectType.COIN -> {
                    drawCircle(color, radius = sw * 0.48f, center = Offset(sx, sy))
                    drawCircle(Color.White.copy(alpha = 0.55f), radius = sw * 0.22f, center = Offset(sx - sw * 0.1f, sy - sh * 0.1f))
                }
                ObjectType.TEXT -> {
                    val text = obj.textContent.ifEmpty { obj.name }
                    val layout = textMeasurer.measure(
                        text = text,
                        style = TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    drawText(layout, topLeft = Offset(sx - layout.size.width / 2f, sy - layout.size.height / 2f))
                }
                ObjectType.ENEMY -> {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(sx - sw / 2f, sy - sh / 2f),
                        size = Size(sw, sh),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Eyes
                    drawCircle(Color.White, radius = 4f, center = Offset(sx - sw * 0.18f, sy - sh * 0.1f))
                    drawCircle(Color.White, radius = 4f, center = Offset(sx + sw * 0.18f, sy - sh * 0.1f))
                }
                ObjectType.PLAYER_SPAWN -> {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(sx - unit * 0.45f, sy - unit * 0.55f),
                        size = Size(unit * 0.9f, unit * 1.1f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
                else -> {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(sx - sw / 2f, sy - sh / 2f),
                        size = Size(sw, sh),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }

            if (!playMode && obj.id == selectedObjectId) {
                drawRoundRect(
                    color = Color(0xFFA78BFA),
                    topLeft = Offset(sx - sw / 2f - 4f, sy - sh / 2f - 4f),
                    size = Size(sw + 8f, sh + 8f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 3f)
                )
            }
        }

        // Playable character in Play Mode
        if (playMode) {
            val sx = cx + px * unit
            val sy = cy - py * unit
            val heroColor = parseHexColor(project.player.colorHex, Color(0xFF8B5CF6))
            val visorColor = parseHexColor(project.player.accentHex, Color(0xFF38BDF8))
            drawRoundRect(
                color = heroColor,
                topLeft = Offset(sx - unit * 0.48f, sy - unit * 0.55f),
                size = Size(unit * 0.96f, unit * 1.1f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = visorColor,
                topLeft = Offset(sx - unit * 0.25f, sy - unit * 0.35f),
                size = Size(unit * 0.5f, unit * 0.22f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
}
