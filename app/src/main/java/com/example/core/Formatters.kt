package com.example.core

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val sizeDf = DecimalFormat("#,##0.#")
    private val dateFormat = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    private val fullDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var index = 0
        while (value >= 1024.0 && index < units.lastIndex) {
            value /= 1024.0
            index++
        }
        return "${sizeDf.format(value)} ${units[index]}"
    }

    fun formatTimestamp(epochMillis: Long): String {
        return dateFormat.format(Date(epochMillis))
    }

    fun formatFullTimestamp(epochMillis: Long): String {
        return fullDateFormat.format(Date(epochMillis))
    }

    fun shortHash(sha256: String?): String {
        if (sha256.isNullOrBlank()) return "Not verified"
        return if (sha256.length > 16) "${sha256.take(8)}…${sha256.takeLast(8)}" else sha256
    }

    fun percent(used: Long, total: Long): Float {
        if (total <= 0L) return 0f
        return (used.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
    }
}
