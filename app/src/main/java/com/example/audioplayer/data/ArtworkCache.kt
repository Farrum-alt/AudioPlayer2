package com.example.audioplayer.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import java.io.File
import java.security.MessageDigest

/** Достаёт обложку из тегов файла и сохраняет её в кэш приложения. Возвращает путь к файлу или "". */
object ArtworkCache {

    fun artworkFor(context: Context, path: String): String {
        if (path.isBlank()) return ""
        val dir = File(context.cacheDir, "artwork").apply { mkdirs() }
        val name = MessageDigest.getInstance("MD5")
            .digest(path.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val target = File(dir, "$name.jpg")
        if (target.exists()) return target.absolutePath

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val bytes = retriever.embeddedPicture ?: return ""
            // Проверяем, что это действительно картинка
            if (BitmapFactory.decodeByteArray(bytes, 0, bytes.size) == null) return ""
            target.writeBytes(bytes)
            target.absolutePath
        } catch (e: Exception) {
            ""
        } finally {
            retriever.release()
        }
    }
}