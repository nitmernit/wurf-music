package com.gerardo.wurf.data

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * Portadas elegidas manualmente por el usuario. La imagen se copia al
 * almacenamiento privado de Wurf; los archivos de música no se modifican.
 */
object CoverStore {

    private const val PREFS = "wurf_covers"
    private const val TAG = "WurfCovers"

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Devuelve la portada manual como URI file:// si existe y sigue en disco. */
    fun coverFor(context: Context, trackId: String): String? {
        if (trackId.isBlank()) return null
        val path = prefs(context).getString(trackId, null) ?: return null
        return if (File(path).isFile) Uri.fromFile(File(path)).toString() else null
    }

    /** Copia una imagen elegida con el selector de fotos y la asocia a la pista. */
    fun save(context: Context, trackId: String, source: Uri): String? {
        if (trackId.isBlank()) return null
        return try {
            val dir = File(context.filesDir, "covers").apply { mkdirs() }
            prefs(context).getString(trackId, null)?.let { old ->
                runCatching { File(old).delete() }
            }
            val target = File(dir, "${trackId.hashCode().toUInt().toString(16)}-${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(source)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            prefs(context).edit().putString(trackId, target.absolutePath).apply()
            _version.value += 1
            Uri.fromFile(target).toString()
        } catch (t: Throwable) {
            Log.w(TAG, "No se pudo guardar la portada", t)
            null
        }
    }

    fun clear(context: Context, trackId: String) {
        val path = prefs(context).getString(trackId, null)
        if (path != null) File(path).delete()
        prefs(context).edit().remove(trackId).apply()
        _version.value += 1
    }
}
