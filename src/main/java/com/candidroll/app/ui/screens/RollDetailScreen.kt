package com.candidroll.app.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.candidroll.app.camera.burst.BurstMetadataSerializer
import com.candidroll.app.data.local.FilmPhotoEntity
import com.candidroll.app.data.local.FilmRollEntity
import com.candidroll.app.data.model.CameraFamily
import com.candidroll.app.ui.theme.CandidColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun RollDetailScreen(
    roll: FilmRollEntity?,
    photos: List<FilmPhotoEntity>,
    instantBypassEnabled: Boolean,
    isExporting: Boolean,
    onBack: () -> Unit,
    onSaveAllToGallery: (FilmRollEntity) -> Unit,
    onSaveSingleToGallery: (FilmRollEntity, FilmPhotoEntity) -> Unit,
    onSwapBestBurstShot: (String, Int) -> Unit,
    onDeleteSinglePhoto: (String) -> Unit
) {
    val context = LocalContext.current
    var viewerInitialIndex by remember { mutableStateOf<Int?>(null) }
    var showBestShotPicker by remember { mutableStateOf(false) }
    var pendingDeletePhoto by remember { mutableStateOf<FilmPhotoEntity?>(null) }

    val canViewRoll = roll != null && (roll.isUnlocked() || instantBypassEnabled)

    fun sharePhoto(photo: FilmPhotoEntity) {
        try {
            val file = File(photo.filePath)
            if (!file.exists()) return
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Developed Print"))
        } catch (_: Exception) {
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CandidColors.DarkroomBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = CandidColors.IvoryText
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (roll != null) {
                                "ROLL #${roll.rollNumber.toString().padStart(2, '0')}"
                            } else {
                                "ROLL"
                            },
                            color = CandidColors.IvoryText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1
                        )
                        if (roll != null) {
                            Text(
                                text = "${roll.filmStock.displayName} • ${formatPhotoCount(photos.size)}",
                                color = CandidColors.MutedSilver,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (canViewRoll && roll != null && photos.isNotEmpty()) {
                    Button(
                        onClick = { onSaveAllToGallery(roll) },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CandidColors.AmberQuartz,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                color = Color.Black,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "SAVE ALL",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!canViewRoll) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = CandidColors.AmberQuartz,
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "NEGATIVE LOCKED UNTIL 9:00 AM",
                            color = CandidColors.IvoryText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Photos remain sealed in private storage until developing completes.",
                            color = CandidColors.MutedSilver,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (photos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No frames exposed on this roll.",
                        color = CandidColors.MutedSilver,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(photos, key = { _, p -> p.photoId }) { index, photo ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(3f / 4f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CandidColors.CardSurface)
                                .border(1.dp, CandidColors.BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable {
                                    showBestShotPicker = false
                                    viewerInitialIndex = index
                                }
                        ) {
                            AsyncImage(
                                model = File(photo.filePath),
                                contentDescription = "Frame ${photo.shotNumber}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = photo.shotNumber.toString().padStart(2, '0'),
                                color = CandidColors.IvoryText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x99000000))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                            if (photo.wasBurstMerged) {
                                Text(
                                    text = "HDR",
                                    color = CandidColors.AmberGlow,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xAA000000))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen lightbox with edge-to-edge insets, Polaroid fade-in, & Top Shot Picker
        val initialIdx = viewerInitialIndex
        if (initialIdx != null && roll != null && canViewRoll && photos.isNotEmpty()) {
            val safeIdx = initialIdx.coerceIn(0, photos.lastIndex)
            val pagerState = rememberPagerState(
                initialPage = safeIdx,
                pageCount = { photos.size }
            )
            val currentPhoto = photos[pagerState.currentPage.coerceIn(0, photos.lastIndex)]
            val burstMeta = remember(currentPhoto.burstMetadataJson) {
                BurstMetadataSerializer.decode(currentPhoto.burstMetadataJson)
            }
            val validAlternateIndices by produceState(
                initialValue = emptySet<Int>(),
                key1 = currentPhoto.photoId,
                key2 = currentPhoto.burstMetadataJson
            ) {
                value = withContext(Dispatchers.IO) {
                    val frames = burstMeta?.frames ?: return@withContext emptySet()
                    frames.indices.mapNotNull { idx ->
                        val frame = frames.getOrNull(idx) ?: return@mapNotNull null
                        val path = frame.alternateFilePath ?: return@mapNotNull null
                        val f = File(path)
                        if (f.exists() && f.isFile && f.length() > 0L) idx else null
                    }.toSet()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val photo = photos[page]
                    PolaroidAwarePhotoView(
                        photo = photo,
                        isPolaroid = roll.filmStock.family == CameraFamily.POLAROID
                    )
                }

                // Top Viewer Bar with statusBarsPadding
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FRAME ${currentPhoto.shotNumber.toString().padStart(2, '0')} / ${photos.size.toString().padStart(2, '0')}",
                        color = CandidColors.IvoryText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xAA15151A))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (burstMeta != null && burstMeta.frames.isNotEmpty()) {
                            val hasAlternates = validAlternateIndices.size > 1
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        when {
                                            !hasAlternates -> Color(0x8815151A)
                                            showBestShotPicker -> CandidColors.AmberQuartz
                                            else -> Color(0xCC15151A)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (hasAlternates) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable(enabled = hasAlternates) {
                                        showBestShotPicker = !showBestShotPicker
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Best Shot",
                                    tint = when {
                                        !hasAlternates -> CandidColors.MutedSilver
                                        showBestShotPicker -> Color.Black
                                        else -> CandidColors.AmberQuartz
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "BEST SHOT",
                                    color = when {
                                        !hasAlternates -> CandidColors.MutedSilver
                                        showBestShotPicker -> Color.Black
                                        else -> CandidColors.IvoryText
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewerInitialIndex = null },
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xAA15151A))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = CandidColors.IvoryText
                            )
                        }
                    }
                }

                // Bottom Best-Shot Picker + Action Bar with navigationBarsPadding
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color(0xCC0C0C10))
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showBestShotPicker && burstMeta != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "TOP SHOT PICKER • ${burstMeta.mergeNote.uppercase()}",
                                color = CandidColors.AmberGlow,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(burstMeta.frames.indices.toList(), key = { idx -> idx }) { zeroIdx ->
                                    val frame = burstMeta.frames.getOrNull(zeroIdx)
                                    val altPath = frame?.alternateFilePath
                                    val isAvailable = zeroIdx in validAlternateIndices && altPath != null
                                    val isCurrent = zeroIdx == currentPhoto.selectedBurstIndex
                                    val canSwitch = isAvailable && validAlternateIndices.size > 1 && !isCurrent
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .alpha(if (isAvailable) 1f else 0.4f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                width = if (isCurrent) 2.dp else 1.dp,
                                                color = if (isCurrent) CandidColors.AmberQuartz else CandidColors.BorderSubtle,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable(enabled = canSwitch) {
                                                onSwapBestBurstShot(currentPhoto.photoId, zeroIdx)
                                            }
                                            .padding(4.dp)
                                    ) {
                                        if (altPath != null && isAvailable) {
                                            val thumbRequest = remember(altPath) {
                                                ImageRequest.Builder(context)
                                                    .data(File(altPath))
                                                    .size(256, 256)
                                                    .crossfade(true)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = thumbRequest,
                                                contentDescription = "Shot ${zeroIdx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 62.dp, height = 76.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 62.dp, height = 76.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(CandidColors.CardSurface),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "N/A",
                                                    color = CandidColors.MutedSilver,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = if (isCurrent) {
                                                "${zeroIdx + 1} • ACTIVE"
                                            } else if (frame != null && isAvailable) {
                                                "${zeroIdx + 1} • LAP ${frame.sharpnessScore.roundToInt()}"
                                            } else {
                                                "${zeroIdx + 1} • N/A"
                                            },
                                            color = if (isCurrent) CandidColors.AmberQuartz else CandidColors.MutedSilver,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { sharePhoto(currentPhoto) }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Print",
                                tint = CandidColors.IvoryText
                            )
                        }
                        IconButton(onClick = { onSaveSingleToGallery(roll, currentPhoto) }) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Save Photo",
                                tint = CandidColors.AmberQuartz
                            )
                        }
                        IconButton(onClick = { pendingDeletePhoto = currentPhoto }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Frame",
                                tint = CandidColors.ShutterCrimson
                            )
                        }
                    }
                }
            }
        }
    }

    val deleteTarget = pendingDeletePhoto
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeletePhoto = null },
            containerColor = CandidColors.BodySurface,
            titleContentColor = CandidColors.IvoryText,
            textContentColor = CandidColors.MutedSilver,
            title = {
                Text(
                    text = "DELETE FRAME #${deleteTarget.shotNumber.toString().padStart(2, '0')}?",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            },
            text = {
                Text("This permanently removes this print from local storage.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeletePhoto = null
                        if (photos.size <= 1) {
                            viewerInitialIndex = null
                        }
                        onDeleteSinglePhoto(deleteTarget.photoId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CandidColors.ShutterCrimson,
                        contentColor = CandidColors.IvoryText
                    )
                ) {
                    Text("DELETE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePhoto = null }) {
                    Text("CANCEL", color = CandidColors.MutedSilver, fontFamily = FontFamily.Monospace)
                }
            }
        )
    }
}

@Composable
private fun PolaroidAwarePhotoView(
    photo: FilmPhotoEntity,
    isPolaroid: Boolean
) {
    var veilAlphaTarget by remember(photo.photoId) {
        mutableFloatStateOf(if (isPolaroid) 0.86f else 0f)
    }
    LaunchedEffect(photo.photoId, isPolaroid) {
        if (isPolaroid) {
            veilAlphaTarget = 0f
        }
    }
    val veilAlpha by animateFloatAsState(
        targetValue = veilAlphaTarget,
        animationSpec = tween(durationMillis = 1350),
        label = "polaroidFade"
    )

    val context = LocalContext.current
    val imageRequest = remember(photo.photoId, photo.filePath) {
        ImageRequest.Builder(context)
            .data(File(photo.filePath))
            .size(1600, 1600)
            .crossfade(true)
            .build()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 64.dp),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = "Frame ${photo.shotNumber}",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        if (veilAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1D2922).copy(alpha = veilAlpha))
            )
        }
    }
}
