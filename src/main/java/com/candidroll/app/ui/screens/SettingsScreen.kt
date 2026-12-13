package com.candidroll.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.candidroll.app.BuildConfig
import com.candidroll.app.data.model.AspectRatioMask
import com.candidroll.app.data.model.CompositionOverlayMode
import com.candidroll.app.data.model.FlashModeOption
import com.candidroll.app.data.model.FocalFrameLine
import com.candidroll.app.data.model.GoldenSpiralOrientation
import com.candidroll.app.data.model.MergeMode
import com.candidroll.app.data.model.QuartzDateColor
import com.candidroll.app.data.model.QuartzDateFormat
import com.candidroll.app.data.model.ResolutionTier
import com.candidroll.app.data.model.ShutterSoundProfile
import com.candidroll.app.data.quota.QuotaAndMilestonesState
import com.candidroll.app.settings.developer.DeveloperAuthConfig
import com.candidroll.app.ui.theme.CandidColors

@Composable
fun SettingsScreen(
    quotaState: QuotaAndMilestonesState,
    dateStampEnabled: Boolean,
    quartzDateColor: QuartzDateColor,
    quartzDateFormat: QuartzDateFormat,
    shutterHapticsEnabled: Boolean,
    thumbWheelAdvanceEnabled: Boolean,
    thumbWheelHapticsEnabled: Boolean,
    shutterSoundProfile: ShutterSoundProfile,
    gridOverlayEnabled: Boolean,
    compositionGuidesEnabled: Boolean,
    compositionOverlayMode: CompositionOverlayMode,
    goldenSpiralOrientation: GoldenSpiralOrientation,
    focalFrameLine: FocalFrameLine,
    mergeMode: MergeMode,
    resolutionTier: ResolutionTier,
    aspectRatioMask: AspectRatioMask,
    flashMode: FlashModeOption,
    saveGpsExif: Boolean,
    autoSaveToGalleryAt9Am: Boolean,
    revealChimeEnabled: Boolean,
    isDeveloperUnlocked: Boolean,
    instantShotToPhotoEnabled: Boolean,
    unlockAllCameras: Boolean,
    burstHudEnabled: Boolean,
    onToggleDateStamp: (Boolean) -> Unit,
    onSelectQuartzDateColor: (QuartzDateColor) -> Unit,
    onSelectQuartzDateFormat: (QuartzDateFormat) -> Unit,
    onToggleShutterHaptics: (Boolean) -> Unit,
    onToggleThumbWheelAdvance: (Boolean) -> Unit,
    onToggleThumbWheelHaptics: (Boolean) -> Unit,
    onSelectShutterSoundProfile: (ShutterSoundProfile) -> Unit,
    onToggleGridOverlay: (Boolean) -> Unit,
    onToggleCompositionGuides: (Boolean) -> Unit,
    onSelectCompositionOverlay: (CompositionOverlayMode) -> Unit,
    onSelectSpiralOrientation: (GoldenSpiralOrientation) -> Unit,
    onSelectFocalFrameLine: (FocalFrameLine) -> Unit,
    onSelectMergeMode: (MergeMode) -> Unit,
    onSelectResolutionTier: (ResolutionTier) -> Unit,
    onSelectAspectRatioMask: (AspectRatioMask) -> Unit,
    onSelectFlashMode: (FlashModeOption) -> Unit,
    onToggleSaveGpsExif: (Boolean) -> Unit,
    onToggleAutoSave9Am: (Boolean) -> Unit,
    onToggleRevealChime: (Boolean) -> Unit,
    onOpenMilestones: () -> Unit,
    onVerifyDeveloperPin: (String) -> Boolean,
    onLockDeveloperMode: () -> Unit,
    onToggleInstantShotToPhoto: (Boolean) -> Unit,
    onToggleUnlockAllCameras: (Boolean) -> Unit,
    onToggleBurstHud: (Boolean) -> Unit,
    onForceDevelopAllPending: () -> Unit,
    onResetWeeklyRollQuota: () -> Unit,
    onSendTestNotification: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var versionTapCount by remember { mutableIntStateOf(0) }
    var showPinDialog by remember { mutableStateOf(false) }

    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        onToggleSaveGpsExif(granted)
        if (!granted) {
            Toast.makeText(context, "Location permission denied; GPS EXIF remains off.", Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CandidColors.DarkroomBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "CAMERA SETTINGS",
                color = CandidColors.IvoryText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = 1.sp
            )

            // Milestones & Camera Era Unlocks Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CandidColors.CardSurface)
                    .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenMilestones)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = CandidColors.AmberQuartz,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Milestones & Camera Era Unlocks",
                            color = CandidColors.IvoryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${quotaState.unlockedMilestones.size}/${quotaState.milestoneItems.size} unlocked • ${quotaState.availableRolls} weekly roll(s) ready",
                            color = CandidColors.MutedSilver,
                            fontSize = 12.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open Milestones",
                    tint = CandidColors.MutedSilver
                )
            }

            SettingsSectionHeader("CAPTURE & MERGE")

            SettingsPillSelectorCard(
                title = "Multi-Frame Merge Mode",
                subtitle = mergeMode.description,
                options = MergeMode.entries,
                selected = mergeMode,
                labelOf = { it.displayName },
                onSelect = onSelectMergeMode
            )

            SettingsPillSelectorCard(
                title = "Output Resolution Tier",
                subtitle = "Caps ZSL ring buffer & darkroom export size for device speed.",
                options = ResolutionTier.entries,
                selected = resolutionTier,
                labelOf = { it.displayName },
                onSelect = onSelectResolutionTier
            )

            SettingsSectionHeader("FRAMING & FLASH")

            SettingsPillSelectorCard(
                title = "Aspect Ratio Mask",
                subtitle = "Viewfinder mask and print crop (Polaroid keeps instant ratio on 4:3).",
                options = AspectRatioMask.entries,
                selected = aspectRatioMask,
                labelOf = { it.label },
                onSelect = onSelectAspectRatioMask
            )

            SettingsPillSelectorCard(
                title = "Flash Mode",
                subtitle = "Torch fill-flash pulse for dim scenes or forced fill.",
                options = FlashModeOption.entries,
                selected = flashMode,
                labelOf = { it.displayName },
                onSelect = onSelectFlashMode
            )

            SettingsPillSelectorCard(
                title = "Focal-Length Frame Lines",
                subtitle = "Rangefinder bright-line crop guides inside the optical viewfinder.",
                options = FocalFrameLine.entries,
                selected = focalFrameLine,
                labelOf = { it.label },
                onSelect = onSelectFocalFrameLine
            )

            SettingsPillSelectorCard(
                title = "Composition Overlay",
                subtitle = "Preview-only viewfinder guides (never burned into saved photos).",
                options = CompositionOverlayMode.entries,
                selected = compositionOverlayMode,
                labelOf = { it.displayName },
                onSelect = onSelectCompositionOverlay
            )

            if (compositionOverlayMode == CompositionOverlayMode.GOLDEN_SPIRAL) {
                SettingsPillSelectorCard(
                    title = "Golden Spiral Orientation",
                    subtitle = "Flip or rotate the Fibonacci spiral focus eye.",
                    options = GoldenSpiralOrientation.entries,
                    selected = goldenSpiralOrientation,
                    labelOf = { it.displayName },
                    onSelect = onSelectSpiralOrientation
                )
            }

            SettingsSectionHeader("QUARTZ DATE STAMP")

            SettingsToggleCard(
                title = "Quartz Date Stamp",
                subtitle = "Imprint retro camera date onto Film & CCD prints.",
                checked = dateStampEnabled,
                onCheckedChange = onToggleDateStamp
            )

            if (dateStampEnabled) {
                SettingsPillSelectorCard(
                    title = "Stamp Style & Placement",
                    subtitle = "Choose glowing LED corner text or an off-frame margin imprint.",
                    options = QuartzDateColor.entries,
                    selected = quartzDateColor,
                    labelOf = { it.displayName },
                    onSelect = onSelectQuartzDateColor
                )

                SettingsPillSelectorCard(
                    title = "Date Format",
                    subtitle = "European dot format or classic Japanese compact format.",
                    options = QuartzDateFormat.entries,
                    selected = quartzDateFormat,
                    labelOf = { it.displayName },
                    onSelect = onSelectQuartzDateFormat
                )
            }

            SettingsSectionHeader("TACTILE & AUDIO")

            SettingsPillSelectorCard(
                title = "Shutter Sound Profile",
                subtitle = "Offline mechanical, disposable, CCD beep, or silent shutter.",
                options = ShutterSoundProfile.entries,
                selected = shutterSoundProfile,
                labelOf = { it.displayName },
                onSelect = onSelectShutterSoundProfile
            )

            SettingsToggleCard(
                title = "Tactile Shutter Haptics",
                subtitle = "Trigger a mechanical click vibration when pressing the shutter release.",
                checked = shutterHapticsEnabled,
                onCheckedChange = onToggleShutterHaptics
            )

            SettingsToggleCard(
                title = "Swipeable Thumb-Wheel Film Advance",
                subtitle = "Require a thumb-wheel swipe after each shot to wind to the next frame.",
                checked = thumbWheelAdvanceEnabled,
                onCheckedChange = onToggleThumbWheelAdvance
            )

            if (thumbWheelAdvanceEnabled) {
                SettingsToggleCard(
                    title = "Thumb-Wheel Advance Haptics",
                    subtitle = "Play notched gear clicks as you drag the film advance wheel.",
                    checked = thumbWheelHapticsEnabled,
                    onCheckedChange = onToggleThumbWheelHaptics
                )
            }

            SettingsSectionHeader("DARKROOM & PRIVACY")

            SettingsToggleCard(
                title = "Save GPS EXIF (Off by Default)",
                subtitle = "Embed offline last-known coarse coordinates in developed JPEG metadata.",
                checked = saveGpsExif,
                onCheckedChange = { wantEnabled ->
                    if (!wantEnabled) {
                        onToggleSaveGpsExif(false)
                    } else {
                        val hasLocation = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED ||
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                        if (hasLocation) {
                            onToggleSaveGpsExif(true)
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    }
                }
            )

            SettingsToggleCard(
                title = "Auto-Save to Gallery at 9:00 AM",
                subtitle = "Automatically export prints to Pictures/CandidRoll when a roll finishes developing.",
                checked = autoSaveToGalleryAt9Am,
                onCheckedChange = onToggleAutoSave9Am
            )

            SettingsToggleCard(
                title = "9:00 AM Reveal Chime",
                subtitle = "Play notification alert sound when morning darkroom prints unlock.",
                checked = revealChimeEnabled,
                onCheckedChange = onToggleRevealChime
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CandidColors.CardSurface)
                        .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "9:00 AM Darkroom Notifications",
                            color = CandidColors.IvoryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (notificationsGranted) {
                                "Enabled — offline alerts fire at 9:00 AM when prints finish developing."
                            } else {
                                "Disabled — allow notifications to be alerted when darkroom prints unlock."
                            },
                            color = CandidColors.MutedSilver,
                            fontSize = 12.sp
                        )
                    }
                    if (!notificationsGranted) {
                        OutlinedButton(
                            onClick = {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        ) {
                            Text("ALLOW", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            }

            // PIN-Protected Developer Options Section
            if (isDeveloperUnlocked) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1F150F))
                        .border(1.5.dp, CandidColors.AmberQuartz, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DEVELOPER OPTIONS",
                            color = CandidColors.AmberQuartz,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp
                        )
                        TextButton(onClick = onLockDeveloperMode) {
                            Text(
                                text = "LOCK",
                                color = CandidColors.ShutterCrimson,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    SettingsToggleCard(
                        title = "Instant Shot-to-Photo (Bypass 9:00 AM Wait)",
                        subtitle = "Skip the 9:00 AM WorkManager timer so captured shots and sealed rolls develop immediately.",
                        checked = instantShotToPhotoEnabled,
                        onCheckedChange = onToggleInstantShotToPhoto
                    )

                    SettingsToggleCard(
                        title = "Unlock All Cameras & Film Stocks",
                        subtitle = "Bypass milestone locks and enable every Film, Polaroid, and CCD camera.",
                        checked = unlockAllCameras,
                        onCheckedChange = onToggleUnlockAllCameras
                    )

                    SettingsToggleCard(
                        title = "Computational Burst & Focus HUD",
                        subtitle = "Show live zoom, AF lock, ZSL latency (ms), and Laplacian sharpness scores in viewfinder.",
                        checked = burstHudEnabled,
                        onCheckedChange = onToggleBurstHud
                    )

                    Button(
                        onClick = onForceDevelopAllPending,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CandidColors.AmberQuartz,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "FORCE-DEVELOP ALL PENDING ROLLS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onResetWeeklyRollQuota,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "RESET WEEKLY ROLL QUOTA (${quotaState.availableRolls} READY)",
                            color = CandidColors.IvoryText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onSendTestNotification,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "SEND TEST DARKROOM NOTIFICATION",
                            color = CandidColors.AmberGlow,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onLockDeveloperMode,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "LOCK DEVELOPER MODE",
                            color = CandidColors.ShutterCrimson,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 7-Tap Version Card -> Developer Passcode (0772)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CandidColors.BodySurface)
                    .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .clickable {
                        if (isDeveloperUnlocked) return@clickable
                        versionTapCount++
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (versionTapCount >= DeveloperAuthConfig.VERSION_TAP_THRESHOLD) {
                            versionTapCount = 0
                            showPinDialog = true
                        }
                    }
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "CandidRoll v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    color = CandidColors.IvoryText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isDeveloperUnlocked) {
                        "Developer Mode unlocked • Private darkroom storage"
                    } else {
                        "100% offline • Private darkroom storage"
                    },
                    color = CandidColors.MutedSilver,
                    fontSize = 11.sp
                )
            }
        }
    }

    if (showPinDialog) {
        DeveloperPinDialog(
            onVerifyPin = { enteredPin ->
                val matched = onVerifyDeveloperPin(enteredPin)
                if (matched) {
                    showPinDialog = false
                    Toast.makeText(context, "Developer Mode unlocked", Toast.LENGTH_SHORT).show()
                }
                matched
            },
            onDismiss = { showPinDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        color = CandidColors.AmberGlow,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 6.dp, start = 2.dp)
    )
}

@Composable
private fun <T> SettingsPillSelectorCard(
    title: String,
    subtitle: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CandidColors.CardSurface)
            .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column {
            Text(
                text = title,
                color = CandidColors.IvoryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = CandidColors.MutedSilver,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { option ->
                val isSelected = option == selected
                Text(
                    text = labelOf(option),
                    color = if (isSelected) Color.Black else CandidColors.IvoryText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) CandidColors.AmberQuartz else CandidColors.RecessedSurface)
                        .border(
                            1.dp,
                            if (isSelected) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelect(option) }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun DeveloperPinDialog(
    onVerifyPin: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CandidColors.BodySurface,
        titleContentColor = CandidColors.IvoryText,
        textContentColor = CandidColors.MutedSilver,
        title = {
            Text(
                text = "DEVELOPER PASSCODE",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter the developer passcode to unlock lab testing tools.",
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.filter { ch -> ch.isDigit() }.take(8)
                        errorMessage = null
                    },
                    singleLine = true,
                    label = { Text("Passcode", fontFamily = FontFamily.Monospace) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorMessage != null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CandidColors.AmberQuartz,
                        unfocusedBorderColor = CandidColors.BorderSubtle,
                        focusedTextColor = CandidColors.IvoryText,
                        unfocusedTextColor = CandidColors.IvoryText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = CandidColors.ShutterCrimson,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!onVerifyPin(pinInput)) {
                        errorMessage = "Incorrect developer passcode"
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CandidColors.AmberQuartz,
                    contentColor = Color.Black
                )
            ) {
                Text("UNLOCK", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = CandidColors.MutedSilver, fontFamily = FontFamily.Monospace)
            }
        }
    )
}

@Composable
private fun SettingsToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CandidColors.CardSurface)
            .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                color = CandidColors.IvoryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = CandidColors.MutedSilver,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = CandidColors.AmberQuartz,
                uncheckedThumbColor = CandidColors.MutedSilver,
                uncheckedTrackColor = CandidColors.RecessedSurface
            )
        )
    }
}
