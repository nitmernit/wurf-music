package com.gerardo.wurf.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Biblioteca local.
 *
 * - MediaStore: solo se consulta cuando el usuario concedió READ_MEDIA_AUDIO /
 *   READ_EXTERNAL_STORAGE. Nunca se intenta leer sin permiso.
 * - SAF: los archivos elegidos por el usuario se guardan como URIs persistentes
 *   en un JSON dentro de filesDir. La app no pide acceso total al almacenamiento.
 */
object LibraryRepository {

    private const val JSON_NAME = "saf_library.json"
    private const val MAX_FOLDER_FILES = 5000

    data class ImportResult(
        val added: Int,
        val failed: Int,
        val duplicates: Int,
        val tracks: List<Track>
    )

    fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    fun hasAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, audioPermission()) ==
            PackageManager.PERMISSION_GRANTED

    fun scanMediaStore(context: Context): List<Track> {
        if (!hasAudioPermission(context)) return emptyList()
        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val out = ArrayList<Track>(256)
        val selection = buildString {
            append(MediaStore.Audio.Media.IS_RINGTONE).append(" = 0 AND ")
            append(MediaStore.Audio.Media.IS_NOTIFICATION).append(" = 0 AND ")
            append(MediaStore.Audio.Media.IS_ALARM).append(" = 0")
        }
        try {
            resolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val pathCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                val addedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val duration = cursor.getLong(durationCol)
                    if (duration <= 0) continue
                    val albumId = cursor.getLong(albumIdCol)
                    val name = cursor.getString(nameCol).orEmpty()
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: name.substringBeforeLast('.')
                    val artist = cursor.getString(artistCol).orEmpty()
                    val album = cursor.getString(albumCol).orEmpty()
                    val mime = cursor.getString(mimeCol)
                    val artwork = ContentUris.withAppendedId(collection, id).toString()
                    out.add(
                        Track(
                            id = "ms:$id",
                            uri = ContentUris.withAppendedId(collection, id).toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = duration,
                            artworkUri = artwork,
                            source = Track.Source.MEDIASTORE,
                            folder = if (pathCol >= 0) cursor.getString(pathCol) else null,
                            mime = mime,
                            addedAt = if (addedCol >= 0) cursor.getLong(addedCol) * 1000L else 0L,
                            sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L,
                            fileName = name,
                            hasVideo = mime?.startsWith("video/") == true
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Permiso revocado a mitad de escaneo o proveedor caído: devolvemos lo leído.
        }
        return out
    }

    fun loadSaved(context: Context): List<Track> {
        val file = File(context.filesDir, JSON_NAME)
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    val uri = o.optString("uri")
                    if (uri.isBlank()) continue
                    add(
                        Track(
                            id = o.optString("id"),
                            uri = uri,
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            album = o.optString("album"),
                            durationMs = o.optLong("duration"),
                            artworkUri = o.optString("artwork").takeIf { it.isNotBlank() },
                            source = Track.Source.SAF,
                            folder = o.optString("folder").takeIf { it.isNotBlank() },
                            mime = o.optString("mime").takeIf { it.isNotBlank() },
                            addedAt = o.optLong("addedAt"),
                            sizeBytes = o.optLong("size"),
                            fileName = o.optString("fileName").takeIf { it.isNotBlank() },
                            hasVideo = o.optBoolean("hasVideo")
                        )
                    )
                }
            }.distinctBy { it.identityKey() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveSaved(context: Context, tracks: List<Track>) {
        val array = JSONArray()
        tracks.forEach { t ->
            array.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("uri", t.uri)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("album", t.album)
                    put("duration", t.durationMs)
                    put("artwork", t.artworkUri ?: "")
                    put("folder", t.folder ?: "")
                    put("mime", t.mime ?: "")
                    put("addedAt", t.addedAt)
                    put("size", t.sizeBytes)
                    put("fileName", t.fileName ?: "")
                    put("hasVideo", t.hasVideo)
                }
            )
        }
        val file = File(context.filesDir, JSON_NAME)
        val tmp = File(context.filesDir, "$JSON_NAME.tmp")
        tmp.writeText(array.toString())
        if (!tmp.renameTo(file)) {
            file.writeText(array.toString())
            tmp.delete()
        }
    }

    /** Importa archivos elegidos con ACTION_OPEN_DOCUMENT. */
    suspend fun importUris(context: Context, uris: List<Uri>): ImportResult {
        val existing = loadSaved(context).associateBy { it.uri }.toMutableMap()
        val known = existing.values.map { it.identityKey() }.toMutableSet()
        val imported = mutableListOf<Track>()
        var failed = 0
        var duplicates = 0

        for (uri in uris) {
            if (uri.toString() in existing) {
                duplicates++
                continue
            }
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Algunos proveedores no conceden permiso persistente; el archivo
                // seguirá siendo legible mientras dure el permiso temporal.
            }
            val track = readMetadata(context, uri)
            if (track == null) {
                failed++
            } else {
                val identity = track.identityKey()
                if (!known.add(identity)) {
                    duplicates++
                    continue
                }
                existing[track.uri] = track
                imported.add(track)
            }
        }
        if (imported.isNotEmpty()) saveSaved(context, existing.values.toList())
        return ImportResult(imported.size, failed, duplicates, imported)
    }

    /** Importa una carpeta completa usando el árbol de documentos (SAF). */
    suspend fun importTree(context: Context, treeUri: Uri): ImportResult {
        try {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        val found = mutableListOf<Uri>()
        try {
            walkTree(context, treeUri, found, 0)
        } catch (_: Exception) {
            // Proveedor que no resuelve el árbol (Samsung/MyFiles, nubes...).
            return ImportResult(0, 1, 0, emptyList())
        }
        val unique = found.distinctBy { it.toString() }
        if (unique.isEmpty()) return ImportResult(0, 0, 0, emptyList())
        return importUris(context, unique)
    }

    private fun walkTree(context: Context, treeUri: Uri, out: MutableList<Uri>, depth: Int) {
        if (depth > 12 || out.size >= MAX_FOLDER_FILES) return
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri =
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootId)
        collectChildren(context, treeUri, childrenUri, out, depth)
    }

    private fun collectChildren(
        context: Context,
        treeUri: Uri,
        childrenUri: Uri,
        out: MutableList<Uri>,
        depth: Int
    ) {
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        try {
            context.contentResolver.query(childrenUri, projection, null, null, null)
                ?.use { cursor ->
                    while (cursor.moveToNext() && out.size < MAX_FOLDER_FILES) {
                        val docId = cursor.getString(0) ?: continue
                        val name = cursor.getString(1).orEmpty()
                        val mime = cursor.getString(2).orEmpty()
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            val childUri =
                                DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                            collectChildren(context, treeUri, childUri, out, depth + 1)
                        } else if (isSupported(name, mime)) {
                            out.add(
                                DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            )
                        }
                    }
                }
        } catch (_: Exception) {
        }
    }

    private fun isSupported(name: String, mime: String): Boolean {
        if (mime.startsWith("audio/")) return true
        if (mime in setOf(
                "application/ogg",
                "application/x-ogg",
                "application/opus",
                "video/mp4",
                "video/webm",
                "video/x-matroska"
            )
        ) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in SUPPORTED_EXTENSIONS
    }

    val SUPPORTED_EXTENSIONS = setOf(
        "mp3", "mp4", "m4a", "m4b", "aac", "flac", "ogg", "oga", "opus",
        "wav", "wave", "webm", "mkv", "mka", "3gp", "aiff", "aif", "alac", "mid", "midi"
    )

    /** MIME types para ACTION_OPEN_DOCUMENT. */
    val PICKER_MIME_TYPES = arrayOf(
        "audio/*",
        "application/ogg",
        "video/mp4",
        "video/webm",
        "video/x-matroska"
    )

    private fun readMetadata(context: Context, uri: Uri): Track? {
        val name = displayName(context, uri)
        val mime = try {
            context.contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_DURATION
            )?.toLongOrNull() ?: 0L
            if (duration <= 0L) return null
            val id = "saf:" + shortHash(uri.toString())
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: name.substringBeforeLast('.', name).ifBlank { "Audio" }
            val artist =
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }
                    ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                        ?.takeIf { it.isNotBlank() }
                    ?: ""
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: ""
            var artworkUri: String? = null
            val art = retriever.embeddedPicture
            if (art != null && art.isNotEmpty()) {
                val saved = saveArtwork(context, id, art)
                if (saved != null) artworkUri = saved.toURI().toString()
            }
            val size = context.contentResolver.openFileDescriptor(uri, "r")?.use {
                it.statSize
            } ?: 0L
            val hasVideo = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO
            )?.equals("yes", ignoreCase = true) == true
            return Track(
                id = id,
                uri = uri.toString(),
                title = title,
                artist = artist,
                album = album,
                durationMs = duration,
                artworkUri = artworkUri,
                source = Track.Source.SAF,
                folder = null,
                mime = mime,
                addedAt = System.currentTimeMillis(),
                sizeBytes = size,
                fileName = name,
                hasVideo = hasVideo
            )
        } catch (_: Throwable) {
            return null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun displayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val value = c.getString(0)
                    if (!value.isNullOrBlank()) return value
                }
            }
        } catch (_: Exception) {
        }
        return uri.lastPathSegment ?: "Audio"
    }

    private fun saveArtwork(context: Context, trackId: String, data: ByteArray): File? {
        return try {
            val dir = File(context.filesDir, "artwork").apply { mkdirs() }
            val file = File(dir, trackId.replace(':', '_') + ".jpg")
            FileOutputStream(file).use { it.write(data) }
            file
        } catch (_: Exception) {
            null
        }
    }

    fun removeSaved(context: Context, trackId: String) {
        val current = loadSaved(context)
        val target = current.firstOrNull { it.id == trackId } ?: return
        try {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(target.uri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        target.artworkUri?.let { artUri ->
            val path = Uri.parse(artUri).path
            if (path != null) File(path).delete()
        }
        saveSaved(context, current.filterNot { it.id == trackId })
    }

    fun clearSaved(context: Context) {
        loadSaved(context).forEach { t ->
            t.artworkUri?.let { artUri ->
                val path = Uri.parse(artUri).path
                if (path != null) File(path).delete()
            }
        }
        try {
            context.contentResolver.persistedUriPermissions.forEach { p ->
                try {
                    context.contentResolver.releasePersistableUriPermission(
                        p.uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
        File(context.filesDir, JSON_NAME).delete()
    }

    private fun shortHash(value: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray())
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }
}
