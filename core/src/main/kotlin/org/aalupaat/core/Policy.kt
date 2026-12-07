package org.aalupaat.core

import java.util.Locale

/** Pure policies: no Android APIs or mutable global state. */
data class AppEntry(val id: String, val label: String)
enum class BatteryState { UNKNOWN, NORMAL, LOW, CRITICAL, CHARGING }
enum class HeatState { UNKNOWN, NORMAL, ELEVATED, HIGH, CRITICAL }
enum class ThemeChoice { SYSTEM, LIGHT, DARK }
object Policy {
    fun battery(level: Int?, charging: Boolean): BatteryState = when {
        level == null || level !in 0..100 -> BatteryState.UNKNOWN
        charging -> BatteryState.CHARGING
        level <= 5 -> BatteryState.CRITICAL
        level <= 20 -> BatteryState.LOW
        else -> BatteryState.NORMAL
    }
    // Android PowerManager thermal status: 0 none, 1 light, 2 moderate, 3 severe,
    // 4 critical, 5 emergency, 6 shutdown. Unknown values must not appear healthy.
    fun heat(status: Int?): HeatState = when(status) {
        0 -> HeatState.NORMAL; 1, 2 -> HeatState.ELEVATED; 3 -> HeatState.HIGH
        4, 5, 6 -> HeatState.CRITICAL; else -> HeatState.UNKNOWN
    }
    fun theme(raw: String?): ThemeChoice = ThemeChoice.entries.firstOrNull { it.name == raw } ?: ThemeChoice.SYSTEM
    private fun normalized(value:String) = java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFC).lowercase(Locale.ROOT)
    fun matches(app:AppEntry, query:String):Boolean {
        val q=normalized(query.trim())
        return q.isEmpty() || normalized(app.label).contains(q) || normalized(app.id).contains(q)
    }
    fun search(apps: List<AppEntry>, query: String): List<AppEntry> = apps.filter { matches(it,query) }
    fun togglePin(pins: Set<String>, id: String): Set<String> = if (id.isBlank()) pins else if (id in pins) pins - id else pins + id
    fun retryDelayMs(attempt: Int): Long? = if (attempt in 0..2) 500L shl attempt else null
    fun lowStorage(freeBytes: Long?): Boolean = freeBytes != null && freeBytes in 0 until 1024L * 1024 * 1024
}
