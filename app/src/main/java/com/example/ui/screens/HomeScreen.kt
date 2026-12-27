package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityEntry
import com.example.data.model.BuiltInTutorials
import com.example.data.model.ProjectOrigin
import com.example.data.model.TutorialItem
import com.example.data.repository.ProjectSummary
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GameForgeLogo
import com.example.ui.components.GradientActionButton
import com.example.ui.components.OriginBadge
import com.example.ui.components.ProjectThumbnail
import com.example.ui.components.StatTile
import com.example.ui.components.StudioBadge
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonMint

@Composable
fun HomeScreen(
    projects: List<ProjectSummary>,
    activities: List<ActivityEntry>,
    isOnline: Boolean,
    onCreateClick: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenAssets: () -> Unit,
    onCreateBlank3D: () -> Unit,
    onCreateBlank2D: () -> Unit,
    onOpenDemo: () -> Unit,
    onPlayDemo: () -> Unit,
    onOpenProject: (String) -> Unit,
) {
    var activeTutorial by remember { mutableStateOf<TutorialItem?>(null) }
    val userProjects = projects.filter { it.origin != ProjectOrigin.SAMPLE_DEMO }
    val demoProject = projects.firstOrNull { it.origin == ProjectOrigin.SAMPLE_DEMO }
    val totalObjects = projects.sumOf { it.objectCount }
    val totalScripts = projects.sumOf { it.scriptCount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameForgeLogo(size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "GameForge Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Build 2D & 3D games from ideas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StudioBadge(
                    text = if (isOnline) "ONLINE" else "OFFLINE",
                    color = if (isOnline) NeonMint else Color(0xFFFBBF24)
                )
            }
        }

        // Welcome + Primary AI Generator Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    ElectricPurple.copy(alpha = 0.24f),
                                    ElectricBlue.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        StudioBadge("AI GAME GENERATOR", ElectricPurple)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Describe a world.\nEdit & play it live.",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Turn plain English into structured 3D or 2D scenes, lighting, physics, and scripts—or start offline with templates.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GradientActionButton(
                                text = "Create New Game",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = onCreateClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_create_button")
                            )
                            OutlinedButton(
                                onClick = onPlayDemo,
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("home_play_demo_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ElectricBlue)
                                Spacer(Modifier.width(4.dp))
                                Text("Play Demo", color = ElectricBlue)
                            }
                        }
                    }
                }
            }
        }

        // Studio Statistics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Projects", projects.size.toString(), ElectricPurple, Icons.Rounded.FolderOpen, Modifier.weight(1f))
                StatTile("Objects", totalObjects.toString(), ElectricBlue, Icons.Rounded.ViewInAr, Modifier.weight(1f))
                StatTile("Scripts", totalScripts.toString(), NeonMint, Icons.Rounded.Code, Modifier.weight(1f))
            }
        }

        // 2D & 3D Quick Creation Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quick Start", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickCreateCard(
                        title = "3D World",
                        subtitle = "Terrain, forest, river, lighting",
                        accent = ElectricPurple,
                        icon = Icons.Rounded.ViewInAr,
                        onClick = onCreateBlank3D,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_create_3d")
                    )
                    QuickCreateCard(
                        title = "2D Game",
                        subtitle = "Platformer, top-down, runner",
                        accent = ElectricBlue,
                        icon = Icons.Rounded.Gamepad,
                        onClick = onCreateBlank2D,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_create_2d")
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAssets() },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, tint = NeonMint, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Asset Library", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Import images, audio, and GLB/glTF models via SAF",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StudioBadge("SAF", NeonMint)
                    }
                }
            }
        }

        // Playable Offline Sample Project Card
        if (demoProject != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sample Project (Offline Ready)", style = MaterialTheme.typography.titleLarge)
                        OriginBadge(ProjectOrigin.SAMPLE_DEMO)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDemo() }
                            .testTag("home_demo_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            ProjectThumbnail(
                                skyTopHex = demoProject.skyTopHex,
                                skyBottomHex = demoProject.skyBottomHex,
                                groundHex = demoProject.groundHex,
                                is3D = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(demoProject.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                demoProject.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onPlayDemo,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = Color(0xFF022C22))
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play Preview")
                                }
                                OutlinedButton(
                                    onClick = onOpenDemo,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Open Editor")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Projects (honest empty state if user hasn't created any yet)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Your Recent Projects", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onOpenProjects) { Text("View All") }
                }
                if (userProjects.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        EmptyStateView(
                            icon = Icons.Rounded.FolderOpen,
                            title = "No custom projects yet",
                            subtitle = "Generate a game with AI or start from a 3D world or 2D template. The Forest Adventure Demo above is ready to explore offline.",
                            actionLabel = "Create First Game",
                            onAction = onCreateClick
                        )
                    }
                } else {
                    userProjects.take(4).forEach { proj ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenProject(proj.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProjectThumbnail(
                                    skyTopHex = proj.skyTopHex,
                                    skyBottomHex = proj.skyBottomHex,
                                    groundHex = proj.groundHex,
                                    is3D = proj.gameType == "3D",
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${proj.gameType} · ${proj.genre} · ${proj.objectCount} objects · ${formatRelativeTime(proj.updatedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    OriginBadge(proj.origin)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tutorials
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Studio Tutorials", style = MaterialTheme.typography.titleLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(BuiltInTutorials.items, key = { it.id }) { tut ->
                        Surface(
                            modifier = Modifier
                                .width(230.dp)
                                .clickable { activeTutorial = tut },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    StudioBadge(tut.level.uppercase(), ElectricBlue)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(tut.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${tut.duration} · ${tut.steps.size} steps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Recent Activity", style = MaterialTheme.typography.titleLarge)
                }
                if (activities.isEmpty()) {
                    Text(
                        "Activity will appear here as you create, edit, and export projects.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            activities.take(6).forEach { act ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(act.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            act.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        formatRelativeTime(act.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    activeTutorial?.let { tut ->
        AlertDialog(
            onDismissRequest = { activeTutorial = null },
            title = { Text(tut.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tut.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    tut.steps.forEachIndexed { idx, step ->
                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeTutorial = null }) { Text("Got It") }
            }
        )
    }
}

@Composable
private fun QuickCreateCard(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}
