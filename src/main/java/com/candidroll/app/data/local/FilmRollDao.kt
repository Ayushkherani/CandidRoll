package com.candidroll.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.candidroll.app.data.model.RollStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface FilmRollDao {

    @Query("SELECT * FROM film_rolls ORDER BY rollNumber DESC")
    fun observeAllRolls(): Flow<List<FilmRollEntity>>

    @Query("SELECT * FROM film_rolls WHERE status = :activeStatus ORDER BY rollNumber DESC LIMIT 1")
    fun observeActiveRoll(activeStatus: RollStatus = RollStatus.ACTIVE): Flow<FilmRollEntity?>

    @Query("SELECT * FROM film_rolls WHERE status = :activeStatus ORDER BY rollNumber DESC LIMIT 1")
    suspend fun getActiveRoll(activeStatus: RollStatus = RollStatus.ACTIVE): FilmRollEntity?

    @Query("SELECT * FROM film_rolls WHERE rollId = :rollId LIMIT 1")
    suspend fun getRollById(rollId: String): FilmRollEntity?

    @Query("SELECT * FROM film_rolls WHERE rollId = :rollId LIMIT 1")
    fun observeRollById(rollId: String): Flow<FilmRollEntity?>

    @Query("SELECT * FROM film_rolls WHERE status = :developingStatus")
    suspend fun getDevelopingRolls(developingStatus: RollStatus = RollStatus.DEVELOPING): List<FilmRollEntity>

    @Query("SELECT COALESCE(MAX(rollNumber), 0) + 1 FROM film_rolls")
    suspend fun getNextRollNumber(): Int

    @Query("SELECT COUNT(*) FROM film_rolls")
    suspend fun getRollCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoll(roll: FilmRollEntity)

    @Update
    suspend fun updateRoll(roll: FilmRollEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: FilmPhotoEntity)

    @Update
    suspend fun updatePhoto(photo: FilmPhotoEntity)

    @Query("SELECT * FROM film_photos WHERE photoId = :photoId LIMIT 1")
    suspend fun getPhotoById(photoId: String): FilmPhotoEntity?

    @Query("SELECT * FROM film_photos WHERE rollId = :rollId ORDER BY shotNumber ASC")
    suspend fun getPhotosForRoll(rollId: String): List<FilmPhotoEntity>

    @Query("SELECT * FROM film_photos WHERE rollId = :rollId ORDER BY shotNumber ASC")
    fun observePhotosForRoll(rollId: String): Flow<List<FilmPhotoEntity>>

    @Query("DELETE FROM film_photos WHERE photoId = :photoId")
    suspend fun deletePhotoById(photoId: String)

    @Query("DELETE FROM film_rolls WHERE rollId = :rollId")
    suspend fun deleteRoll(rollId: String)
}
