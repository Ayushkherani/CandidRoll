package com.candidroll.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.candidroll.app.data.model.AspectRatioMask
import com.candidroll.app.data.model.CompositionOverlayMode
import com.candidroll.app.data.model.FlashModeOption
import com.candidroll.app.data.model.FocalFrameLine
import com.candidroll.app.data.model.GoldenSpiralOrientation
import com.candidroll.app.data.model.MergeMode
import com.candidroll.app.data.model.QuartzDateColor
import com.candidroll.app.data.model.QuartzDateFormat
import com.candidroll.app.data.model.ResolutionTier
import com.candidroll.app.data.model.ShutterSoundProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "candid_roll_prefs")

class AppPreferences(private val context: Context) {

    val dateStampEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DATE_STAMP_ENABLED] ?: true
    }

    val quartzDateColor: Flow<QuartzDateColor> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_QUARTZ_DATE_COLOR], QuartzDateColor.AMBER_LED)
    }

    val quartzDateFormat: Flow<QuartzDateFormat> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_QUARTZ_DATE_FORMAT], QuartzDateFormat.DD_MM_YY)
    }

    val shutterHapticsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SHUTTER_HAPTICS_ENABLED] ?: true
    }

    val thumbWheelAdvanceEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_THUMB_WHEEL_ADVANCE_ENABLED] ?: false
    }

    val thumbWheelHapticsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_THUMB_WHEEL_HAPTICS_ENABLED] ?: true
    }

    val shutterSoundProfile: Flow<ShutterSoundProfile> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_SHUTTER_SOUND_PROFILE], ShutterSoundProfile.MECHANICAL_LEAF)
    }

    val gridOverlayEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_GRID_OVERLAY_ENABLED] ?: false
    }

    val compositionGuidesEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_COMPOSITION_GUIDES_ENABLED] ?: true
    }

    val compositionOverlayMode: Flow<CompositionOverlayMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_COMPOSITION_OVERLAY_MODE]
        if (!raw.isNullOrBlank()) {
            enumByName(raw, CompositionOverlayMode.PLUS_GUIDES)
        } else {
            val grid = prefs[KEY_GRID_OVERLAY_ENABLED] ?: false
            val plus = prefs[KEY_COMPOSITION_GUIDES_ENABLED] ?: true
            when {
                grid -> CompositionOverlayMode.RULE_OF_THIRDS
                plus -> CompositionOverlayMode.PLUS_GUIDES
                else -> CompositionOverlayMode.OFF
            }
        }
    }

    val goldenSpiralOrientation: Flow<GoldenSpiralOrientation> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_GOLDEN_SPIRAL_ORIENTATION], GoldenSpiralOrientation.BOTTOM_RIGHT)
    }

    val focalFrameLine: Flow<FocalFrameLine> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_FOCAL_FRAME_LINE], FocalFrameLine.NONE)
    }

    val mergeMode: Flow<MergeMode> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_MERGE_MODE], MergeMode.AUTO_LOW_LIGHT)
    }

    val resolutionTier: Flow<ResolutionTier> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_RESOLUTION_TIER], ResolutionTier.STANDARD_4MP)
    }

    val aspectRatioMask: Flow<AspectRatioMask> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_ASPECT_RATIO_MASK], AspectRatioMask.RATIO_4_3)
    }

    val flashMode: Flow<FlashModeOption> = context.dataStore.data.map { prefs ->
        enumByName(prefs[KEY_FLASH_MODE], FlashModeOption.AUTO)
    }

    val saveGpsExif: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SAVE_GPS_EXIF] ?: false
    }

    val autoSaveToGalleryAt9Am: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_SAVE_9AM] ?: false
    }

    val revealChimeEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_REVEAL_CHIME_ENABLED] ?: true
    }

    val isDeveloperUnlocked: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEVELOPER_UNLOCKED] ?: false
    }

    val instantShotToPhotoEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        (prefs[KEY_DEVELOPER_UNLOCKED] ?: false) && (prefs[KEY_INSTANT_SHOT_TO_PHOTO] ?: false)
    }

    val unlockAllCameras: Flow<Boolean> = context.dataStore.data.map { prefs ->
        (prefs[KEY_DEVELOPER_UNLOCKED] ?: false) && (prefs[KEY_UNLOCK_ALL_CAMERAS] ?: false)
    }

    val burstHudEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        (prefs[KEY_DEVELOPER_UNLOCKED] ?: false) && (prefs[KEY_BURST_HUD_ENABLED] ?: false)
    }

    suspend fun setDateStampEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DATE_STAMP_ENABLED] = enabled }
    }

    suspend fun setQuartzDateColor(color: QuartzDateColor) {
        context.dataStore.edit { it[KEY_QUARTZ_DATE_COLOR] = color.name }
    }

    suspend fun setQuartzDateFormat(format: QuartzDateFormat) {
        context.dataStore.edit { it[KEY_QUARTZ_DATE_FORMAT] = format.name }
    }

    suspend fun setShutterHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHUTTER_HAPTICS_ENABLED] = enabled }
    }

    suspend fun setThumbWheelAdvanceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_THUMB_WHEEL_ADVANCE_ENABLED] = enabled }
    }

    suspend fun setThumbWheelHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_THUMB_WHEEL_HAPTICS_ENABLED] = enabled }
    }

    suspend fun setShutterSoundProfile(profile: ShutterSoundProfile) {
        context.dataStore.edit { it[KEY_SHUTTER_SOUND_PROFILE] = profile.name }
    }

    suspend fun setGridOverlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_GRID_OVERLAY_ENABLED] = enabled }
    }

    suspend fun setCompositionGuidesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_COMPOSITION_GUIDES_ENABLED] = enabled }
    }

    suspend fun setCompositionOverlayMode(mode: CompositionOverlayMode) {
        context.dataStore.edit { it[KEY_COMPOSITION_OVERLAY_MODE] = mode.name }
    }

    suspend fun setGoldenSpiralOrientation(orientation: GoldenSpiralOrientation) {
        context.dataStore.edit { it[KEY_GOLDEN_SPIRAL_ORIENTATION] = orientation.name }
    }

    suspend fun setFocalFrameLine(frameLine: FocalFrameLine) {
        context.dataStore.edit { it[KEY_FOCAL_FRAME_LINE] = frameLine.name }
    }

    suspend fun setMergeMode(mode: MergeMode) {
        context.dataStore.edit { it[KEY_MERGE_MODE] = mode.name }
    }

    suspend fun setResolutionTier(tier: ResolutionTier) {
        context.dataStore.edit { it[KEY_RESOLUTION_TIER] = tier.name }
    }

    suspend fun setAspectRatioMask(mask: AspectRatioMask) {
        context.dataStore.edit { it[KEY_ASPECT_RATIO_MASK] = mask.name }
    }

    suspend fun setFlashMode(mode: FlashModeOption) {
        context.dataStore.edit { it[KEY_FLASH_MODE] = mode.name }
    }

    suspend fun setSaveGpsExif(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SAVE_GPS_EXIF] = enabled }
    }

    suspend fun setAutoSaveToGalleryAt9Am(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_SAVE_9AM] = enabled }
    }

    suspend fun setRevealChimeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REVEAL_CHIME_ENABLED] = enabled }
    }

    suspend fun setDeveloperUnlocked(unlocked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEVELOPER_UNLOCKED] = unlocked
            if (!unlocked) {
                prefs[KEY_INSTANT_SHOT_TO_PHOTO] = false
                prefs[KEY_UNLOCK_ALL_CAMERAS] = false
                prefs[KEY_BURST_HUD_ENABLED] = false
            }
        }
    }

    suspend fun setInstantShotToPhotoEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_INSTANT_SHOT_TO_PHOTO] = enabled }
    }

    suspend fun setUnlockAllCameras(enabled: Boolean) {
        context.dataStore.edit { it[KEY_UNLOCK_ALL_CAMERAS] = enabled }
    }

    suspend fun setBurstHudEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BURST_HUD_ENABLED] = enabled }
    }

    private inline fun <reified T : Enum<T>> enumByName(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    private companion object {
        val KEY_DATE_STAMP_ENABLED = booleanPreferencesKey("date_stamp_enabled")
        val KEY_QUARTZ_DATE_COLOR = stringPreferencesKey("quartz_date_color")
        val KEY_QUARTZ_DATE_FORMAT = stringPreferencesKey("quartz_date_format")
        val KEY_SHUTTER_HAPTICS_ENABLED = booleanPreferencesKey("shutter_haptics_enabled")
        val KEY_THUMB_WHEEL_ADVANCE_ENABLED = booleanPreferencesKey("thumb_wheel_advance_enabled")
        val KEY_THUMB_WHEEL_HAPTICS_ENABLED = booleanPreferencesKey("thumb_wheel_haptics_enabled")
        val KEY_SHUTTER_SOUND_PROFILE = stringPreferencesKey("shutter_sound_profile")
        val KEY_GRID_OVERLAY_ENABLED = booleanPreferencesKey("grid_overlay_enabled")
        val KEY_COMPOSITION_GUIDES_ENABLED = booleanPreferencesKey("composition_guides_enabled")
        val KEY_COMPOSITION_OVERLAY_MODE = stringPreferencesKey("composition_overlay_mode")
        val KEY_GOLDEN_SPIRAL_ORIENTATION = stringPreferencesKey("golden_spiral_orientation")
        val KEY_FOCAL_FRAME_LINE = stringPreferencesKey("focal_frame_line")
        val KEY_MERGE_MODE = stringPreferencesKey("merge_mode")
        val KEY_RESOLUTION_TIER = stringPreferencesKey("resolution_tier")
        val KEY_ASPECT_RATIO_MASK = stringPreferencesKey("aspect_ratio_mask")
        val KEY_FLASH_MODE = stringPreferencesKey("flash_mode")
        val KEY_SAVE_GPS_EXIF = booleanPreferencesKey("save_gps_exif")
        val KEY_AUTO_SAVE_9AM = booleanPreferencesKey("auto_save_9am")
        val KEY_REVEAL_CHIME_ENABLED = booleanPreferencesKey("reveal_chime_enabled")
        val KEY_DEVELOPER_UNLOCKED = booleanPreferencesKey("developer_unlocked")
        val KEY_INSTANT_SHOT_TO_PHOTO = booleanPreferencesKey("instant_shot_to_photo")
        val KEY_UNLOCK_ALL_CAMERAS = booleanPreferencesKey("unlock_all_cameras")
        val KEY_BURST_HUD_ENABLED = booleanPreferencesKey("burst_hud_enabled")
    }
}
