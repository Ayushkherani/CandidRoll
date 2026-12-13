package com.candidroll.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.candidroll.app.data.model.CameraFamily
import com.candidroll.app.data.model.FilmStock
import com.candidroll.app.data.model.PrintFrameStyle
import com.candidroll.app.data.quota.AchievementMilestone
import com.candidroll.app.data.quota.MilestoneCategory
import com.candidroll.app.data.quota.QuotaAndMilestonesState
import com.candidroll.app.ui.theme.CandidColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraBagBottomSheet(
    activeStock: FilmStock?,
    activeFrameStyle: PrintFrameStyle,
    hasActivePartialRoll: Boolean,
    currentShotCount: Int,
    unlockAllCameras: Boolean,
    unlockedRewardStocks: Set<FilmStock>,
    remainingQuota: Int,
    onSelectCameraAndStock: (FilmStock) -> Unit,
    onSelectFrameStyle: (PrintFrameStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFamily by remember {
        mutableStateOf(activeStock?.family ?: CameraFamily.FILM_35MM)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CandidColors.BodySurface,
        contentColor = CandidColors.IvoryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "— CAMERA BAG —",
                        color = CandidColors.IvoryText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = if (unlockAllCameras) {
                            "All cameras unlocked (Developer)"
                        } else {
                            "$remainingQuota weekly roll(s) left • 24 exp/roll"
                        },
                        color = CandidColors.MutedSilver,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }

            if (hasActivePartialRoll && currentShotCount > 0) {
                Text(
                    text = "Switching cameras seals Roll ($currentShotCount/24) to develop until 9:00 AM.",
                    color = CandidColors.AmberGlow,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x22FF6A1A))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "PRINT FRAME",
                    color = CandidColors.MutedSilver,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PrintFrameStyle.entries) { frame ->
                        val selected = frame == activeFrameStyle
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) Color(0x33FF6A1A) else CandidColors.CardSurface
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectFrameStyle(frame) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = frame.code,
                                color = if (selected) CandidColors.AmberQuartz else CandidColors.MutedSilver,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Text(
                                text = frame.displayName,
                                color = CandidColors.IvoryText,
                                fontSize = 11.sp,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CameraFamily.entries.forEach { family ->
                    val selected = family == selectedFamily
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) CandidColors.AmberQuartz else CandidColors.CardSurface
                            )
                            .border(
                                1.dp,
                                if (selected) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedFamily = family }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = family.badgeLabel,
                            color = if (selected) Color.Black else CandidColors.IvoryText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            val familyStocks = remember(selectedFamily) {
                FilmStock.entries.filter { it.family == selectedFamily }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(familyStocks, key = { it.name }) { stock ->
                    val isSelected = stock == activeStock
                    val isLocked = stock.requiresUnlock &&
                        !unlockAllCameras &&
                        stock !in unlockedRewardStocks
                    val accent = Color(stock.accentColorHex)
                    val unlockHint = remember(stock) {
                        AchievementMilestone.entries.firstOrNull { it.rewardStock == stock }?.title
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CandidColors.CardSurface)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectCameraAndStock(stock) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 50.dp, height = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CandidColors.RecessedSurface)
                                .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            MiniCameraBodyIcon(
                                filmStock = stock,
                                modifier = Modifier.size(width = 34.dp, height = 22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stock.displayName,
                                    color = CandidColors.IvoryText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = stock.isoLabel,
                                    color = accent,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isLocked && unlockHint != null) {
                                    "Unlock via Milestone: $unlockHint"
                                } else {
                                    stock.description
                                },
                                color = if (isLocked) CandidColors.AmberGlow else CandidColors.MutedSilver,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }

                        when {
                            isSelected -> {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(CandidColors.AmberQuartz),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            isLocked -> {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF282832))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Locked",
                                        tint = CandidColors.MutedSilver,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "LOCK",
                                        color = CandidColors.MutedSilver,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            else -> {
                                Text(
                                    text = "LOAD",
                                    color = Color.Black,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accent)
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MilestonesBottomSheet(
    quotaState: QuotaAndMilestonesState,
    unlockAllCameras: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf<MilestoneCategory?>(null) }

    val filteredItems = remember(quotaState, selectedCategory) {
        if (selectedCategory == null) {
            quotaState.milestoneItems
        } else {
            quotaState.milestoneItems.filter { it.milestone.category == selectedCategory }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CandidColors.BodySurface,
        contentColor = CandidColors.IvoryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = CandidColors.AmberQuartz
                )
                Column {
                    Text(
                        text = "MILESTONES (${quotaState.unlockedMilestones.size}/${AchievementMilestone.entries.size})",
                        color = CandidColors.IvoryText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Weekly quota: 3 fresh rolls + half of unused rolls carried over (${quotaState.availableRolls} ready)",
                        color = CandidColors.MutedSilver,
                        fontSize = 11.sp
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item(key = "ALL") {
                    val selected = selectedCategory == null
                    Text(
                        text = "ALL (25)",
                        color = if (selected) Color.Black else CandidColors.IvoryText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) CandidColors.AmberQuartz else CandidColors.CardSurface)
                            .border(
                                1.dp,
                                if (selected) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedCategory = null }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                items(MilestoneCategory.entries, key = { it.name }) { cat ->
                    val selected = selectedCategory == cat
                    Text(
                        text = cat.displayName.uppercase(),
                        color = if (selected) Color.Black else CandidColors.IvoryText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) CandidColors.AmberQuartz else CandidColors.CardSurface)
                            .border(
                                1.dp,
                                if (selected) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredItems, key = { it.milestone.name }) { item ->
                    val rewardStock = item.milestone.rewardStock
                    val rewardFrame = item.milestone.rewardFrame
                    val rewardOverlay = item.milestone.rewardOverlayLabel
                    val isHidden = item.milestone.isHiddenUntilUnlocked && !item.unlocked
                    val completed = item.unlocked || (unlockAllCameras && rewardStock != null)
                    val rewardText = when {
                        rewardStock != null -> if (completed) "Unlocked Stock: ${rewardStock.displayName}" else "Unlocks Stock: ${rewardStock.displayName}"
                        rewardFrame != null -> if (item.unlocked) "Unlocked Frame: ${rewardFrame.displayName}" else "Reward Frame: ${rewardFrame.displayName}"
                        rewardOverlay != null -> if (item.unlocked) "Unlocked Overlay: $rewardOverlay" else "Reward Overlay: $rewardOverlay"
                        else -> null
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CandidColors.CardSurface)
                            .border(
                                1.dp,
                                if (item.unlocked) CandidColors.DevelopedGreen else CandidColors.BorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.milestone.category.displayName.uppercase(),
                                    color = CandidColors.MutedSilver,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp
                                )
                                Text(
                                    text = if (isHidden) "Hidden Challenge" else item.milestone.title,
                                    color = CandidColors.IvoryText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                            if (item.unlocked) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Unlocked",
                                    tint = CandidColors.DevelopedGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "${item.currentCount}/${item.targetCount}",
                                    color = CandidColors.AmberQuartz,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Text(
                            text = if (isHidden) "Keep shooting film across styles & times to reveal this challenge." else item.milestone.description,
                            color = CandidColors.MutedSilver,
                            fontSize = 12.sp
                        )

                        if (rewardText != null) {
                            Text(
                                text = rewardText,
                                color = if (completed) CandidColors.DevelopedGreen else CandidColors.AmberGlow,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }

                        LinearProgressIndicator(
                            progress = {
                                (item.currentCount.toFloat() / item.targetCount.toFloat()).coerceIn(0f, 1f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (item.unlocked) CandidColors.DevelopedGreen else CandidColors.AmberQuartz,
                            trackColor = CandidColors.RecessedSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SealRollEarlyDialog(
    rollNumber: Int,
    shotCount: Int,
    maxShots: Int,
    instantDevelopActive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val remaining = (maxShots - shotCount).coerceAtLeast(0)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CandidColors.BodySurface,
        titleContentColor = CandidColors.IvoryText,
        textContentColor = CandidColors.MutedSilver,
        title = {
            Text(
                text = "DEVELOP ROLL #${rollNumber.toString().padStart(2, '0')} EARLY?",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        },
        text = {
            Text(
                text = if (instantDevelopActive) {
                    "Develop partial roll ($shotCount/$maxShots shots)? Instant Shot-to-Photo is active, so sealing develops it immediately."
                } else {
                    "Develop partial roll ($shotCount/$maxShots shots)? Your $remaining remaining exposures on this roll will be forfeited and the roll will enter the darkroom until 9:00 AM."
                },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CandidColors.AmberQuartz,
                    contentColor = Color.Black
                )
            ) {
                Text("DEVELOP NOW", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("KEEP SHOOTING", color = CandidColors.MutedSilver, fontFamily = FontFamily.Monospace)
            }
        }
    )
}
