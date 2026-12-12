package com.candidroll.app.data.quota

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.candidroll.app.data.model.AspectRatioMask
import com.candidroll.app.data.model.CameraFamily
import com.candidroll.app.data.model.FilmStock
import com.candidroll.app.data.model.FlashModeOption
import com.candidroll.app.data.model.FocalFrameLine
import com.candidroll.app.data.model.PrintFrameStyle
import com.candidroll.app.settings.developer.DeveloperAuthConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

private val Context.quotaDataStore: DataStore<Preferences> by preferencesDataStore(name = "candid_roll_quota")

enum class MilestoneCategory(val displayName: String) {
    ROLL_DISCIPLINE("Roll Discipline"),
    LIGHT_AND_TIMING("Light & Timing"),
    CAMERA_STOCK_EXPLORER("Stock Explorer"),
    FRAMING_AND_CRAFT("Framing & Craft"),
    HIDDEN_STREAK_CHALLENGES("Hidden & Streaks")
}

enum class AchievementMilestone(
    val title: String,
    val description: String,
    val category: MilestoneCategory,
    val rewardStock: FilmStock?,
    val rewardFrame: PrintFrameStyle? = null,
    val rewardOverlayLabel: String? = null,
    val targetCount: Int,
    val isHiddenUntilUnlocked: Boolean = false
) {
    // --- 1. Roll Discipline (5) ---
    FIRST_ROLL_DEVELOPED(
        title = "First Roll Developed",
        description = "Develop your first roll of film in the darkroom.",
        category = MilestoneCategory.ROLL_DISCIPLINE,
        rewardStock = FilmStock.SUPERIA_400,
        targetCount = 1
    ),
    FULL_24_PURIST(
        title = "Full 24-Shot Purist",
        description = "Complete all 24 exposures on a single roll.",
        category = MilestoneCategory.ROLL_DISCIPLINE,
        rewardStock = FilmStock.NYC_STREET_90S,
        targetCount = 1
    ),
    EARLY_DARKROOM_RUN(
        title = "Impatient Lab Drop",
        description = "Seal and develop a partial roll before frame 24.",
        category = MilestoneCategory.ROLL_DISCIPLINE,
        rewardStock = null,
        rewardFrame = PrintFrameStyle.MINIMAL_BORDER,
        targetCount = 1
    ),
    INSTANT_COLLECTOR(
        title = "Darkroom Regular",
        description = "Develop 5 rolls in the darkroom.",
        category = MilestoneCategory.ROLL_DISCIPLINE,
        rewardStock = null,
        rewardFrame = PrintFrameStyle.POLAROID_CREAM,
        targetCount = 5
    ),
    DARKROOM_ARCHIVIST(
        title = "Darkroom Archivist",
        description = "Develop 10 rolls of film in total.",
        category = MilestoneCategory.ROLL_DISCIPLINE,
        rewardStock = FilmStock.KODAK_2383_CINE,
        targetCount = 10
    ),

    // --- 2. Light & Timing (5) ---
    NIGHT_OWL(
        title = "Night Owl",
        description = "Capture 10 exposures after 8:00 PM.",
        category = MilestoneCategory.LIGHT_AND_TIMING,
        rewardStock = FilmStock.SX_70_CLASSIC,
        targetCount = 10
    ),
    GOLDEN_HOUR_CHASER(
        title = "Golden Hour Chaser",
        description = "Capture 8 exposures between 5:00 PM and 7:59 PM.",
        category = MilestoneCategory.LIGHT_AND_TIMING,
        rewardStock = FilmStock.GOLDEN_HOUR_400,
        targetCount = 8
    ),
    DAWN_PATROL(
        title = "Dawn Patrol",
        description = "Capture 5 exposures between 5:00 AM and 8:59 AM.",
        category = MilestoneCategory.LIGHT_AND_TIMING,
        rewardStock = FilmStock.FADED_KODAK,
        targetCount = 5
    ),
    FILL_FLASH_SNAPPY(
        title = "Pocket Strobe",
        description = "Capture 10 exposures with Fill-Flash or Auto Flash active.",
        category = MilestoneCategory.LIGHT_AND_TIMING,
        rewardStock = FilmStock.CCD_2005_CRISP,
        targetCount = 10
    ),
    SELF_TIMER_POISE(
        title = "In the Frame",
        description = "Capture 5 exposures using the 3s or 10s self-timer.",
        category = MilestoneCategory.LIGHT_AND_TIMING,
        rewardStock = null,
        rewardOverlayLabel = "Timer Sync Reticle",
        targetCount = 5
    ),

    // --- 3. Camera Stock Explorer (5) ---
    ANALOG_EXPLORER(
        title = "Analog Explorer",
        description = "Shoot with 3 different camera or film stocks.",
        category = MilestoneCategory.CAMERA_STOCK_EXPLORER,
        rewardStock = FilmStock.COOLPIX_DIGICAM,
        targetCount = 3
    ),
    CELLULOID_DEVOTEE(
        title = "Celluloid Devotee",
        description = "Shoot 24 exposures on 35mm Film stocks.",
        category = MilestoneCategory.CAMERA_STOCK_EXPLORER,
        rewardStock = FilmStock.PORTRA_400,
        targetCount = 24
    ),
    INSTANT_ALCHEMIST(
        title = "Instant Alchemist",
        description = "Shoot 12 exposures on Polaroid / Instant stocks.",
        category = MilestoneCategory.CAMERA_STOCK_EXPLORER,
        rewardStock = FilmStock.INSTANT_680_WARM,
        targetCount = 12
    ),
    Y2K_CCD_COLLECTOR(
        title = "Y2K Sensor Fan",
        description = "Shoot 12 exposures on Early-2000s CCD cameras.",
        category = MilestoneCategory.CAMERA_STOCK_EXPLORER,
        rewardStock = null,
        rewardFrame = PrintFrameStyle.FILM_SPROCKET,
        targetCount = 12
    ),
    STOCK_CONNOISSEUR(
        title = "Stock Connoisseur",
        description = "Shoot with 8 different camera or film stocks.",
        category = MilestoneCategory.CAMERA_STOCK_EXPLORER,
        rewardStock = null,
        rewardOverlayLabel = "Rangefinder Master Badge",
        targetCount = 8
    ),

    // --- 4. Framing & Craft (5) ---
    HORIZON_SHOOTER(
        title = "Horizon Line",
        description = "Capture 10 exposures holding the camera in landscape orientation.",
        category = MilestoneCategory.FRAMING_AND_CRAFT,
        rewardStock = null,
        rewardOverlayLabel = "Landscape Level Guide",
        targetCount = 10
    ),
    EXPOSURE_TUNER(
        title = "Zone System",
        description = "Capture 8 exposures with manual EV compensation adjusted.",
        category = MilestoneCategory.FRAMING_AND_CRAFT,
        rewardStock = null,
        rewardOverlayLabel = "EV Spot Meter Overlay",
        targetCount = 8
    ),
    RANGEFINDER_35MM(
        title = "Bright-Line Eye",
        description = "Capture 10 exposures using 28mm, 35mm, or 50mm frame lines.",
        category = MilestoneCategory.FRAMING_AND_CRAFT,
        rewardStock = null,
        rewardOverlayLabel = "Optical Frame Finder",
        targetCount = 10
    ),
    WIDE_CINEMA_EYE(
        title = "Widescreen Print",
        description = "Capture 6 exposures using the 16:9 or 3:2 aspect ratio mask.",
        category = MilestoneCategory.FRAMING_AND_CRAFT,
        rewardStock = null,
        rewardFrame = PrintFrameStyle.POLAROID_WHITE,
        targetCount = 6
    ),
    CENTURY_SHUTTER(
        title = "Century Club",
        description = "Expose 100 frames across all your film rolls.",
        category = MilestoneCategory.FRAMING_AND_CRAFT,
        rewardStock = null,
        rewardOverlayLabel = "Centurion Quartz Stamp",
        targetCount = 100
    ),

    // --- 5. Hidden / Streak Challenges (5) ---
    WEEKEND_WARRIOR(
        title = "Two-Week Streak",
        description = "Shoot film across 2 consecutive calendar weeks.",
        category = MilestoneCategory.HIDDEN_STREAK_CHALLENGES,
        rewardStock = null,
        rewardOverlayLabel = "Streak Flame Badge",
        targetCount = 2,
        isHiddenUntilUnlocked = true
    ),
    QUARTER_CENTURY_TRIPLE(
        title = "Three-Roll Marathon",
        description = "Finish 3 full 24-exposure rolls without sealing early.",
        category = MilestoneCategory.HIDDEN_STREAK_CHALLENGES,
        rewardStock = null,
        rewardOverlayLabel = "Marathon Film Canister",
        targetCount = 3,
        isHiddenUntilUnlocked = true
    ),
    MIDNIGHT_SHUTTER(
        title = "After Midnight",
        description = "Capture a stealth exposure between 12:00 AM and 3:59 AM.",
        category = MilestoneCategory.HIDDEN_STREAK_CHALLENGES,
        rewardStock = null,
        rewardOverlayLabel = "Tungsten Night Crosshair",
        targetCount = 1,
        isHiddenUntilUnlocked = true
    ),
    GALLERY_CURATOR(
        title = "Print Curator",
        description = "Export 10 developed prints to your device Gallery.",
        category = MilestoneCategory.HIDDEN_STREAK_CHALLENGES,
        rewardStock = null,
        rewardOverlayLabel = "Gallery Print Seal",
        targetCount = 10,
        isHiddenUntilUnlocked = true
    ),
    THUMB_WHEEL_PURIST(
        title = "Manual Winder",
        description = "Advance and shoot 12 frames with the tactile thumb-wheel enabled.",
        category = MilestoneCategory.HIDDEN_STREAK_CHALLENGES,
        rewardStock = null,
        rewardOverlayLabel = "Mechanical Winder Emblem",
        targetCount = 12,
        isHiddenUntilUnlocked = true
    )
}

data class MilestoneProgressItem(
    val milestone: AchievementMilestone,
    val unlocked: Boolean,
    val currentCount: Int,
    val targetCount: Int
)

data class ShotTelemetryEvent(
    val filmStock: FilmStock,
    val capturedAtMillis: Long,
    val flashMode: FlashModeOption = FlashModeOption.AUTO,
    val selfTimerSeconds: Int = 0,
    val isLandscape: Boolean = false,
    val evAdjusted: Boolean = false,
    val focalFrameLine: FocalFrameLine = FocalFrameLine.NONE,
    val aspectRatioMask: AspectRatioMask = AspectRatioMask.RATIO_4_3,
    val thumbWheelUsed: Boolean = false
)

data class QuotaAndMilestonesState(
    val availableRolls: Int = DeveloperAuthConfig.BASE_WEEKLY_ROLLS,
    val nextWeekResetMillis: Long = 0L,
    val rollsDevelopedCount: Int = 0,
    val earlySealedRollsCount: Int = 0,
    val nightShotsCount: Int = 0,
    val goldenHourShotsCount: Int = 0,
    val dawnShotsCount: Int = 0,
    val midnightShotsCount: Int = 0,
    val flashShotsCount: Int = 0,
    val timerShotsCount: Int = 0,
    val full24RollsCount: Int = 0,
    val distinctStocksCount: Int = 0,
    val film35mmShotsCount: Int = 0,
    val instantShotsCount: Int = 0,
    val ccdShotsCount: Int = 0,
    val landscapeShotsCount: Int = 0,
    val evAdjustedShotsCount: Int = 0,
    val frameLineShotsCount: Int = 0,
    val wideAspectShotsCount: Int = 0,
    val totalShotsCount: Int = 0,
    val weeklyStreakCount: Int = 0,
    val exportedPrintsCount: Int = 0,
    val thumbWheelShotsCount: Int = 0,
    val unlockedMilestones: Set<AchievementMilestone> = emptySet(),
    val unlockedRewardStocks: Set<FilmStock> = emptySet()
) {
    val milestoneItems: List<MilestoneProgressItem>
        get() = AchievementMilestone.entries.map { milestone ->
            val current = progressFor(milestone).coerceAtMost(milestone.targetCount)
            MilestoneProgressItem(
                milestone = milestone,
                unlocked = milestone in unlockedMilestones,
                currentCount = current,
                targetCount = milestone.targetCount
            )
        }

    private fun progressFor(milestone: AchievementMilestone): Int = when (milestone) {
        AchievementMilestone.FIRST_ROLL_DEVELOPED -> rollsDevelopedCount
        AchievementMilestone.FULL_24_PURIST -> full24RollsCount
        AchievementMilestone.EARLY_DARKROOM_RUN -> earlySealedRollsCount
        AchievementMilestone.INSTANT_COLLECTOR -> rollsDevelopedCount
        AchievementMilestone.DARKROOM_ARCHIVIST -> rollsDevelopedCount
        AchievementMilestone.NIGHT_OWL -> nightShotsCount
        AchievementMilestone.GOLDEN_HOUR_CHASER -> goldenHourShotsCount
        AchievementMilestone.DAWN_PATROL -> dawnShotsCount
        AchievementMilestone.FILL_FLASH_SNAPPY -> flashShotsCount
        AchievementMilestone.SELF_TIMER_POISE -> timerShotsCount
        AchievementMilestone.ANALOG_EXPLORER -> distinctStocksCount
        AchievementMilestone.CELLULOID_DEVOTEE -> film35mmShotsCount
        AchievementMilestone.INSTANT_ALCHEMIST -> instantShotsCount
        AchievementMilestone.Y2K_CCD_COLLECTOR -> ccdShotsCount
        AchievementMilestone.STOCK_CONNOISSEUR -> distinctStocksCount
        AchievementMilestone.HORIZON_SHOOTER -> landscapeShotsCount
        AchievementMilestone.EXPOSURE_TUNER -> evAdjustedShotsCount
        AchievementMilestone.RANGEFINDER_35MM -> frameLineShotsCount
        AchievementMilestone.WIDE_CINEMA_EYE -> wideAspectShotsCount
        AchievementMilestone.CENTURY_SHUTTER -> totalShotsCount
        AchievementMilestone.WEEKEND_WARRIOR -> weeklyStreakCount
        AchievementMilestone.QUARTER_CENTURY_TRIPLE -> full24RollsCount
        AchievementMilestone.MIDNIGHT_SHUTTER -> midnightShotsCount
        AchievementMilestone.GALLERY_CURATOR -> exportedPrintsCount
        AchievementMilestone.THUMB_WHEEL_PURIST -> thumbWheelShotsCount
    }
}

/**
 * Manages the weekly roll quota (`3 + (remaining / 2)` carryover formula)
 * and 25 tiered offline milestones across 5 categories with safe progress migration.
 */
class QuotaAndAchievementsManager(private val context: Context) {

    val state: Flow<QuotaAndMilestonesState> = context.quotaDataStore.data.map { prefs ->
        val now = System.currentTimeMillis()
        val weekStart = prefs[KEY_WEEK_START] ?: 0L
        val storedRemaining = prefs[KEY_AVAILABLE_ROLLS] ?: DeveloperAuthConfig.BASE_WEEKLY_ROLLS

        val computed = computeRollover(storedRemaining, weekStart, now)
        val unlockedNames = prefs[KEY_UNLOCKED_MILESTONES] ?: emptySet()
        val unlockedSet = unlockedNames.mapNotNull { name ->
            AchievementMilestone.entries.firstOrNull { it.name == name }
        }.toSet()
        val rewardStocks = unlockedSet.mapNotNull { it.rewardStock }.toSet()

        QuotaAndMilestonesState(
            availableRolls = computed.first,
            nextWeekResetMillis = computed.second + WEEK_MILLIS,
            rollsDevelopedCount = prefs[KEY_ROLLS_DEVELOPED] ?: 0,
            earlySealedRollsCount = prefs[KEY_EARLY_SEALED_ROLLS] ?: 0,
            nightShotsCount = prefs[KEY_NIGHT_SHOTS] ?: 0,
            goldenHourShotsCount = prefs[KEY_GOLDEN_HOUR_SHOTS] ?: 0,
            dawnShotsCount = prefs[KEY_DAWN_SHOTS] ?: 0,
            midnightShotsCount = prefs[KEY_MIDNIGHT_SHOTS] ?: 0,
            flashShotsCount = prefs[KEY_FLASH_SHOTS] ?: 0,
            timerShotsCount = prefs[KEY_TIMER_SHOTS] ?: 0,
            full24RollsCount = prefs[KEY_FULL_24_ROLLS] ?: 0,
            distinctStocksCount = (prefs[KEY_DISTINCT_STOCKS] ?: emptySet()).size,
            film35mmShotsCount = prefs[KEY_FILM_35MM_SHOTS] ?: 0,
            instantShotsCount = prefs[KEY_INSTANT_SHOTS] ?: 0,
            ccdShotsCount = prefs[KEY_CCD_SHOTS] ?: 0,
            landscapeShotsCount = prefs[KEY_LANDSCAPE_SHOTS] ?: 0,
            evAdjustedShotsCount = prefs[KEY_EV_ADJUSTED_SHOTS] ?: 0,
            frameLineShotsCount = prefs[KEY_FRAME_LINE_SHOTS] ?: 0,
            wideAspectShotsCount = prefs[KEY_WIDE_ASPECT_SHOTS] ?: 0,
            totalShotsCount = prefs[KEY_TOTAL_SHOTS] ?: 0,
            weeklyStreakCount = prefs[KEY_WEEKLY_STREAK] ?: 0,
            exportedPrintsCount = prefs[KEY_EXPORTED_PRINTS] ?: 0,
            thumbWheelShotsCount = prefs[KEY_THUMB_WHEEL_SHOTS] ?: 0,
            unlockedMilestones = unlockedSet,
            unlockedRewardStocks = rewardStocks
        )
    }

    suspend fun syncWeeklyRolloverIfNeeded() {
        val now = System.currentTimeMillis()
        context.quotaDataStore.edit { prefs ->
            val weekStart = prefs[KEY_WEEK_START] ?: 0L
            if (weekStart == 0L) {
                prefs[KEY_WEEK_START] = now
                prefs[KEY_AVAILABLE_ROLLS] = DeveloperAuthConfig.BASE_WEEKLY_ROLLS
            } else {
                val elapsedWeeks = ((now - weekStart) / WEEK_MILLIS).toInt()
                if (elapsedWeeks >= 1) {
                    var remaining = prefs[KEY_AVAILABLE_ROLLS] ?: DeveloperAuthConfig.BASE_WEEKLY_ROLLS
                    repeat(elapsedWeeks) {
                        remaining = DeveloperAuthConfig.BASE_WEEKLY_ROLLS + (remaining / 2)
                    }
                    prefs[KEY_AVAILABLE_ROLLS] = remaining
                    prefs[KEY_WEEK_START] = weekStart + elapsedWeeks * WEEK_MILLIS
                }
            }

            // Safely migrate any previously earned counters into the 25-milestone table
            val unlocked = (prefs[KEY_UNLOCKED_MILESTONES] ?: emptySet()).toMutableSet()
            evaluateAndUnlock(prefs, unlocked)
            prefs[KEY_UNLOCKED_MILESTONES] = unlocked
        }
    }

    suspend fun tryConsumeRollFromQuota(): Boolean {
        syncWeeklyRolloverIfNeeded()
        var consumed = false
        context.quotaDataStore.edit { prefs ->
            val available = prefs[KEY_AVAILABLE_ROLLS] ?: DeveloperAuthConfig.BASE_WEEKLY_ROLLS
            if (available > 0) {
                prefs[KEY_AVAILABLE_ROLLS] = available - 1
                consumed = true
            }
        }
        return consumed
    }

    suspend fun hasAvailableQuota(): Boolean {
        return state.first().availableRolls > 0
    }

    suspend fun resetWeeklyRollQuota() {
        context.quotaDataStore.edit { prefs ->
            prefs[KEY_WEEK_START] = System.currentTimeMillis()
            prefs[KEY_AVAILABLE_ROLLS] = DeveloperAuthConfig.BASE_WEEKLY_ROLLS
        }
    }

    suspend fun recordShotCaptured(event: ShotTelemetryEvent): List<AchievementMilestone> {
        val newlyUnlocked = mutableListOf<AchievementMilestone>()
        val zoned = Instant.ofEpochMilli(event.capturedAtMillis).atZone(ZoneId.systemDefault())
        val hour = zoned.hour
        val weekBucket = zoned.year * 100 + zoned.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())

        context.quotaDataStore.edit { prefs ->
            val unlocked = (prefs[KEY_UNLOCKED_MILESTONES] ?: emptySet()).toMutableSet()

            prefs[KEY_TOTAL_SHOTS] = (prefs[KEY_TOTAL_SHOTS] ?: 0) + 1

            val stocks = (prefs[KEY_DISTINCT_STOCKS] ?: emptySet()).toMutableSet()
            stocks.add(event.filmStock.name)
            prefs[KEY_DISTINCT_STOCKS] = stocks

            when (event.filmStock.family) {
                CameraFamily.FILM_35MM -> prefs[KEY_FILM_35MM_SHOTS] = (prefs[KEY_FILM_35MM_SHOTS] ?: 0) + 1
                CameraFamily.POLAROID -> prefs[KEY_INSTANT_SHOTS] = (prefs[KEY_INSTANT_SHOTS] ?: 0) + 1
                CameraFamily.DIGITAL_CCD -> prefs[KEY_CCD_SHOTS] = (prefs[KEY_CCD_SHOTS] ?: 0) + 1
            }

            if (hour >= 20) {
                prefs[KEY_NIGHT_SHOTS] = (prefs[KEY_NIGHT_SHOTS] ?: 0) + 1
            }
            if (hour in 17..19) {
                prefs[KEY_GOLDEN_HOUR_SHOTS] = (prefs[KEY_GOLDEN_HOUR_SHOTS] ?: 0) + 1
            }
            if (hour in 5..8) {
                prefs[KEY_DAWN_SHOTS] = (prefs[KEY_DAWN_SHOTS] ?: 0) + 1
            }
            if (hour in 0..3) {
                prefs[KEY_MIDNIGHT_SHOTS] = (prefs[KEY_MIDNIGHT_SHOTS] ?: 0) + 1
            }

            if (event.flashMode != FlashModeOption.OFF) {
                prefs[KEY_FLASH_SHOTS] = (prefs[KEY_FLASH_SHOTS] ?: 0) + 1
            }
            if (event.selfTimerSeconds > 0) {
                prefs[KEY_TIMER_SHOTS] = (prefs[KEY_TIMER_SHOTS] ?: 0) + 1
            }
            if (event.isLandscape) {
                prefs[KEY_LANDSCAPE_SHOTS] = (prefs[KEY_LANDSCAPE_SHOTS] ?: 0) + 1
            }
            if (event.evAdjusted) {
                prefs[KEY_EV_ADJUSTED_SHOTS] = (prefs[KEY_EV_ADJUSTED_SHOTS] ?: 0) + 1
            }
            if (event.focalFrameLine != FocalFrameLine.NONE) {
                prefs[KEY_FRAME_LINE_SHOTS] = (prefs[KEY_FRAME_LINE_SHOTS] ?: 0) + 1
            }
            if (event.aspectRatioMask == AspectRatioMask.RATIO_16_9 ||
                event.aspectRatioMask == AspectRatioMask.RATIO_3_2
            ) {
                prefs[KEY_WIDE_ASPECT_SHOTS] = (prefs[KEY_WIDE_ASPECT_SHOTS] ?: 0) + 1
            }
            if (event.thumbWheelUsed) {
                prefs[KEY_THUMB_WHEEL_SHOTS] = (prefs[KEY_THUMB_WHEEL_SHOTS] ?: 0) + 1
            }

            // Update weekly shooting streak
            val lastWeek = prefs[KEY_LAST_SHOT_WEEK_BUCKET] ?: 0
            val currentStreak = prefs[KEY_WEEKLY_STREAK] ?: 0
            if (lastWeek == 0) {
                prefs[KEY_WEEKLY_STREAK] = 1
                prefs[KEY_LAST_SHOT_WEEK_BUCKET] = weekBucket
            } else if (weekBucket != lastWeek) {
                val isConsecutive = (weekBucket - lastWeek == 1) || (weekBucket - lastWeek in 48..53)
                prefs[KEY_WEEKLY_STREAK] = if (isConsecutive) currentStreak + 1 else 1
                prefs[KEY_LAST_SHOT_WEEK_BUCKET] = weekBucket
            }

            newlyUnlocked.addAll(evaluateAndUnlock(prefs, unlocked))
            prefs[KEY_UNLOCKED_MILESTONES] = unlocked
        }
        return newlyUnlocked
    }

    suspend fun recordRollDeveloped(
        shotCount: Int,
        maxShots: Int,
        sealedEarly: Boolean = false
    ): List<AchievementMilestone> {
        val newlyUnlocked = mutableListOf<AchievementMilestone>()
        context.quotaDataStore.edit { prefs ->
            val unlocked = (prefs[KEY_UNLOCKED_MILESTONES] ?: emptySet()).toMutableSet()
            prefs[KEY_ROLLS_DEVELOPED] = (prefs[KEY_ROLLS_DEVELOPED] ?: 0) + 1

            if (shotCount >= maxShots) {
                prefs[KEY_FULL_24_ROLLS] = (prefs[KEY_FULL_24_ROLLS] ?: 0) + 1
            } else if (sealedEarly) {
                prefs[KEY_EARLY_SEALED_ROLLS] = (prefs[KEY_EARLY_SEALED_ROLLS] ?: 0) + 1
            }

            newlyUnlocked.addAll(evaluateAndUnlock(prefs, unlocked))
            prefs[KEY_UNLOCKED_MILESTONES] = unlocked
        }
        return newlyUnlocked
    }

    suspend fun recordPrintsExported(count: Int): List<AchievementMilestone> {
        if (count <= 0) return emptyList()
        val newlyUnlocked = mutableListOf<AchievementMilestone>()
        context.quotaDataStore.edit { prefs ->
            val unlocked = (prefs[KEY_UNLOCKED_MILESTONES] ?: emptySet()).toMutableSet()
            prefs[KEY_EXPORTED_PRINTS] = (prefs[KEY_EXPORTED_PRINTS] ?: 0) + count
            newlyUnlocked.addAll(evaluateAndUnlock(prefs, unlocked))
            prefs[KEY_UNLOCKED_MILESTONES] = unlocked
        }
        return newlyUnlocked
    }

    private fun evaluateAndUnlock(
        prefs: Preferences,
        unlocked: MutableSet<String>
    ): List<AchievementMilestone> {
        val newly = mutableListOf<AchievementMilestone>()
        val checks = mapOf(
            AchievementMilestone.FIRST_ROLL_DEVELOPED to (prefs[KEY_ROLLS_DEVELOPED] ?: 0),
            AchievementMilestone.FULL_24_PURIST to (prefs[KEY_FULL_24_ROLLS] ?: 0),
            AchievementMilestone.EARLY_DARKROOM_RUN to (prefs[KEY_EARLY_SEALED_ROLLS] ?: 0),
            AchievementMilestone.INSTANT_COLLECTOR to (prefs[KEY_ROLLS_DEVELOPED] ?: 0),
            AchievementMilestone.DARKROOM_ARCHIVIST to (prefs[KEY_ROLLS_DEVELOPED] ?: 0),
            AchievementMilestone.NIGHT_OWL to (prefs[KEY_NIGHT_SHOTS] ?: 0),
            AchievementMilestone.GOLDEN_HOUR_CHASER to (prefs[KEY_GOLDEN_HOUR_SHOTS] ?: 0),
            AchievementMilestone.DAWN_PATROL to (prefs[KEY_DAWN_SHOTS] ?: 0),
            AchievementMilestone.FILL_FLASH_SNAPPY to (prefs[KEY_FLASH_SHOTS] ?: 0),
            AchievementMilestone.SELF_TIMER_POISE to (prefs[KEY_TIMER_SHOTS] ?: 0),
            AchievementMilestone.ANALOG_EXPLORER to (prefs[KEY_DISTINCT_STOCKS] ?: emptySet()).size,
            AchievementMilestone.CELLULOID_DEVOTEE to (prefs[KEY_FILM_35MM_SHOTS] ?: 0),
            AchievementMilestone.INSTANT_ALCHEMIST to (prefs[KEY_INSTANT_SHOTS] ?: 0),
            AchievementMilestone.Y2K_CCD_COLLECTOR to (prefs[KEY_CCD_SHOTS] ?: 0),
            AchievementMilestone.STOCK_CONNOISSEUR to (prefs[KEY_DISTINCT_STOCKS] ?: emptySet()).size,
            AchievementMilestone.HORIZON_SHOOTER to (prefs[KEY_LANDSCAPE_SHOTS] ?: 0),
            AchievementMilestone.EXPOSURE_TUNER to (prefs[KEY_EV_ADJUSTED_SHOTS] ?: 0),
            AchievementMilestone.RANGEFINDER_35MM to (prefs[KEY_FRAME_LINE_SHOTS] ?: 0),
            AchievementMilestone.WIDE_CINEMA_EYE to (prefs[KEY_WIDE_ASPECT_SHOTS] ?: 0),
            AchievementMilestone.CENTURY_SHUTTER to (prefs[KEY_TOTAL_SHOTS] ?: 0),
            AchievementMilestone.WEEKEND_WARRIOR to (prefs[KEY_WEEKLY_STREAK] ?: 0),
            AchievementMilestone.QUARTER_CENTURY_TRIPLE to (prefs[KEY_FULL_24_ROLLS] ?: 0),
            AchievementMilestone.MIDNIGHT_SHUTTER to (prefs[KEY_MIDNIGHT_SHOTS] ?: 0),
            AchievementMilestone.GALLERY_CURATOR to (prefs[KEY_EXPORTED_PRINTS] ?: 0),
            AchievementMilestone.THUMB_WHEEL_PURIST to (prefs[KEY_THUMB_WHEEL_SHOTS] ?: 0)
        )

        for ((milestone, value) in checks) {
            if (value >= milestone.targetCount && unlocked.add(milestone.name)) {
                newly.add(milestone)
            }
        }
        return newly
    }

    private fun computeRollover(
        storedRemaining: Int,
        weekStart: Long,
        now: Long
    ): Pair<Int, Long> {
        if (weekStart == 0L) return DeveloperAuthConfig.BASE_WEEKLY_ROLLS to now
        val elapsedWeeks = ((now - weekStart) / WEEK_MILLIS).toInt()
        if (elapsedWeeks <= 0) return storedRemaining to weekStart

        var remaining = storedRemaining
        repeat(elapsedWeeks) {
            remaining = DeveloperAuthConfig.BASE_WEEKLY_ROLLS + (remaining / 2)
        }
        return remaining to (weekStart + elapsedWeeks * WEEK_MILLIS)
    }

    private companion object {
        const val WEEK_MILLIS = 7L * 24L * 60L * 60L * 1000L

        val KEY_AVAILABLE_ROLLS = intPreferencesKey("available_rolls")
        val KEY_WEEK_START = longPreferencesKey("week_start_millis")
        val KEY_ROLLS_DEVELOPED = intPreferencesKey("rolls_developed_count")
        val KEY_EARLY_SEALED_ROLLS = intPreferencesKey("early_sealed_rolls_count")
        val KEY_NIGHT_SHOTS = intPreferencesKey("night_shots_count")
        val KEY_GOLDEN_HOUR_SHOTS = intPreferencesKey("golden_hour_shots_count")
        val KEY_DAWN_SHOTS = intPreferencesKey("dawn_shots_count")
        val KEY_MIDNIGHT_SHOTS = intPreferencesKey("midnight_shots_count")
        val KEY_FLASH_SHOTS = intPreferencesKey("flash_shots_count")
        val KEY_TIMER_SHOTS = intPreferencesKey("timer_shots_count")
        val KEY_FULL_24_ROLLS = intPreferencesKey("full_24_rolls_count")
        val KEY_DISTINCT_STOCKS = stringSetPreferencesKey("distinct_stocks_used")
        val KEY_FILM_35MM_SHOTS = intPreferencesKey("film_35mm_shots_count")
        val KEY_INSTANT_SHOTS = intPreferencesKey("instant_shots_count")
        val KEY_CCD_SHOTS = intPreferencesKey("ccd_shots_count")
        val KEY_LANDSCAPE_SHOTS = intPreferencesKey("landscape_shots_count")
        val KEY_EV_ADJUSTED_SHOTS = intPreferencesKey("ev_adjusted_shots_count")
        val KEY_FRAME_LINE_SHOTS = intPreferencesKey("frame_line_shots_count")
        val KEY_WIDE_ASPECT_SHOTS = intPreferencesKey("wide_aspect_shots_count")
        val KEY_TOTAL_SHOTS = intPreferencesKey("total_shots_count")
        val KEY_WEEKLY_STREAK = intPreferencesKey("weekly_streak_count")
        val KEY_LAST_SHOT_WEEK_BUCKET = intPreferencesKey("last_shot_week_bucket")
        val KEY_EXPORTED_PRINTS = intPreferencesKey("exported_prints_count")
        val KEY_THUMB_WHEEL_SHOTS = intPreferencesKey("thumb_wheel_shots_count")
        val KEY_UNLOCKED_MILESTONES = stringSetPreferencesKey("unlocked_milestones")
    }
}
