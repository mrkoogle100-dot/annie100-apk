package com.example.ui.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.RingtoneManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.core.net.toUri
import androidx.palette.graphics.Palette
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.2f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}

suspend fun extractArtworkGradientColors(context: Context, artworkUri: Uri?): List<Color>? =
    withContext(Dispatchers.IO) {
        if (artworkUri == null) return@withContext null
        runCatching {
            val bitmap = context.contentResolver.openInputStream(artworkUri)?.use { stream ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@withContext null
            val palette = Palette.from(bitmap).generate()
            bitmap.recycle()
            val primary = palette.getDarkVibrantColor(
                palette.getVibrantColor(
                    palette.getDarkMutedColor(0xFF28121E.toInt())
                )
            )
            val secondary = palette.getDarkMutedColor(0xFF140C1C.toInt())
            listOf(Color(primary), Color(secondary), Color(0xFF090A10))
        }.getOrNull()
    }

fun trySetSongAsRingtone(context: Context, song: Song): Result<String> {
    if (!Settings.System.canWrite(context)) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = "package:${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return Result.failure(IllegalStateException("Allow Modify System Settings, then tap Set as Ringtone again."))
    }
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.IS_RINGTONE, true)
        }
        context.contentResolver.update(song.contentUri, values, null, null)
        RingtoneManager.setActualDefaultRingtoneUri(
            context,
            RingtoneManager.TYPE_RINGTONE,
            song.contentUri
        )
        "Ringtone updated to \"${song.title}\""
    }
}
