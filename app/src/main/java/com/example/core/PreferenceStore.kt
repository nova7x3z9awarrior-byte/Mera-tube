package com.example.core

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val Context.suiiDataStore: DataStore<Preferences> by preferencesDataStore(name = "suii_tube_prefs")

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val languageTag: String = "",
    val preferredQualityHeight: Int = 1080,
    val rememberQuality: Boolean = true,
    val preferredAudioLanguage: String = "",
    val preferredPlaybackSpeed: Float = 1.0f,
    val rememberPlaybackSpeed: Boolean = false,
    val rememberPlaybackPosition: Boolean = true,
    val autoplayEnabled: Boolean = true,
    val backgroundPlaybackEnabled: Boolean = true,
    val miniPlayerEnabled: Boolean = true,
    val autoPipEnabled: Boolean = true,
    val gesturesSeekEnabled: Boolean = true,
    val gesturesBrightnessVolumeEnabled: Boolean = true,
    val gesturesPinchZoomEnabled: Boolean = true,
    val gesturesDoubleTapSeekSec: Int = 10,
    val hideShorts: Boolean = false,
    val privateBrowsing: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticStrength: Float = 1.0f,
    val motionScale: Float = 1.0f,
    val sponsorBlockEnabled: Boolean = true,
    val sponsorBlockCategories: Set<String> = setOf(
        "sponsor", "selfpromo", "interaction", "intro", "outro", "preview", "music_offtopic", "filler"
    ),
    val deArrowEnabled: Boolean = false,
    val deArrowTitles: Boolean = true,
    val deArrowThumbnails: Boolean = true,
    val downloadQuality: String = "360p",
    val downloadRemember30Days: Boolean = true,
    val downloadWifiOnly: Boolean = false,
    val subtitleFontSizeSp: Float = 16f,
    val subtitleBgOpacity: Float = 0.72f
)

class PreferenceStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val LANG = stringPreferencesKey("language_tag")
        val QUALITY = intPreferencesKey("preferred_quality_height")
        val REMEMBER_QUALITY = booleanPreferencesKey("remember_quality")
        val AUDIO_LANG = stringPreferencesKey("preferred_audio_lang")
        val SPEED = floatPreferencesKey("preferred_speed")
        val REMEMBER_SPEED = booleanPreferencesKey("remember_speed")
        val REMEMBER_POS = booleanPreferencesKey("remember_pos")
        val AUTOPLAY = booleanPreferencesKey("autoplay")
        val BG_PLAY = booleanPreferencesKey("bg_play")
        val MINI_PLAYER = booleanPreferencesKey("mini_player")
        val AUTO_PIP = booleanPreferencesKey("auto_pip")
        val GESTURE_SEEK = booleanPreferencesKey("gesture_seek")
        val GESTURE_BV = booleanPreferencesKey("gesture_bv")
        val GESTURE_ZOOM = booleanPreferencesKey("gesture_zoom")
        val DOUBLE_TAP_SEC = intPreferencesKey("double_tap_sec")
        val HIDE_SHORTS = booleanPreferencesKey("hide_shorts")
        val PRIVATE_BROWSING = booleanPreferencesKey("private_browsing")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_STRENGTH = floatPreferencesKey("haptic_strength")
        val MOTION_SCALE = floatPreferencesKey("motion_scale")
        val SB_ENABLED = booleanPreferencesKey("sb_enabled")
        val SB_CATS = stringSetPreferencesKey("sb_categories")
        val DA_ENABLED = booleanPreferencesKey("da_enabled")
        val DA_TITLES = booleanPreferencesKey("da_titles")
        val DA_THUMBS = booleanPreferencesKey("da_thumbs")
        val DL_QUALITY = stringPreferencesKey("dl_quality")
        val DL_REMEMBER = booleanPreferencesKey("dl_remember")
        val DL_WIFI_ONLY = booleanPreferencesKey("dl_wifi_only")
        val SUB_FONT_SP = floatPreferencesKey("sub_font_sp")
        val SUB_BG_OPACITY = floatPreferencesKey("sub_bg_opacity")
    }

    val settingsFlow: Flow<AppSettings> = context.suiiDataStore.data.map { p ->
        AppSettings(
            themeMode = p[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            languageTag = p[Keys.LANG] ?: "",
            preferredQualityHeight = p[Keys.QUALITY] ?: 1080,
            rememberQuality = p[Keys.REMEMBER_QUALITY] ?: true,
            preferredAudioLanguage = p[Keys.AUDIO_LANG] ?: "",
            preferredPlaybackSpeed = p[Keys.SPEED] ?: 1.0f,
            rememberPlaybackSpeed = p[Keys.REMEMBER_SPEED] ?: false,
            rememberPlaybackPosition = p[Keys.REMEMBER_POS] ?: true,
            autoplayEnabled = p[Keys.AUTOPLAY] ?: true,
            backgroundPlaybackEnabled = p[Keys.BG_PLAY] ?: true,
            miniPlayerEnabled = p[Keys.MINI_PLAYER] ?: true,
            autoPipEnabled = p[Keys.AUTO_PIP] ?: true,
            gesturesSeekEnabled = p[Keys.GESTURE_SEEK] ?: true,
            gesturesBrightnessVolumeEnabled = p[Keys.GESTURE_BV] ?: true,
            gesturesPinchZoomEnabled = p[Keys.GESTURE_ZOOM] ?: true,
            gesturesDoubleTapSeekSec = p[Keys.DOUBLE_TAP_SEC] ?: 10,
            hideShorts = p[Keys.HIDE_SHORTS] ?: false,
            privateBrowsing = p[Keys.PRIVATE_BROWSING] ?: false,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            hapticStrength = p[Keys.HAPTIC_STRENGTH] ?: 1.0f,
            motionScale = p[Keys.MOTION_SCALE] ?: 1.0f,
            sponsorBlockEnabled = p[Keys.SB_ENABLED] ?: true,
            sponsorBlockCategories = p[Keys.SB_CATS] ?: AppSettings().sponsorBlockCategories,
            deArrowEnabled = p[Keys.DA_ENABLED] ?: false,
            deArrowTitles = p[Keys.DA_TITLES] ?: true,
            deArrowThumbnails = p[Keys.DA_THUMBS] ?: true,
            downloadQuality = p[Keys.DL_QUALITY] ?: "360p",
            downloadRemember30Days = p[Keys.DL_REMEMBER] ?: true,
            downloadWifiOnly = p[Keys.DL_WIFI_ONLY] ?: false,
            subtitleFontSizeSp = p[Keys.SUB_FONT_SP] ?: 16f,
            subtitleBgOpacity = p[Keys.SUB_BG_OPACITY] ?: 0.72f
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        val current = settingsFlow.first()
        val next = transform(current)
        writeAll(next)
    }

    suspend fun writeAll(next: AppSettings) {
        context.suiiDataStore.edit { p ->
            p[Keys.THEME] = next.themeMode.name
            p[Keys.LANG] = next.languageTag
            p[Keys.QUALITY] = next.preferredQualityHeight
            p[Keys.REMEMBER_QUALITY] = next.rememberQuality
            p[Keys.AUDIO_LANG] = next.preferredAudioLanguage
            p[Keys.SPEED] = next.preferredPlaybackSpeed
            p[Keys.REMEMBER_SPEED] = next.rememberPlaybackSpeed
            p[Keys.REMEMBER_POS] = next.rememberPlaybackPosition
            p[Keys.AUTOPLAY] = next.autoplayEnabled
            p[Keys.BG_PLAY] = next.backgroundPlaybackEnabled
            p[Keys.MINI_PLAYER] = next.miniPlayerEnabled
            p[Keys.AUTO_PIP] = next.autoPipEnabled
            p[Keys.GESTURE_SEEK] = next.gesturesSeekEnabled
            p[Keys.GESTURE_BV] = next.gesturesBrightnessVolumeEnabled
            p[Keys.GESTURE_ZOOM] = next.gesturesPinchZoomEnabled
            p[Keys.DOUBLE_TAP_SEC] = next.gesturesDoubleTapSeekSec
            p[Keys.HIDE_SHORTS] = next.hideShorts
            p[Keys.PRIVATE_BROWSING] = next.privateBrowsing
            p[Keys.HAPTICS] = next.hapticsEnabled
            p[Keys.HAPTIC_STRENGTH] = next.hapticStrength
            p[Keys.MOTION_SCALE] = next.motionScale
            p[Keys.SB_ENABLED] = next.sponsorBlockEnabled
            p[Keys.SB_CATS] = next.sponsorBlockCategories
            p[Keys.DA_ENABLED] = next.deArrowEnabled
            p[Keys.DA_TITLES] = next.deArrowTitles
            p[Keys.DA_THUMBS] = next.deArrowThumbnails
            p[Keys.DL_QUALITY] = next.downloadQuality
            p[Keys.DL_REMEMBER] = next.downloadRemember30Days
            p[Keys.DL_WIFI_ONLY] = next.downloadWifiOnly
            p[Keys.SUB_FONT_SP] = next.subtitleFontSizeSp
            p[Keys.SUB_BG_OPACITY] = next.subtitleBgOpacity
        }
    }

    suspend fun exportJson(): String = json.encodeToString(settingsFlow.first())

    suspend fun importJson(raw: String): Result<AppSettings> = runCatching {
        val parsed = json.decodeFromString<AppSettings>(raw)
        writeAll(parsed)
        parsed
    }
}

/**
 * Snapshot cache scoped strictly by accountScope so one account's feed never bleeds into another.
 */
class ContentSnapshots(private val context: Context) {
    private val dir = File(context.cacheDir, "suii_snapshots").apply { mkdirs() }
    private val ttlMs = 30 * 60 * 1000L

    fun save(scope: String, key: String, payloadJson: String) {
        runCatching {
            val safeName = "${scope.hashCode()}_${key.hashCode()}.json"
            File(dir, safeName).writeText(payloadJson)
        }
    }

    fun load(scope: String, key: String): String? {
        return runCatching {
            val safeName = "${scope.hashCode()}_${key.hashCode()}.json"
            val f = File(dir, safeName)
            if (!f.exists()) return null
            if (System.currentTimeMillis() - f.lastModified() > ttlMs) {
                f.delete()
                return null
            }
            f.readText()
        }.getOrNull()
    }

    fun invalidateScope(scope: String) {
        val prefix = "${scope.hashCode()}_"
        dir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
    }

    fun clearAll() {
        dir.listFiles()?.forEach { it.delete() }
    }
}

object HapticsController {
    var enabled: Boolean = true

    fun tap(view: View?) {
        if (!enabled || view == null) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun confirm(view: View?) {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }
}

object PipSupport {
    fun isSupported(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    fun enterPip(activity: Activity, aspectWidth: Int = 16, aspectHeight: Int = 9): Boolean {
        if (!isSupported(activity) || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val safeW = aspectWidth.coerceAtLeast(1)
            val safeH = aspectHeight.coerceAtLeast(1)
            val ratio = Rational(safeW, safeH)
            val builder = PictureInPictureParams.Builder().setAspectRatio(ratio)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setSeamlessResizeEnabled(true)
            }
            activity.enterPictureInPictureMode(builder.build())
        }.getOrDefault(false)
    }

    fun updateAutoEnter(activity: Activity, shouldAutoEnter: Boolean, aspectWidth: Int = 16, aspectHeight: Int = 9) {
        if (!isSupported(activity) || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            val ratio = Rational(aspectWidth.coerceAtLeast(1), aspectHeight.coerceAtLeast(1))
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(ratio)
                .setAutoEnterEnabled(shouldAutoEnter)
                .setSeamlessResizeEnabled(true)
                .build()
            activity.setPictureInPictureParams(params)
        }
    }
}
