package com.example.audioplayer.util

/** 3:45 или 1:02:03 из миллисекунд. */
fun formatClock(ms: Long): String {
    val total = ms.coerceAtLeast(0) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** 42 ч. 15 мин. из секунд. */
fun formatHoursMinutes(totalSeconds: Long): String =
    "${totalSeconds / 3600} ч. ${(totalSeconds % 3600) / 60} мин."