package com.smarak.uniland.feature.notifications

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.smarak.core.common.IslandActivityItem
import com.smarak.core.common.IslandActivityType
import com.smarak.core.rust.UnilandNative
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Single in-process state hub holding all live activities for Origin Island:
 * media sessions, notifications, timers, downloads, calls, charging, device status,
 * and ecosystem live activities sent explicitly from Unicam, Unigal, and Unicall.
 */
object IslandActivityHub {
    private val notificationItems = ConcurrentHashMap<String, IslandActivityItem>()
    private val ecosystemItems = ConcurrentHashMap<String, IslandActivityItem>()
    private val remoteReplyMap = ConcurrentHashMap<String, Pair<Notification.Action, RemoteInput>>()
    private val _mediaItem = MutableStateFlow<IslandActivityItem?>(null)
    private val _chargingItem = MutableStateFlow<IslandActivityItem?>(null)
    private val _deviceStatusItem = MutableStateFlow<IslandActivityItem?>(null)

    private val _activities = MutableStateFlow<List<IslandActivityItem>>(emptyList())
    val activities: StateFlow<List<IslandActivityItem>> = _activities.asStateFlow()

    private val _primaryAndSecondary =
        MutableStateFlow<Pair<IslandActivityItem?, IslandActivityItem?>>(null to null)
    val primaryAndSecondary: StateFlow<Pair<IslandActivityItem?, IslandActivityItem?>> =
        _primaryAndSecondary.asStateFlow()

    @Volatile
    var mediaBridge: com.smarak.uniland.feature.media.MediaSessionBridge? = null

    fun setMediaActivity(item: IslandActivityItem?) {
        _mediaItem.value = item
        recompute()
    }

    fun putNotificationActivity(
        item: IslandActivityItem,
        replyAction: Pair<Notification.Action, RemoteInput>? = null,
    ) {
        notificationItems[item.id] = item
        if (replyAction != null) {
            remoteReplyMap[item.id] = replyAction
        }
        recompute()
    }

    fun removeNotificationByKey(key: String) {
        val toRemove = notificationItems.entries
            .filter { it.value.notificationKey == key }
            .map { it.key }
        toRemove.forEach {
            notificationItems.remove(it)
            remoteReplyMap.remove(it)
        }
        if (toRemove.isNotEmpty()) recompute()
    }

    fun putEcosystemActivity(item: IslandActivityItem) {
        ecosystemItems[item.id] = item
        recompute()
    }

    fun removeEcosystemActivity(id: String) {
        if (ecosystemItems.remove(id) != null) recompute()
    }

    fun setChargingStatus(percent: Int, isCharging: Boolean) {
        _chargingItem.value = if (isCharging) {
            IslandActivityItem(
                id = "device_charging",
                type = IslandActivityType.CHARGING,
                title = "Charging",
                subtitle = "$percent%",
                progress = (percent.coerceIn(0, 100) / 100f),
                isUrgent = false,
                timestampMs = System.currentTimeMillis(),
            )
        } else {
            null
        }
        recompute()
    }

    fun pushDeviceStatus(title: String, subtitle: String) {
        _deviceStatusItem.value = IslandActivityItem(
            id = "device_status_transient",
            type = IslandActivityType.DEVICE_STATUS,
            title = title,
            subtitle = subtitle,
            timestampMs = System.currentTimeMillis(),
        )
        recompute()
    }

    fun clearDeviceStatus() {
        if (_deviceStatusItem.value != null) {
            _deviceStatusItem.value = null
            recompute()
        }
    }

    fun dismissActivity(id: String) {
        notificationItems.remove(id)
        remoteReplyMap.remove(id)
        ecosystemItems.remove(id)
        if (_chargingItem.value?.id == id) _chargingItem.value = null
        if (_deviceStatusItem.value?.id == id) _deviceStatusItem.value = null
        recompute()
    }

    fun sendQuickReply(context: Context, activityId: String, message: String): Boolean {
        val pair = remoteReplyMap[activityId] ?: return false
        val (action, remoteInput) = pair
        val fillIn = Intent()
        val bundle = Bundle().apply { putCharSequence(remoteInput.resultKey, message) }
        RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillIn, bundle)
        return runCatching {
            action.actionIntent.send(context, 0, fillIn)
            true
        }.getOrDefault(false)
    }

    fun triggerAction(activityId: String, actionId: String) {
        val item = _activities.value.firstOrNull { it.id == activityId } ?: return
        val act = item.actions.firstOrNull { it.id == actionId } ?: return
        runCatching { act.pendingIntent?.send() }
    }

    private fun recompute() {
        val combined = buildList {
            _mediaItem.value?.let { add(it) }
            addAll(ecosystemItems.values)
            addAll(notificationItems.values)
            _chargingItem.value?.let { add(it) }
            _deviceStatusItem.value?.let { add(it) }
        }
        _activities.value = combined
        if (combined.isEmpty()) {
            _primaryAndSecondary.value = null to null
            return
        }
        val kinds = IntArray(combined.size) { combined[it].type.code }
        val urgencies = IntArray(combined.size) { if (combined[it].isUrgent) 1 else 0 }
        val timestamps = LongArray(combined.size) { combined[it].timestampMs }
        val pair = UnilandNative.rankDualIsland(kinds, urgencies, timestamps)
        val primary = pair.getOrNull(0)?.takeIf { it in combined.indices }?.let { combined[it] }
        val secondary = pair.getOrNull(1)?.takeIf { it in combined.indices && it != pair[0] }
            ?.let { combined[it] }
        _primaryAndSecondary.value = primary to secondary
    }
}
