package com.gerardo.wurf.data

import android.content.Context
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exporta/importa los datos que el usuario creó dentro de Wurf.
 *
 * No copia la música: solo listas, favoritas, recientes, último estado y
 * ajustes. El archivo es JSON legible y se guarda donde el usuario elija
 * mediante el selector de documentos (SAF).
 */
object BackupManager {

    const val FORMAT = "wurf-backup"
    const val VERSION = 1

    data class Summary(
        val playlists: Int,
        val favorites: Int,
        val recents: Int
    )

    fun suggestedName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        return "wurf-backup-$stamp.json"
    }

    fun export(context: Context, uri: Uri, tracks: List<Track> = emptyList()): Boolean = runCatching {
        val repo = SettingsRepo.get()
        val settings = JSONObject().apply {
            put("theme", repo.theme.value)
            put("accent", repo.accent.value)
            put("language", AppCompatDelegate.getApplicationLocales().toLanguageTags())
            put("backgroundDim", repo.backgroundDim.value)
            put("eqEnabled", repo.eqEnabled.value)
            put("eqPreset", repo.eqPreset.value)
            put("eqBands", JSONArray(repo.eqBands.value))
            put("bassBoost", repo.bassBoost.value)
            put("virtualizer", repo.virtualizer.value)
            put("loudness", repo.loudness.value)
            put("speed", repo.speed.value.toDouble())
            put("skipSilence", repo.skipSilence.value)
        }

        val favorites = JSONArray().apply {
            repo.favorites.value.forEach { put(it) }
        }
        val recents = JSONArray().apply {
            repo.recents.value.forEach { put(it) }
        }
        val playlists = JSONArray().apply {
            repo.playlists.value.forEach { playlist ->
                put(JSONObject().apply {
                    put("id", playlist.id)
                    put("name", playlist.name)
                    put("createdAt", playlist.createdAt)
                    put("trackIds", JSONArray().apply {
                        playlist.trackIds.forEach { put(it) }
                    })
                })
            }
        }
        val trackSnapshots = JSONArray().apply {
            tracks.forEach { track ->
                put(JSONObject().apply {
                    put("id", track.id)
                    put("title", track.title)
                    put("artist", track.displayArtist)
                    put("album", track.displayAlbum)
                    put("durationMs", track.durationMs)
                    put("sizeBytes", track.sizeBytes)
                    put("fileName", track.fileName)
                })
            }
        }

        val root = JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("settings", settings)
            put("favorites", favorites)
            put("recents", recents)
            put("playlists", playlists)
            put("tracks", trackSnapshots)
        }

        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8).use { writer ->
            requireNotNull(writer) { "No se pudo abrir el archivo" }
            writer.write(root.toString(2))
        }
    }.isSuccess

    fun import(context: Context, uri: Uri, tracks: List<Track> = emptyList()): Summary? = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: return null
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT) return null
        if (root.optInt("version", 0) !in 1..VERSION) return null

        val repo = SettingsRepo.get()
        val settings = root.optJSONObject("settings") ?: JSONObject()

        settings.optString("theme", "dark").takeIf { it.isNotBlank() }?.let(repo::setTheme)
        settings.optString("accent", "green").takeIf { it.isNotBlank() }?.let(repo::setAccent)
        if (settings.has("backgroundDim")) {
            repo.setBackgroundDim(settings.optInt("backgroundDim", 55))
        }
        if (settings.has("eqEnabled")) {
            repo.setEqEnabled(settings.optBoolean("eqEnabled", false))
        }
        val bands = settings.optJSONArray("eqBands")?.let { array ->
            buildList {
                for (i in 0 until array.length()) {
                    array.optDouble(i, 0.0).toFloat().let(::add)
                }
            }
        }
        if (!bands.isNullOrEmpty()) {
            repo.setEqBands(
                bands.take(SettingsRepo.BAND_COUNT),
                settings.optString("eqPreset", "flat")
            )
        }
        if (settings.has("bassBoost")) repo.setBassBoost(settings.optInt("bassBoost", 0))
        if (settings.has("virtualizer")) repo.setVirtualizer(settings.optInt("virtualizer", 0))
        if (settings.has("loudness")) repo.setLoudness(settings.optInt("loudness", 0))
        if (settings.has("speed")) repo.setSpeed(settings.optDouble("speed", 1.0).toFloat())
        if (settings.has("skipSilence")) {
            repo.setSkipSilence(settings.optBoolean("skipSilence", false))
        }

        val favorites = root.optJSONArray("favorites").toStringSet()
        val recents = root.optJSONArray("recents").toStringList()
        val trackMap = buildTrackMap(root.optJSONArray("tracks"), tracks)
        fun remap(id: String): String = trackMap[id] ?: id
        val playlists = mutableListOf<SettingsRepo.Playlist>()
        root.optJSONArray("playlists")?.let { array ->
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val name = item.optString("name").trim()
                if (name.isBlank()) continue
                playlists.add(
                    SettingsRepo.Playlist(
                        id = item.optString("id").ifBlank {
                            "restored-${System.currentTimeMillis()}-$i"
                        },
                        name = name.take(60),
                        trackIds = item.optJSONArray("trackIds").toStringList().map(::remap),
                        createdAt = item.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val restoredFavorites = favorites.map(::remap).toSet()
        val restoredRecents = recents.map(::remap)
        repo.setFavorites(restoredFavorites)
        repo.replaceRecents(restoredRecents)
        repo.replacePlaylists(playlists)

        val language = settings.optString("language").trim()
        if (language.isNotBlank()) {
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(language)
            )
        }

        Summary(
            playlists = playlists.size,
            favorites = favorites.size,
            recents = recents.size
        )
    }.getOrNull()

    private fun buildTrackMap(
        snapshots: JSONArray?,
        current: List<Track>
    ): Map<String, String> {
        if (snapshots == null || snapshots.length() == 0 || current.isEmpty()) {
            return emptyMap()
        }
        val byId = current.associateBy { it.id }
        val byKey = current.groupBy { trackKey(it.title, it.durationMs, it.sizeBytes) }
        val byFile = current.groupBy { it.fileName.orEmpty().lowercase() }
        val result = mutableMapOf<String, String>()

        for (i in 0 until snapshots.length()) {
            val item = snapshots.optJSONObject(i) ?: continue
            val oldId = item.optString("id")
            if (oldId.isBlank()) continue
            if (byId.containsKey(oldId)) {
                result[oldId] = oldId
                continue
            }
            val key = trackKey(
                item.optString("title"),
                item.optLong("durationMs", 0L),
                item.optLong("sizeBytes", 0L)
            )
            val matches = byKey[key]
            if (matches != null && matches.size == 1) {
                result[oldId] = matches[0].id
                continue
            }
            val fileMatches = byFile[item.optString("fileName").lowercase()]
            if (fileMatches != null && fileMatches.size == 1) {
                result[oldId] = fileMatches[0].id
            }
        }
        return result
    }

    private fun trackKey(title: String, durationMs: Long, sizeBytes: Long): String =
        "${title.trim().lowercase()}|$durationMs|$sizeBytes"

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }

    private fun JSONArray?.toStringSet(): Set<String> = toStringList().toSet()
}
