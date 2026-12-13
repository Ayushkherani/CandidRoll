package com.candidroll.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.candidroll.app.data.local.FilmRollEntity
import com.candidroll.app.data.model.RollStatus
import com.candidroll.app.data.quota.QuotaAndMilestonesState
import com.candidroll.app.ui.components.MiniCameraBodyIcon
import com.candidroll.app.ui.theme.CandidColors
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun RollsScreen(
    rolls: List<FilmRollEntity>,
    quotaState: QuotaAndMilestonesState,
    instantShotToPhotoEnabled: Boolean,
    unlockAllCameras: Boolean,
    onOpenRollDetail: (String) -> Unit,
    onLoadNewRoll: () -> Unit,
    onOpenMilestones: () -> Unit,
    onSealActiveRollEarly: () -> Unit,
    onRequestDeleteRoll: (FilmRollEntity) -> Unit,
    onSyncUnlocked: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val hasNewlyReady = rolls.any {
                it.status == RollStatus.DEVELOPING &&
                    it.unlockTimestamp != null &&
                    nowMillis >= it.unlockTimestamp
            }
            if (hasNewlyReady) {
                onSyncUnlocked()
            }
            delay(1000L)
        }
    }

    val activeRoll = rolls.firstOrNull { it.status == RollStatus.ACTIVE }
    val developingRolls = rolls.filter {
        it.status == RollStatus.DEVELOPING && !it.isUnlocked(nowMillis)
    }
    val developedRolls = rolls.filter {
        it.status == RollStatus.DEVELOPED || it.isUnlocked(nowMillis)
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
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = "FILM LAB & ROLLS",
                        color = CandidColors.IvoryText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (instantShotToPhotoEnabled || unlockAllCameras) {
                            "${formatRollCount(rolls.size)} • Unlimited (Dev)"
                        } else {
                            "${formatRollCount(rolls.size)} • ${quotaState.availableRolls} weekly roll(s) left"
                        },
                        color = CandidColors.MutedSilver,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onOpenMilestones,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CandidColors.CardSurface)
                            .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Milestones",
                            tint = CandidColors.AmberQuartz,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onLoadNewRoll,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = CandidColors.AmberQuartz,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "NEW ROLL",
                            color = CandidColors.IvoryText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (activeRoll != null) {
                    item(key = "header_active") {
                        SectionLabel("CURRENTLY LOADED")
                    }
                    item(key = activeRoll.rollId) {
                        ActiveRollCard(
                            roll = activeRoll,
                            instantShotToPhotoEnabled = instantShotToPhotoEnabled,
                            onSealEarly = onSealActiveRollEarly,
                            onSwitchStock = onLoadNewRoll,
                            onOpenInstantPrints = { onOpenRollDetail(activeRoll.rollId) },
                            onDeleteClick = { onRequestDeleteRoll(activeRoll) }
                        )
                    }
                }

                if (developingRolls.isNotEmpty()) {
                    item(key = "header_developing") {
                        SectionLabel("DARKROOM (DEVELOPING)")
                    }
                    items(developingRolls, key = { it.rollId }) { roll ->
                        DevelopingRollCard(
                            roll = roll,
                            nowMillis = nowMillis,
                            onDeleteClick = { onRequestDeleteRoll(roll) }
                        )
                    }
                }

                if (developedRolls.isNotEmpty()) {
                    item(key = "header_developed") {
                        SectionLabel("DEVELOPED PRINTS")
                    }
                    items(developedRolls, key = { it.rollId }) { roll ->
                        DevelopedRollCard(
                            roll = roll,
                            onClick = { onOpenRollDetail(roll.rollId) },
                            onDeleteClick = { onRequestDeleteRoll(roll) }
                        )
                    }
                }

                if (rolls.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No film rolls yet. Tap NEW ROLL to load one.",
                                color = CandidColors.MutedSilver,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = CandidColors.MutedSilver,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun ActiveRollCard(
    roll: FilmRollEntity,
    instantShotToPhotoEnabled: Boolean,
    onSealEarly: () -> Unit,
    onSwitchStock: () -> Unit,
    onOpenInstantPrints: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accent = Color(roll.filmStock.accentColorHex)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CandidColors.CardSurface)
            .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniCameraBodyIcon(
                    filmStock = roll.filmStock,
                    modifier = Modifier.size(width = 28.dp, height = 18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ROLL #${roll.rollNumber.toString().padStart(2, '0')} • ${roll.filmStock.displayName}",
                        color = CandidColors.IvoryText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = roll.filmStock.family.badgeLabel,
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${roll.remainingShots} LEFT",
                    color = CandidColors.AmberQuartz,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    softWrap = false,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CandidColors.RecessedSurface)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Roll",
                        tint = CandidColors.MutedSilver,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { roll.shotCount.toFloat() / roll.maxShots.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = CandidColors.AmberQuartz,
            trackColor = CandidColors.RecessedSurface
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (instantShotToPhotoEnabled) {
                    "${roll.shotCount} / ${roll.maxShots} (instant)"
                } else {
                    "${roll.shotCount} / ${roll.maxShots} exposed (blind)"
                },
                color = CandidColors.MutedSilver,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (instantShotToPhotoEnabled && roll.shotCount > 0) {
                    OutlinedButton(
                        onClick = onOpenInstantPrints,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "VIEW SHOTS",
                            color = CandidColors.DevelopedGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            softWrap = false
                        )
                    }
                }

                if (roll.shotCount > 0) {
                    Button(
                        onClick = onSealEarly,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CandidColors.AmberQuartz,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "DEVELOP EARLY",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            softWrap = false
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onSwitchStock,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "CHANGE CAMERA",
                            color = CandidColors.IvoryText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DevelopingRollCard(
    roll: FilmRollEntity,
    nowMillis: Long,
    onDeleteClick: () -> Unit
) {
    val accent = Color(roll.filmStock.accentColorHex)
    val unlockAt = roll.unlockTimestamp ?: nowMillis
    val remainingMillis = (unlockAt - nowMillis).coerceAtLeast(0L)
    val countdownText = formatCountdown(remainingMillis)
    val unlockDateText = formatUnlockDate(unlockAt)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CandidColors.CardSurface)
            .border(1.dp, Color(0xFF3A281E), RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = "ROLL #${roll.rollNumber.toString().padStart(2, '0')} • ${roll.filmStock.displayName}",
                    color = CandidColors.IvoryText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = CandidColors.AmberQuartz,
                    modifier = Modifier.size(16.dp)
                )
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Roll",
                        tint = CandidColors.MutedSilver,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Developing - Unlocks at 9:00 AM $unlockDateText",
            color = CandidColors.AmberGlow,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CandidColors.RecessedSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${roll.shotCount} ${if (roll.shotCount == 1) "FRAME" else "FRAMES"} SEALED",
                color = CandidColors.MutedSilver,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Text(
                text = countdownText,
                color = CandidColors.IvoryText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.sp,
                softWrap = false
            )
        }
    }
}

@Composable
private fun DevelopedRollCard(
    roll: FilmRollEntity,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accent = Color(roll.filmStock.accentColorHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CandidColors.CardSurface)
            .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CandidColors.RecessedSurface)
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Movie,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ROLL #${roll.rollNumber.toString().padStart(2, '0')}",
                        color = CandidColors.IvoryText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Developed",
                        tint = CandidColors.DevelopedGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "${roll.filmStock.displayName} • ${formatPhotoCount(roll.shotCount)}",
                    color = CandidColors.MutedSilver,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "DEVELOPED",
                color = CandidColors.DevelopedGreen,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(2.dp))
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete Roll",
                    tint = CandidColors.MutedSilver,
                    modifier = Modifier.size(18.dp)
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Open Roll",
                tint = CandidColors.MutedSilver
            )
        }
    }
}

@Composable
fun DeleteRollConfirmationDialog(
    roll: FilmRollEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CandidColors.BodySurface,
        titleContentColor = CandidColors.IvoryText,
        textContentColor = CandidColors.MutedSilver,
        title = {
            Text(
                text = "DELETE ROLL #${roll.rollNumber.toString().padStart(2, '0')}?",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        },
        text = {
            Text(
                text = "Delete Roll #${roll.rollNumber.toString().padStart(2, '0')}? This permanently removes all captured frames and developed prints from local storage.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CandidColors.ShutterCrimson,
                    contentColor = CandidColors.IvoryText
                )
            ) {
                Text("DELETE ROLL", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = CandidColors.MutedSilver, fontFamily = FontFamily.Monospace)
            }
        }
    )
}

fun formatPhotoCount(count: Int): String = if (count == 1) "1 photo" else "$count photos"

private fun formatRollCount(count: Int): String = if (count == 1) "1 roll" else "$count rolls"

private fun formatCountdown(remainingMillis: Long): String {
    val totalSeconds = remainingMillis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format("%02d:%02d:%02d", hours, minutes, seconds)
}

private fun formatUnlockDate(unlockTimestamp: Long): String {
    val formatter = DateTimeFormatter.ofPattern("MMM d")
    return Instant.ofEpochMilli(unlockTimestamp)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(formatter)
}
