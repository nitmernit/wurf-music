package com.gerardo.wurf.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Guarda la imagen elegida dentro del almacenamiento privado de la app.
 * Cada importación usa un nombre nuevo para que Compose recargue la imagen
 * aunque se elija otra foto, y para no conservar permisos de la galería.
 */
object Backgrounds {

    private const val PREFIX = "background_"

    suspend fun import(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val max = 1920
                val w = info.size.width
                val h = info.size.height
                val longest = maxOf(w, h)
                if (longest > max) {
                    val scale = max.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
            val target = File(context.filesDir, "$PREFIX${System.currentTimeMillis()}.jpg")
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            bitmap.recycle()
            context.filesDir.listFiles()
                ?.filter { it.name.startsWith(PREFIX) && it != target }
                ?.forEach { it.delete() }
            target.absolutePath
        }.getOrNull()
    }

    fun delete(context: Context) {
        context.filesDir.listFiles()
            ?.filter { it.name.startsWith(PREFIX) || it.name == "background.jpg" }
            ?.forEach { it.delete() }
    }
}
