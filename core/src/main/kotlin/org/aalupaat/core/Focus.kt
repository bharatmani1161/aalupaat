package org.aalupaat.core

/** Local focus timer; never blocks emergency calls or other apps. */
object Focus {
    const val MAX_MINUTES = 180
    fun deadline(now: Long, minutes: Int): Long? {
        if (now < 0 || minutes !in 1..MAX_MINUTES) return null
        val duration = minutes * 60_000L
        return if (now > Long.MAX_VALUE - duration) null else now + duration
    }
    fun remaining(now: Long, end: Long?): Long {
        if (now < 0 || end == null || end <= now) return 0
        return (end - now).coerceAtMost(MAX_MINUTES * 60_000L)
    }
    fun seconds(ms: Long): Long = if (ms <= 0) 0 else 1 + (ms - 1) / 1000
}
