package com.gerardo.wurf.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private const val MAX_ART_PX = 512
private const val TAG = "WurfArt"

/**
 * Carga portadas en memoria. Para pistas de MediaStore usa ContentResolver.loadThumbnail
 * (extrae la carátula incrustada del archivo); para las importadas por SAF usa el JPEG
 * que ya se extrajo a filesDir.
 */
object ArtworkCache {

    private val cache = object : LruCache<String, ImageBitmap>(24) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = 1
    }
    private val missing = HashSet<String>()
    private val semaphore = Semaphore(4)

    fun peek(key: String?): ImageBitmap? = if (key.isNullOrBlank()) null else cache.get(key)

    fun isMissing(key: String): Boolean = synchronized(missing) { missing.contains(key) }

    suspend fun load(context: Context, key: String): ImageBitmap? {
        cache.get(key)?.let { return it }
        if (isMissing(key)) return null
        val bitmap = withContext(Dispatchers.IO) {
            semaphore.withPermit { decode(context, key) }
        }
        if (bitmap == null) {
            synchronized(missing) {
                if (missing.size > 400) missing.clear()
                missing.add(key)
            }
            return null
        }
        val image = bitmap.asImageBitmap()
        cache.put(key, image)
        return image
    }

    private fun decode(context: Context, key: String): Bitmap? {
        val uri = try {
            Uri.parse(key)
        } catch (_: Exception) {
            return null
        }
        val raw: Bitmap? = try {
            when (uri.scheme) {
                "file" -> BitmapFactory.decodeFile(uri.path) ?: embeddedPicture(context, uri)
                else -> {
                    loadThumbnail(context, uri)
                        ?: embeddedPicture(context, uri)
                        ?: context.contentResolver.openInputStream(uri)?.use { input ->
                            BitmapFactory.decodeStream(input)
                        }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "decode failed for $key", t)
            null
        }
        Log.d(TAG, "decoded ${raw?.width}x${raw?.height} for $key")
        if (raw == null) return null
        val largest = maxOf(raw.width, raw.height)
        if (largest <= MAX_ART_PX) return raw
        val scale = MAX_ART_PX.toFloat() / largest
        val scaled = Bitmap.createScaledBitmap(
            raw,
            (raw.width * scale).toInt().coerceAtLeast(1),
            (raw.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== raw) raw.recycle()
        return scaled
    }

    private fun loadThumbnail(context: Context, uri: Uri): Bitmap? = try {
        context.contentResolver.loadThumbnail(uri, Size(MAX_ART_PX, MAX_ART_PX), null)
    } catch (t: Throwable) {
        Log.d(TAG, "loadThumbnail failed for $uri: ${t.javaClass.simpleName} ${t.message}")
        null
    }

    /** Carátula incrustada en el archivo de audio (ID3/MP4/FLAC). */
    private fun embeddedPicture(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val bytes = retriever.embeddedPicture
            Log.d(TAG, "embeddedPicture ${bytes?.size ?: -1} bytes for $uri")
            if (bytes == null || bytes.isEmpty()) null else {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "embeddedPicture failed for $uri", t)
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}

@Composable
fun rememberArtwork(uri: String?): ImageBitmap? {
    if (uri.isNullOrBlank()) return null
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf(ArtworkCache.peek(uri)) }
    LaunchedEffect(uri) {
        if (bitmap == null && !ArtworkCache.isMissing(uri)) {
            bitmap = ArtworkCache.load(context, uri)
        }
    }
    return bitmap
}
