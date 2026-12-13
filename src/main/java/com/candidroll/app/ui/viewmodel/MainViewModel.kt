package com.candidroll.app.ui.viewmodel

import android.app.Application
import androidx.camera.core.Camera
import androidx.camera.core.ImageAnalysis
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.candidroll.app.CandidRollApp
import com.candidroll.app.camera.burst.BurstFrameDebugInfo
import com.candidroll.app.data.local.FilmPhotoEntity
import com.candidroll.app.data.local.FilmRollEntity
import com.candidroll.app.data.model.AspectRatioMask
import com.candidroll.app.data.model.CompositionOverlayMode
import com.candidroll.app.data.model.FilmStock
import com.candidroll.app.data.model.FlashModeOption
import com.candidroll.app.data.model.FocalFrameLine
import com.candidroll.app.data.model.GoldenSpiralOrientation
import com.candidroll.app.data.model.MergeMode
import com.candidroll.app.data.model.PrintFrameStyle
import com.candidroll.app.data.model.QuartzDateColor
import com.candidroll.app.data.model.QuartzDateFormat
import com.candidroll.app.data.model.ResolutionTier
import com.candidroll.app.data.model.SelfTimerOption
import com.candidroll.app.data.model.ShutterSoundProfile
import com.candidroll.app.data.quota.QuotaAndMilestonesState
import com.candidroll.app.data.repository.CaptureOutcome
import com.candidroll.app.settings.developer.DeveloperAuthConfig
import com.candidroll.app.worker.RollReadyWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executor

enum class AppTab {
    CAMERA,
    ROLLS,
    SETTINGS;

    fun next(): AppTab = when (this) {
        CAMERA -> ROLLS
        ROLLS -> SETTINGS
        SETTINGS -> SETTINGS
    }

    fun previous(): AppTab = when (this) {
        CAMERA -> CAMERA
        ROLLS -> CAMERA
        SETTINGS -> ROLLS
    }
}

data class BurstHudTelemetry(
    val captureLatencyMs: Long,
    val bestFrameIndex: Int,
    val mergeNote: String,
    val frameScores: List<BurstFrameDebugInfo>
)

data class CameraUiState(
    val selectedTab: AppTab = AppTab.CAMERA,
    val selectedRollDetailId: String? = null,
    val isFrontCamera: Boolean = false,
    val selfTimer: SelfTimerOption = SelfTimerOption.OFF,
    val countdownSecondsLeft: Int? = null,
    val needsFilmAdvanceWind: Boolean = false,
    val isCapturing: Boolean = false,
    val showShutterBlink: Boolean = false,
    val showCameraBagSheet: Boolean = false,
    val showMilestonesSheet: Boolean = false,
    val showSealEarlyDialog: Boolean = false,
    val pendingDeleteRoll: FilmRollEntity? = null,
    val isExportingGallery: Boolean = false,
    val bannerMessage: String? = null,
    val lastBurstHudTelemetry: BurstHudTelemetry? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CandidRollApp
    private val repository = app.repository
    private val preferences = app.preferences
    private val quotaManager = app.quotaManager
    private val burstCaptureManager = app.burstCaptureManager
    private val galleryExporter = app.galleryExporter

    val activeRoll: StateFlow<FilmRollEntity?> = repository.observeActiveRoll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allRolls: StateFlow<List<FilmRollEntity>> = repository.observeAllRolls()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quotaState: StateFlow<QuotaAndMilestonesState> = quotaManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuotaAndMilestonesState())

    val dateStampEnabled: StateFlow<Boolean> = preferences.dateStampEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val quartzDateColor: StateFlow<QuartzDateColor> = preferences.quartzDateColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuartzDateColor.AMBER_LED)

    val quartzDateFormat: StateFlow<QuartzDateFormat> = preferences.quartzDateFormat
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuartzDateFormat.DD_MM_YY)

    val shutterHapticsEnabled: StateFlow<Boolean> = preferences.shutterHapticsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val thumbWheelAdvanceEnabled: StateFlow<Boolean> = preferences.thumbWheelAdvanceEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val thumbWheelHapticsEnabled: StateFlow<Boolean> = preferences.thumbWheelHapticsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val shutterSoundProfile: StateFlow<ShutterSoundProfile> = preferences.shutterSoundProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShutterSoundProfile.MECHANICAL_LEAF)

    val gridOverlayEnabled: StateFlow<Boolean> = preferences.gridOverlayEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val compositionGuidesEnabled: StateFlow<Boolean> = preferences.compositionGuidesEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val compositionOverlayMode: StateFlow<CompositionOverlayMode> = preferences.compositionOverlayMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompositionOverlayMode.PLUS_GUIDES)

    val goldenSpiralOrientation: StateFlow<GoldenSpiralOrientation> = preferences.goldenSpiralOrientation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GoldenSpiralOrientation.BOTTOM_RIGHT)

    val focalFrameLine: StateFlow<FocalFrameLine> = preferences.focalFrameLine
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FocalFrameLine.NONE)

    val mergeMode: StateFlow<MergeMode> = preferences.mergeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MergeMode.AUTO_LOW_LIGHT)

    val resolutionTier: StateFlow<ResolutionTier> = preferences.resolutionTier
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResolutionTier.STANDARD_4MP)

    val aspectRatioMask: StateFlow<AspectRatioMask> = preferences.aspectRatioMask
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AspectRatioMask.RATIO_4_3)

    val flashMode: StateFlow<FlashModeOption> = preferences.flashMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FlashModeOption.AUTO)

    val saveGpsExif: StateFlow<Boolean> = preferences.saveGpsExif
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val autoSaveToGalleryAt9Am: StateFlow<Boolean> = preferences.autoSaveToGalleryAt9Am
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val revealChimeEnabled: StateFlow<Boolean> = preferences.revealChimeEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val isDeveloperUnlocked: StateFlow<Boolean> = preferences.isDeveloperUnlocked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val instantShotToPhotoEnabled: StateFlow<Boolean> = preferences.instantShotToPhotoEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val unlockAllCameras: StateFlow<Boolean> = preferences.unlockAllCameras
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val burstHudEnabled: StateFlow<Boolean> = preferences.burstHudEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val pendingDarkroomCount: StateFlow<Int> = repository.pendingDarkroomCount

    val zslAnalysisExecutor: Executor
        get() = burstCaptureManager.analysisExecutor

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var captureJob: Job? = null
    private var swapBurstJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureInitialRollExists()
            repository.syncUnlockedRolls()
        }
        viewModelScope.launch {
            repository.latestTelemetry.collect { telemetry ->
                if (telemetry != null) {
                    _uiState.update {
                        it.copy(
                            lastBurstHudTelemetry = BurstHudTelemetry(
                                captureLatencyMs = telemetry.captureLatencyMs,
                                bestFrameIndex = telemetry.bestFrameIndex,
                                mergeNote = telemetry.mergeNote,
                                frameScores = telemetry.frameScores
                            )
                        )
                    }
                }
            }
        }
    }

    fun createZslAnalyzer(): ImageAnalysis.Analyzer =
        burstCaptureManager.createAnalyzer { resolutionTier.value }

    fun resetZslBuffer() {
        burstCaptureManager.resetBuffer()
    }

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.CAMERA) {
            cancelSelfTimer()
        }
        _uiState.update {
            it.copy(
                selectedTab = tab,
                selectedRollDetailId = if (tab != AppTab.ROLLS) null else it.selectedRollDetailId
            )
        }
    }

    fun openRollDetail(rollId: String) {
        _uiState.update {
            it.copy(
                selectedTab = AppTab.ROLLS,
                selectedRollDetailId = rollId
            )
        }
    }

    fun closeRollDetail() {
        _uiState.update { it.copy(selectedRollDetailId = null) }
    }

    fun cycleFlashMode() {
        viewModelScope.launch {
            preferences.setFlashMode(flashMode.value.next())
        }
    }

    fun cycleSelfTimer() {
        cancelSelfTimer()
        _uiState.update { it.copy(selfTimer = it.selfTimer.next()) }
    }

    fun cancelSelfTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(countdownSecondsLeft = null) }
    }

    fun cycleFocalFrameLine() {
        viewModelScope.launch {
            preferences.setFocalFrameLine(focalFrameLine.value.next())
        }
    }

    fun toggleCameraLens() {
        cancelSelfTimer()
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun toggleGridOverlay() {
        viewModelScope.launch {
            preferences.setGridOverlayEnabled(!gridOverlayEnabled.value)
        }
    }

    fun toggleCompositionGuides() {
        viewModelScope.launch {
            preferences.setCompositionGuidesEnabled(!compositionGuidesEnabled.value)
        }
    }

    fun cycleCompositionOverlayMode() {
        viewModelScope.launch {
            preferences.setCompositionOverlayMode(compositionOverlayMode.value.next())
        }
    }

    fun cycleGoldenSpiralOrientation() {
        viewModelScope.launch {
            preferences.setGoldenSpiralOrientation(goldenSpiralOrientation.value.next())
        }
    }

    fun toggleDateStamp() {
        viewModelScope.launch {
            preferences.setDateStampEnabled(!dateStampEnabled.value)
        }
    }

    fun completeFilmAdvanceWind() {
        _uiState.update { it.copy(needsFilmAdvanceWind = false) }
    }

    fun setCameraBagVisible(visible: Boolean) {
        if (visible) cancelSelfTimer()
        _uiState.update { it.copy(showCameraBagSheet = visible) }
    }

    fun setMilestonesSheetVisible(visible: Boolean) {
        if (visible) cancelSelfTimer()
        _uiState.update { it.copy(showMilestonesSheet = visible) }
    }

    fun setSealEarlyDialogVisible(visible: Boolean) {
        if (visible) cancelSelfTimer()
        _uiState.update { it.copy(showSealEarlyDialog = visible) }
    }

    fun requestDeleteRoll(roll: FilmRollEntity) {
        _uiState.update { it.copy(pendingDeleteRoll = roll) }
    }

    fun dismissDeleteRoll() {
        _uiState.update { it.copy(pendingDeleteRoll = null) }
    }

    fun confirmDeleteRoll() {
        val roll = _uiState.value.pendingDeleteRoll ?: return
        viewModelScope.launch {
            val replacement = repository.deleteRoll(roll.rollId)
            _uiState.update {
                it.copy(
                    pendingDeleteRoll = null,
                    needsFilmAdvanceWind = false,
                    selectedRollDetailId = if (it.selectedRollDetailId == roll.rollId) null else it.selectedRollDetailId,
                    bannerMessage = if (replacement != null) {
                        "Roll #${roll.rollNumber.toString().padStart(2, '0')} deleted. Loaded Roll #${replacement.rollNumber.toString().padStart(2, '0')}."
                    } else {
                        "Roll #${roll.rollNumber.toString().padStart(2, '0')} permanently deleted."
                    }
                )
            }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun showBannerMessage(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    fun observeRollById(rollId: String): Flow<FilmRollEntity?> = repository.observeRollById(rollId)

    fun observeUnlockedPhotos(rollId: String): Flow<List<FilmPhotoEntity>> =
        repository.observeUnlockedPhotos(rollId)

    fun triggerShutter(
        camera: Camera?,
        isLandscape: Boolean,
        evAdjusted: Boolean,
        onBeforeRollSeals: () -> Unit
    ) {
        if (_uiState.value.isCapturing || captureJob?.isActive == true) return
        if (thumbWheelAdvanceEnabled.value && _uiState.value.needsFilmAdvanceWind) {
            _uiState.update { it.copy(bannerMessage = "Swipe the film thumb-wheel to wind next frame.") }
            return
        }
        val currentRoll = activeRoll.value ?: return
        if (currentRoll.remainingShots <= 0) return

        // If countdown is already running, cancel it cleanly
        if (_uiState.value.countdownSecondsLeft != null) {
            cancelSelfTimer()
            return
        }

        val timerSecs = _uiState.value.selfTimer.seconds
        if (timerSecs <= 0) {
            captureBurstShot(
                camera = camera,
                isLandscape = isLandscape,
                evAdjusted = evAdjusted,
                usedTimerSeconds = 0,
                onBeforeRollSeals = onBeforeRollSeals
            )
            return
        }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (sec in timerSecs downTo 1) {
                _uiState.update { it.copy(countdownSecondsLeft = sec) }
                delay(1000L)
            }
            _uiState.update { it.copy(countdownSecondsLeft = null) }
            if (_uiState.value.selectedTab != AppTab.CAMERA) return@launch
            captureBurstShot(
                camera = camera,
                isLandscape = isLandscape,
                evAdjusted = evAdjusted,
                usedTimerSeconds = timerSecs,
                onBeforeRollSeals = onBeforeRollSeals
            )
        }
    }

    private fun captureBurstShot(
        camera: Camera?,
        isLandscape: Boolean,
        evAdjusted: Boolean,
        usedTimerSeconds: Int,
        onBeforeRollSeals: () -> Unit
    ) {
        if (_uiState.value.isCapturing || captureJob?.isActive == true) return
        if (_uiState.value.selectedTab != AppTab.CAMERA) return
        val currentRoll = activeRoll.value ?: return
        if (currentRoll.remainingShots <= 0) return

        if (currentRoll.shotCount >= currentRoll.maxShots - 1) {
            onBeforeRollSeals()
        }

        val currentFlash = flashMode.value
        val soundProfile = shutterSoundProfile.value
        val shouldUseThumbWheel = thumbWheelAdvanceEnabled.value

        _uiState.update { it.copy(isCapturing = true, showShutterBlink = true) }

        captureJob = viewModelScope.launch {
            var torchTriggered = false
            try {
                val hasFlashUnit = camera?.cameraInfo?.hasFlashUnit() == true && !_uiState.value.isFrontCamera
                if (hasFlashUnit) {
                    val useFill = when (currentFlash) {
                        FlashModeOption.ON -> true
                        FlashModeOption.AUTO -> burstCaptureManager.latestSceneLuma() < 78.0
                        FlashModeOption.OFF -> false
                    }
                    if (useFill) {
                        torchTriggered = true
                        camera?.cameraControl?.enableTorch(true)
                        delay(150L)
                    }
                }

                burstCaptureManager.playShutterSound(soundProfile)

                val blinkJob = launch {
                    delay(125L)
                    _uiState.update { it.copy(showShutterBlink = false) }
                }

                val batch = withContext(Dispatchers.Default) {
                    burstCaptureManager.captureZslBatch()
                }

                if (torchTriggered) {
                    camera?.cameraControl?.enableTorch(false)
                    torchTriggered = false
                }

                if (batch.frames.isEmpty()) {
                    blinkJob.join()
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            bannerMessage = "Camera warming up — try again."
                        )
                    }
                    return@launch
                }

                when (
                    val outcome = repository.captureZslAndEnqueueDarkroom(
                        burstBatch = batch,
                        isFrontCamera = _uiState.value.isFrontCamera,
                        isLandscape = isLandscape,
                        evAdjusted = evAdjusted,
                        selfTimerSeconds = usedTimerSeconds,
                        flashMode = currentFlash,
                        thumbWheelUsed = shouldUseThumbWheel
                    )
                ) {
                    is CaptureOutcome.ShotQueued -> {
                        val unlockedTitle = outcome.newlyUnlockedMilestones.firstOrNull()?.title
                        val msg = when {
                            unlockedTitle != null ->
                                "Milestone unlocked: $unlockedTitle!"
                            outcome.rollCompleted && instantShotToPhotoEnabled.value ->
                                "Roll #${outcome.roll.rollNumber} finished & developing!"
                            outcome.rollCompleted ->
                                "Roll #${outcome.roll.rollNumber} finished (24/24). Developing until 9:00 AM."
                            instantShotToPhotoEnabled.value ->
                                "Instant shot #${outcome.roll.shotCount} queued for Rolls."
                            else -> null
                        }
                        blinkJob.join()
                        _uiState.update {
                            it.copy(
                                isCapturing = false,
                                needsFilmAdvanceWind = shouldUseThumbWheel && !outcome.rollCompleted,
                                bannerMessage = msg ?: it.bannerMessage
                            )
                        }
                    }

                    CaptureOutcome.RollFullOrLocked -> {
                        blinkJob.join()
                        _uiState.update {
                            it.copy(
                                isCapturing = false,
                                bannerMessage = "Roll is full or sealed. Load a new roll to keep shooting."
                            )
                        }
                    }

                    is CaptureOutcome.Error -> {
                        blinkJob.join()
                        _uiState.update {
                            it.copy(
                                isCapturing = false,
                                bannerMessage = outcome.message
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                if (torchTriggered) {
                    try {
                        camera?.cameraControl?.enableTorch(false)
                    } catch (_: Exception) {
                    }
                }
                _uiState.update {
                    it.copy(
                        isCapturing = false,
                        showShutterBlink = false,
                        bannerMessage = "Capture failed: ${e.message ?: "error"}"
                    )
                }
            }
        }
    }

    fun isStockUnlocked(stock: FilmStock): Boolean {
        if (!stock.requiresUnlock || unlockAllCameras.value) return true
        return stock in quotaState.value.unlockedRewardStocks
    }

    fun loadNewRoll(
        filmStock: FilmStock,
        frameStyle: PrintFrameStyle = filmStock.defaultFrameStyle
    ) {
        if (!isStockUnlocked(filmStock)) {
            _uiState.update {
                it.copy(
                    bannerMessage = "${filmStock.displayName} unlocks via Milestones (or Developer Mode)."
                )
            }
            return
        }

        val currentActive = activeRoll.value
        val needsNewRollQuota = (currentActive == null || currentActive.shotCount > 0) &&
            !instantShotToPhotoEnabled.value &&
            !unlockAllCameras.value

        if (needsNewRollQuota && quotaState.value.availableRolls <= 0) {
            _uiState.update {
                it.copy(
                    showCameraBagSheet = false,
                    bannerMessage = "Weekly roll quota reached (3 + unused/2 weekly). Reset in Developer Mode or wait for next week."
                )
            }
            return
        }

        viewModelScope.launch {
            val roll = repository.loadNewRoll(filmStock, frameStyle)
            _uiState.update {
                it.copy(
                    showCameraBagSheet = false,
                    needsFilmAdvanceWind = false,
                    bannerMessage = "Loaded Roll #${roll.rollNumber.toString().padStart(2, '0')}: ${filmStock.displayName}"
                )
            }
        }
    }

    fun updateActiveFrameStyle(frameStyle: PrintFrameStyle) {
        viewModelScope.launch {
            repository.updateActiveRollFrameStyle(frameStyle)
            _uiState.update {
                it.copy(bannerMessage = "Print frame set to ${frameStyle.displayName}")
            }
        }
    }

    fun sealActiveRollEarly() {
        val current = activeRoll.value ?: return
        viewModelScope.launch {
            val sealed = repository.sealRollEarly(current.rollId)
            _uiState.update {
                it.copy(
                    showSealEarlyDialog = false,
                    needsFilmAdvanceWind = false,
                    bannerMessage = when {
                        sealed == null -> "Take at least 1 photo before developing this roll."
                        instantShotToPhotoEnabled.value -> "Roll #${sealed.rollNumber} developed immediately!"
                        else -> "Roll #${sealed.rollNumber} entered darkroom. Unlocks at 9:00 AM."
                    }
                )
            }
        }
    }

    fun syncUnlockedRolls() {
        viewModelScope.launch {
            repository.syncUnlockedRolls()
        }
    }

    // --- Settings Persistence ---

    fun setDateStampEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setDateStampEnabled(enabled) }
    }

    fun setQuartzDateColor(color: QuartzDateColor) {
        viewModelScope.launch { preferences.setQuartzDateColor(color) }
    }

    fun setQuartzDateFormat(format: QuartzDateFormat) {
        viewModelScope.launch { preferences.setQuartzDateFormat(format) }
    }

    fun setShutterHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setShutterHapticsEnabled(enabled) }
    }

    fun setThumbWheelAdvanceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setThumbWheelAdvanceEnabled(enabled)
            if (!enabled) {
                _uiState.update { it.copy(needsFilmAdvanceWind = false) }
            }
        }
    }

    fun setThumbWheelHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setThumbWheelHapticsEnabled(enabled) }
    }

    fun setShutterSoundProfile(profile: ShutterSoundProfile) {
        viewModelScope.launch { preferences.setShutterSoundProfile(profile) }
    }

    fun setGridOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setGridOverlayEnabled(enabled) }
    }

    fun setCompositionGuidesEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setCompositionGuidesEnabled(enabled) }
    }

    fun setCompositionOverlayMode(mode: CompositionOverlayMode) {
        viewModelScope.launch { preferences.setCompositionOverlayMode(mode) }
    }

    fun setGoldenSpiralOrientation(orientation: GoldenSpiralOrientation) {
        viewModelScope.launch { preferences.setGoldenSpiralOrientation(orientation) }
    }

    fun setFocalFrameLine(frameLine: FocalFrameLine) {
        viewModelScope.launch { preferences.setFocalFrameLine(frameLine) }
    }

    fun setMergeMode(mode: MergeMode) {
        viewModelScope.launch { preferences.setMergeMode(mode) }
    }

    fun setResolutionTier(tier: ResolutionTier) {
        viewModelScope.launch { preferences.setResolutionTier(tier) }
    }

    fun setAspectRatioMask(mask: AspectRatioMask) {
        viewModelScope.launch { preferences.setAspectRatioMask(mask) }
    }

    fun setFlashMode(mode: FlashModeOption) {
        viewModelScope.launch { preferences.setFlashMode(mode) }
    }

    fun setSaveGpsExif(enabled: Boolean) {
        viewModelScope.launch { preferences.setSaveGpsExif(enabled) }
    }

    fun setAutoSaveToGalleryAt9Am(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoSaveToGalleryAt9Am(enabled) }
    }

    fun setRevealChimeEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setRevealChimeEnabled(enabled) }
    }

    // --- PIN-Protected Developer Mode ---

    fun verifyDeveloperPin(pin: String): Boolean {
        return if (pin == DeveloperAuthConfig.DEV_PIN) {
            viewModelScope.launch {
                preferences.setDeveloperUnlocked(true)
            }
            true
        } else {
            false
        }
    }

    fun lockDeveloperMode() {
        viewModelScope.launch {
            preferences.setDeveloperUnlocked(false)
            _uiState.update { it.copy(bannerMessage = "Developer Mode locked") }
        }
    }

    fun setInstantShotToPhoto(enabled: Boolean) {
        viewModelScope.launch { preferences.setInstantShotToPhotoEnabled(enabled) }
    }

    fun setUnlockAllCameras(enabled: Boolean) {
        viewModelScope.launch { preferences.setUnlockAllCameras(enabled) }
    }

    fun setBurstHudEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBurstHudEnabled(enabled) }
    }

    fun forceDevelopAllPendingRolls() {
        viewModelScope.launch {
            val count = repository.forceDevelopAllPendingRolls()
            _uiState.update {
                it.copy(
                    bannerMessage = if (count > 0) {
                        "Developed $count pending roll(s) immediately."
                    } else {
                        "No pending rolls to develop."
                    }
                )
            }
        }
    }

    fun resetWeeklyRollQuota() {
        viewModelScope.launch {
            quotaManager.resetWeeklyRollQuota()
            _uiState.update {
                it.copy(bannerMessage = "Weekly roll quota restored (${DeveloperAuthConfig.BASE_WEEKLY_ROLLS} rolls).")
            }
        }
    }

    fun sendTestDarkroomNotification() {
        val sampleRoll = allRolls.value.firstOrNull()
        val sent = RollReadyWorker.fireDarkroomReadyNotification(
            context = app,
            rollId = sampleRoll?.rollId,
            rollNumber = sampleRoll?.rollNumber ?: 1,
            revealChimeEnabled = revealChimeEnabled.value
        )
        _uiState.update {
            it.copy(
                bannerMessage = if (sent) {
                    "Sent test darkroom notification!"
                } else {
                    "Enable notification permission in Settings to preview alerts."
                }
            )
        }
    }

    fun swapBestBurstShot(photoId: String, targetBurstIndex: Int) {
        if (targetBurstIndex < 0) return
        if (swapBurstJob?.isActive == true) return
        swapBurstJob = viewModelScope.launch(Dispatchers.IO) {
            val ok = repository.swapBestBurstShot(
                photoId = photoId,
                targetBurstIndex = targetBurstIndex,
                dateStampEnabled = dateStampEnabled.value
            )
            _uiState.update {
                it.copy(
                    bannerMessage = if (ok) {
                        "Updated print to Shot ${targetBurstIndex + 1}"
                    } else {
                        "Alternate burst frame unavailable"
                    }
                )
            }
        }
    }

    fun deleteSinglePhoto(photoId: String) {
        viewModelScope.launch {
            val ok = repository.deleteSinglePhoto(photoId)
            _uiState.update {
                it.copy(
                    bannerMessage = if (ok) "Frame deleted" else "Could not delete frame"
                )
            }
        }
    }

    fun saveAllToGallery(roll: FilmRollEntity) {
        if (_uiState.value.isExportingGallery) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingGallery = true) }
            val photos = repository.getUnlockedPhotos(roll.rollId)
            val result = galleryExporter.saveRollToGallery(
                roll = roll,
                photos = photos,
                allowInstantOverride = instantShotToPhotoEnabled.value
            )
            val newly = if (result.savedCount > 0) {
                repository.recordPrintsExported(result.savedCount)
            } else {
                emptyList()
            }
            val unlockNote = newly.firstOrNull()?.let { " • Milestone: ${it.title}!" } ?: ""
            _uiState.update {
                it.copy(
                    isExportingGallery = false,
                    bannerMessage = if (result.totalCount == 0) {
                        "Roll is still locked or has no photos."
                    } else {
                        "Saved ${result.savedCount} of ${result.totalCount} photos to Pictures/CandidRoll$unlockNote"
                    }
                )
            }
        }
    }

    fun saveSinglePhotoToGallery(roll: FilmRollEntity, photo: FilmPhotoEntity) {
        viewModelScope.launch {
            val ok = galleryExporter.saveSinglePhotoToGallery(
                roll = roll,
                photo = photo,
                allowInstantOverride = instantShotToPhotoEnabled.value
            )
            val newly = if (ok) repository.recordPrintsExported(1) else emptyList()
            val unlockNote = newly.firstOrNull()?.let { " • Milestone: ${it.title}!" } ?: ""
            _uiState.update {
                it.copy(
                    bannerMessage = if (ok) {
                        "Frame #${photo.shotNumber.toString().padStart(2, '0')} saved to Gallery$unlockNote"
                    } else {
                        "Could not save photo to Gallery"
                    }
                )
            }
        }
    }
}
