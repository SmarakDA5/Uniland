package com.smarak.core.communication

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * Shared IPC contract for the Uni Ecosystem (v1.0.0).
 *
 * Security design:
 * - Always uses explicit package targeting (`setPackage(...)`) for broadcasts.
 * - Grants temporary read-only URI permissions instead of exposing raw paths.
 * - Never broadcasts sensitive contact phone numbers or private file contents globally.
 */
object EcosystemContract {
    const val VERSION = "1.0.0"

    const val PKG_UNILAND = "com.smarak.uniland"
    const val PKG_UNIGAL = "com.smarak.unigal"
    const val PKG_UNICAM = "com.smarak.unicam"
    const val PKG_UNICALL = "com.smarak.unicall"

    const val ACTION_OPEN_MEDIA = "com.smarak.ecosystem.ACTION_OPEN_MEDIA"
    const val ACTION_MEDIA_CAPTURED = "com.smarak.ecosystem.ACTION_MEDIA_CAPTURED"
    const val ACTION_LIVE_ACTIVITY = "com.smarak.ecosystem.ACTION_LIVE_ACTIVITY"
    const val ACTION_SHARE_SHELF = "com.smarak.ecosystem.ACTION_SHARE_SHELF"
    const val ACTION_SYNC_SETTINGS = "com.smarak.ecosystem.ACTION_SYNC_SETTINGS"

    const val EXTRA_SOURCE_APP = "extra_source_app"
    const val EXTRA_ACTIVITY_TYPE = "extra_activity_type"
    const val EXTRA_ACTIVITY_ID = "extra_activity_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_SUBTITLE = "extra_subtitle"
    const val EXTRA_ACTIVE = "extra_active"
    const val EXTRA_START_TIME_MS = "extra_start_time_ms"
    const val EXTRA_PROGRESS = "extra_progress"
    const val EXTRA_MEDIA_URI = "extra_media_uri"
    const val EXTRA_MEDIA_TYPE = "extra_media_type"
    const val EXTRA_TIMESTAMP = "extra_timestamp"

    const val TYPE_CALL = "call"
    const val TYPE_CAMERA_RECORDING = "camera_recording"
    const val TYPE_MEDIA = "media"
    const val TYPE_TIMER = "timer"
    const val TYPE_DOWNLOAD = "download"

    fun sendLiveActivity(
        context: Context,
        sourcePackage: String,
        activityId: String,
        activityType: String,
        title: String,
        subtitle: String = "",
        active: Boolean = true,
        startTimeMs: Long = System.currentTimeMillis(),
        progress: Float = -1f,
    ) {
        val intent = Intent(ACTION_LIVE_ACTIVITY).apply {
            setPackage(PKG_UNILAND)
            putExtra(EXTRA_SOURCE_APP, sourcePackage)
            putExtra(EXTRA_ACTIVITY_ID, activityId)
            putExtra(EXTRA_ACTIVITY_TYPE, activityType)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_SUBTITLE, subtitle)
            putExtra(EXTRA_ACTIVE, active)
            putExtra(EXTRA_START_TIME_MS, startTimeMs)
            putExtra(EXTRA_PROGRESS, progress)
        }
        context.sendBroadcast(intent)
    }

    fun openMediaInUnigal(context: Context, uri: Uri, mimeType: String = "image/*") {
        val intent = Intent(ACTION_OPEN_MEDIA).apply {
            setPackage(PKG_UNIGAL)
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun launchEcosystemApp(context: Context, packageName: String, label: String) {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
        } else {
            Toast.makeText(context, "$label is not installed yet", Toast.LENGTH_SHORT).show()
        }
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }
}
