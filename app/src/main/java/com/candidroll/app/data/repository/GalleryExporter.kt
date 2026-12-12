package com.candidroll.app.data.repository

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import com.candidroll.app.data.local.FilmPhotoEntity
import com.candidroll.app.data.local.FilmRollEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ExportResult(
    val savedCount: Int,
    val totalCount: Int
)

/**
 * Pure Scoped-Storage exporter (API 31+): saves developed prints to
 * Pictures/CandidRoll via MediaStore with zero legacy storage permissions.
 */
class GalleryExporter(private val context: Context) {

    suspend fun saveRollToGallery(
        roll: FilmRollEntity,
        photos: List<FilmPhotoEntity>,
        allowInstantOverride: Boolean = false
    ): ExportResult = withContext(Dispatchers.IO) {
        if (!roll.isUnlocked() && !allowInstantOverride) {
            return@withContext ExportResult(savedCount = 0, totalCount = photos.size)
        }

        var saved = 0
        for (photo in photos) {
            val sourceFile = File(photo.filePath)
            if (!sourceFile.exists()) continue

            val fileName = "CandidRoll_R${roll.rollNumber.toString().padStart(2, '0')}_" +
                "F${photo.shotNumber.toString().padStart(2, '0')}.jpg"
            val subfolder = "CandidRoll/Roll_${roll.rollNumber}"

            if (saveSingleFileToMediaStore(sourceFile, fileName, subfolder, photo.capturedAt)) {
                saved++
            }
        }
        ExportResult(savedCount = saved, totalCount = photos.size)
    }

    suspend fun saveSinglePhotoToGallery(
        roll: FilmRollEntity,
        photo: FilmPhotoEntity,
        allowInstantOverride: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        if (!roll.isUnlocked() && !allowInstantOverride) return@withContext false
        val sourceFile = File(photo.filePath)
        if (!sourceFile.exists()) return@withContext false

        val fileName = "CandidRoll_R${roll.rollNumber.toString().padStart(2, '0')}_" +
            "F${photo.shotNumber.toString().padStart(2, '0')}.jpg"
        val subfolder = "CandidRoll/Roll_${roll.rollNumber}"
        saveSingleFileToMediaStore(sourceFile, fileName, subfolder, photo.capturedAt)
    }

    private fun saveSingleFileToMediaStore(
        sourceFile: File,
        displayName: String,
        relativeSubfolder: String,
        dateTakenMillis: Long
    ): Boolean {
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/$relativeSubfolder"
                )
                put(MediaStore.Images.Media.DATE_TAKEN, dateTakenMillis)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false

            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: return false

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }
}
