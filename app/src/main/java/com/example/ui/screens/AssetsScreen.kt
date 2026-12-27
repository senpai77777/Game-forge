package com.example.ui.screens

import android.graphics.BitmapFactory
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetItem
import com.example.data.model.AssetType
import com.example.data.model.PresetMaterials
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StudioBadge
import com.example.ui.components.formatBytes
import com.example.ui.components.parseHexColor
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonMint
import java.io.File

@Composable
fun AssetsScreen(
    assets: List<AssetItem>,
    onImportUri: (android.net.Uri) -> Unit,
    onRenameAsset: (String, String) -> Unit,
    onDeleteAsset: (String) -> Unit,
) {
    var tab by remember { mutableStateOf("Imported") }
    var renameTarget by remember { mutableStateOf<AssetItem?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<AssetItem?>(null) }
    var previewTarget by remember { mutableStateOf<AssetItem?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportUri(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("assets_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Asset Library", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Local materials & SAF-imported media",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GradientActionButton(
                text = "Import",
                icon = Icons.Rounded.UploadFile,
                onClick = {
                    filePicker.launch(arrayOf("image/*", "audio/*", "model/gltf-binary", "model/gltf+json", "application/octet-stream"))
                },
                modifier = Modifier.testTag("assets_import_button")
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Imported", "Materials").forEach { t ->
                FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(t) })
            }
        }
        Spacer(Modifier.height(12.dp))

        if (tab == "Materials") {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(PresetMaterials.all) { mat ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(parseHexColor(mat.hex))
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(mat.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(
                                "${mat.hex} · R:${mat.roughness} M:${mat.metalness}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            if (assets.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Layers,
                    title = "No imported assets yet",
                    subtitle = "Tap Import to add images, audio clips, or GLB/glTF 3D models via Android Storage Access Framework (no broad storage permission required). Max 25 MB per file.",
                    actionLabel = "Import Asset",
                    onAction = {
                        filePicker.launch(arrayOf("image/*", "audio/*", "application/octet-stream"))
                    }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(assets, key = { it.id }) { asset ->
                        val icon = when (asset.type) {
                            AssetType.IMAGE -> Icons.Rounded.Image
                            AssetType.AUDIO -> Icons.Rounded.AudioFile
                            AssetType.MODEL_3D -> Icons.Rounded.ViewInAr
                            AssetType.MATERIAL -> Icons.Rounded.Layers
                        }
                        val accent = when (asset.type) {
                            AssetType.IMAGE -> ElectricBlue
                            AssetType.AUDIO -> NeonMint
                            AssetType.MODEL_3D -> ElectricPurple
                            AssetType.MATERIAL -> ElectricPurple
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { previewTarget = asset },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = accent.copy(alpha = 0.16f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(icon, contentDescription = asset.type.label, tint = accent)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(asset.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StudioBadge(asset.type.label.uppercase(), accent)
                                        Text(formatBytes(asset.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = {
                                    renameTarget = asset
                                    renameInput = asset.name
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename")
                                }
                                IconButton(onClick = { deleteTarget = asset }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CoralError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewTarget?.let { asset ->
        AssetPreviewDialog(asset = asset, onDismiss = { previewTarget = null })
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Asset") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameAsset(target.id, renameInput)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Asset?") },
            text = { Text("Remove \"${target.name}\" from local device storage?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAsset(target.id)
                    deleteTarget = null
                }) { Text("Delete", color = CoralError) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AssetPreviewDialog(asset: AssetItem, onDismiss: () -> Unit) {
    var playing by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(asset.id) {
        onDispose {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(asset.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Type: ${asset.type.label} · Size: ${formatBytes(asset.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                when (asset.type) {
                    AssetType.IMAGE -> {
                        val bmp = remember(asset.localPath) {
                            runCatching {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                                BitmapFactory.decodeFile(asset.localPath, opts)
                            }.getOrNull()
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = asset.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Text("Unable to decode image preview.", color = CoralError, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    AssetType.AUDIO -> {
                        Button(onClick = {
                            if (playing) {
                                runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
                                mediaPlayer = null
                                playing = false
                            } else {
                                runCatching {
                                    val mp = MediaPlayer().apply {
                                        setDataSource(asset.localPath)
                                        prepare()
                                        setOnCompletionListener { playing = false }
                                        start()
                                    }
                                    mediaPlayer = mp
                                    playing = true
                                }
                            }
                        }) {
                            Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (playing) "Stop Audio" else "Play Preview")
                        }
                    }
                    AssetType.MODEL_3D -> {
                        Text(
                            "3D model stored locally (${File(asset.localPath).extension.uppercase()}). Attach to a scene object from the Editor Inspector to bundle it in exported ZIP archives.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AssetType.MATERIAL -> Unit
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
