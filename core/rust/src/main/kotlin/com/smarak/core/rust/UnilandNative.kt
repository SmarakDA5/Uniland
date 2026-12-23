package com.smarak.core.rust

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Kotlin JNI bridge to `libuniland_core.so` (Rust).
 * Falls back cleanly to equivalent pure-Kotlin math only if a host unit test or unsupported ABI
 * does not have the native library loaded.
 */
object UnilandNative {
    @Volatile
    var isNativeLoaded: Boolean = false
        private set

    init {
        isNativeLoaded = runCatching {
            System.loadLibrary("uniland_core")
            true
        }.getOrDefault(false)
    }

    @JvmStatic
    private external fun pickDualIslandIndices(
        kinds: IntArray,
        urgencies: IntArray,
        timestamps: LongArray,
    ): IntArray

    @JvmStatic
    private external fun computePillWidthDp(
        baseWidthDp: Float,
        charCount: Int,
        hasSecondaryIcon: Boolean,
    ): Float

    @JvmStatic
    private external fun extractProgressPercent(text: String): Int

    @JvmStatic
    private external fun extractTimerSeconds(text: String): Long

    @JvmStatic
    private external fun formatDurationMs(ms: Long): String

    @JvmStatic
    private external fun classifyNotification(title: String, text: String, pkg: String): Int

    @JvmStatic
    private external fun generateWaveform(
        phase: Float,
        barCount: Int,
        playing: Boolean,
        energy: Float,
    ): FloatArray

    @JvmStatic
    private external fun fuzzyScore(candidate: String, query: String): Int

    fun rankDualIsland(kinds: IntArray, urgencies: IntArray, timestamps: LongArray): IntArray {
        if (isNativeLoaded) return pickDualIslandIndices(kinds, urgencies, timestamps)
        if (kinds.isEmpty()) return intArrayOf(-1, -1)
        val priority = intArrayOf(100, 85, 80, 78, 70, 60, 45, 35, 30, 0)
        val order = kinds.indices.sortedWith(
            compareByDescending<Int> {
                val code = kinds[it].coerceIn(0, priority.lastIndex)
                priority[code] + if (urgencies[it] > 0) 20 else 0
            }.thenByDescending { timestamps[it] },
        )
        return intArrayOf(order[0], order.getOrElse(1) { -1 })
    }

    fun pillWidthDp(baseWidthDp: Float, charCount: Int, hasSecondaryIcon: Boolean): Float {
        if (isNativeLoaded) return computePillWidthDp(baseWidthDp, charCount, hasSecondaryIcon)
        val extra = (charCount - 6).coerceAtLeast(0) * 4.5f
        val iconPad = if (hasSecondaryIcon) 26f else 0f
        return (baseWidthDp + extra + iconPad).coerceIn(112f, 286f)
    }

    fun parseProgress(text: String): Int {
        if (isNativeLoaded) return extractProgressPercent(text)
        val match = Regex("""(\d{1,3})%""").find(text) ?: return -1
        return match.groupValues[1].toIntOrNull()?.takeIf { it in 0..100 } ?: -1
    }

    fun parseTimerSeconds(text: String): Long {
        if (isNativeLoaded) return extractTimerSeconds(text)
        val m = Regex("""(?:(\d{1,3}):)?(\d{1,2}):(\d{2})""").find(text) ?: return -1L
        val h = m.groupValues[1].toLongOrNull() ?: 0L
        val min = m.groupValues[2].toLongOrNull() ?: return -1L
        val sec = m.groupValues[3].toLongOrNull() ?: return -1L
        return h * 3600 + min * 60 + sec
    }

    fun formatDuration(ms: Long): String {
        if (isNativeLoaded) return formatDurationMs(ms)
        val total = ms.coerceAtLeast(0L) / 1000L
        val h = total / 3600L
        val m = (total % 3600L) / 60L
        val s = total % 60L
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    fun classify(title: String, text: String, pkg: String): Int {
        if (isNativeLoaded) return classifyNotification(title, text, pkg)
        val c = "$title $text".lowercase()
        return when {
            "timer" in c -> 2
            "alarm" in c -> 3
            "downloading" in c || "uploading" in c -> 4
            "charging" in c && parseProgress(c) >= 0 -> 6
            else -> 0
        }
    }

    fun waveform(phase: Float, barCount: Int, playing: Boolean, energy: Float = 0.85f): FloatArray {
        if (isNativeLoaded) return generateWaveform(phase, barCount, playing, energy)
        if (!playing) return FloatArray(barCount) { 0.2f }
        return FloatArray(barCount) { i ->
            val t = i.toFloat() / barCount.coerceAtLeast(1)
            val w1 = (sin(phase * 2.1 + t * PI * 2.8) * 0.5 + 0.5).toFloat()
            val w2 = (cos(phase * 3.7 - t * PI * 4.2) * 0.5 + 0.5).toFloat()
            val env = 1f - abs(t - 0.5f) * 0.6f
            ((w1 * 0.6f + w2 * 0.4f) * env * energy).coerceIn(0.2f, 1f)
        }
    }

    fun scoreFuzzy(candidate: String, query: String): Int {
        if (isNativeLoaded) return fuzzyScore(candidate, query)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 0
        val c = candidate.lowercase()
        if (c == q) return 1000
        if (c.startsWith(q)) return 800
        val idx = c.indexOf(q)
        return if (idx >= 0) 500 - idx * 4 else -1
    }
}
