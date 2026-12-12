package com.candidroll.app.worker

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class DevelopScheduler(private val context: Context) {

    fun scheduleRollUnlockNotification(
        rollId: String,
        rollNumber: Int,
        filmStockName: String,
        shotCount: Int,
        unlockTimestamp: Long
    ) {
        val delayMillis = (unlockTimestamp - System.currentTimeMillis()).coerceAtLeast(0L)
        val inputData = workDataOf(
            RollReadyWorker.KEY_ROLL_ID to rollId,
            RollReadyWorker.KEY_ROLL_NUMBER to rollNumber,
            RollReadyWorker.KEY_FILM_STOCK_NAME to filmStockName,
            RollReadyWorker.KEY_SHOT_COUNT to shotCount
        )

        val request = OneTimeWorkRequestBuilder<RollReadyWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .addTag(workTag(rollId))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName(rollId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelScheduledNotification(rollId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(rollId))
    }

    private fun uniqueWorkName(rollId: String): String = "develop_roll_$rollId"
    private fun workTag(rollId: String): String = "roll_$rollId"
}
