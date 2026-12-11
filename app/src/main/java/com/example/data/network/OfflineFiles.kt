package com.example.data.network

import android.content.Context
import java.io.File

data class OfflineDownload(
    val channelId: Long,
    val name: String,
    val file: File,
    val sizeBytes: Long
)

/** Offline downloads live in the app-specific external files dir (e.g. USB/SD on Fire TV). */
object OfflineFiles {
    fun dir(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.cacheDir, "downloads").apply { mkdirs() }

    fun find(context: Context, channelId: Long): File? =
        dir(context).listFiles()?.firstOrNull { it.name.startsWith("$channelId.") && it.length() > 0 }

    fun fileFor(context: Context, channelId: Long, streamUrl: String): File {
        val ext = streamUrl.substringAfterLast('.', "")
            .substringBefore('?')
            .takeIf { it.length in 2..4 && it.all { c -> c.isLetterOrDigit() } }
            ?: "mp4"
        return File(dir(context), "$channelId.$ext")
    }
}
