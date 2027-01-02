package com.yousefalouri.novamedia.data

object PlaybackProgressPolicy {
    fun normalizedPosition(positionMs: Long): Long = positionMs.coerceAtLeast(0)

    fun normalizedDuration(durationMs: Long): Long = durationMs.coerceAtLeast(0)

    fun isWatched(positionMs: Long, durationMs: Long): Boolean {
        val duration = normalizedDuration(durationMs)
        return duration > 0 && normalizedPosition(positionMs) >= duration * 0.9
    }

    fun resumePosition(positionMs: Long, durationMs: Long): Long {
        val position = normalizedPosition(positionMs)
        val duration = normalizedDuration(durationMs)
        if (duration > 0 && position >= duration * 0.9) return 0
        return position
    }
}
