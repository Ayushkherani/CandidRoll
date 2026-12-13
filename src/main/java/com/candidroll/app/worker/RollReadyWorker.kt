package com.candidroll.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.candidroll.app.CandidRollApp
import com.candidroll.app.MainActivity
import com.candidroll.app.R
import kotlinx.coroutines.flow.first

class RollReadyWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val rollId = inputData.getString(KEY_ROLL_ID) ?: return Result.failure()
        val rollNumber = inputData.getInt(KEY_ROLL_NUMBER, 1)

        val app = applicationContext as CandidRollApp
        app.repository.markRollDevelopedIfReady(rollId)
        val chimeEnabled = app.preferences.revealChimeEnabled.first()

        fireDarkroomReadyNotification(
            context = applicationContext,
            rollId = rollId,
            rollNumber = rollNumber,
            revealChimeEnabled = chimeEnabled
        )
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "darkroom_ready"
        const val KEY_ROLL_ID = "roll_id"
        const val KEY_ROLL_NUMBER = "roll_number"
        const val KEY_FILM_STOCK_NAME = "film_stock_name"
        const val KEY_SHOT_COUNT = "shot_count"
        const val EXTRA_OPEN_TAB = "open_tab"
        const val EXTRA_ROLL_ID = "extra_roll_id"
        const val TAB_ROLLS = "rolls"
        private const val NOTIFICATION_BASE_ID = 9000

        fun createNotificationChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Darkroom Prints Ready",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Offline notifications when your film finishes developing at 9:00 AM."
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }

        fun fireDarkroomReadyNotification(
            context: Context,
            rollId: String?,
            rollNumber: Int,
            revealChimeEnabled: Boolean = true
        ): Boolean {
            createNotificationChannel(context)

            val hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            if (!hasNotificationPermission) return false

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_TAB, TAB_ROLLS)
                if (rollId != null) {
                    putExtra(EXTRA_ROLL_ID, rollId)
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                rollNumber,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val formattedRoll = rollNumber.toString().padStart(2, '0')
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Roll #$formattedRoll is developed!")
                .setContentText("Your darkroom prints are ready to view.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setSilent(!revealChimeEnabled)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_BASE_ID + rollNumber, notification)
            return true
        }
    }
}
