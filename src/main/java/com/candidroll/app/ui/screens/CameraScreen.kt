package com.candidroll.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.util.Range
import android.util.Size
import android.view.OrientationEventListener
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.candidroll.app.data.local.FilmRollEntity
import com.candidroll.app.data.model.AspectRatioMask
import com.candidroll.app.data.model.CameraFamily
import com.candidroll.app.data.model.CompositionOverlayMode
import com.candidroll.app.data.model.FilmStock
import com.candidroll.app.data.model.FlashModeOption
import com.candidroll.app.data.model.FocalFrameLine
import com.candidroll.app.data.model.GoldenSpiralOrientation
import com.candidroll.app.data.model.QuartzDateColor
import com.candidroll.app.data.model.QuartzDateFormat
import com.candidroll.app.data.model.ResolutionTier
import com.candidroll.app.data.model.RollStatus
import com.candidroll.app.ui.components.CameraBodySwitcherPill
import com.candidroll.app.ui.components.HardwareDialButton
import com.candidroll.app.ui.components.LeatheretteChassisBackground
import com.candidroll.app.ui.components.MechanicalCounter
import com.candidroll.app.ui.components.TactileShutterButton
import com.candidroll.app.ui.components.ThumbWheelAdvanceControl
import com.candidroll.app.ui.theme.CandidColors
import com.candidroll.app.ui.viewmodel.BurstHudTelemetry
import com.candidroll.app.ui.viewmodel.CameraUiState
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    activeRoll: FilmRollEntity?,
    uiState: CameraUiState,
    dateStampEnabled: Boolean,
    quartzDateColor: QuartzDateColor,
    quartzDateFormat: QuartzDateFormat,
    shutterHapticsEnabled: Boolean,
    thumbWheelAdvanceEnabled: Boolean,
    thumbWheelHapticsEnabled: Boolean,
    gridOverlayEnabled: Boolean,
    compositionGuidesEnabled: Boolean,
    compositionOverlayMode: CompositionOverlayMode,
    goldenSpiralOrientation: GoldenSpiralOrientation,
    focalFrameLine: FocalFrameLine,
    aspectRatioMask: AspectRatioMask,
    flashMode: FlashModeOption,
    burstHudEnabled: Boolean,
    resolutionTier: ResolutionTier,
    zslAnalyzer: ImageAnalysis.Analyzer,
    zslAnalysisExecutor: Executor,
    onResetZslBuffer: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onCycleFocalFrameLine: () -> Unit,
    onToggleLens: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleCompositionGuides: () -> Unit,
    onCycleCompositionOverlay: () -> Unit,
    onCycleSpiralOrientation: () -> Unit,
    onToggleDateStamp: () -> Unit,
    onCompleteFilmWind: () -> Unit,
    onTriggerShutter: (Camera?, Boolean, Boolean) -> Unit,
    onCaptureError: (String) -> Unit,
    onOpenCameraBag: () -> Unit,
    onOpenMilestones: () -> Unit,
    onOpenSealEarlyDialog: () -> Unit,
    onOpenRollsTab: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val isSystemLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val remainingShots = activeRoll?.remainingShots ?: 0
    val shotCount = activeRoll?.shotCount ?: 0
    val maxShots = activeRoll?.maxShots ?: FilmRollEntity.MAX_ROLL_SHOTS
    val currentStock = activeRoll?.filmStock ?: FilmStock.WARM_DAYLIGHT_400
    val canShoot = activeRoll != null &&
        activeRoll.status == RollStatus.ACTIVE &&
        remainingShots > 0 &&
        hasCameraPermission

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageAnalysisRef by remember { mutableStateOf<ImageAnalysis?>(null) }

    // Physical orientation tracking for orientation-aware HUD & EXIF/ImageAnalysis rotation
    var targetSurfaceRotation by remember { mutableIntStateOf(Surface.ROTATION_0) }
    var targetHudAngle by remember { mutableFloatStateOf(0f) }
    var isPhysicallyLandscape by remember { mutableStateOf(isSystemLandscape) }

    DisposableEffect(context, isSystemLandscape) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                when {
                    orientation >= 330 || orientation <= 30 -> {
                        targetSurfaceRotation = Surface.ROTATION_0
                        targetHudAngle = 0f
                        isPhysicallyLandscape = isSystemLandscape
                    }
                    orientation in 60..120 -> {
                        targetSurfaceRotation = Surface.ROTATION_270
                        targetHudAngle = if (isSystemLandscape) 0f else -90f
                        isPhysicallyLandscape = true
                    }
                    orientation in 150..210 -> {
                        targetSurfaceRotation = Surface.ROTATION_180
                        targetHudAngle = if (isSystemLandscape) 0f else 180f
                        isPhysicallyLandscape = isSystemLandscape
                    }
                    orientation in 240..300 -> {
                        targetSurfaceRotation = Surface.ROTATION_90
                        targetHudAngle = if (isSystemLandscape) 0f else 90f
                        isPhysicallyLandscape = true
                    }
                }
            }
        }
        if (listener.canDetectOrientation()) {
            listener.enable()
        }
        onDispose {
            listener.disable()
        }
    }

    LaunchedEffect(targetSurfaceRotation, imageAnalysisRef) {
        imageAnalysisRef?.targetRotation = targetSurfaceRotation
    }

    val hudRotation by animateFloatAsState(
        targetValue = targetHudAngle,
        animationSpec = tween(durationMillis = 220),
        label = "hudOrientation"
    )

    // CameraX lens & EV state
    var minZoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(4f) }
    var currentZoomRatio by remember { mutableFloatStateOf(1f) }
    var showZoomRuler by remember { mutableStateOf(false) }

    var evRange by remember { mutableStateOf(Range(0, 0)) }
    var currentEvIndex by remember { mutableIntStateOf(0) }
    var evStep by remember { mutableFloatStateOf(0.5f) }
    var showManualEvBar by remember { mutableStateOf(false) }

    // Tap-to-focus state
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var focusTriggerId by remember { mutableIntStateOf(0) }
    var focusStatusLabel by remember { mutableStateOf("AUTO") }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(showZoomRuler, currentZoomRatio) {
        if (showZoomRuler) {
            delay(1500L)
            showZoomRuler = false
        }
    }

    LaunchedEffect(focusTriggerId) {
        if (focusTriggerId > 0) {
            delay(3200L)
            focusTapOffset = null
            focusStatusLabel = "AUTO"
        }
    }

    if (hasCameraPermission && canShoot) {
        DisposableEffect(lifecycleOwner, uiState.isFrontCamera, resolutionTier) {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            val mainExecutor = ContextCompat.getMainExecutor(context)
            var providerRef: ProcessCameraProvider? = null

            onResetZslBuffer()

            cameraProviderFuture.addListener(
                {
                    try {
                        val provider = cameraProviderFuture.get()
                        providerRef = provider

                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(resolutionTier.maxLongEdgePx, resolutionTier.maxLongEdgePx),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                                )
                            )
                            .build()
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                            .setResolutionSelector(resolutionSelector)
                            .build()
                            .also { useCase ->
                                useCase.targetRotation = targetSurfaceRotation
                                useCase.setAnalyzer(zslAnalysisExecutor, zslAnalyzer)
                            }
                        imageAnalysisRef = analysis

                        val selector = if (uiState.isFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }

                        provider.unbindAll()
                        val camera = provider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            analysis
                        )
                        boundCamera = camera

                        val exposureState = camera.cameraInfo.exposureState
                        evRange = exposureState.exposureCompensationRange
                        currentEvIndex = exposureState.exposureCompensationIndex
                        evStep = exposureState.exposureCompensationStep.toFloat()
                    } catch (e: Exception) {
                        onCaptureError("Camera unavailable: ${e.message ?: "unknown error"}")
                    }
                },
                mainExecutor
            )

            onDispose {
                onCancelTimer()
                zslAnalysisExecutor.execute { onResetZslBuffer() }
                val toUnbind = providerRef
                imageAnalysisRef = null
                boundCamera = null
                if (toUnbind != null) {
                    mainExecutor.execute {
                        try {
                            toUnbind.unbindAll()
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(boundCamera, lifecycleOwner) {
        val cam = boundCamera
        if (cam == null) {
            onDispose {}
        } else {
            val zoomObserver = Observer<ZoomState> { state ->
                minZoomRatio = state.minZoomRatio
                maxZoomRatio = state.maxZoomRatio
                currentZoomRatio = state.zoomRatio
            }
            cam.cameraInfo.zoomState.observe(lifecycleOwner, zoomObserver)
            onDispose {
                cam.cameraInfo.zoomState.removeObserver(zoomObserver)
            }
        }
    }

    val effectiveAspectRatio = remember(currentStock, aspectRatioMask, isSystemLandscape) {
        if (currentStock.family == CameraFamily.POLAROID && aspectRatioMask == AspectRatioMask.RATIO_4_3) {
            currentStock.viewfinderAspectRatio
        } else if (isSystemLandscape) {
            aspectRatioMask.landscapeRatio
        } else {
            aspectRatioMask.portraitRatio
        }
    }

    val triggerCapture = {
        if (!uiState.isCapturing) {
            if (shutterHapticsEnabled && uiState.countdownSecondsLeft == null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onTriggerShutter(
                boundCamera,
                isPhysicallyLandscape || isSystemLandscape,
                currentEvIndex != 0
            )
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        LeatheretteChassisBackground(modifier = Modifier.fillMaxSize())

        if (isSystemLandscape) {
            // Landscape 2-column camera layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TopCameraStrip(
                        activeRoll = activeRoll,
                        currentStock = currentStock,
                        onOpenCameraBag = onOpenCameraBag,
                        onOpenMilestones = onOpenMilestones,
                        onOpenSealEarlyDialog = onOpenSealEarlyDialog
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        ViewfinderBezelBlock(
                            aspectRatio = effectiveAspectRatio,
                            hasCameraPermission = hasCameraPermission,
                            activeRoll = activeRoll,
                            remainingShots = remainingShots,
                            shotCount = shotCount,
                            maxShots = maxShots,
                            currentStock = currentStock,
                            uiState = uiState,
                            flashMode = flashMode,
                            gridOverlayEnabled = gridOverlayEnabled,
                            compositionGuidesEnabled = compositionGuidesEnabled,
                            compositionOverlayMode = compositionOverlayMode,
                            goldenSpiralOrientation = goldenSpiralOrientation,
                            focalFrameLine = focalFrameLine,
                            dateStampEnabled = dateStampEnabled,
                            quartzDateColor = quartzDateColor,
                            quartzDateFormat = quartzDateFormat,
                            burstHudEnabled = burstHudEnabled,
                            boundCamera = boundCamera,
                            previewView = previewView,
                            minZoomRatio = minZoomRatio,
                            maxZoomRatio = maxZoomRatio,
                            currentZoomRatio = currentZoomRatio,
                            showZoomRuler = showZoomRuler,
                            evRange = evRange,
                            currentEvIndex = currentEvIndex,
                            evStep = evStep,
                            focusTapOffset = focusTapOffset,
                            focusTriggerId = focusTriggerId,
                            focusStatusLabel = focusStatusLabel,
                            hudRotation = hudRotation,
                            onShowZoomRuler = { showZoomRuler = true },
                            onFocusTap = { tapOffset, status ->
                                focusTapOffset = tapOffset
                                focusTriggerId++
                                focusStatusLabel = status
                            },
                            onFocusResult = { focusStatusLabel = it },
                            onEvChanged = { newIdx ->
                                currentEvIndex = newIdx
                                focusTriggerId++
                                boundCamera?.cameraControl?.setExposureCompensationIndex(newIdx)
                            },
                            onToggleManualEv = { showManualEvBar = !showManualEvBar },
                            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            onOpenCameraBag = onOpenCameraBag,
                            onOpenRollsTab = onOpenRollsTab,
                            onCancelTimer = onCancelTimer
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 250.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    MechanicalCounter(
                        remainingShots = remainingShots,
                        shotCount = shotCount,
                        maxShots = maxShots
                    )

                    if (showManualEvBar && evRange.upper > evRange.lower) {
                        ManualEvControlStrip(
                            evRange = evRange,
                            currentEvIndex = currentEvIndex,
                            evStep = evStep,
                            onEvChanged = { newIdx ->
                                currentEvIndex = newIdx
                                boundCamera?.cameraControl?.setExposureCompensationIndex(newIdx)
                            }
                        )
                    }

                    CameraQuickMicroPills(
                        focalFrameLine = focalFrameLine,
                        compositionOverlayMode = compositionOverlayMode,
                        dateStampEnabled = dateStampEnabled,
                        evAdjusted = currentEvIndex != 0,
                        showManualEvBar = showManualEvBar,
                        onCycleFocalFrameLine = onCycleFocalFrameLine,
                        onCycleCompositionOverlay = onCycleCompositionOverlay,
                        onCycleSpiralOrientation = onCycleSpiralOrientation,
                        onToggleDateStamp = onToggleDateStamp,
                        onToggleEvBar = { showManualEvBar = !showManualEvBar }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val flashIcon = when (flashMode) {
                            FlashModeOption.AUTO -> Icons.Default.FlashAuto
                            FlashModeOption.ON -> Icons.Default.FlashOn
                            FlashModeOption.OFF -> Icons.Default.FlashOff
                        }
                        HardwareDialButton(
                            icon = flashIcon,
                            label = flashMode.label,
                            active = flashMode == FlashModeOption.ON,
                            iconRotationDegrees = hudRotation,
                            onClick = onCycleFlash
                        )
                        HardwareDialButton(
                            icon = Icons.Default.Timer,
                            label = uiState.selfTimer.label,
                            active = uiState.selfTimer.seconds > 0,
                            iconRotationDegrees = hudRotation,
                            onClick = onCycleTimer
                        )
                        HardwareDialButton(
                            icon = Icons.Default.Cameraswitch,
                            label = if (uiState.isFrontCamera) "FRONT" else "REAR",
                            active = uiState.isFrontCamera,
                            iconRotationDegrees = hudRotation,
                            onClick = onToggleLens
                        )
                    }

                    if (canShoot) {
                        if (thumbWheelAdvanceEnabled && uiState.needsFilmAdvanceWind) {
                            ThumbWheelAdvanceControl(
                                needsWind = true,
                                hapticsEnabled = thumbWheelHapticsEnabled,
                                onAdvanceCompleted = onCompleteFilmWind
                            )
                        } else {
                            TactileShutterButton(
                                enabled = true,
                                isCapturing = uiState.isCapturing,
                                onClick = triggerCapture
                            )
                        }
                    } else {
                        LoadNewRollButton(onClick = onOpenCameraBag)
                    }
                }
            }
        } else {
            // Portrait compact camera chassis
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                TopCameraStrip(
                    activeRoll = activeRoll,
                    currentStock = currentStock,
                    onOpenCameraBag = onOpenCameraBag,
                    onOpenMilestones = onOpenMilestones,
                    onOpenSealEarlyDialog = onOpenSealEarlyDialog
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ViewfinderBezelBlock(
                        aspectRatio = effectiveAspectRatio,
                        hasCameraPermission = hasCameraPermission,
                        activeRoll = activeRoll,
                        remainingShots = remainingShots,
                        shotCount = shotCount,
                        maxShots = maxShots,
                        currentStock = currentStock,
                        uiState = uiState,
                        flashMode = flashMode,
                        gridOverlayEnabled = gridOverlayEnabled,
                        compositionGuidesEnabled = compositionGuidesEnabled,
                        compositionOverlayMode = compositionOverlayMode,
                        goldenSpiralOrientation = goldenSpiralOrientation,
                        focalFrameLine = focalFrameLine,
                        dateStampEnabled = dateStampEnabled,
                        quartzDateColor = quartzDateColor,
                        quartzDateFormat = quartzDateFormat,
                        burstHudEnabled = burstHudEnabled,
                        boundCamera = boundCamera,
                        previewView = previewView,
                        minZoomRatio = minZoomRatio,
                        maxZoomRatio = maxZoomRatio,
                        currentZoomRatio = currentZoomRatio,
                        showZoomRuler = showZoomRuler,
                        evRange = evRange,
                        currentEvIndex = currentEvIndex,
                        evStep = evStep,
                        focusTapOffset = focusTapOffset,
                        focusTriggerId = focusTriggerId,
                        focusStatusLabel = focusStatusLabel,
                        hudRotation = hudRotation,
                        onShowZoomRuler = { showZoomRuler = true },
                        onFocusTap = { tapOffset, status ->
                            focusTapOffset = tapOffset
                            focusTriggerId++
                            focusStatusLabel = status
                        },
                        onFocusResult = { focusStatusLabel = it },
                        onEvChanged = { newIdx ->
                            currentEvIndex = newIdx
                            focusTriggerId++
                            boundCamera?.cameraControl?.setExposureCompensationIndex(newIdx)
                        },
                        onToggleManualEv = { showManualEvBar = !showManualEvBar },
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onOpenCameraBag = onOpenCameraBag,
                        onOpenRollsTab = onOpenRollsTab,
                        onCancelTimer = onCancelTimer
                    )
                }

                // Lower Tactile Control Deck
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showManualEvBar && evRange.upper > evRange.lower) {
                        ManualEvControlStrip(
                            evRange = evRange,
                            currentEvIndex = currentEvIndex,
                            evStep = evStep,
                            onEvChanged = { newIdx ->
                                currentEvIndex = newIdx
                                boundCamera?.cameraControl?.setExposureCompensationIndex(newIdx)
                            }
                        )
                    }

                    CameraQuickMicroPills(
                        focalFrameLine = focalFrameLine,
                        compositionOverlayMode = compositionOverlayMode,
                        dateStampEnabled = dateStampEnabled,
                        evAdjusted = currentEvIndex != 0,
                        showManualEvBar = showManualEvBar,
                        onCycleFocalFrameLine = onCycleFocalFrameLine,
                        onCycleCompositionOverlay = onCycleCompositionOverlay,
                        onCycleSpiralOrientation = onCycleSpiralOrientation,
                        onToggleDateStamp = onToggleDateStamp,
                        onToggleEvBar = { showManualEvBar = !showManualEvBar }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val flashIcon = when (flashMode) {
                            FlashModeOption.AUTO -> Icons.Default.FlashAuto
                            FlashModeOption.ON -> Icons.Default.FlashOn
                            FlashModeOption.OFF -> Icons.Default.FlashOff
                        }
                        HardwareDialButton(
                            icon = flashIcon,
                            label = flashMode.label,
                            active = flashMode == FlashModeOption.ON,
                            iconRotationDegrees = hudRotation,
                            onClick = onCycleFlash
                        )
                        HardwareDialButton(
                            icon = Icons.Default.GridOn,
                            label = compositionOverlayMode.shortLabel,
                            active = compositionOverlayMode != CompositionOverlayMode.OFF,
                            iconRotationDegrees = hudRotation,
                            onClick = onCycleCompositionOverlay
                        )

                        MechanicalCounter(
                            remainingShots = remainingShots,
                            shotCount = shotCount,
                            maxShots = maxShots
                        )

                        HardwareDialButton(
                            icon = Icons.Default.Timer,
                            label = uiState.selfTimer.label,
                            active = uiState.selfTimer.seconds > 0,
                            iconRotationDegrees = hudRotation,
                            onClick = onCycleTimer
                        )
                        HardwareDialButton(
                            icon = Icons.Default.Cameraswitch,
                            label = if (uiState.isFrontCamera) "FRONT" else "REAR",
                            active = uiState.isFrontCamera,
                            iconRotationDegrees = hudRotation,
                            onClick = onToggleLens
                        )
                    }

                    if (canShoot) {
                        if (thumbWheelAdvanceEnabled && uiState.needsFilmAdvanceWind) {
                            ThumbWheelAdvanceControl(
                                needsWind = true,
                                hapticsEnabled = thumbWheelHapticsEnabled,
                                onAdvanceCompleted = onCompleteFilmWind
                            )
                        } else {
                            TactileShutterButton(
                                enabled = true,
                                isCapturing = uiState.isCapturing,
                                onClick = triggerCapture
                            )
                        }
                    } else {
                        LoadNewRollButton(onClick = onOpenCameraBag)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopCameraStrip(
    activeRoll: FilmRollEntity?,
    currentStock: FilmStock,
    onOpenCameraBag: () -> Unit,
    onOpenMilestones: () -> Unit,
    onOpenSealEarlyDialog: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CameraBodySwitcherPill(
            filmStock = currentStock,
            onClick = onOpenCameraBag,
            modifier = Modifier.weight(1f, fill = false)
        )

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onOpenMilestones,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(CandidColors.CardSurface)
                    .border(1.dp, CandidColors.BorderSubtle, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Milestones",
                    tint = CandidColors.AmberQuartz,
                    modifier = Modifier.size(17.dp)
                )
            }

            if (activeRoll != null && activeRoll.shotCount > 0) {
                Text(
                    text = "DEVELOP",
                    color = Color.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CandidColors.AmberQuartz)
                        .clickable { onOpenSealEarlyDialog() }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                )
            } else {
                Text(
                    text = "ROLL #${(activeRoll?.rollNumber ?: 1).toString().padStart(2, '0')}",
                    color = CandidColors.MutedSilver,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CandidColors.CardSurface)
                        .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun ViewfinderBezelBlock(
    aspectRatio: Float,
    hasCameraPermission: Boolean,
    activeRoll: FilmRollEntity?,
    remainingShots: Int,
    shotCount: Int,
    maxShots: Int,
    currentStock: FilmStock,
    uiState: CameraUiState,
    flashMode: FlashModeOption,
    gridOverlayEnabled: Boolean,
    compositionGuidesEnabled: Boolean,
    compositionOverlayMode: CompositionOverlayMode,
    goldenSpiralOrientation: GoldenSpiralOrientation,
    focalFrameLine: FocalFrameLine,
    dateStampEnabled: Boolean,
    quartzDateColor: QuartzDateColor,
    quartzDateFormat: QuartzDateFormat,
    burstHudEnabled: Boolean,
    boundCamera: Camera?,
    previewView: PreviewView,
    minZoomRatio: Float,
    maxZoomRatio: Float,
    currentZoomRatio: Float,
    showZoomRuler: Boolean,
    evRange: Range<Int>,
    currentEvIndex: Int,
    evStep: Float,
    focusTapOffset: Offset?,
    focusTriggerId: Int,
    focusStatusLabel: String,
    hudRotation: Float,
    onShowZoomRuler: () -> Unit,
    onFocusTap: (Offset, String) -> Unit,
    onFocusResult: (String) -> Unit,
    onEvChanged: (Int) -> Unit,
    onToggleManualEv: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenCameraBag: () -> Unit,
    onOpenRollsTab: () -> Unit,
    onCancelTimer: () -> Unit
) {
    val context = LocalContext.current

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val containerRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else aspectRatio
        val frameModifier = if (containerRatio > aspectRatio) {
            Modifier
                .height(maxHeight)
                .aspectRatio(aspectRatio)
        } else {
            Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
        }
        Box(
            modifier = frameModifier
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF3E3E48),
                            Color(0xFF1D1D23),
                            Color(0xFF31313B)
                        )
                    )
                )
                .border(1.5.dp, CandidColors.BrushedMetalLight, RoundedCornerShape(20.dp))
                .padding(8.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color.Black)
                    .border(1.dp, Color(0xFF060608), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                val boxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
                val boxHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

                when {
                    !hasCameraPermission -> {
                        CameraPermissionPrompt(onGrantClick = onRequestPermission)
                    }

                    activeRoll == null || remainingShots <= 0 -> {
                        EmptyOrFinishedRollOverlay(
                            hasFinishedRoll = activeRoll != null,
                            onLoadNewRoll = onOpenCameraBag,
                            onViewRolls = onOpenRollsTab
                        )
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(onOpenRollsTab) {
                                    var dragSum = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { dragSum = 0f },
                                        onDragEnd = {
                                            if (dragSum < -110f) {
                                                onOpenRollsTab()
                                            }
                                            dragSum = 0f
                                        },
                                        onHorizontalDrag = { _, delta -> dragSum += delta }
                                    )
                                }
                                .pointerInput(boundCamera) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        val cam = boundCamera ?: return@detectTransformGestures
                                        if (zoom != 1f) {
                                            val target = (currentZoomRatio * zoom)
                                                .coerceIn(minZoomRatio, maxZoomRatio)
                                            cam.cameraControl.setZoomRatio(target)
                                            onShowZoomRuler()
                                        }
                                    }
                                }
                                .pointerInput(boundCamera) {
                                    detectTapGestures { tapOffset ->
                                        val cam = boundCamera ?: return@detectTapGestures
                                        val point = previewView.meteringPointFactory
                                            .createPoint(tapOffset.x, tapOffset.y)
                                        val action = FocusMeteringAction.Builder(
                                            point,
                                            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                        )
                                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                            .build()

                                        onFocusTap(tapOffset, "LOCKING")

                                        val future = cam.cameraControl.startFocusAndMetering(action)
                                        future.addListener(
                                            {
                                                val status = try {
                                                    if (future.get().isFocusSuccessful) "AF LOCKED" else "AF METERED"
                                                } catch (_: Exception) {
                                                    "AF METERED"
                                                }
                                                onFocusResult(status)
                                            },
                                            ContextCompat.getMainExecutor(context)
                                        )
                                    }
                                }
                        ) {
                            AndroidView(
                                factory = { previewView },
                                modifier = Modifier.fillMaxSize()
                            )

                            OpticalViewfinderOverlay(
                                overlayMode = compositionOverlayMode,
                                spiralOrientation = goldenSpiralOrientation,
                                focalFrameLine = focalFrameLine,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Top viewfinder live indicators
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val flashIcon = when (flashMode) {
                                        FlashModeOption.AUTO -> Icons.Default.FlashAuto
                                        FlashModeOption.ON -> Icons.Default.FlashOn
                                        FlashModeOption.OFF -> Icons.Default.FlashOff
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0x88000000))
                                            .border(1.dp, Color(0x44FFFFFF), CircleShape)
                                            .padding(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = flashIcon,
                                            contentDescription = null,
                                            tint = if (flashMode == FlashModeOption.ON) {
                                                CandidColors.AmberQuartz
                                            } else {
                                                Color.White
                                            },
                                            modifier = Modifier
                                                .size(14.dp)
                                                .rotate(hudRotation)
                                        )
                                    }

                                    if (currentEvIndex != 0) {
                                        val evVal = currentEvIndex * evStep
                                        val evSign = if (evVal > 0f) "+" else ""
                                        Text(
                                            text = "EV $evSign${String.format("%.1f", evVal)}",
                                            color = CandidColors.AmberGlow,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0x88000000))
                                                .clickable(onClick = onToggleManualEv)
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }

                                    if (focalFrameLine != FocalFrameLine.NONE) {
                                        Text(
                                            text = focalFrameLine.label.uppercase(),
                                            color = CandidColors.IvoryText,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0x88000000))
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "${shotCount.toString().padStart(2, '0')}/$maxShots",
                                    color = CandidColors.AmberGlow,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0x992A1405))
                                        .border(1.dp, Color(0x55FF6A1A), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            if (burstHudEnabled) {
                                BurstTelemetryHudOverlay(
                                    zoomRatio = currentZoomRatio,
                                    focusStatus = focusStatusLabel,
                                    evIndex = currentEvIndex,
                                    telemetry = uiState.lastBurstHudTelemetry,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 42.dp, start = 10.dp, end = 10.dp)
                                )
                            }

                            val tap = focusTapOffset
                            if (tap != null) {
                                FocusReticleAndEvControl(
                                    tapOffset = tap,
                                    triggerId = focusTriggerId,
                                    boxWidthPx = boxWidthPx,
                                    boxHeightPx = boxHeightPx,
                                    evRange = evRange,
                                    currentEvIndex = currentEvIndex,
                                    onEvChanged = onEvChanged
                                )
                            }

                            // Self-Timer Countdown Overlay (3s / 10s)
                            val secsLeft = uiState.countdownSecondsLeft
                            if (secsLeft != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0x55000000))
                                        .clickable(onClick = onCancelTimer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = secsLeft.toString(),
                                            color = CandidColors.AmberQuartz,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 56.sp,
                                            modifier = Modifier.rotate(hudRotation)
                                        )
                                        Text(
                                            text = "TAP TO CANCEL",
                                            color = CandidColors.IvoryText,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xAA000000))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Bottom-right quartz date preview + bottom-center focal pills / zoom ruler
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (showZoomRuler) {
                                    ZoomRulerBadge(
                                        zoomRatio = currentZoomRatio,
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FocalLengthPillRow(
                                        minZoom = minZoomRatio,
                                        maxZoom = maxZoomRatio,
                                        currentZoom = currentZoomRatio,
                                        onSelectZoom = { target ->
                                            boundCamera?.cameraControl?.setZoomRatio(
                                                target.coerceIn(minZoomRatio, maxZoomRatio)
                                            )
                                            onShowZoomRuler()
                                        }
                                    )

                                    if (dateStampEnabled && currentStock.family != CameraFamily.POLAROID) {
                                        val previewDate = remember(quartzDateFormat) {
                                            LocalDate.now().format(DateTimeFormatter.ofPattern(quartzDateFormat.pattern))
                                        }
                                        val stampTint = when (quartzDateColor) {
                                            QuartzDateColor.CLASSIC_WHITE -> CandidColors.IvoryText
                                            else -> CandidColors.AmberQuartz
                                        }
                                        Text(
                                            text = previewDate,
                                            color = stampTint.copy(alpha = 0.92f),
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            ShutterBlinkOverlay(visible = uiState.showShutterBlink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraQuickMicroPills(
    focalFrameLine: FocalFrameLine,
    compositionOverlayMode: CompositionOverlayMode,
    dateStampEnabled: Boolean,
    evAdjusted: Boolean,
    showManualEvBar: Boolean,
    onCycleFocalFrameLine: () -> Unit,
    onCycleCompositionOverlay: () -> Unit,
    onCycleSpiralOrientation: () -> Unit,
    onToggleDateStamp: () -> Unit,
    onToggleEvBar: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MicroHudPill(
            icon = Icons.Default.CenterFocusWeak,
            text = focalFrameLine.label.uppercase(),
            active = focalFrameLine != FocalFrameLine.NONE,
            onClick = onCycleFocalFrameLine
        )
        Spacer(modifier = Modifier.width(6.dp))
        MicroHudPill(
            icon = Icons.Default.GridOn,
            text = compositionOverlayMode.shortLabel,
            active = compositionOverlayMode != CompositionOverlayMode.OFF,
            onClick = onCycleCompositionOverlay
        )
        if (compositionOverlayMode == CompositionOverlayMode.GOLDEN_SPIRAL) {
            Spacer(modifier = Modifier.width(6.dp))
            MicroHudPill(
                icon = Icons.Default.Cameraswitch,
                text = "FLIP",
                active = true,
                onClick = onCycleSpiralOrientation
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        MicroHudPill(
            icon = Icons.Default.Exposure,
            text = "EV",
            active = showManualEvBar || evAdjusted,
            onClick = onToggleEvBar
        )
        Spacer(modifier = Modifier.width(6.dp))
        MicroHudPill(
            icon = Icons.Default.CalendarToday,
            text = if (dateStampEnabled) "DATE" else "NO DATE",
            active = dateStampEnabled,
            onClick = onToggleDateStamp
        )
    }
}

@Composable
private fun MicroHudPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Color(0x33FF6A1A) else CandidColors.CardSurface)
            .border(
                1.dp,
                if (active) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = if (active) CandidColors.AmberQuartz else CandidColors.MutedSilver,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = text,
            color = if (active) CandidColors.AmberGlow else CandidColors.MutedSilver,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            softWrap = false,
            maxLines = 1
        )
    }
}

@Composable
private fun ManualEvControlStrip(
    evRange: Range<Int>,
    currentEvIndex: Int,
    evStep: Float,
    onEvChanged: (Int) -> Unit
) {
    val evVal = currentEvIndex * evStep
    val evSign = if (evVal > 0f) "+" else ""
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CandidColors.RecessedSurface)
            .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "EV $evSign${String.format("%.1f", evVal)}",
            color = CandidColors.AmberGlow,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            softWrap = false
        )
        Slider(
            value = currentEvIndex.toFloat(),
            onValueChange = { onEvChanged(it.roundToInt()) },
            valueRange = evRange.lower.toFloat()..evRange.upper.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = CandidColors.AmberQuartz,
                activeTrackColor = CandidColors.AmberQuartz,
                inactiveTrackColor = CandidColors.BorderSubtle
            ),
            modifier = Modifier
                .weight(1f)
                .height(26.dp)
        )
        if (currentEvIndex != 0) {
            Text(
                text = "RST",
                color = CandidColors.MutedSilver,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onEvChanged(0) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun LoadNewRollButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = CandidColors.AmberQuartz,
            contentColor = Color.Black
        ),
        shape = RoundedCornerShape(50),
        modifier = Modifier.height(52.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = "LOAD NEW FILM ROLL",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            softWrap = false
        )
    }
}

@Composable
private fun ShutterBlinkOverlay(visible: Boolean) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 40)),
        exit = fadeOut(animationSpec = tween(durationMillis = 120))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        )
    }
}

@Composable
private fun FocalLengthPillRow(
    minZoom: Float,
    maxZoom: Float,
    currentZoom: Float,
    onSelectZoom: (Float) -> Unit
) {
    val presets = remember(minZoom, maxZoom) {
        buildList {
            if (minZoom <= 0.72f) add(0.6f to "0.6x")
            add(1.0f to "1x")
            if (maxZoom >= 2.0f) add(2.0f to "2x")
            if (maxZoom >= 3.0f) add(3.0f to "3x")
        }
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x99000000))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEach { (ratio, label) ->
            val selected = abs(currentZoom - ratio) < 0.18f
            Text(
                text = label,
                color = if (selected) Color.Black else CandidColors.IvoryText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) CandidColors.AmberQuartz else Color.Transparent)
                    .clickable { onSelectZoom(ratio) }
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun ZoomRulerBadge(
    zoomRatio: Float,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xBB0B0B0D))
            .border(1.dp, CandidColors.AmberQuartz.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "| | |  ${String.format("%.1f", zoomRatio)}x  | | |",
            color = CandidColors.AmberGlow,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun FocusReticleAndEvControl(
    tapOffset: Offset,
    triggerId: Int,
    boxWidthPx: Float,
    boxHeightPx: Float,
    evRange: Range<Int>,
    currentEvIndex: Int,
    onEvChanged: (Int) -> Unit
) {
    val density = LocalDensity.current
    val reticleSizePx = with(density) { 64.dp.toPx() }
    var animTarget by remember(triggerId) { mutableFloatStateOf(1.32f) }
    LaunchedEffect(triggerId) {
        animTarget = 1.0f
    }
    val scale by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 220),
        label = "focusReticleScale"
    )

    val clampedX = tapOffset.x.coerceIn(reticleSizePx / 2f, (boxWidthPx - reticleSizePx / 2f).coerceAtLeast(reticleSizePx / 2f))
    val clampedY = tapOffset.y.coerceIn(reticleSizePx / 2f, (boxHeightPx - reticleSizePx / 2f).coerceAtLeast(reticleSizePx / 2f))

    Canvas(
        modifier = Modifier
            .offset {
                IntOffset(
                    (clampedX - reticleSizePx / 2f).roundToInt(),
                    (clampedY - reticleSizePx / 2f).roundToInt()
                )
            }
            .size(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        val w = size.width
        val h = size.height
        val len = w * 0.28f
        val stroke = 2.dp.toPx()
        val color = CandidColors.AmberQuartz

        drawLine(color, Offset(0f, 0f), Offset(len, 0f), stroke)
        drawLine(color, Offset(0f, 0f), Offset(0f, len), stroke)
        drawLine(color, Offset(w, 0f), Offset(w - len, 0f), stroke)
        drawLine(color, Offset(w, 0f), Offset(w, len), stroke)
        drawLine(color, Offset(0f, h), Offset(len, h), stroke)
        drawLine(color, Offset(0f, h), Offset(0f, h - len), stroke)
        drawLine(color, Offset(w, h), Offset(w - len, h), stroke)
        drawLine(color, Offset(w, h), Offset(w, h - len), stroke)
        drawCircle(color.copy(alpha = 0.8f), radius = 2.5.dp.toPx(), center = Offset(w / 2f, h / 2f))
    }

    if (evRange.upper > evRange.lower) {
        val sliderOffsetX = if (clampedX + reticleSizePx > boxWidthPx - with(density) { 46.dp.toPx() }) {
            clampedX - reticleSizePx / 2f - with(density) { 38.dp.toPx() }
        } else {
            clampedX + reticleSizePx / 2f + with(density) { 6.dp.toPx() }
        }
        val sliderHeightPx = with(density) { 120.dp.toPx() }
        val sliderOffsetY = (clampedY - sliderHeightPx / 2f)
            .coerceIn(12f, (boxHeightPx - sliderHeightPx - 12f).coerceAtLeast(12f))

        Column(
            modifier = Modifier
                .offset {
                    IntOffset(sliderOffsetX.roundToInt(), sliderOffsetY.roundToInt())
                }
                .width(34.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xAA0B0B0D))
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.WbSunny,
                contentDescription = "Exposure EV",
                tint = CandidColors.AmberQuartz,
                modifier = Modifier.size(13.dp)
            )
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 96.dp),
                contentAlignment = Alignment.Center
            ) {
                Slider(
                    value = currentEvIndex.toFloat(),
                    onValueChange = { onEvChanged(it.roundToInt()) },
                    valueRange = evRange.lower.toFloat()..evRange.upper.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = CandidColors.AmberQuartz,
                        activeTrackColor = CandidColors.AmberQuartz,
                        inactiveTrackColor = Color(0x55FFFFFF)
                    ),
                    modifier = Modifier
                        .requiredWidth(96.dp)
                        .graphicsLayer {
                            rotationZ = -90f
                            transformOrigin = TransformOrigin.Center
                        }
                )
            }
        }
    }
}

@Composable
private fun BurstTelemetryHudOverlay(
    zoomRatio: Float,
    focusStatus: String,
    evIndex: Int,
    telemetry: BurstHudTelemetry?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xAA07070A))
            .border(1.dp, CandidColors.AmberQuartz.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "HUD • ZOOM ${String.format("%.1f", zoomRatio)}x • $focusStatus • EV $evIndex",
            color = CandidColors.AmberGlow,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            maxLines = 1
        )
        if (telemetry != null) {
            val scoreText = telemetry.frameScores.joinToString(" | ") { info ->
                val star = if (info.index == telemetry.bestFrameIndex) "*" else ""
                "${info.sharpnessScore.roundToInt()}$star"
            }
            Text(
                text = "ZSL ${telemetry.captureLatencyMs}ms • LAP [$scoreText] • ${telemetry.mergeNote}",
                color = CandidColors.IvoryText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                maxLines = 1
            )
        } else {
            Text(
                text = "ZSL READY (3-FRAME ALIGN + BIT-SHIFT MERGE)",
                color = CandidColors.MutedSilver,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OpticalViewfinderOverlay(
    overlayMode: CompositionOverlayMode,
    spiralOrientation: GoldenSpiralOrientation,
    focalFrameLine: FocalFrameLine,
    modifier: Modifier = Modifier
) {
    val spiralPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val margin = w * 0.08f
        val bracketLen = w * 0.08f
        val stroke = 1.5.dp.toPx()
        val lineColor = Color(0x99FFFFFF)

        // Corner frame brackets
        drawLine(lineColor, Offset(margin, margin), Offset(margin + bracketLen, margin), stroke)
        drawLine(lineColor, Offset(margin, margin), Offset(margin, margin + bracketLen), stroke)
        drawLine(lineColor, Offset(w - margin, margin), Offset(w - margin - bracketLen, margin), stroke)
        drawLine(lineColor, Offset(w - margin, margin), Offset(w - margin, margin + bracketLen), stroke)
        drawLine(lineColor, Offset(margin, h - margin), Offset(margin + bracketLen, h - margin), stroke)
        drawLine(lineColor, Offset(margin, h - margin), Offset(margin, h - margin - bracketLen), stroke)
        drawLine(lineColor, Offset(w - margin, h - margin), Offset(w - margin - bracketLen, h - margin), stroke)
        drawLine(lineColor, Offset(w - margin, h - margin), Offset(w - margin, h - margin - bracketLen), stroke)

        // Focal-length bright-line crop frame (28mm / 35mm / 50mm)
        if (focalFrameLine != FocalFrameLine.NONE) {
            val frac = focalFrameLine.cropFraction
            val fw = w * frac
            val fh = h * frac
            val left = (w - fw) / 2f
            val top = (h - fh) / 2f
            val right = left + fw
            val bottom = top + fh
            val brightColor = Color(0xCCFFD6A6)
            val brightStroke = 1.4.dp.toPx()
            val tick = fw * 0.12f

            // Dim outside crop area slightly
            drawRect(Color(0x38000000), Offset(0f, 0f), ComposeSize(w, top))
            drawRect(Color(0x38000000), Offset(0f, bottom), ComposeSize(w, h - bottom))
            drawRect(Color(0x38000000), Offset(0f, top), ComposeSize(left, fh))
            drawRect(Color(0x38000000), Offset(right, top), ComposeSize(w - right, fh))

            // Rangefinder corner frame lines
            drawLine(brightColor, Offset(left, top), Offset(left + tick, top), brightStroke)
            drawLine(brightColor, Offset(left, top), Offset(left, top + tick), brightStroke)
            drawLine(brightColor, Offset(right, top), Offset(right - tick, top), brightStroke)
            drawLine(brightColor, Offset(right, top), Offset(right, top + tick), brightStroke)
            drawLine(brightColor, Offset(left, bottom), Offset(left + tick, bottom), brightStroke)
            drawLine(brightColor, Offset(left, bottom), Offset(left, bottom - tick), brightStroke)
            drawLine(brightColor, Offset(right, bottom), Offset(right - tick, bottom), brightStroke)
            drawLine(brightColor, Offset(right, bottom), Offset(right, bottom - tick), brightStroke)
        }

        val guideStroke = 1.15.dp.toPx()
        val shadowStroke = guideStroke + 1.dp.toPx()
        val guideColor = Color(0x88FFFFFF)
        val shadowColor = Color(0x44000000)

        fun DrawScope.drawContrastedLine(start: Offset, end: Offset) {
            drawLine(shadowColor, start, end, shadowStroke, cap = StrokeCap.Round)
            drawLine(guideColor, start, end, guideStroke, cap = StrokeCap.Round)
        }

        when (overlayMode) {
            CompositionOverlayMode.OFF -> Unit

            CompositionOverlayMode.PLUS_GUIDES -> {
                val cx = w / 2f
                val cy = h / 2f
                val crossSize = 8.dp.toPx()
                drawContrastedLine(Offset(cx - crossSize, cy), Offset(cx + crossSize, cy))
                drawContrastedLine(Offset(cx, cy - crossSize), Offset(cx, cy + crossSize))

                val plusArm = 5.dp.toPx()
                val edgePad = 14.dp.toPx()
                val points = listOf(
                    Offset(cx, edgePad),
                    Offset(cx, h - edgePad),
                    Offset(edgePad, cy),
                    Offset(w - edgePad, cy)
                )
                for (pt in points) {
                    drawContrastedLine(Offset(pt.x - plusArm, pt.y), Offset(pt.x + plusArm, pt.y))
                    drawContrastedLine(Offset(pt.x, pt.y - plusArm), Offset(pt.x, pt.y + plusArm))
                }
            }

            CompositionOverlayMode.RULE_OF_THIRDS -> {
                drawContrastedLine(Offset(w / 3f, 0f), Offset(w / 3f, h))
                drawContrastedLine(Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h))
                drawContrastedLine(Offset(0f, h / 3f), Offset(w, h / 3f))
                drawContrastedLine(Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f))
            }

            CompositionOverlayMode.GOLDEN_RATIO -> {
                // 1 : 0.618 : 1 proportions => 1 / 2.618034 = 0.381966 and 1.618034 / 2.618034 = 0.618034
                val r1 = 0.381966f
                val r2 = 0.618034f
                drawContrastedLine(Offset(w * r1, 0f), Offset(w * r1, h))
                drawContrastedLine(Offset(w * r2, 0f), Offset(w * r2, h))
                drawContrastedLine(Offset(0f, h * r1), Offset(w, h * r1))
                drawContrastedLine(Offset(0f, h * r2), Offset(w, h * r2))
            }

            CompositionOverlayMode.GOLDEN_SPIRAL -> {
                buildGoldenSpiralPath(spiralPath, w, h)
                val (sx, sy) = when (spiralOrientation) {
                    GoldenSpiralOrientation.BOTTOM_RIGHT -> 1f to 1f
                    GoldenSpiralOrientation.BOTTOM_LEFT -> -1f to 1f
                    GoldenSpiralOrientation.TOP_LEFT -> -1f to -1f
                    GoldenSpiralOrientation.TOP_RIGHT -> 1f to -1f
                }
                withTransform({
                    scale(scaleX = sx, scaleY = sy, pivot = Offset(w / 2f, h / 2f))
                }) {
                    drawPath(
                        path = spiralPath,
                        color = shadowColor,
                        style = Stroke(width = shadowStroke, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = spiralPath,
                        color = guideColor,
                        style = Stroke(width = guideStroke, cap = StrokeCap.Round)
                    )
                }
            }

            CompositionOverlayMode.CENTER_DIAGONALS -> {
                drawContrastedLine(Offset(0f, 0f), Offset(w, h))
                drawContrastedLine(Offset(w, 0f), Offset(0f, h))
                val cx = w / 2f
                val cy = h / 2f
                val crossSize = 10.dp.toPx()
                drawContrastedLine(Offset(cx - crossSize, cy), Offset(cx + crossSize, cy))
                drawContrastedLine(Offset(cx, cy - crossSize), Offset(cx, cy + crossSize))
            }
        }
    }
}

private fun buildGoldenSpiralPath(path: Path, width: Float, height: Float) {
    path.reset()
    if (width <= 0f || height <= 0f) return
    val phiInv = 0.618034f
    val k = 0.552285f
    var left = 0f
    var top = 0f
    var right = width
    var bottom = height

    path.moveTo(left, bottom)
    for (step in 0 until 8) {
        val curW = right - left
        val curH = bottom - top
        if (curW < 2f || curH < 2f) break
        when (step % 4) {
            0 -> {
                val subW = curW * phiInv
                path.cubicTo(
                    left, bottom - curH * k,
                    left + subW * (1f - k), top,
                    left + subW, top
                )
                left += subW
            }
            1 -> {
                val subH = curH * phiInv
                path.cubicTo(
                    left + curW * k, top,
                    right, top + subH * (1f - k),
                    right, top + subH
                )
                top += subH
            }
            2 -> {
                val subW = curW * phiInv
                path.cubicTo(
                    right, top + curH * k,
                    right - subW * (1f - k), bottom,
                    right - subW, bottom
                )
                right -= subW
            }
            else -> {
                val subH = curH * phiInv
                path.cubicTo(
                    right - curW * k, bottom,
                    left, bottom - subH * (1f - k),
                    left, bottom - subH
                )
                bottom -= subH
            }
        }
    }
}

@Composable
private fun CameraPermissionPrompt(onGrantClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.PhotoCamera,
            contentDescription = null,
            tint = CandidColors.AmberQuartz,
            modifier = Modifier.size(38.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "CAMERA ACCESS REQUIRED",
            color = CandidColors.IvoryText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Grant camera access to shoot through the optical viewfinder.",
            color = CandidColors.MutedSilver,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onGrantClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = CandidColors.AmberQuartz,
                contentColor = Color.Black
            )
        ) {
            Text("ENABLE CAMERA", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyOrFinishedRollOverlay(
    hasFinishedRoll: Boolean,
    onLoadNewRoll: () -> Unit,
    onViewRolls: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E12))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.HourglassTop,
            contentDescription = null,
            tint = CandidColors.AmberQuartz,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (hasFinishedRoll) "ROLL COMPLETE (0 / 24)" else "SHUTTER LOCKED",
            color = CandidColors.IvoryText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Your roll is sealed in the darkroom until 9:00 AM. Load a fresh roll to keep shooting.",
            color = CandidColors.MutedSilver,
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onViewRolls) {
            Text(
                text = "VIEW ROLLS",
                color = CandidColors.IvoryText,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onLoadNewRoll,
            colors = ButtonDefaults.buttonColors(
                containerColor = CandidColors.AmberQuartz,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = "LOAD ROLL",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}
