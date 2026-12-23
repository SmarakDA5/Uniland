package com.smarak.uniland.feature.calls

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smarak.core.common.IslandActivityItem
import com.smarak.core.common.IslandActivityType
import com.smarak.core.communication.EcosystemContract
import com.smarak.uniland.feature.notifications.IslandActivityHub

/**
 * Receives explicit live-activity broadcasts targeted to `com.smarak.uniland` from
 * Unicall (calls), Unicam (video recording), and Unigal (media viewing).
 */
class EcosystemActivityReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != EcosystemContract.ACTION_LIVE_ACTIVITY) return
        val id = intent.getStringExtra(EcosystemContract.EXTRA_ACTIVITY_ID) ?: return
        val active = intent.getBooleanExtra(EcosystemContract.EXTRA_ACTIVE, false)
        if (!active) {
            IslandActivityHub.removeEcosystemActivity(id)
            return
        }
        val source = intent.getStringExtra(EcosystemContract.EXTRA_SOURCE_APP).orEmpty()
        val typeStr = intent.getStringExtra(EcosystemContract.EXTRA_ACTIVITY_TYPE).orEmpty()
        val title = intent.getStringExtra(EcosystemContract.EXTRA_TITLE).orEmpty()
        val subtitle = intent.getStringExtra(EcosystemContract.EXTRA_SUBTITLE).orEmpty()
        val startMs = intent.getLongExtra(EcosystemContract.EXTRA_START_TIME_MS, System.currentTimeMillis())
        val progress = intent.getFloatExtra(EcosystemContract.EXTRA_PROGRESS, -1f)

        val type = when (typeStr) {
            EcosystemContract.TYPE_CALL -> IslandActivityType.CALL
            EcosystemContract.TYPE_CAMERA_RECORDING -> IslandActivityType.CAMERA_RECORDING
            EcosystemContract.TYPE_MEDIA -> IslandActivityType.MEDIA
            EcosystemContract.TYPE_TIMER -> IslandActivityType.TIMER
            EcosystemContract.TYPE_DOWNLOAD -> IslandActivityType.DOWNLOAD
            else -> IslandActivityType.NOTIFICATION
        }

        val item = IslandActivityItem(
            id = id,
            type = type,
            sourcePackage = source,
            title = title.ifBlank { type.name },
            subtitle = subtitle,
            isUrgent = type == IslandActivityType.CALL || type == IslandActivityType.CAMERA_RECORDING,
            isPlaying = type == IslandActivityType.MEDIA,
            progress = progress.takeIf { it in 0f..1f },
            startTimeMs = startMs,
            timestampMs = System.currentTimeMillis(),
        )
        IslandActivityHub.putEcosystemActivity(item)
    }
}
