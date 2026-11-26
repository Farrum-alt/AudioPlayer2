package com.example.audioplayer.ui.player

import com.example.audioplayer.data.local.TrackEntity

/** Строка вида «MP3 · 320 kb/s · 44.1 kHz». */
fun TrackEntity.techLine(): String {
    val format = when (mimeType) {
        "audio/mpeg" -> "MP3"
        "audio/flac" -> "FLAC"
        "audio/mp4", "audio/x-m4a" -> "AAC"
        "audio/ogg", "audio/vorbis" -> "OGG"
        "audio/wav", "audio/x-wav" -> "WAV"
        "" -> ""
        else -> mimeType.substringAfter('/').uppercase()
    }
    val parts = buildList {
        if (format.isNotEmpty()) add(format)
        if (bitrateKbps > 0) add("$bitrateKbps kb/s")
        if (sampleRateHz > 0) add("%.1f kHz".format(sampleRateHz / 1000.0))
    }
    return parts.joinToString("  ·  ")
}