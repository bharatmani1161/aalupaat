package org.aalupaat.core

/** Conservative admission policy; never promises that storage is reserved. */
object Storage {
    const val RESERVE = 1024L * 1024 * 1024
    fun canCopy(free: Long?, bytes: Long?): Boolean = free != null && bytes != null && bytes >= 0 && free >= RESERVE && bytes <= free - RESERVE
    fun safeName(name: String): Boolean = name.isNotBlank() && name.length <= 255 && name != "." && name != ".." && name.none { it == '/' || it == '\\' || it.isISOControl() }
}
/** Restore only within the same verified boot. Unknown boot identity fails closed. */
object FocusRestore {
    fun restore(now: Long, end: Long?, savedBoot: Int?, currentBoot: Int?): Long? =
        end?.takeIf { savedBoot != null && savedBoot >= 0 && savedBoot == currentBoot && now >= 0 && it > now && it - now <= Focus.MAX_MINUTES * 60_000L }
}
