package dev.betterdsget.ui

import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val UNITS = arrayOf("B", "KB", "MB", "GB", "TB")

/** 0 B, 1.4 MB, 12.3 GB - binary units with one decimal from MB up. */
fun Long.formatBytes(): String {
    if (this <= 0) return "0 B"
    var value = toDouble()
    var unit = 0
    while (value >= 1024 && unit < UNITS.lastIndex) {
        value /= 1024
        unit++
    }
    val decimals = if (unit == 0) 0 else 1
    return String.format(Locale.US, "%.${decimals}f %s", value, UNITS[unit])
}

fun Long.formatSpeed(): String = formatBytes() + "/s"

/** Localized short date and time (12/12/26 13:56); this is epoch seconds. */
fun Long.formatTaskTime(): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault())
        .format(Date(this * 1000L))
