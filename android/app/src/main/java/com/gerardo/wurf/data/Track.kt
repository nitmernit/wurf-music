package com.gerardo.wurf.data

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/**
 * Una pista de la biblioteca local. Puede venir de MediaStore (con permiso de audio)
 * o de un archivo/carpeta elegido por el usuario con el selector del sistema (SAF).
 */
data class Track(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkUri: String?,
    val source: Source,
    val folder: String? = null,
    val mime: String? = null,
    val addedAt: Long = 0L,
    val sizeBytes: Long = 0L,
    val fileName: String? = null,
    val hasVideo: Boolean = false
) {
    enum class Source { MEDIASTORE, SAF }

    val displayArtist: String
        get() = artist.takeUnless { it.isBlank() || it == "<unknown>" } ?: ""

    val displayAlbum: String
        get() = album.takeUnless { it.isBlank() || it == "<unknown>" } ?: ""

    fun toMediaItem(artworkOverride: String? = null): MediaItem {
        val cover = artworkOverride ?: artworkUri
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(displayArtist)
            .setAlbumTitle(displayAlbum)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .apply {
                if (durationMs > 0L) setDurationMs(durationMs)
                val videoExtra = hasVideo || mime?.startsWith("video/") == true
                if (!mime.isNullOrBlank() || videoExtra) {
                    setExtras(Bundle().apply {
                        if (!mime.isNullOrBlank()) putString("wurf_mime", mime)
                        if (videoExtra) putBoolean("wurf_has_video", true)
                    })
                }
            }
            .build()
        val builder = MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(uri))
            .apply { mime?.takeIf { it.isNotBlank() }?.let { setMimeType(it) } }
            .setMediaMetadata(
                metadata.buildUpon()
                    .apply { cover?.let { setArtworkUri(Uri.parse(it)) } }
                    .build()
            )
        return builder.build()
    }

    companion object {
        fun fromMediaIdOnly(id: String): Track? = null
    }
}

data class QueueEntry(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUri: String?,
    val durationMs: Long,
    val mime: String? = null,
    val hasVideo: Boolean = false
)

/** Clave estable para no guardar dos veces el mismo archivo. */
fun Track.identityKey(): String {
    val titleKey = title.trim().lowercase().ifBlank {
        fileName?.trim()?.lowercase().orEmpty()
    }
    return "$titleKey|$durationMs|$sizeBytes"
}

fun MediaItem.toQueueEntry(): QueueEntry {
    val md = mediaMetadata
    val mime = localConfiguration?.mimeType ?: md.extras?.getString("wurf_mime")
    return QueueEntry(
        id = mediaId,
        title = md.title?.toString().orEmpty(),
        artist = md.artist?.toString().orEmpty(),
        artworkUri = md.artworkUri?.toString(),
        durationMs = (md.durationMs ?: 0L).coerceAtLeast(0L),
        mime = mime,
        hasVideo = md.extras?.getBoolean("wurf_has_video") == true ||
            mime?.startsWith("video/") == true
    )
}

fun Long.asDuration(): String {
    if (this <= 0L) return "--:--"
    val total = this / 1000
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
