package com.smarak.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarak.core.common.EcoAccentColor
import com.smarak.core.common.IslandThemeMode
import com.smarak.core.common.QuickNote
import com.smarak.core.common.SharedEcosystemSettings
import com.smarak.core.common.UnilandSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.unilandDataStore by preferencesDataStore(name = "uniland_prefs")

class UnilandPreferences(private val context: Context) {
    private object Keys {
        val ENABLED = booleanPreferencesKey("enabled")
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val PILL_WIDTH = floatPreferencesKey("pill_width_dp")
        val PILL_HEIGHT = floatPreferencesKey("pill_height_dp")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val BUBBLE_OFFSET = floatPreferencesKey("bubble_offset_dp")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val OPACITY = floatPreferencesKey("opacity")
        val AUTO_HIDE_SEC = intPreferencesKey("auto_hide_sec")
        val SHOW_MEDIA = booleanPreferencesKey("show_media")
        val SHOW_NOTIFICATIONS = booleanPreferencesKey("show_notifications")
        val SHOW_CALLS = booleanPreferencesKey("show_calls")
        val SHOW_TIMERS = booleanPreferencesKey("show_timers")
        val SHOW_CHARGING = booleanPreferencesKey("show_charging")
        val SHOW_LANDSCAPE = booleanPreferencesKey("show_landscape")
        val HIDE_FULLSCREEN = booleanPreferencesKey("hide_fullscreen")
        val HIDE_GAMING = booleanPreferencesKey("hide_gaming")
        val DRAG_REPOSITION = booleanPreferencesKey("drag_reposition")
        val BATTERY_SAVER_ANIM = booleanPreferencesKey("battery_saver_anim")
        val PINNED_SHARE_PKGS = stringPreferencesKey("pinned_share_pkgs")
        val RECENT_SHARE_PKGS = stringPreferencesKey("recent_share_pkgs")
        val QUICK_NOTES = stringPreferencesKey("quick_notes_v1")

        // Shared ecosystem settings
        val SHARED_DARK = booleanPreferencesKey("shared_dark")
        val SHARED_FOLLOW_SYS = booleanPreferencesKey("shared_follow_sys")
        val SHARED_ACCENT = stringPreferencesKey("shared_accent")
        val SHARED_ANIM_SPEED = floatPreferencesKey("shared_anim_speed")
        val SHARED_HAPTICS = booleanPreferencesKey("shared_haptics")
        val SHARED_BATTERY_MOTION = booleanPreferencesKey("shared_battery_motion")
    }

    val settingsFlow: Flow<UnilandSettings> = context.unilandDataStore.data.map { p ->
        val themeId = p[Keys.THEME_MODE] ?: IslandThemeMode.PURE_BLACK_OLED.id
        val theme = IslandThemeMode.entries.firstOrNull { it.id == themeId }
            ?: IslandThemeMode.PURE_BLACK_OLED
        UnilandSettings(
            enabled = p[Keys.ENABLED] ?: true,
            horizontalOffsetDp = p[Keys.OFFSET_X] ?: 0f,
            verticalOffsetDp = p[Keys.OFFSET_Y] ?: 6f,
            pillWidthDp = p[Keys.PILL_WIDTH] ?: 148f,
            pillHeightDp = p[Keys.PILL_HEIGHT] ?: 36f,
            cornerRadiusDp = p[Keys.CORNER_RADIUS] ?: 24f,
            secondaryBubbleOffsetDp = p[Keys.BUBBLE_OFFSET] ?: 8f,
            themeMode = theme,
            customOpacity = p[Keys.OPACITY] ?: 0.96f,
            autoHideDelaySeconds = p[Keys.AUTO_HIDE_SEC] ?: 6,
            showMedia = p[Keys.SHOW_MEDIA] ?: true,
            showNotifications = p[Keys.SHOW_NOTIFICATIONS] ?: true,
            showCalls = p[Keys.SHOW_CALLS] ?: true,
            showTimersAndDownloads = p[Keys.SHOW_TIMERS] ?: true,
            showCharging = p[Keys.SHOW_CHARGING] ?: true,
            showInLandscape = p[Keys.SHOW_LANDSCAPE] ?: true,
            hideInFullscreenVideo = p[Keys.HIDE_FULLSCREEN] ?: true,
            hideInGaming = p[Keys.HIDE_GAMING] ?: false,
            dragToReposition = p[Keys.DRAG_REPOSITION] ?: false,
            batterySaverAnimations = p[Keys.BATTERY_SAVER_ANIM] ?: false,
            pinnedSharePackages = p[Keys.PINNED_SHARE_PKGS]
                ?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
            recentSharePackages = p[Keys.RECENT_SHARE_PKGS]
                ?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
            shared = SharedEcosystemSettings(
                darkTheme = p[Keys.SHARED_DARK] ?: true,
                followSystemTheme = p[Keys.SHARED_FOLLOW_SYS] ?: false,
                accentId = p[Keys.SHARED_ACCENT] ?: EcoAccentColor.ORIGIN_BLUE.id,
                animationSpeed = p[Keys.SHARED_ANIM_SPEED] ?: 1.0f,
                hapticFeedback = p[Keys.SHARED_HAPTICS] ?: true,
                batterySaverMotion = p[Keys.SHARED_BATTERY_MOTION] ?: false,
            ),
        )
    }

    val quickNotesFlow: Flow<List<QuickNote>> = context.unilandDataStore.data.map { p ->
        val raw = p[Keys.QUICK_NOTES] ?: return@map emptyList()
        raw.split("\u001E").mapNotNull { entry ->
            val parts = entry.split("\u001F")
            if (parts.size < 3) return@mapNotNull null
            QuickNote(
                id = parts[0],
                createdAtMs = parts[1].toLongOrNull() ?: 0L,
                content = parts[2],
            )
        }.sortedByDescending { it.createdAtMs }
    }

    suspend fun update(transform: (UnilandSettings) -> UnilandSettings) {
        context.unilandDataStore.edit { p ->
            val current = UnilandSettings(
                enabled = p[Keys.ENABLED] ?: true,
                horizontalOffsetDp = p[Keys.OFFSET_X] ?: 0f,
                verticalOffsetDp = p[Keys.OFFSET_Y] ?: 6f,
                pillWidthDp = p[Keys.PILL_WIDTH] ?: 148f,
                pillHeightDp = p[Keys.PILL_HEIGHT] ?: 36f,
                cornerRadiusDp = p[Keys.CORNER_RADIUS] ?: 24f,
                secondaryBubbleOffsetDp = p[Keys.BUBBLE_OFFSET] ?: 8f,
                themeMode = IslandThemeMode.entries.firstOrNull { it.id == p[Keys.THEME_MODE] }
                    ?: IslandThemeMode.PURE_BLACK_OLED,
                customOpacity = p[Keys.OPACITY] ?: 0.96f,
                autoHideDelaySeconds = p[Keys.AUTO_HIDE_SEC] ?: 6,
                showMedia = p[Keys.SHOW_MEDIA] ?: true,
                showNotifications = p[Keys.SHOW_NOTIFICATIONS] ?: true,
                showCalls = p[Keys.SHOW_CALLS] ?: true,
                showTimersAndDownloads = p[Keys.SHOW_TIMERS] ?: true,
                showCharging = p[Keys.SHOW_CHARGING] ?: true,
                showInLandscape = p[Keys.SHOW_LANDSCAPE] ?: true,
                hideInFullscreenVideo = p[Keys.HIDE_FULLSCREEN] ?: true,
                hideInGaming = p[Keys.HIDE_GAMING] ?: false,
                dragToReposition = p[Keys.DRAG_REPOSITION] ?: false,
                batterySaverAnimations = p[Keys.BATTERY_SAVER_ANIM] ?: false,
                pinnedSharePackages = p[Keys.PINNED_SHARE_PKGS]
                    ?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                recentSharePackages = p[Keys.RECENT_SHARE_PKGS]
                    ?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                shared = SharedEcosystemSettings(
                    darkTheme = p[Keys.SHARED_DARK] ?: true,
                    followSystemTheme = p[Keys.SHARED_FOLLOW_SYS] ?: false,
                    accentId = p[Keys.SHARED_ACCENT] ?: EcoAccentColor.ORIGIN_BLUE.id,
                    animationSpeed = p[Keys.SHARED_ANIM_SPEED] ?: 1.0f,
                    hapticFeedback = p[Keys.SHARED_HAPTICS] ?: true,
                    batterySaverMotion = p[Keys.SHARED_BATTERY_MOTION] ?: false,
                ),
            )
            val next = transform(current)
            p[Keys.ENABLED] = next.enabled
            p[Keys.OFFSET_X] = next.horizontalOffsetDp
            p[Keys.OFFSET_Y] = next.verticalOffsetDp
            p[Keys.PILL_WIDTH] = next.pillWidthDp
            p[Keys.PILL_HEIGHT] = next.pillHeightDp
            p[Keys.CORNER_RADIUS] = next.cornerRadiusDp
            p[Keys.BUBBLE_OFFSET] = next.secondaryBubbleOffsetDp
            p[Keys.THEME_MODE] = next.themeMode.id
            p[Keys.OPACITY] = next.customOpacity
            p[Keys.AUTO_HIDE_SEC] = next.autoHideDelaySeconds
            p[Keys.SHOW_MEDIA] = next.showMedia
            p[Keys.SHOW_NOTIFICATIONS] = next.showNotifications
            p[Keys.SHOW_CALLS] = next.showCalls
            p[Keys.SHOW_TIMERS] = next.showTimersAndDownloads
            p[Keys.SHOW_CHARGING] = next.showCharging
            p[Keys.SHOW_LANDSCAPE] = next.showInLandscape
            p[Keys.HIDE_FULLSCREEN] = next.hideInFullscreenVideo
            p[Keys.HIDE_GAMING] = next.hideInGaming
            p[Keys.DRAG_REPOSITION] = next.dragToReposition
            p[Keys.BATTERY_SAVER_ANIM] = next.batterySaverAnimations
            p[Keys.PINNED_SHARE_PKGS] = next.pinnedSharePackages.take(6).joinToString("|")
            p[Keys.RECENT_SHARE_PKGS] = next.recentSharePackages.take(8).joinToString("|")
            p[Keys.SHARED_DARK] = next.shared.darkTheme
            p[Keys.SHARED_FOLLOW_SYS] = next.shared.followSystemTheme
            p[Keys.SHARED_ACCENT] = next.shared.accentId
            p[Keys.SHARED_ANIM_SPEED] = next.shared.animationSpeed
            p[Keys.SHARED_HAPTICS] = next.shared.hapticFeedback
            p[Keys.SHARED_BATTERY_MOTION] = next.shared.batterySaverMotion
        }
    }

    suspend fun addQuickNote(content: String) {
        val clean = content.replace("\u001E", " ").replace("\u001F", " ").trim()
        if (clean.isEmpty()) return
        context.unilandDataStore.edit { p ->
            val existing = p[Keys.QUICK_NOTES]?.split("\u001E")?.filter { it.isNotBlank() } ?: emptyList()
            val id = System.nanoTime().toString(16)
            val entry = "$id\u001F${System.currentTimeMillis()}\u001F$clean"
            p[Keys.QUICK_NOTES] = (listOf(entry) + existing).take(30).joinToString("\u001E")
        }
    }

    suspend fun deleteQuickNote(id: String) {
        context.unilandDataStore.edit { p ->
            val existing = p[Keys.QUICK_NOTES]?.split("\u001E")?.filter { it.isNotBlank() } ?: emptyList()
            p[Keys.QUICK_NOTES] = existing.filterNot { it.startsWith("$id\u001F") }.joinToString("\u001E")
        }
    }

    suspend fun recordRecentShare(pkg: String) {
        update { s ->
            val next = (listOf(pkg) + s.recentSharePackages.filterNot { it == pkg }).take(8)
            s.copy(recentSharePackages = next)
        }
    }

    suspend fun resetCalibration() {
        update { s ->
            s.copy(
                horizontalOffsetDp = 0f,
                verticalOffsetDp = 6f,
                pillWidthDp = 148f,
                pillHeightDp = 36f,
                cornerRadiusDp = 24f,
                secondaryBubbleOffsetDp = 8f,
            )
        }
    }
}
