package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CameraMode
import com.example.data.model.GameProject
import com.example.data.model.GameType
import com.example.data.model.ObjectType
import com.example.preview.Preview2DController
import com.example.preview.Preview2DEngine
import com.example.preview.Preview3DController
import com.example.preview.Preview3DHudInfo
import com.example.preview.Preview3DWebView
import com.example.ui.components.StudioBadge
import com.example.ui.theme.AmberForge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonMint
import kotlin.math.hypot

@Composable
fun PlayModeScreen(
    project: GameProject,
    onExit: () -> Unit,
    onAddPlayerAndEdit: () -> Unit,
) {
    BackHandler { onExit() }

    val hasPlayer = remember(project) {
        project.activeScene.objects.any { it.type == ObjectType.PLAYER_SPAWN }
    }
    var paused by remember { mutableStateOf(false) }
    var sprint by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var hud by remember { mutableStateOf(Preview3DHudInfo()) }
    var cameraMode by remember { mutableStateOf(project.settings.cameraMode) }

    val controller3D = remember { Preview3DController() }
    val controller2D = remember { Preview2DController() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D14))
            .testTag("play_mode_screen")
    ) {
        if (!hasPlayer) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberForge, modifier = Modifier.size(48.dp))
                Text("No Player Spawn Found", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(
                    "This scene does not have a Player Spawn object yet, so Play Mode cannot control a character. Add one in the Editor to make it playable.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(onClick = onAddPlayerAndEdit) {
                    Text("Add Player Spawn in Editor")
                }
            }
        } else {
            if (project.settings.gameType == GameType.THREE_D) {
                Preview3DWebView(
                    project = project,
                    selectedObjectId = null,
                    showGrid = false,
                    playMode = true,
                    paused = paused,
                    controller = controller3D,
                    onObjectSelected = {},
                    onHudUpdate = { hud = it },
                )
            } else {
                Preview2DEngine(
                    project = project,
                    selectedObjectId = null,
                    showGrid = false,
                    playMode = true,
                    paused = paused,
                    controller = controller2D,
                    onObjectSelected = {},
                    onScoreChanged = { score = it },
                )
            }
        }

        // Top HUD Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = Color(0xCC0F172A)) {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("play_exit_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Exit Play Mode", tint = Color.White)
                    }
                }
                StudioBadge(if (paused) "PAUSED" else "PLAYING", if (paused) AmberForge else NeonMint)
                if (project.settings.gameType == GameType.THREE_D && hud.fps > 0) {
                    StudioBadge("${hud.fps} FPS", ElectricBlue)
                } else if (project.settings.gameType == GameType.TWO_D) {
                    StudioBadge("SCORE $score", AmberForge)
                }
            }
            if (hasPlayer) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (project.settings.gameType == GameType.THREE_D) {
                        Surface(shape = CircleShape, color = Color(0xCC0F172A)) {
                            IconButton(onClick = {
                                val next = when (cameraMode) {
                                    CameraMode.THIRD_PERSON -> CameraMode.FIRST_PERSON
                                    CameraMode.FIRST_PERSON -> CameraMode.TOP_DOWN
                                    else -> CameraMode.THIRD_PERSON
                                }
                                cameraMode = next
                                controller3D.setCameraMode(next.name)
                            }) {
                                Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch Camera", tint = ElectricBlue)
                            }
                        }
                    }
                    Surface(shape = CircleShape, color = Color(0xCC0F172A)) {
                        IconButton(onClick = {
                            if (project.settings.gameType == GameType.THREE_D) controller3D.restartPlay()
                            else { controller2D.restart(); score = 0 }
                            paused = false
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Restart", tint = Color.White)
                        }
                    }
                    Surface(shape = CircleShape, color = Color(0xCC0F172A)) {
                        IconButton(onClick = {
                            paused = !paused
                            controller3D.setPaused(paused)
                        }) {
                            Icon(if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = "Pause/Resume", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Virtual Mobile Controls
        if (hasPlayer) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualJoystick(
                    onVectorChanged = { dx, dy ->
                        if (project.settings.gameType == GameType.THREE_D) {
                            controller3D.setInput(dx, dy, sprint)
                        } else {
                            controller2D.setInput(dx, dy)
                        }
                    }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (project.settings.gameType == GameType.THREE_D) {
                        Surface(
                            shape = CircleShape,
                            color = if (sprint) ElectricBlue.copy(alpha = 0.85f) else Color(0xAA0F172A),
                            border = BorderStroke(1.5.dp, ElectricBlue.copy(alpha = 0.7f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            IconButton(onClick = { sprint = !sprint }) {
                                Icon(Icons.Rounded.DirectionsRun, contentDescription = "Toggle Sprint", tint = Color.White)
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ElectricPurple.copy(alpha = 0.88f),
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.55f)),
                        modifier = Modifier.size(72.dp).testTag("play_jump_button")
                    ) {
                        IconButton(onClick = {
                            if (project.settings.gameType == GameType.THREE_D) controller3D.triggerJump()
                            else controller2D.triggerJump()
                        }) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Jump", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    onVectorChanged: (Float, Float) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 110f

    Box(
        modifier = Modifier
            .size(126.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = {
                        knob = Offset.Zero
                        onVectorChanged(0f, 0f)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onVectorChanged(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knob + dragAmount
                        val len = hypot(next.x, next.y)
                        knob = if (len > maxRadiusPx) Offset(next.x / len * maxRadiusPx, next.y / len * maxRadiusPx) else next
                        onVectorChanged(knob.x / maxRadiusPx, knob.y / maxRadiusPx)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outer = size.minDimension / 2f
            drawCircle(Color(0x880F172A), radius = outer, center = center)
            drawCircle(Color(0x668B5CF6), radius = outer, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
            drawCircle(Color(0xCC38BDF8), radius = outer * 0.42f, center = center + knob * 0.55f)
        }
    }
}
