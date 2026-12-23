package com.smarak.uniland.feature.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.smarak.core.common.IslandDisplayState
import com.smarak.core.common.UnilandSettings
import com.smarak.core.datastore.UnilandPreferences
import com.smarak.core.design.UniTheme
import com.smarak.uniland.feature.notifications.IslandActivityHub
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground overlay service hosting Origin Island via [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY].
 *
 * Battery & platform hygiene:
 * - Uses `FLAG_NOT_FOCUSABLE` when collapsed so background apps keep focus & IME works cleanly.
 * - Switches focusable only while the user types an inline quick reply.
 * - Adapts position dynamically from `DisplayCutout` / density / orientation.
 * - Suspends decorative animations when the screen turns off or Power Save is active.
 */
class UnilandOverlayService : LifecycleService(), SavedStateRegistryOwner {

    companion object {
        const val CHANNEL_ID = "uniland_overlay_channel"
        const val NOTIF_ID = 4101
        const val ACTION_START = "com.smarak.uniland.ACTION_START_OVERLAY"
        const val ACTION_STOP = "com.smarak.uniland.ACTION_STOP_OVERLAY"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, UnilandOverlayService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, UnilandOverlayService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }

    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var preferences: UnilandPreferences
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val isScreenOn = MutableStateFlow(true)
    private val isPowerSave = MutableStateFlow(false)
    private val isLandscape = MutableStateFlow(false)
    private val displayState = MutableStateFlow(IslandDisplayState.IDLE)
    private val currentSettings = MutableStateFlow(UnilandSettings())
    private val cutoutTopPx = MutableStateFlow(96)

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> isScreenOn.value = false
                Intent.ACTION_SCREEN_ON -> isScreenOn.value = true
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                    isPowerSave.value = pm?.isPowerSaveMode == true
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val pct = (level * 100) / scale
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    if (currentSettings.value.showCharging) {
                        IslandActivityHub.setChargingStatus(pct, charging)
                    }
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    val mode = when (audio?.ringerMode) {
                        AudioManager.RINGER_MODE_SILENT -> "Silent"
                        AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                        else -> "Ring"
                    }
                    IslandActivityHub.pushDeviceStatus("Sound Mode", mode)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        preferences = UnilandPreferences(applicationContext)
        isLandscape.value = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        isPowerSave.value = pm?.isPowerSaveMode == true

        createNotificationChannel()
        startForegroundWithType()
        registerSystemReceivers()

        if (Settings.canDrawOverlays(this)) {
            attachOverlay()
            isRunning = true
        } else {
            stopSelf()
            return
        }

        serviceScope.launch {
            preferences.settingsFlow.collectLatest { settings ->
                currentSettings.value = settings
                updateWindowPosition(settings)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null) {
            attachOverlay()
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        isLandscape.value = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        readDisplayCutout()
        updateWindowPosition(currentSettings.value)
    }

    override fun onDestroy() {
        isRunning = false
        runCatching { unregisterReceiver(systemReceiver) }
        detachOverlay()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundWithType() {
        val notification = buildServiceNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Origin Island Service",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Keeps the Uniland floating activity hub responsive."
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildServiceNotification(): Notification {
        val stopIntent = Intent(this, UnilandOverlayService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val openIntent = packageManager.getLaunchIntentForPackage(packageName)
        val openPending = if (openIntent != null) {
            PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE)
        } else null

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Uniland is active")
            .setContentText("Origin Island overlay is ready")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun registerSystemReceivers() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            this,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    private fun attachOverlay() {
        readDisplayCutout()
        val density = resources.displayMetrics.density
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (currentSettings.value.horizontalOffsetDp * density).toInt()
            y = (currentSettings.value.verticalOffsetDp * density).toInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@UnilandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@UnilandOverlayService)
            setContent {
                val settings by currentSettings.collectAsState()
                val pair by IslandActivityHub.primaryAndSecondary.collectAsState()
                val allActivities by IslandActivityHub.activities.collectAsState()
                val screenOn by isScreenOn.collectAsState()
                val powerSave by isPowerSave.collectAsState()
                val landscape by isLandscape.collectAsState()
                val state by displayState.collectAsState()

                UniTheme(
                    darkTheme = settings.shared.darkTheme,
                    followSystem = settings.shared.followSystemTheme,
                    accentId = settings.shared.accentId,
                    useDynamicColor = settings.themeMode.id == "dynamic",
                ) {
                    if (settings.enabled && screenOn && (!landscape || settings.showInLandscape)) {
                        IslandOverlayContent(
                            settings = settings,
                            primary = pair.first,
                            secondary = pair.second,
                            allActivities = allActivities,
                            displayState = state,
                            powerSaveActive = powerSave || settings.batterySaverAnimations,
                            onDisplayStateChange = { displayState.value = it },
                            onRequestFocusable = { focusable -> setOverlayFocusable(focusable) },
                            onDragDelta = { dxDp, _ ->
                                if (settings.dragToReposition) {
                                    serviceScope.launch {
                                        preferences.update { s ->
                                            s.copy(
                                                horizontalOffsetDp =
                                                    (s.horizontalOffsetDp + dxDp).coerceIn(-120f, 120f),
                                            )
                                        }
                                    }
                                }
                            },
                            onMediaPlayPause = { IslandActivityHub.mediaBridge?.togglePlayPause() },
                            onMediaNext = { IslandActivityHub.mediaBridge?.skipNext() },
                            onMediaPrev = { IslandActivityHub.mediaBridge?.skipPrevious() },
                            onMediaSeek = { IslandActivityHub.mediaBridge?.seekTo(it) },
                            onOpenMediaOutput = { IslandActivityHub.mediaBridge?.openAudioOutputSwitcher() },
                            onOpenApp = { item ->
                                val pi = item.contentIntent
                                if (pi != null) {
                                    runCatching { pi.send() }
                                } else if (item.sourcePackage.isNotBlank()) {
                                    packageManager.getLaunchIntentForPackage(item.sourcePackage)?.let {
                                        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        runCatching { startActivity(it) }
                                    }
                                }
                            },
                            onDismiss = { IslandActivityHub.dismissActivity(it) },
                            onQuickReply = { id, text ->
                                IslandActivityHub.sendQuickReply(applicationContext, id, text)
                            },
                            onAction = { actId, actionId ->
                                IslandActivityHub.triggerAction(actId, actionId)
                            },
                        )
                    }
                }
            }
        }
        overlayView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun readDisplayCutout() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val cutout = metrics.windowInsets.displayCutout
            if (cutout != null && cutout.safeInsetTop > 0) {
                cutoutTopPx.value = cutout.safeInsetTop
            }
        }
    }

    private fun updateWindowPosition(settings: UnilandSettings) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val density = resources.displayMetrics.density
        params.x = (settings.horizontalOffsetDp * density).toInt()
        params.y = (settings.verticalOffsetDp * density).toInt()
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun setOverlayFocusable(focusable: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        params.flags = if (focusable) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun detachOverlay() {
        overlayView?.let { runCatching { windowManager.removeView(it) } }
        overlayView = null
        layoutParams = null
    }
}
