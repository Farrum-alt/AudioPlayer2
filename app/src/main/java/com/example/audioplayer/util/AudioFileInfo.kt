package com.example.audioplayer.util

import android.media.MediaExtractor
import android.media.MediaFormat

/** Битрейт и частота дискретизации, читаем из самого файла. */
object AudioFileInfo {

    data class Info(val bitrateKbps: Int, val sampleRateHz: Int)

    fun read(path: String): Info {
        if (path.isBlank()) return Info(0, 0)
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(path)
            var bitrate = 0
            var rate = 0
            for (i in 0 until extractor.trackCount) {
                val format: MediaFormat = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!mime.startsWith("audio/")) continue
                if (format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                    bitrate = format.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                }
                if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                }
                break
            }
            Info(bitrate, rate)
        } catch (e: Exception) {
            Info(0, 0)
        } finally {
            extractor.release()
        }
    }
}
