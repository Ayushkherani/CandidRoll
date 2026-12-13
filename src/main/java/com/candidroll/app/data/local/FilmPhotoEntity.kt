package com.candidroll.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "film_photos",
    foreignKeys = [
        ForeignKey(
            entity = FilmRollEntity::class,
            parentColumns = ["rollId"],
            childColumns = ["rollId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["rollId"])]
)
data class FilmPhotoEntity(
    @PrimaryKey
    val photoId: String,
    val rollId: String,
    val shotNumber: Int,
    val filePath: String,
    val capturedAt: Long,
    val burstMetadataJson: String? = null,
    val selectedBurstIndex: Int = 0,
    val wasBurstMerged: Boolean = false
)
