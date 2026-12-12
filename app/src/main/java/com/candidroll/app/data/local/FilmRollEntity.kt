package com.candidroll.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.candidroll.app.data.model.FilmStock
import com.candidroll.app.data.model.PrintFrameStyle
import com.candidroll.app.data.model.RollStatus

@Entity(tableName = "film_rolls")
data class FilmRollEntity(
    @PrimaryKey
    val rollId: String,
    val rollNumber: Int,
    val filmStock: FilmStock,
    val shotCount: Int = 0,
    val maxShots: Int = MAX_ROLL_SHOTS,
    val status: RollStatus = RollStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val sealedAt: Long? = null,
    val unlockTimestamp: Long? = null,
    val frameStyle: PrintFrameStyle = filmStock.defaultFrameStyle
) {
    val remainingShots: Int
        get() = (maxShots - shotCount).coerceAtLeast(0)

    fun isUnlocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val unlockAt = unlockTimestamp ?: return false
        return status != RollStatus.ACTIVE && nowMillis >= unlockAt
    }

    companion object {
        const val MAX_ROLL_SHOTS = 24
    }
}
