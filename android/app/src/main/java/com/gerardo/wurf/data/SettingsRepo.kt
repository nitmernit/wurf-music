package com.gerardo.wurf.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Ajustes ligeros guardados en SharedPreferences y expuestos como StateFlow
 * para que Compose reaccione sin necesidad de un ViewModel extra.
 */
class SettingsRepo private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("wurf_settings", Context.MODE_PRIVATE)

    val theme = MutableStateFlow(prefs.getString(KEY_THEME, "dark") ?: "dark")
    val accent = MutableStateFlow(prefs.getString(KEY_ACCENT, "green") ?: "green")
    val backgroundUri = MutableStateFlow(prefs.getString(KEY_BACKGROUND, null))
    val backgroundDim = MutableStateFlow(prefs.getInt(KEY_BACKGROUND_DIM, 55))

    val eqEnabled = MutableStateFlow(prefs.getBoolean(KEY_EQ_ENABLED, false))
    val eqPreset = MutableStateFlow(prefs.getString(KEY_EQ_PRESET, "flat") ?: "flat")
    val eqBands = MutableStateFlow(readBands())
    val bassBoost = MutableStateFlow(prefs.getInt(KEY_BASS, 0))
    val virtualizer = MutableStateFlow(prefs.getInt(KEY_VIRT, 0))
    val loudness = MutableStateFlow(prefs.getInt(KEY_LOUD, 0))

    val speed = MutableStateFlow(prefs.getFloat(KEY_SPEED, 1f))
    val skipSilence = MutableStateFlow(prefs.getBoolean(KEY_SKIP_SILENCE, false))

    val favorites = MutableStateFlow(
        (prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()).toSet()
    )
    val recents = MutableStateFlow(readRecents())
    val playlists = MutableStateFlow(readPlaylists())

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    var lastSession: LastSession?
        get() {
            val uri = prefs.getString(KEY_LAST_URI, null) ?: return null
            return LastSession(
                trackId = prefs.getString(KEY_LAST_ID, "") ?: "",
                uri = uri,
                title = prefs.getString(KEY_LAST_TITLE, "") ?: "",
                artist = prefs.getString(KEY_LAST_ARTIST, "") ?: "",
                artworkUri = prefs.getString(KEY_LAST_ART, null),
                positionMs = prefs.getLong(KEY_LAST_POS, 0L),
                mime = prefs.getString(KEY_LAST_MIME, null),
                hasVideo = prefs.getBoolean(KEY_LAST_HAS_VIDEO, false)
            )
        }
        set(value) {
            prefs.edit().apply {
                if (value == null) {
                    remove(KEY_LAST_URI)
                    remove(KEY_LAST_ID)
                    remove(KEY_LAST_TITLE)
                    remove(KEY_LAST_ARTIST)
                    remove(KEY_LAST_ART)
                    remove(KEY_LAST_POS)
                    remove(KEY_LAST_MIME)
                    remove(KEY_LAST_HAS_VIDEO)
                } else {
                    putString(KEY_LAST_URI, value.uri)
                    putString(KEY_LAST_ID, value.trackId)
                    putString(KEY_LAST_TITLE, value.title)
                    putString(KEY_LAST_ARTIST, value.artist)
                    putString(KEY_LAST_ART, value.artworkUri)
                    putLong(KEY_LAST_POS, value.positionMs)
                    putString(KEY_LAST_MIME, value.mime)
                    putBoolean(KEY_LAST_HAS_VIDEO, value.hasVideo)
                }
            }.apply()
            lastSessionFlow.value = value
        }

    val lastSessionFlow = MutableStateFlow(lastSession)

    fun setTheme(value: String) {
        theme.value = value
        prefs.edit().putString(KEY_THEME, value).apply()
    }

    fun setAccent(value: String) {
        accent.value = value
        prefs.edit().putString(KEY_ACCENT, value).apply()
    }

    fun setBackgroundUri(value: String?) {
        backgroundUri.value = value
        prefs.edit().apply {
            if (value == null) remove(KEY_BACKGROUND) else putString(KEY_BACKGROUND, value)
        }.apply()
    }

    fun setBackgroundDim(value: Int) {
        val safe = value.coerceIn(0, 85)
        backgroundDim.value = safe
        prefs.edit().putInt(KEY_BACKGROUND_DIM, safe).apply()
    }

    fun setEqEnabled(value: Boolean) {
        eqEnabled.value = value
        prefs.edit().putBoolean(KEY_EQ_ENABLED, value).apply()
    }

    fun setEqPreset(preset: String, bands: List<Float>) {
        eqPreset.value = preset
        setEqBands(bands, preset)
    }

    fun setEqBands(bands: List<Float>, preset: String = "custom") {
        val safe = bands.take(BAND_COUNT)
        eqBands.value = safe
        eqPreset.value = preset
        prefs.edit()
            .putString(KEY_EQ_PRESET, preset)
            .putString(KEY_EQ_BANDS, safe.joinToString(","))
            .apply()
    }

    fun setBassBoost(value: Int) {
        bassBoost.value = value
        prefs.edit().putInt(KEY_BASS, value).apply()
    }

    fun setVirtualizer(value: Int) {
        virtualizer.value = value
        prefs.edit().putInt(KEY_VIRT, value).apply()
    }

    fun setLoudness(value: Int) {
        loudness.value = value
        prefs.edit().putInt(KEY_LOUD, value).apply()
    }

    fun setSpeed(value: Float) {
        val safe = value.coerceIn(0.5f, 2f)
        speed.value = safe
        prefs.edit().putFloat(KEY_SPEED, safe).apply()
    }

    fun setSkipSilence(value: Boolean) {
        skipSilence.value = value
        prefs.edit().putBoolean(KEY_SKIP_SILENCE, value).apply()
    }

    fun toggleFavorite(id: String): Boolean {
        val current = favorites.value.toMutableSet()
        val added = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        favorites.value = current
        prefs.edit().putStringSet(KEY_FAVORITES, current).apply()
        return added
    }

    fun setFavorites(ids: Collection<String>) {
        val clean = ids.filter { it.isNotBlank() }.toSet()
        favorites.value = clean
        prefs.edit().putStringSet(KEY_FAVORITES, clean).apply()
    }

    fun replaceRecents(ids: List<String>) {
        val clean = ids.filter { it.isNotBlank() }.take(30)
        recents.value = clean
        prefs.edit().putString(KEY_RECENTS, clean.joinToString("\u0001")).apply()
    }

    fun replacePlaylists(items: List<Playlist>) {
        val clean = items.mapNotNull { playlist ->
            val name = playlist.name.trim().take(60)
            if (name.isBlank()) null else playlist.copy(
                name = name,
                trackIds = playlist.trackIds.filter { it.isNotBlank() }.distinct()
            )
        }
        playlists.value = clean
        savePlaylists()
    }

    fun isFavorite(id: String): Boolean = favorites.value.contains(id)

    fun createPlaylist(name: String): Playlist? {
        val clean = name.trim()
        if (clean.isBlank()) return null
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = clean.take(60),
            trackIds = emptyList()
        )
        playlists.value = playlists.value + playlist
        savePlaylists()
        return playlist
    }

    fun renamePlaylist(id: String, name: String) {
        val clean = name.trim().take(60)
        if (clean.isBlank()) return
        playlists.value = playlists.value.map {
            if (it.id == id) it.copy(name = clean) else it
        }
        savePlaylists()
    }

    fun deletePlaylist(id: String) {
        playlists.value = playlists.value.filterNot { it.id == id }
        savePlaylists()
    }

    /** Devuelve cuántas canciones nuevas se añadieron. */
    fun addTracksToPlaylist(playlistId: String, trackIds: List<String>): Int {
        if (trackIds.isEmpty()) return 0
        var added = 0
        playlists.value = playlists.value.map { playlist ->
            if (playlist.id != playlistId) return@map playlist
            val merged = playlist.trackIds.toMutableList()
            trackIds.forEach { id ->
                if (id.isNotBlank() && id !in merged) {
                    merged.add(id)
                    added++
                }
            }
            playlist.copy(trackIds = merged)
        }
        if (added > 0) savePlaylists()
        return added
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        playlists.value = playlists.value.map { playlist ->
            if (playlist.id != playlistId) playlist
            else playlist.copy(trackIds = playlist.trackIds.filterNot { it == trackId })
        }
        savePlaylists()
    }

    private fun readPlaylists(): List<Playlist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val name = obj.optString("name").trim()
                    if (name.isBlank()) continue
                    val ids = obj.optJSONArray("trackIds") ?: JSONArray()
                    val tracks = buildList {
                        for (j in 0 until ids.length()) {
                            ids.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                    add(
                        Playlist(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = name,
                            trackIds = tracks,
                            createdAt = obj.optLong("createdAt")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun savePlaylists() {
        val array = JSONArray()
        playlists.value.forEach { playlist ->
            val ids = JSONArray()
            playlist.trackIds.forEach { ids.put(it) }
            array.put(
                JSONObject().apply {
                    put("id", playlist.id)
                    put("name", playlist.name)
                    put("trackIds", ids)
                    put("createdAt", playlist.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, array.toString()).apply()
    }

    fun addRecent(id: String) {
        val current = recents.value.toMutableList()
        current.remove(id)
        current.add(0, id)
        val trimmed = current.take(30)
        recents.value = trimmed
        prefs.edit().putString(KEY_RECENTS, trimmed.joinToString("\u0001")).apply()
    }

    fun saveLastSession(track: Track?, positionMs: Long) {
        lastSession = if (track == null) null else LastSession(
            trackId = track.id,
            uri = track.uri,
            title = track.title,
            artist = track.displayArtist,
            artworkUri = track.artworkUri,
            positionMs = positionMs,
            mime = track.mime,
            hasVideo = track.hasVideo
        )
    }

    private fun readBands(): List<Float> {
        val raw = prefs.getString(KEY_EQ_BANDS, null) ?: return DEFAULT_BANDS
        val parsed = raw.split(",").mapNotNull { it.trim().toFloatOrNull() }
        return if (parsed.size >= BAND_COUNT) parsed.take(BAND_COUNT) else DEFAULT_BANDS
    }

    private fun readRecents(): List<String> {
        val raw = prefs.getString(KEY_RECENTS, null) ?: return emptyList()
        return raw.split("\u0001").filter { it.isNotBlank() }
    }

    data class LastSession(
        val trackId: String,
        val uri: String,
        val title: String,
        val artist: String,
        val artworkUri: String?,
        val positionMs: Long,
        val mime: String? = null,
        val hasVideo: Boolean = false
    )

    data class Playlist(
        val id: String,
        val name: String,
        val trackIds: List<String>,
        val createdAt: Long = System.currentTimeMillis()
    )

    companion object {
        const val BAND_COUNT = 5
        const val KEY_THEME = "theme"
        const val KEY_ACCENT = "accent"
        const val KEY_BACKGROUND = "background_uri"
        const val KEY_BACKGROUND_DIM = "background_dim"
        const val KEY_EQ_ENABLED = "eq_enabled"
        const val KEY_EQ_PRESET = "eq_preset"
        const val KEY_EQ_BANDS = "eq_bands"
        const val KEY_BASS = "bass_boost"
        const val KEY_VIRT = "virtualizer"
        const val KEY_LOUD = "loudness"
        const val KEY_SPEED = "speed"
        const val KEY_SKIP_SILENCE = "skip_silence"
        const val KEY_FAVORITES = "favorites"
        const val KEY_RECENTS = "recents"
        const val KEY_PLAYLISTS = "playlists"
        const val KEY_ONBOARDING = "onboarding_done"
        const val KEY_LAST_URI = "last_uri"
        const val KEY_LAST_ID = "last_id"
        const val KEY_LAST_TITLE = "last_title"
        const val KEY_LAST_ARTIST = "last_artist"
        const val KEY_LAST_ART = "last_art"
        const val KEY_LAST_POS = "last_pos"
        const val KEY_LAST_MIME = "last_mime"
        const val KEY_LAST_HAS_VIDEO = "last_has_video"

        val DEFAULT_BANDS = listOf(0f, 0f, 0f, 0f, 0f)

        @Volatile
        private var instance: SettingsRepo? = null

        fun init(context: Context) {
            if (instance == null) {
                synchronized(this) {
                    if (instance == null) instance = SettingsRepo(context.applicationContext)
                }
            }
        }

        fun get(): SettingsRepo = instance
            ?: error("SettingsRepo.init() must be called from Application.onCreate()")
    }
}
