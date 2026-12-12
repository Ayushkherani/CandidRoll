package com.candidroll.app

import android.app.Application
import com.candidroll.app.camera.burst.BurstAnalyzer
import com.candidroll.app.camera.burst.BurstCaptureManager
import com.candidroll.app.camera.burst.BurstMerger
import com.candidroll.app.camera.burst.DarkroomProcessingQueue
import com.candidroll.app.camera.effects.CubeLutLoader
import com.candidroll.app.camera.effects.FilmEffectProcessor
import com.candidroll.app.data.local.AppDatabase
import com.candidroll.app.data.local.AppPreferences
import com.candidroll.app.data.quota.QuotaAndAchievementsManager
import com.candidroll.app.data.repository.FilmRollRepository
import com.candidroll.app.data.repository.GalleryExporter
import com.candidroll.app.worker.DevelopScheduler
import com.candidroll.app.worker.RollReadyWorker

class CandidRollApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var preferences: AppPreferences
        private set

    lateinit var quotaManager: QuotaAndAchievementsManager
        private set

    lateinit var burstCaptureManager: BurstCaptureManager
        private set

    lateinit var darkroomQueue: DarkroomProcessingQueue
        private set

    lateinit var repository: FilmRollRepository
        private set

    lateinit var galleryExporter: GalleryExporter
        private set

    override fun onCreate() {
        super.onCreate()
        RollReadyWorker.createNotificationChannel(this)

        database = AppDatabase.getInstance(this)
        preferences = AppPreferences(this)
        quotaManager = QuotaAndAchievementsManager(this)
        burstCaptureManager = BurstCaptureManager()
        darkroomQueue = DarkroomProcessingQueue()
        galleryExporter = GalleryExporter(this)

        val burstAnalyzer = BurstAnalyzer()
        val burstMerger = BurstMerger()
        val cubeLutLoader = CubeLutLoader(this)
        val effectProcessor = FilmEffectProcessor(cubeLutLoader = cubeLutLoader)
        val scheduler = DevelopScheduler(this)

        repository = FilmRollRepository(
            context = this,
            dao = database.filmRollDao(),
            preferences = preferences,
            quotaManager = quotaManager,
            burstAnalyzer = burstAnalyzer,
            burstMerger = burstMerger,
            effectProcessor = effectProcessor,
            darkroomQueue = darkroomQueue,
            galleryExporter = galleryExporter,
            scheduler = scheduler
        )
    }
}
