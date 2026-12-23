package com.smarak.core.common

import android.app.PendingIntent
import android.graphics.Bitmap
import android.net.Uri

enum class IslandActivityType(val code: Int) {
    CALL(0),
    TIMER(1),
    ALARM(2),
    CAMERA_RECORDING(3),
    MEDIA(4),
    DOWNLOAD(5),
    NOTIFICATION(6),
    CHARGING(7),
    DEVICE_STATUS(8),
    IDLE(99),
}

enum class IslandDisplayState {
    IDLE,
    COMPACT,
    SPLIT_DUAL,
    EXPANDED,
}

enum class IslandThemeMode(val id: String, val label: String) {
    PURE_BLACK_OLED("oled", "Pure Black OLED"),
    RETRO_DARK("retro", "Retro Dark"),
    FROSTED_GLASS("glass", "Frosted Glass"),
    DYNAMIC_MATERIAL_YOU("dynamic", "Dynamic Material You"),
}

enum class EcoAccentColor(val id: String, val label: String, val hex: Long) {
    ORIGIN_BLUE("blue", "Origin Blue", 0xFF3B82F6),
    SUNSET_CORAL("coral", "Sunset Coral", 0xFFFF6B57),
    EMERALD_PULSE("emerald", "Emerald Pulse", 0xFF10B981),
    IRIS_VIOLET("violet", "Iris Violet", 0xFF8B5CF6),
    AMBER_GOLD("amber", "Amber Gold", 0xFFF59E0B),
}

data class IslandActivityItem(
    val id: String,
    val type: IslandActivityType,
    val sourcePackage: String = "",
    val title: String = "",
    val subtitle: String = "",
    val detail: String = "",
    val isUrgent: Boolean = false,
    val isPlaying: Boolean = false,
    val progress: Float? = null, // 0f..1f
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis(),
    val startTimeMs: Long = 0L,
    val artwork: Bitmap? = null,
    val contentIntent: PendingIntent? = null,
    val notificationKey: String? = null,
    val actions: List<ActivityAction> = emptyList(),
    val canQuickReply: Boolean = false,
    val canSeek: Boolean = false,
    val isIncomingCall: Boolean = false,
)

data class ActivityAction(
    val id: String,
    val label: String,
    val pendingIntent: PendingIntent? = null,
    val isReply: Boolean = false,
)

data class SharedEcosystemSettings(
    val darkTheme: Boolean = true,
    val followSystemTheme: Boolean = false,
    val accentId: String = EcoAccentColor.ORIGIN_BLUE.id,
    val animationSpeed: Float = 1.0f, // 0.5x..1.75x
    val hapticFeedback: Boolean = true,
    val batterySaverMotion: Boolean = false,
)

data class UnilandSettings(
    val enabled: Boolean = true,
    // Calibrated for Vivo V2338 (1080x2408, 440dpi, centered punch-hole 64px wide, top inset 96px)
    val horizontalOffsetDp: Float = 0f,
    val verticalOffsetDp: Float = 6f,
    val pillWidthDp: Float = 148f,
    val pillHeightDp: Float = 36f,
    val cornerRadiusDp: Float = 24f,
    val secondaryBubbleOffsetDp: Float = 8f,
    val themeMode: IslandThemeMode = IslandThemeMode.PURE_BLACK_OLED,
    val customOpacity: Float = 0.96f,
    val autoHideDelaySeconds: Int = 6,
    val showMedia: Boolean = true,
    val showNotifications: Boolean = true,
    val showCalls: Boolean = true,
    val showTimersAndDownloads: Boolean = true,
    val showCharging: Boolean = true,
    val showInLandscape: Boolean = true,
    val hideInFullscreenVideo: Boolean = true,
    val hideInGaming: Boolean = false,
    val dragToReposition: Boolean = false,
    val batterySaverAnimations: Boolean = false,
    val pinnedSharePackages: List<String> = emptyList(),
    val recentSharePackages: List<String> = emptyList(),
    val shared: SharedEcosystemSettings = SharedEcosystemSettings(),
)

data class SharePayload(
    val text: String? = null,
    val subject: String? = null,
    val uris: List<Uri> = emptyList(),
    val mimeType: String = "text/plain",
)

data class QuickNote(
    val id: String,
    val content: String,
    val createdAtMs: Long,
)
