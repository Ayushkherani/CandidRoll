package com.candidroll.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.candidroll.app.data.model.PrintFrameStyle
import com.candidroll.app.ui.components.CameraBagBottomSheet
import com.candidroll.app.ui.components.MilestonesBottomSheet
import com.candidroll.app.ui.components.SealRollEarlyDialog
import com.candidroll.app.ui.screens.CameraScreen
import com.candidroll.app.ui.screens.DeleteRollConfirmationDialog
import com.candidroll.app.ui.screens.RollDetailScreen
import com.candidroll.app.ui.screens.RollsScreen
import com.candidroll.app.ui.screens.SettingsScreen
import com.candidroll.app.ui.theme.CandidColors
import com.candidroll.app.ui.theme.CandidRollTheme
import com.candidroll.app.ui.viewmodel.AppTab
import com.candidroll.app.ui.viewmodel.MainViewModel
import com.candidroll.app.worker.RollReadyWorker

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        handleNotificationIntent(intent)

        setContent {
            CandidRollTheme {
                CandidRollRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.syncUnlockedRolls()
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getStringExtra(RollReadyWorker.EXTRA_OPEN_TAB) == RollReadyWorker.TAB_ROLLS) {
            val rollId = intent.getStringExtra(RollReadyWorker.EXTRA_ROLL_ID)
            if (rollId != null) {
                viewModel.openRollDetail(rollId)
            } else {
                viewModel.selectTab(AppTab.ROLLS)
            }
        }
    }
}

@Composable
private fun CandidRollRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val activeRoll by viewModel.activeRoll.collectAsStateWithLifecycle()
    val allRolls by viewModel.allRolls.collectAsStateWithLifecycle()
    val quotaState by viewModel.quotaState.collectAsStateWithLifecycle()
    val dateStampEnabled by viewModel.dateStampEnabled.collectAsStateWithLifecycle()
    val quartzDateColor by viewModel.quartzDateColor.collectAsStateWithLifecycle()
    val quartzDateFormat by viewModel.quartzDateFormat.collectAsStateWithLifecycle()
    val shutterHapticsEnabled by viewModel.shutterHapticsEnabled.collectAsStateWithLifecycle()
    val thumbWheelAdvanceEnabled by viewModel.thumbWheelAdvanceEnabled.collectAsStateWithLifecycle()
    val thumbWheelHapticsEnabled by viewModel.thumbWheelHapticsEnabled.collectAsStateWithLifecycle()
    val shutterSoundProfile by viewModel.shutterSoundProfile.collectAsStateWithLifecycle()
    val gridOverlayEnabled by viewModel.gridOverlayEnabled.collectAsStateWithLifecycle()
    val compositionGuidesEnabled by viewModel.compositionGuidesEnabled.collectAsStateWithLifecycle()
    val compositionOverlayMode by viewModel.compositionOverlayMode.collectAsStateWithLifecycle()
    val goldenSpiralOrientation by viewModel.goldenSpiralOrientation.collectAsStateWithLifecycle()
    val focalFrameLine by viewModel.focalFrameLine.collectAsStateWithLifecycle()
    val mergeMode by viewModel.mergeMode.collectAsStateWithLifecycle()
    val resolutionTier by viewModel.resolutionTier.collectAsStateWithLifecycle()
    val aspectRatioMask by viewModel.aspectRatioMask.collectAsStateWithLifecycle()
    val flashMode by viewModel.flashMode.collectAsStateWithLifecycle()
    val saveGpsExif by viewModel.saveGpsExif.collectAsStateWithLifecycle()
    val autoSaveToGalleryAt9Am by viewModel.autoSaveToGalleryAt9Am.collectAsStateWithLifecycle()
    val revealChimeEnabled by viewModel.revealChimeEnabled.collectAsStateWithLifecycle()
    val isDeveloperUnlocked by viewModel.isDeveloperUnlocked.collectAsStateWithLifecycle()
    val instantShotToPhotoEnabled by viewModel.instantShotToPhotoEnabled.collectAsStateWithLifecycle()
    val unlockAllCameras by viewModel.unlockAllCameras.collectAsStateWithLifecycle()
    val burstHudEnabled by viewModel.burstHudEnabled.collectAsStateWithLifecycle()
    val zslAnalyzer = remember(viewModel) { viewModel.createZslAnalyzer() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        containerColor = CandidColors.DarkroomBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CandidColors.CardSurface,
                    contentColor = CandidColors.IvoryText
                )
            }
        },
        bottomBar = {
            if (uiState.selectedRollDetailId == null) {
                NavigationBar(
                    containerColor = CandidColors.BodySurface,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = uiState.selectedTab == AppTab.CAMERA,
                        onClick = { viewModel.selectTab(AppTab.CAMERA) },
                        icon = { Icon(Icons.Default.CameraAlt, contentDescription = "Camera") },
                        label = {
                            Text(
                                "CAMERA",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CandidColors.AmberQuartz,
                            selectedTextColor = CandidColors.AmberQuartz,
                            unselectedIconColor = CandidColors.MutedSilver,
                            unselectedTextColor = CandidColors.MutedSilver,
                            indicatorColor = Color(0x22FF6A1A)
                        )
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == AppTab.ROLLS,
                        onClick = { viewModel.selectTab(AppTab.ROLLS) },
                        icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = "Rolls") },
                        label = {
                            Text(
                                "ROLLS",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CandidColors.AmberQuartz,
                            selectedTextColor = CandidColors.AmberQuartz,
                            unselectedIconColor = CandidColors.MutedSilver,
                            unselectedTextColor = CandidColors.MutedSilver,
                            indicatorColor = Color(0x22FF6A1A)
                        )
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == AppTab.SETTINGS,
                        onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = {
                            Text(
                                "SETTINGS",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CandidColors.AmberQuartz,
                            selectedTextColor = CandidColors.AmberQuartz,
                            unselectedIconColor = CandidColors.MutedSilver,
                            unselectedTextColor = CandidColors.MutedSilver,
                            indicatorColor = Color(0x22FF6A1A)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CandidColors.DarkroomBg)
                .padding(innerPadding)
        ) {
            val detailRollId = uiState.selectedRollDetailId
            if (detailRollId != null) {
                val detailRoll by viewModel.observeRollById(detailRollId)
                    .collectAsStateWithLifecycle(initialValue = null)
                val detailPhotos by viewModel.observeUnlockedPhotos(detailRollId)
                    .collectAsStateWithLifecycle(initialValue = emptyList())

                RollDetailScreen(
                    roll = detailRoll,
                    photos = detailPhotos,
                    instantBypassEnabled = instantShotToPhotoEnabled,
                    isExporting = uiState.isExportingGallery,
                    onBack = viewModel::closeRollDetail,
                    onSaveAllToGallery = viewModel::saveAllToGallery,
                    onSaveSingleToGallery = viewModel::saveSinglePhotoToGallery,
                    onSwapBestBurstShot = viewModel::swapBestBurstShot,
                    onDeleteSinglePhoto = viewModel::deleteSinglePhoto
                )
            } else {
                AnimatedContent(
                    targetState = uiState.selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(120)) togetherWith
                            fadeOut(animationSpec = tween(120))
                    },
                    label = "tabSwitch"
                ) { tab ->
                when (tab) {
                    AppTab.CAMERA -> {
                        CameraScreen(
                            activeRoll = activeRoll,
                            uiState = uiState,
                            dateStampEnabled = dateStampEnabled,
                            quartzDateColor = quartzDateColor,
                            quartzDateFormat = quartzDateFormat,
                            shutterHapticsEnabled = shutterHapticsEnabled,
                            thumbWheelAdvanceEnabled = thumbWheelAdvanceEnabled,
                            thumbWheelHapticsEnabled = thumbWheelHapticsEnabled,
                            gridOverlayEnabled = gridOverlayEnabled,
                            compositionGuidesEnabled = compositionGuidesEnabled,
                            compositionOverlayMode = compositionOverlayMode,
                            goldenSpiralOrientation = goldenSpiralOrientation,
                            focalFrameLine = focalFrameLine,
                            aspectRatioMask = aspectRatioMask,
                            flashMode = flashMode,
                            burstHudEnabled = burstHudEnabled,
                            resolutionTier = resolutionTier,
                            zslAnalyzer = zslAnalyzer,
                            zslAnalysisExecutor = viewModel.zslAnalysisExecutor,
                            onResetZslBuffer = viewModel::resetZslBuffer,
                            onCycleFlash = viewModel::cycleFlashMode,
                            onCycleTimer = viewModel::cycleSelfTimer,
                            onCancelTimer = viewModel::cancelSelfTimer,
                            onCycleFocalFrameLine = viewModel::cycleFocalFrameLine,
                            onToggleLens = viewModel::toggleCameraLens,
                            onToggleGrid = viewModel::toggleGridOverlay,
                            onToggleCompositionGuides = viewModel::toggleCompositionGuides,
                            onCycleCompositionOverlay = viewModel::cycleCompositionOverlayMode,
                            onCycleSpiralOrientation = viewModel::cycleGoldenSpiralOrientation,
                            onToggleDateStamp = viewModel::toggleDateStamp,
                            onCompleteFilmWind = viewModel::completeFilmAdvanceWind,
                            onTriggerShutter = { cam, isLandscape, evAdjusted ->
                                viewModel.triggerShutter(
                                    camera = cam,
                                    isLandscape = isLandscape,
                                    evAdjusted = evAdjusted,
                                    onBeforeRollSeals = { requestNotificationPermissionIfNeeded() }
                                )
                            },
                            onCaptureError = { msg ->
                                viewModel.showBannerMessage(msg)
                            },
                            onOpenCameraBag = { viewModel.setCameraBagVisible(true) },
                            onOpenMilestones = { viewModel.setMilestonesSheetVisible(true) },
                            onOpenSealEarlyDialog = { viewModel.setSealEarlyDialogVisible(true) },
                            onOpenRollsTab = { viewModel.selectTab(AppTab.ROLLS) }
                        )
                    }

                    AppTab.ROLLS -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    var dragSum = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { dragSum = 0f },
                                        onDragEnd = {
                                            when {
                                                dragSum > 110f -> viewModel.selectTab(AppTab.CAMERA)
                                                dragSum < -110f -> viewModel.selectTab(AppTab.SETTINGS)
                                            }
                                            dragSum = 0f
                                        },
                                        onHorizontalDrag = { _, delta -> dragSum += delta }
                                    )
                                }
                        ) {
                            RollsScreen(
                                rolls = allRolls,
                                quotaState = quotaState,
                                instantShotToPhotoEnabled = instantShotToPhotoEnabled,
                                unlockAllCameras = unlockAllCameras,
                                onOpenRollDetail = viewModel::openRollDetail,
                                onLoadNewRoll = { viewModel.setCameraBagVisible(true) },
                                onOpenMilestones = { viewModel.setMilestonesSheetVisible(true) },
                                onSealActiveRollEarly = { viewModel.setSealEarlyDialogVisible(true) },
                                onRequestDeleteRoll = viewModel::requestDeleteRoll,
                                onSyncUnlocked = viewModel::syncUnlockedRolls
                            )
                        }
                    }

                    AppTab.SETTINGS -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    var dragSum = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { dragSum = 0f },
                                        onDragEnd = {
                                            if (dragSum > 110f) {
                                                viewModel.selectTab(AppTab.ROLLS)
                                            }
                                            dragSum = 0f
                                        },
                                        onHorizontalDrag = { _, delta -> dragSum += delta }
                                    )
                                }
                        ) {
                            SettingsScreen(
                                quotaState = quotaState,
                                dateStampEnabled = dateStampEnabled,
                                quartzDateColor = quartzDateColor,
                                quartzDateFormat = quartzDateFormat,
                                shutterHapticsEnabled = shutterHapticsEnabled,
                                thumbWheelAdvanceEnabled = thumbWheelAdvanceEnabled,
                                thumbWheelHapticsEnabled = thumbWheelHapticsEnabled,
                                shutterSoundProfile = shutterSoundProfile,
                                gridOverlayEnabled = gridOverlayEnabled,
                                compositionGuidesEnabled = compositionGuidesEnabled,
                                compositionOverlayMode = compositionOverlayMode,
                                goldenSpiralOrientation = goldenSpiralOrientation,
                                focalFrameLine = focalFrameLine,
                                mergeMode = mergeMode,
                                resolutionTier = resolutionTier,
                                aspectRatioMask = aspectRatioMask,
                                flashMode = flashMode,
                                saveGpsExif = saveGpsExif,
                                autoSaveToGalleryAt9Am = autoSaveToGalleryAt9Am,
                                revealChimeEnabled = revealChimeEnabled,
                                isDeveloperUnlocked = isDeveloperUnlocked,
                                instantShotToPhotoEnabled = instantShotToPhotoEnabled,
                                unlockAllCameras = unlockAllCameras,
                                burstHudEnabled = burstHudEnabled,
                                onToggleDateStamp = viewModel::setDateStampEnabled,
                                onSelectQuartzDateColor = viewModel::setQuartzDateColor,
                                onSelectQuartzDateFormat = viewModel::setQuartzDateFormat,
                                onToggleShutterHaptics = viewModel::setShutterHapticsEnabled,
                                onToggleThumbWheelAdvance = viewModel::setThumbWheelAdvanceEnabled,
                                onToggleThumbWheelHaptics = viewModel::setThumbWheelHapticsEnabled,
                                onSelectShutterSoundProfile = viewModel::setShutterSoundProfile,
                                onToggleGridOverlay = viewModel::setGridOverlayEnabled,
                                onToggleCompositionGuides = viewModel::setCompositionGuidesEnabled,
                                onSelectCompositionOverlay = viewModel::setCompositionOverlayMode,
                                onSelectSpiralOrientation = viewModel::setGoldenSpiralOrientation,
                                onSelectFocalFrameLine = viewModel::setFocalFrameLine,
                                onSelectMergeMode = viewModel::setMergeMode,
                                onSelectResolutionTier = viewModel::setResolutionTier,
                                onSelectAspectRatioMask = viewModel::setAspectRatioMask,
                                onSelectFlashMode = viewModel::setFlashMode,
                                onToggleSaveGpsExif = viewModel::setSaveGpsExif,
                                onToggleAutoSave9Am = viewModel::setAutoSaveToGalleryAt9Am,
                                onToggleRevealChime = viewModel::setRevealChimeEnabled,
                                onOpenMilestones = { viewModel.setMilestonesSheetVisible(true) },
                                onVerifyDeveloperPin = viewModel::verifyDeveloperPin,
                                onLockDeveloperMode = viewModel::lockDeveloperMode,
                                onToggleInstantShotToPhoto = viewModel::setInstantShotToPhoto,
                                onToggleUnlockAllCameras = viewModel::setUnlockAllCameras,
                                onToggleBurstHud = viewModel::setBurstHudEnabled,
                                onForceDevelopAllPending = viewModel::forceDevelopAllPendingRolls,
                                onResetWeeklyRollQuota = viewModel::resetWeeklyRollQuota,
                                onSendTestNotification = viewModel::sendTestDarkroomNotification
                            )
                        }
                    }
                }
                }
            }
        }
    }

    if (uiState.showCameraBagSheet) {
        val current = activeRoll
        CameraBagBottomSheet(
            activeStock = current?.filmStock,
            activeFrameStyle = current?.frameStyle ?: PrintFrameStyle.NONE,
            hasActivePartialRoll = current != null && current.shotCount > 0,
            currentShotCount = current?.shotCount ?: 0,
            unlockAllCameras = unlockAllCameras,
            unlockedRewardStocks = quotaState.unlockedRewardStocks,
            remainingQuota = quotaState.availableRolls,
            onSelectCameraAndStock = { stock ->
                if (current != null && current.shotCount > 0 && !instantShotToPhotoEnabled) {
                    requestNotificationPermissionIfNeeded()
                }
                viewModel.loadNewRoll(stock)
            },
            onSelectFrameStyle = viewModel::updateActiveFrameStyle,
            onDismiss = { viewModel.setCameraBagVisible(false) }
        )
    }

    if (uiState.showMilestonesSheet) {
        MilestonesBottomSheet(
            quotaState = quotaState,
            unlockAllCameras = unlockAllCameras,
            onDismiss = { viewModel.setMilestonesSheetVisible(false) }
        )
    }

    val sealableRoll = activeRoll
    if (uiState.showSealEarlyDialog && sealableRoll != null) {
        SealRollEarlyDialog(
            rollNumber = sealableRoll.rollNumber,
            shotCount = sealableRoll.shotCount,
            maxShots = sealableRoll.maxShots,
            instantDevelopActive = instantShotToPhotoEnabled,
            onConfirm = {
                if (!instantShotToPhotoEnabled) {
                    requestNotificationPermissionIfNeeded()
                }
                viewModel.sealActiveRollEarly()
            },
            onDismiss = { viewModel.setSealEarlyDialogVisible(false) }
        )
    }

    val deleteRollTarget = uiState.pendingDeleteRoll
    if (deleteRollTarget != null) {
        DeleteRollConfirmationDialog(
            roll = deleteRollTarget,
            onConfirm = viewModel::confirmDeleteRoll,
            onDismiss = viewModel::dismissDeleteRoll
        )
    }
}
