package com.candidroll.app.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.candidroll.app.camera.burst.BurstAnalyzer
import com.candidroll.app.camera.burst.BurstCaptureManager
import com.candidroll.app.camera.burst.BurstFrameDebugInfo
import com.candidroll.app.camera.burst.BurstMerger
import com.candidroll.app.camera.burst.BurstMetadataSerializer
import com.candidroll.app.camera.burst.DarkroomProcessingQueue
import com.candidroll.app.camera.burst.RawBurstCapture
import com.candidroll.app.camera.effects.FilmEffectProcessor
import com.candidroll.app.data.local.AppPreferences
import com.candidroll.app.data.local.FilmPhotoEntity
import com.candidroll.app.data.local.FilmRollDao
import com.candidroll.app.data.local.FilmRollEntity
import com.candidroll.app.data.model.AspectRatioMask
import com.candidroll.app.data.model.FilmStock
import com.candidroll.app.data.model.FlashModeOption
import com.candidroll.app.data.model.FocalFrameLine
import com.candidroll.app.data.model.MergeMode
import com.candidroll.app.data.model.PrintFrameStyle
import com.candidroll.app.data.model.QuartzDateColor
import com.candidroll.app.data.model.QuartzDateFormat
import com.candidroll.app.data.model.RollStatus
import com.candidroll.app.data.quota.AchievementMilestone
import com.candidroll.app.data.quota.QuotaAndAchievementsManager
import com.candidroll.app.data.quota.ShotTelemetryEvent
import com.candidroll.app.worker.DevelopScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class BurstProcessingTelemetry(
    val captureLatencyMs: Long,
    val bestFrameIndex: Int,
    val mergeNote: String,
    val frameScores: List<BurstFrameDebugInfo>
)

sealed class CaptureOutcome {
    data class ShotQueued(
        val roll: FilmRollEntity,
        val rollCompleted: Boolean,
        val captureLatencyMs: Long,
        val newlyUnlockedMilestones: List<AchievementMilestone>
    ) : CaptureOutcome()

    data object RollFullOrLocked : CaptureOutcome()
    data class Error(val message: String) : CaptureOutcome()
}

private data class CapturePipelineConfig(
    val dateStampEnabled: Boolean,
    val quartzDateColor: QuartzDateColor,
    val quartzDateFormat: QuartzDateFormat,
    val aspectRatioMask: AspectRatioMask,
    val focalFrameLine: FocalFrameLine,
    val mergeMode: MergeMode,
    val gpsLocation: Location?
)

class FilmRollRepository(
    private val context: Context,
    private val dao: FilmRollDao,
    private val preferences: AppPreferences,
    private val quotaManager: QuotaAndAchievementsManager,
    private val burstAnalyzer: BurstAnalyzer,
    private val burstMerger: BurstMerger,
    private val effectProcessor: FilmEffectProcessor,
    private val darkroomQueue: DarkroomProcessingQueue,
    private val galleryExporter: GalleryExporter,
    private val scheduler: DevelopScheduler
) {
    private val captureMutex = Mutex()

    private val _latestTelemetry = MutableStateFlow<BurstProcessingTelemetry?>(null)
    val latestTelemetry: StateFlow<BurstProcessingTelemetry?> = _latestTelemetry.asStateFlow()

    val pendingDarkroomCount: StateFlow<Int> = darkroomQueue.pendingCount

    fun observeAllRolls(): Flow<List<FilmRollEntity>> = dao.observeAllRolls()

    fun observeActiveRoll(): Flow<FilmRollEntity?> = dao.observeActiveRoll()

    fun observeRollById(rollId: String): Flow<FilmRollEntity?> = dao.observeRollById(rollId)

    /**
     * Enforces the 9:00 AM darkroom lock at the data layer unless PIN-verified
     * Instant Shot-to-Photo is enabled in Developer Mode.
     */
    fun observeUnlockedPhotos(rollId: String): Flow<List<FilmPhotoEntity>> {
        return combine(
            dao.observeRollById(rollId),
            dao.observePhotosForRoll(rollId),
            preferences.instantShotToPhotoEnabled
        ) { roll, photos, instantBypass ->
            if (roll != null && (roll.isUnlocked(System.currentTimeMillis()) || instantBypass)) {
                photos
            } else {
                emptyList()
            }
        }
    }

    suspend fun getUnlockedPhotos(rollId: String): List<FilmPhotoEntity> = withContext(Dispatchers.IO) {
        darkroomQueue.awaitIdle()
        val roll = dao.getRollById(rollId) ?: return@withContext emptyList()
        val instantBypass = preferences.instantShotToPhotoEnabled.first()
        if (!roll.isUnlocked(System.currentTimeMillis()) && !instantBypass) {
            return@withContext emptyList()
        }
        dao.getPhotosForRoll(rollId)
    }

    suspend fun ensureInitialRollExists() = withContext(Dispatchers.IO) {
        quotaManager.syncWeeklyRolloverIfNeeded()
        captureMutex.withLock {
            if (dao.getRollCount() == 0) {
                val initialRoll = FilmRollEntity(
                    rollId = UUID.randomUUID().toString(),
                    rollNumber = 1,
                    filmStock = FilmStock.WARM_DAYLIGHT_400,
                    shotCount = 0,
                    maxShots = FilmRollEntity.MAX_ROLL_SHOTS,
                    status = RollStatus.ACTIVE,
                    createdAt = System.currentTimeMillis(),
                    frameStyle = FilmStock.WARM_DAYLIGHT_400.defaultFrameStyle
                )
                dao.insertRoll(initialRoll)
            }
        }
    }

    suspend fun loadNewRoll(
        filmStock: FilmStock,
        frameStyle: PrintFrameStyle = filmStock.defaultFrameStyle
    ): FilmRollEntity = withContext(Dispatchers.IO) {
        captureMutex.withLock {
            val instantBypass = preferences.instantShotToPhotoEnabled.first()
            val unlockAll = preferences.unlockAllCameras.first()
            val currentActive = dao.getActiveRoll()
            if (currentActive != null) {
                if (currentActive.shotCount == 0) {
                    val updated = currentActive.copy(
                        filmStock = filmStock,
                        frameStyle = frameStyle
                    )
                    dao.updateRoll(updated)
                    return@withLock updated
                } else {
                    sealRollInternal(currentActive, instantDevelop = instantBypass)
                }
            }

            if (!instantBypass && !unlockAll) {
                quotaManager.tryConsumeRollFromQuota()
            }

            val nextNumber = dao.getNextRollNumber()
            val newRoll = FilmRollEntity(
                rollId = UUID.randomUUID().toString(),
                rollNumber = nextNumber,
                filmStock = filmStock,
                shotCount = 0,
                maxShots = FilmRollEntity.MAX_ROLL_SHOTS,
                status = RollStatus.ACTIVE,
                createdAt = System.currentTimeMillis(),
                frameStyle = frameStyle
            )
            dao.insertRoll(newRoll)
            newRoll
        }
    }

    suspend fun updateActiveRollFrameStyle(frameStyle: PrintFrameStyle) = withContext(Dispatchers.IO) {
        captureMutex.withLock {
            val active = dao.getActiveRoll() ?: return@withLock
            dao.updateRoll(active.copy(frameStyle = frameStyle))
        }
    }

    /**
     * Fast ZSL shutter path: immediately reserves the exposure counter in Room,
     * handles roll sealing/milestones, and hands the 3-frame snapshot to the
     * single-worker Dispatchers.Default darkroom queue without blocking the UI.
     */
    suspend fun captureZslAndEnqueueDarkroom(
        burstBatch: BurstCaptureManager.BurstCaptureBatch,
        isFrontCamera: Boolean,
        isLandscape: Boolean = false,
        evAdjusted: Boolean = false,
        selfTimerSeconds: Int = 0,
        flashMode: FlashModeOption = FlashModeOption.AUTO,
        thumbWheelUsed: Boolean = false
    ): CaptureOutcome = withContext(Dispatchers.IO) {
        if (burstBatch.frames.isEmpty()) {
            return@withContext CaptureOutcome.Error("Camera warming up — no frame available")
        }

        val capturedAt = System.currentTimeMillis()
        val pipelineConfig = CapturePipelineConfig(
            dateStampEnabled = preferences.dateStampEnabled.first(),
            quartzDateColor = preferences.quartzDateColor.first(),
            quartzDateFormat = preferences.quartzDateFormat.first(),
            aspectRatioMask = preferences.aspectRatioMask.first(),
            focalFrameLine = preferences.focalFrameLine.first(),
            mergeMode = preferences.mergeMode.first(),
            gpsLocation = if (preferences.saveGpsExif.first()) resolveLastKnownLocation() else null
        )

        val reservedRoll: FilmRollEntity
        val nextShotNumber: Int
        val isLastShot: Boolean
        val unlockedFromShot: MutableList<AchievementMilestone>

        captureMutex.withLock {
            val activeRoll = dao.getActiveRoll() ?: return@withContext CaptureOutcome.RollFullOrLocked
            if (activeRoll.status != RollStatus.ACTIVE || activeRoll.shotCount >= activeRoll.maxShots) {
                return@withContext CaptureOutcome.RollFullOrLocked
            }

            nextShotNumber = activeRoll.shotCount + 1
            val instantBypass = preferences.instantShotToPhotoEnabled.first()

            unlockedFromShot = quotaManager.recordShotCaptured(
                ShotTelemetryEvent(
                    filmStock = activeRoll.filmStock,
                    capturedAtMillis = capturedAt,
                    flashMode = flashMode,
                    selfTimerSeconds = selfTimerSeconds,
                    isLandscape = isLandscape,
                    evAdjusted = evAdjusted,
                    focalFrameLine = pipelineConfig.focalFrameLine,
                    aspectRatioMask = pipelineConfig.aspectRatioMask,
                    thumbWheelUsed = thumbWheelUsed
                )
            ).toMutableList()

            isLastShot = nextShotNumber >= activeRoll.maxShots
            reservedRoll = if (isLastShot) {
                val sealed = activeRoll.copy(shotCount = nextShotNumber)
                val finalized = sealRollInternal(sealed, instantDevelop = instantBypass)
                if (finalized.status == RollStatus.DEVELOPED) {
                    unlockedFromShot.addAll(
                        quotaManager.recordRollDeveloped(finalized.shotCount, finalized.maxShots)
                    )
                }
                finalized
            } else {
                val progressed = activeRoll.copy(shotCount = nextShotNumber)
                dao.updateRoll(progressed)
                progressed
            }
        }

        darkroomQueue.enqueue {
            processDarkroomJob(
                rollSnapshot = reservedRoll,
                shotNumber = nextShotNumber,
                capturedAt = capturedAt,
                burstBatch = burstBatch,
                isFrontCamera = isFrontCamera,
                config = pipelineConfig
            )
        }

        CaptureOutcome.ShotQueued(
            roll = reservedRoll,
            rollCompleted = isLastShot,
            captureLatencyMs = burstBatch.latencyMs,
            newlyUnlockedMilestones = unlockedFromShot
        )
    }

    private suspend fun processDarkroomJob(
        rollSnapshot: FilmRollEntity,
        shotNumber: Int,
        capturedAt: Long,
        burstBatch: BurstCaptureManager.BurstCaptureBatch,
        isFrontCamera: Boolean,
        config: CapturePipelineConfig
    ) {
        val rollDir = File(context.filesDir, "rolls/${rollSnapshot.rollId}").apply {
            if (!exists()) mkdirs()
        }
        val outputFile = File(
            rollDir,
            "frame_${shotNumber.toString().padStart(2, '0')}.jpg"
        )
        val burstDir = File(
            rollDir,
            "burst_${shotNumber.toString().padStart(2, '0')}"
        )

        try {
            val samples = burstAnalyzer.analyzeFrames(burstBatch.frames)
            if (samples.isEmpty()) return

            val mergeResult = burstMerger.mergeBurst(
                samples = samples,
                isFrontCamera = isFrontCamera,
                captureLatencyMs = burstBatch.latencyMs,
                mergeMode = config.mergeMode
            )

            withContext(Dispatchers.IO) {
                effectProcessor.applyEffectAndSaveArgb(
                    argbPixels = mergeResult.mergedArgb,
                    width = mergeResult.width,
                    height = mergeResult.height,
                    filmStock = rollSnapshot.filmStock,
                    frameStyle = rollSnapshot.frameStyle,
                    dateStampEnabled = config.dateStampEnabled,
                    quartzDateColor = config.quartzDateColor,
                    quartzDateFormat = config.quartzDateFormat,
                    aspectRatioMask = config.aspectRatioMask,
                    focalFrameLine = config.focalFrameLine,
                    gpsLocation = config.gpsLocation,
                    capturedAtMillis = capturedAt,
                    shotNumber = shotNumber,
                    outputFile = outputFile
                )

                val savedDebugInfos = saveBurstAlternates(
                    frames = burstBatch.frames,
                    scoreInfos = mergeResult.frameScores,
                    burstDir = burstDir,
                    isFrontCamera = isFrontCamera
                )

                val metadataJson = BurstMetadataSerializer.encode(
                    captureLatencyMs = mergeResult.captureLatencyMs,
                    mergeNote = mergeResult.mergeNote,
                    frames = savedDebugInfos
                )

                val photoEntity = FilmPhotoEntity(
                    photoId = UUID.randomUUID().toString(),
                    rollId = rollSnapshot.rollId,
                    shotNumber = shotNumber,
                    filePath = outputFile.absolutePath,
                    capturedAt = capturedAt,
                    burstMetadataJson = metadataJson,
                    selectedBurstIndex = mergeResult.bestFrameIndex,
                    wasBurstMerged = mergeResult.wasMerged
                )

                captureMutex.withLock {
                    if (dao.getRollById(rollSnapshot.rollId) == null) {
                        if (outputFile.exists()) outputFile.delete()
                        if (burstDir.exists()) burstDir.deleteRecursively()
                        return@withLock
                    }
                    dao.insertPhoto(photoEntity)
                }

                _latestTelemetry.value = BurstProcessingTelemetry(
                    captureLatencyMs = mergeResult.captureLatencyMs,
                    bestFrameIndex = mergeResult.bestFrameIndex,
                    mergeNote = mergeResult.mergeNote,
                    frameScores = savedDebugInfos
                )
            }
        } catch (_: Exception) {
            if (outputFile.exists()) outputFile.delete()
            if (burstDir.exists()) burstDir.deleteRecursively()
        }
    }

    private fun saveBurstAlternates(
        frames: List<RawBurstCapture>,
        scoreInfos: List<BurstFrameDebugInfo>,
        burstDir: File,
        isFrontCamera: Boolean
    ): List<BurstFrameDebugInfo> {
        if (frames.size <= 1) return scoreInfos
        burstDir.mkdirs()
        return scoreInfos.map { info ->
            val raw = frames.firstOrNull { it.index == info.index }
            if (raw == null) {
                info
            } else {
                val altFile = File(burstDir, "alt_${info.index}.jpg")
                val oriented = BurstMerger.rotateAndMirrorArgb(
                    src = raw.argb,
                    width = raw.width,
                    height = raw.height,
                    rotationDegrees = raw.rotationDegrees,
                    mirrorHorizontal = isFrontCamera
                )
                val fullBmp = Bitmap.createBitmap(oriented.width, oriented.height, Bitmap.Config.ARGB_8888)
                fullBmp.setPixels(oriented.argb, 0, oriented.width, 0, 0, oriented.width, oriented.height)

                val maxSide = max(oriented.width, oriented.height)
                val finalBmp = if (maxSide > 1280) {
                    val scale = 1280f / maxSide.toFloat()
                    val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(fullBmp, targetW, targetH, true).also {
                        if (it !== fullBmp) fullBmp.recycle()
                    }
                } else {
                    fullBmp
                }

                try {
                    FileOutputStream(altFile).use { out ->
                        finalBmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
                        out.flush()
                    }
                    info.copy(alternateFilePath = altFile.absolutePath)
                } finally {
                    finalBmp.recycle()
                }
            }
        }
    }

    suspend fun swapBestBurstShot(
        photoId: String,
        targetBurstIndex: Int,
        dateStampEnabled: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val dateColor = preferences.quartzDateColor.first()
        val dateFormat = preferences.quartzDateFormat.first()
        val aspectMask = preferences.aspectRatioMask.first()
        val focalLine = preferences.focalFrameLine.first()

        captureMutex.withLock {
            if (targetBurstIndex < 0) return@withLock false
            val photo = dao.getPhotoById(photoId) ?: return@withLock false
            val roll = dao.getRollById(photo.rollId) ?: return@withLock false
            val metadata = BurstMetadataSerializer.decode(photo.burstMetadataJson) ?: return@withLock false
            val targetFrame = metadata.frames.getOrNull(targetBurstIndex)
                ?.takeIf { it.index == targetBurstIndex }
                ?: metadata.frames.firstOrNull { it.index == targetBurstIndex }
                ?: return@withLock false
            val altPath = targetFrame.alternateFilePath ?: return@withLock false
            val altFile = File(altPath)
            if (!altFile.exists() || !altFile.isFile || altFile.length() == 0L) return@withLock false

            val rollDir = File(context.filesDir, "rolls/${roll.rollId}").apply { mkdirs() }
            val newOutput = File(
                rollDir,
                "frame_${photo.shotNumber.toString().padStart(2, '0')}_b${targetBurstIndex}_${System.currentTimeMillis()}.jpg"
            )
            try {
                effectProcessor.reprocessAlternateJpeg(
                    alternateJpegFile = altFile,
                    filmStock = roll.filmStock,
                    frameStyle = roll.frameStyle,
                    dateStampEnabled = dateStampEnabled,
                    quartzDateColor = dateColor,
                    quartzDateFormat = dateFormat,
                    aspectRatioMask = aspectMask,
                    focalFrameLine = focalLine,
                    capturedAtMillis = photo.capturedAt,
                    shotNumber = photo.shotNumber,
                    outputFile = newOutput
                )
            } catch (_: Throwable) {
                if (newOutput.exists()) newOutput.delete()
                return@withLock false
            }

            if (!newOutput.exists() || newOutput.length() == 0L) {
                if (newOutput.exists()) newOutput.delete()
                return@withLock false
            }

            val oldFile = File(photo.filePath)
            if (oldFile.exists() && oldFile.absolutePath != newOutput.absolutePath) {
                oldFile.delete()
            }

            dao.updatePhoto(
                photo.copy(
                    filePath = newOutput.absolutePath,
                    selectedBurstIndex = targetBurstIndex,
                    wasBurstMerged = false
                )
            )
            true
        }
    }

    suspend fun sealRollEarly(rollId: String): FilmRollEntity? = withContext(Dispatchers.IO) {
        captureMutex.withLock {
            val roll = dao.getRollById(rollId) ?: return@withLock null
            if (roll.status != RollStatus.ACTIVE || roll.shotCount <= 0) {
                return@withLock null
            }
            val instantBypass = preferences.instantShotToPhotoEnabled.first()
            val sealed = sealRollInternal(roll, instantDevelop = instantBypass)
            if (sealed.status == RollStatus.DEVELOPED) {
                quotaManager.recordRollDeveloped(sealed.shotCount, sealed.maxShots, sealedEarly = true)
            }
            sealed
        }
    }

    private suspend fun sealRollInternal(
        roll: FilmRollEntity,
        instantDevelop: Boolean
    ): FilmRollEntity {
        val now = System.currentTimeMillis()
        if (instantDevelop) {
            val developed = roll.copy(
                status = RollStatus.DEVELOPED,
                sealedAt = now,
                unlockTimestamp = now
            )
            dao.updateRoll(developed)
            scheduler.cancelScheduledNotification(developed.rollId)
            return developed
        }

        val unlockAt = calculateNext9AmRevealMillis(now)
        val sealed = roll.copy(
            status = RollStatus.DEVELOPING,
            sealedAt = now,
            unlockTimestamp = unlockAt
        )
        dao.updateRoll(sealed)
        scheduler.scheduleRollUnlockNotification(
            rollId = sealed.rollId,
            rollNumber = sealed.rollNumber,
            filmStockName = sealed.filmStock.displayName,
            shotCount = sealed.shotCount,
            unlockTimestamp = unlockAt
        )
        return sealed
    }

    suspend fun forceDevelopAllPendingRolls(): Int = withContext(Dispatchers.IO) {
        darkroomQueue.awaitIdle()
        captureMutex.withLock {
            val now = System.currentTimeMillis()
            var count = 0
            val developing = dao.getDevelopingRolls()
            for (roll in developing) {
                val developed = roll.copy(
                    status = RollStatus.DEVELOPED,
                    sealedAt = roll.sealedAt ?: now,
                    unlockTimestamp = now
                )
                dao.updateRoll(developed)
                scheduler.cancelScheduledNotification(roll.rollId)
                quotaManager.recordRollDeveloped(
                    shotCount = developed.shotCount,
                    maxShots = developed.maxShots,
                    sealedEarly = developed.shotCount < developed.maxShots
                )
                count++
            }
            val active = dao.getActiveRoll()
            if (active != null && active.shotCount > 0) {
                val developed = active.copy(
                    status = RollStatus.DEVELOPED,
                    sealedAt = now,
                    unlockTimestamp = now
                )
                dao.updateRoll(developed)
                scheduler.cancelScheduledNotification(active.rollId)
                quotaManager.recordRollDeveloped(
                    shotCount = developed.shotCount,
                    maxShots = developed.maxShots,
                    sealedEarly = developed.shotCount < developed.maxShots
                )
                count++
            }
            count
        }
    }

    suspend fun syncUnlockedRolls() = withContext(Dispatchers.IO) {
        quotaManager.syncWeeklyRolloverIfNeeded()
        val now = System.currentTimeMillis()
        val autoSave = preferences.autoSaveToGalleryAt9Am.first()
        val developingRolls = dao.getDevelopingRolls()
        for (roll in developingRolls) {
            val unlockAt = roll.unlockTimestamp ?: continue
            if (now >= unlockAt) {
                val updated = roll.copy(status = RollStatus.DEVELOPED)
                dao.updateRoll(updated)
                quotaManager.recordRollDeveloped(
                    shotCount = updated.shotCount,
                    maxShots = updated.maxShots,
                    sealedEarly = updated.shotCount < updated.maxShots
                )
                if (autoSave) {
                    val photos = dao.getPhotosForRoll(updated.rollId)
                    val res = galleryExporter.saveRollToGallery(updated, photos)
                    quotaManager.recordPrintsExported(res.savedCount)
                }
            }
        }
    }

    suspend fun markRollDevelopedIfReady(rollId: String): FilmRollEntity? = withContext(Dispatchers.IO) {
        val roll = dao.getRollById(rollId) ?: return@withContext null
        val now = System.currentTimeMillis()
        val unlockAt = roll.unlockTimestamp ?: return@withContext roll
        if (roll.status == RollStatus.DEVELOPING && now >= unlockAt) {
            val updated = roll.copy(status = RollStatus.DEVELOPED)
            dao.updateRoll(updated)
            quotaManager.recordRollDeveloped(
                shotCount = updated.shotCount,
                maxShots = updated.maxShots,
                sealedEarly = updated.shotCount < updated.maxShots
            )
            if (preferences.autoSaveToGalleryAt9Am.first()) {
                val photos = dao.getPhotosForRoll(updated.rollId)
                val res = galleryExporter.saveRollToGallery(updated, photos)
                quotaManager.recordPrintsExported(res.savedCount)
            }
            updated
        } else {
            roll
        }
    }

    suspend fun recordPrintsExported(count: Int): List<AchievementMilestone> =
        quotaManager.recordPrintsExported(count)

    suspend fun deleteRoll(rollId: String): FilmRollEntity? = withContext(Dispatchers.IO) {
        captureMutex.withLock {
            val existing = dao.getRollById(rollId) ?: return@withLock null
            val wasActive = existing.status == RollStatus.ACTIVE

            scheduler.cancelScheduledNotification(rollId)
            dao.deleteRoll(rollId)

            val rollDir = File(context.filesDir, "rolls/$rollId")
            if (rollDir.exists()) {
                rollDir.deleteRecursively()
            }

            if (wasActive && dao.getActiveRoll() == null) {
                val instantBypass = preferences.instantShotToPhotoEnabled.first()
                val unlockAll = preferences.unlockAllCameras.first()
                val canAutoLoad = instantBypass || unlockAll || quotaManager.hasAvailableQuota()
                if (canAutoLoad) {
                    val nextNum = dao.getNextRollNumber()
                    val replacement = FilmRollEntity(
                        rollId = UUID.randomUUID().toString(),
                        rollNumber = nextNum,
                        filmStock = existing.filmStock,
                        shotCount = 0,
                        maxShots = FilmRollEntity.MAX_ROLL_SHOTS,
                        status = RollStatus.ACTIVE,
                        createdAt = System.currentTimeMillis(),
                        frameStyle = existing.frameStyle
                    )
                    dao.insertRoll(replacement)
                    return@withLock replacement
                }
            }
            null
        }
    }

    suspend fun deleteSinglePhoto(photoId: String): Boolean = withContext(Dispatchers.IO) {
        captureMutex.withLock {
            val photo = dao.getPhotoById(photoId) ?: return@withLock false
            val file = File(photo.filePath)
            if (file.exists()) file.delete()

            val burstDir = File(
                context.filesDir,
                "rolls/${photo.rollId}/burst_${photo.shotNumber.toString().padStart(2, '0')}"
            )
            if (burstDir.exists()) burstDir.deleteRecursively()

            dao.deletePhotoById(photoId)

            val roll = dao.getRollById(photo.rollId)
            if (roll != null && roll.shotCount > 0) {
                val remainingCount = dao.getPhotosForRoll(roll.rollId).size
                dao.updateRoll(roll.copy(shotCount = remainingCount))
            }
            true
        }
    }

    @Suppress("MissingPermission")
    private fun resolveLastKnownLocation(): Location? {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return null

        return try {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return null
            val providers = listOf(
                LocationManager.FUSED_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers.firstNotNullOfOrNull { provider ->
                try {
                    manager.getLastKnownLocation(provider)
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        /**
         * Schedules darkroom reveal for 9:00 AM (LocalTime.of(9, 0)),
         * enforcing a minimum 6-hour development window.
         */
        fun calculateNext9AmRevealMillis(
            nowMillis: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long {
            val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
            val minUnlockZoned = nowZoned.plusHours(6)
            var candidate = nowZoned.toLocalDate()
                .atTime(LocalTime.of(9, 0))
                .atZone(zoneId)
            while (candidate.isBefore(minUnlockZoned)) {
                candidate = candidate.plusDays(1)
            }
            return candidate.toInstant().toEpochMilli()
        }
    }
}
