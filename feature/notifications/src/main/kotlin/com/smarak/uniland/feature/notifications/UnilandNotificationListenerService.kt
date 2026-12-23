package com.smarak.uniland.feature.notifications

import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.smarak.core.common.ActivityAction
import com.smarak.core.common.IslandActivityItem
import com.smarak.core.common.IslandActivityType
import com.smarak.core.rust.UnilandNative
import com.smarak.uniland.feature.media.MediaSessionBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Public [NotificationListenerService] powering Origin Island notifications, timers,
 * downloads, messaging quick-replies, notification-based call awareness, and [MediaSessionBridge].
 */
class UnilandNotificationListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaBridge: MediaSessionBridge? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        val bridge = MediaSessionBridge(
            context = applicationContext,
            listenerComponent = ComponentName(this, UnilandNotificationListenerService::class.java),
        )
        mediaBridge = bridge
        IslandActivityHub.mediaBridge = bridge
        bridge.start()

        serviceScope.launch {
            bridge.mediaActivity.collectLatest { item ->
                IslandActivityHub.setMediaActivity(item)
            }
        }
    }

    override fun onListenerDisconnected() {
        mediaBridge?.stop()
        mediaBridge = null
        IslandActivityHub.mediaBridge = null
        serviceScope.cancel()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        val extras = n.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        // Skip duplicate media notifications when MediaSession is active
        if (n.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        ) {
            mediaBridge?.refresh()
            return
        }

        val maxProg = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val curProg = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val parsedPct = UnilandNative.parseProgress("$title $text")
        val progress = when {
            maxProg > 0 -> (curProg.toFloat() / maxProg.toFloat()).coerceIn(0f, 1f)
            parsedPct >= 0 -> (parsedPct / 100f).coerceIn(0f, 1f)
            else -> null
        }

        val rustKind = UnilandNative.classify(title, text, sbn.packageName)
        val type = when {
            n.category == Notification.CATEGORY_CALL || rustKind == 1 -> IslandActivityType.CALL
            n.category == Notification.CATEGORY_ALARM || rustKind == 3 -> IslandActivityType.ALARM
            rustKind == 2 -> IslandActivityType.TIMER
            n.category == Notification.CATEGORY_PROGRESS || rustKind == 4 -> IslandActivityType.DOWNLOAD
            else -> IslandActivityType.NOTIFICATION
        }

        val actions = mutableListOf<ActivityAction>()
        var replyAction: Pair<Notification.Action, RemoteInput>? = null
        n.actions?.forEachIndexed { idx, act ->
            val remoteInput = act.remoteInputs?.firstOrNull()
            if (remoteInput != null && replyAction == null) {
                replyAction = act to remoteInput
            }
            actions.add(
                ActivityAction(
                    id = "${sbn.key}_act_$idx",
                    label = act.title?.toString().orEmpty().ifBlank { "Action" },
                    pendingIntent = act.actionIntent,
                    isReply = remoteInput != null,
                ),
            )
        }

        val isIncoming = type == IslandActivityType.CALL &&
            (n.fullScreenIntent != null || text.contains("incoming", ignoreCase = true))

        val item = IslandActivityItem(
            id = "notif_${sbn.key}",
            type = type,
            sourcePackage = sbn.packageName,
            title = title.ifBlank { sbn.packageName },
            subtitle = text,
            isUrgent = sbn.isOngoing || type == IslandActivityType.CALL || type == IslandActivityType.ALARM,
            progress = progress,
            timestampMs = sbn.postTime,
            startTimeMs = if (n.`when` > 0) n.`when` else sbn.postTime,
            contentIntent = n.contentIntent,
            notificationKey = sbn.key,
            actions = actions.take(3),
            canQuickReply = replyAction != null,
            isIncomingCall = isIncoming,
        )
        IslandActivityHub.putNotificationActivity(item, replyAction)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        IslandActivityHub.removeNotificationByKey(sbn.key)
    }
}
