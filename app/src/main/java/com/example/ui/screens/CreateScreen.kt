package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CameraMode
import com.example.data.model.ControlScheme
import com.example.data.model.GameGenre
import com.example.data.model.GameProject
import com.example.data.model.GameSettings
import com.example.data.model.GameType
import com.example.data.model.QualityLevel
import com.example.data.model.TargetPlatform
import com.example.data.model.VisualStyle
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StudioBadge
import com.example.ui.theme.AmberForge
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.viewmodel.GenerationUiState

private val EXAMPLE_PROMPTS = listOf(
    "Create a realistic third-person open-world adventure game with green mountains, a forest, a river, a village, a player character, running, jumping and mobile controls.",
    "Build a neon cyberpunk city at night with glowing towers, elevated roads, rooftop platforms, and fast sprint controls.",
    "Create a sunset desert canyon adventure with sand dunes, rock arches, an oasis lake, and a small outpost village.",
    "Make a 2D pixel-art dungeon platformer with floating ledges, collectible gems, and hazard drones."
)

@Composable
fun CreateScreen(
    generationState: GenerationUiState,
    isOnline: Boolean,
    onGenerateGemini: (String, GameSettings) -> Unit,
    onGenerateOfflineDemo: (String, GameSettings) -> Unit,
    onOpen2DTemplate: (String) -> Unit,
    onProjectGenerated: (GameProject) -> Unit,
    onResetState: () -> Unit,
) {
    var modeTab by remember { mutableStateOf("AI Generator") }
    var prompt by remember { mutableStateOf("") }
    var gameType by remember { mutableStateOf(GameType.THREE_D) }
    var genre by remember { mutableStateOf(GameGenre.ADVENTURE) }
    var camera by remember { mutableStateOf(CameraMode.THIRD_PERSON) }
    var style by remember { mutableStateOf(VisualStyle.LOW_POLY) }
    var target by remember { mutableStateOf(TargetPlatform.ANDROID) }
    var quality by remember { mutableStateOf(QualityLevel.MEDIUM) }
    var controls by remember { mutableStateOf(ControlScheme.TOUCH) }

    LaunchedEffect(generationState) {
        if (generationState is GenerationUiState.Success) {
            onProjectGenerated(generationState.project)
            onResetState()
        }
    }

    val currentSettings = GameSettings(gameType, genre, camera, style, target, quality, controls)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("create_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Create Game", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Generate with Gemini AI or launch an editable offline template",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AI Generator", "2D Templates").forEach { tab ->
                    FilterChip(
                        selected = modeTab == tab,
                        onClick = { modeTab = tab },
                        label = { Text(tab) }
                    )
                }
            }
        }

        if (modeTab == "2D Templates") {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Editable 2D Playable Templates", style = MaterialTheme.typography.titleLarge)
                    TemplateCard("Skyline Hop", "Platformer", "Side-view jumping, step ledges, collectible gems, and hazard drone.", ElectricPurple) {
                        onOpen2DTemplate("platformer_2d")
                    }
                    TemplateCard("Emerald Ruins", "Top-Down Adventure", "4-way movement, stone walls, courtyard relics, and guard enemy.", ElectricBlue) {
                        onOpen2DTemplate("topdown_2d")
                    }
                    TemplateCard("Neon Dash", "Endless Runner", "Side-scrolling synth track, jump barriers, and boost orbs.", Color(0xFFF43F5E)) {
                        onOpen2DTemplate("runner_2d")
                    }
                    TemplateCard("Rune Sokoban", "Puzzle", "Block-pushing puzzle room with altars and crisp top-down layout.", AmberForge) {
                        onOpen2DTemplate("puzzle_2d")
                    }
                }
            }
        } else {
            // Network Warning if offline
            if (!isOnline) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberForge.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AmberForge.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberForge)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "You appear offline. Gemini AI calls require internet; use Offline Demo Template below to build locally.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberForge
                            )
                        }
                    }
                }
            }

            // Prompt input
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Describe Your Game", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = {
                            Text("e.g. Create a third-person forest adventure with green mountains, a river, a village, jumping and touch controls.")
                        },
                        minLines = 4,
                        maxLines = 7,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_prompt_input")
                    )
                    Text("Quick Examples", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EXAMPLE_PROMPTS.forEachIndexed { idx, ex ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable { prompt = ex }
                            ) {
                                Text(
                                    when (idx) {
                                        0 -> "Forest Adventure"
                                        1 -> "Cyberpunk City"
                                        2 -> "Sunset Desert"
                                        else -> "2D Pixel Dungeon"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // All 7 Configuration Groups
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Game Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ChipGroup("Game Type", GameType.entries, gameType, { it.label }) { gameType = it }
                        ChipGroup("Genre", GameGenre.entries, genre, { it.label }) { genre = it }
                        ChipGroup("Camera", CameraMode.entries, camera, { it.label }) { camera = it }
                        ChipGroup("Visual Style", VisualStyle.entries, style, { it.label }) { style = it }
                        ChipGroup("Target", TargetPlatform.entries, target, { it.label }) { target = it }
                        ChipGroup("Quality", QualityLevel.entries, quality, { it.label }) { quality = it }
                        ChipGroup("Controls", ControlScheme.entries, controls, { it.label }) { controls = it }
                    }
                }
            }

            // Live Progress / Error State
            if (generationState is GenerationUiState.Working) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElectricPurple.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = ElectricPurple)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Generating Structured Project...", style = MaterialTheme.typography.titleSmall)
                                Text(generationState.status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (generationState is GenerationUiState.Error) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoralError.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralError)
                                Spacer(Modifier.width(8.dp))
                                Text("Generation Failed", style = MaterialTheme.typography.titleSmall, color = CoralError)
                            }
                            Text(generationState.message, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Your original prompt was preserved above. You can retry with Gemini or switch to Offline Demo Template.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Action Buttons
            item {
                val isWorking = generationState is GenerationUiState.Working
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientActionButton(
                        text = if (isWorking) "Generating..." else "Generate with Gemini AI",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = !isWorking,
                        onClick = { onGenerateGemini(prompt, currentSettings) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_gemini_button")
                    )
                    OutlinedButton(
                        onClick = { onGenerateOfflineDemo(prompt, currentSettings) },
                        enabled = !isWorking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_offline_demo_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberForge.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = AmberForge, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create Offline Demo Template (No AI)", color = AmberForge)
                    }
                    Text(
                        "AI generation uses Firebase AI Logic (gemini-4-hydrogen with automatic gemini-3.5-flash-lite failover) + App Check. Offline Demo builds a clearly labelled local template.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun <T> ChipGroup(
    title: String,
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                FilterChip(
                    selected = item == selected,
                    onClick = { onSelect(item) },
                    label = { Text(labelOf(item)) }
                )
            }
        }
    }
}

@Composable
private fun TemplateCard(
    title: String,
    genre: String,
    desc: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Gamepad, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StudioBadge(genre.uppercase(), accent)
                }
                Spacer(Modifier.height(4.dp))
                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
