package com.ludostar.assistant

import android.content.Context

/** Rolls typed in by the user, stored only on this phone. */
class Stats(context: Context) {
    private val prefs = context.getSharedPreferences("rolls", Context.MODE_PRIVATE)
    var rolls: String = prefs.getString("history", "") ?: ""
        private set

    fun add(n: Int) = save(rolls + n)
    fun undo() = save(rolls.dropLast(1))
    fun reset() = save("")

    private fun save(value: String) {
        rolls = value
        prefs.edit().putString("history", value).apply()
    }

    fun summary(): String {
        val total = rolls.length
        val lines = (1..6).joinToString("\n") { n ->
            val count = rolls.count { it - '0' == n }
            val pct = if (total == 0) 0 else count * 100 / total
            "$n  ${"▮".repeat(pct / 10).padEnd(10, '▯')}  $count  ($pct%)"
        }
        val lastSix = rolls.lastIndexOf('6')
        val since = if (lastSix < 0) "no 6 yet" else "${total - 1 - lastSix} rolls since last 6"
        val sixPct = if (total == 0) 0.0 else rolls.count { it == '6' } * 100.0 / total
        return "$lines\n\nTotal: $total   Six: ${"%.1f".format(sixPct)}%\n$since"
    }
}
