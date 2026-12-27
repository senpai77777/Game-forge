package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.AssetDao
import com.example.data.local.AssetEntity
import com.example.data.model.AssetItem
import com.example.data.model.AssetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class AssetRepository(
    private val context: Context,
    private val assetDao: AssetDao,
) {
    private val assetsDir: File by lazy {
        File(context.filesDir, "imported_assets").apply { mkdirs() }
    }

    val assetsFlow: Flow<List<AssetItem>> = assetDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    suspend fun getAllAssetsOnce(): List<AssetItem> = withContext(Dispatchers.IO) {
        assetDao.getAllOnce().map { it.toModel() }
    }

    suspend fun getAssetById(id: String): AssetItem? = withContext(Dispatchers.IO) {
        assetDao.getById(id)?.toModel()
    }

    suspend fun importFromUri(uri: Uri): Result<AssetItem> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var displayName = "imported_asset"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = cursor.getString(idx) ?: displayName
                    }
                }
            }

            val ext = displayName.substringAfterLast('.', "").lowercase()
            val assetType = when {
                mimeType.startsWith("image/") || ext in setOf("png", "jpg", "jpeg", "webp", "bmp") -> AssetType.IMAGE
                mimeType.startsWith("audio/") || ext in setOf("mp3", "wav", "ogg", "m4a", "flac") -> AssetType.AUDIO
                ext in setOf("glb", "gltf", "obj", "fbx") || mimeType.contains("gltf") -> AssetType.MODEL_3D
                else -> AssetType.IMAGE
            }

            val safeExt = ext.filter { it.isLetterOrDigit() }.take(8).ifEmpty { "bin" }
            val assetId = "asset_${UUID.randomUUID().toString().take(8)}"
            val target = File(assetsDir, "$assetId.$safeExt")

            var totalBytes = 0L
            val maxBytes = 25L * 1024L * 1024L // 25MB safety cap for mobile memory
            resolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > maxBytes) {
                            target.delete()
                            return@withContext Result.failure(IllegalArgumentException("File exceeds 25 MB mobile import limit."))
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file."))

            val entity = AssetEntity(
                id = assetId,
                name = displayName.take(80),
                type = assetType.name,
                mimeType = mimeType,
                localPath = target.absolutePath,
                sizeBytes = totalBytes,
                addedAt = System.currentTimeMillis(),
            )
            assetDao.upsert(entity)
            Result.success(entity.toModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renameAsset(id: String, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim().take(80)
        if (clean.isNotEmpty()) assetDao.rename(id, clean)
    }

    suspend fun deleteAsset(id: String) = withContext(Dispatchers.IO) {
        val entity = assetDao.getById(id)
        if (entity != null) {
            runCatching { File(entity.localPath).delete() }
        }
        assetDao.deleteById(id)
    }

    suspend fun deleteAllAssets() = withContext(Dispatchers.IO) {
        assetDao.deleteAll()
        assetsDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    suspend fun computeAssetsBytes(): Long = withContext(Dispatchers.IO) {
        assetsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun AssetEntity.toModel() = AssetItem(
        id = id,
        name = name,
        type = AssetType.parse(type),
        mimeType = mimeType,
        localPath = localPath,
        sizeBytes = sizeBytes,
        addedAt = addedAt,
    )
}
