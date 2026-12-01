package com.gerardo.wurf.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gerardo.wurf.R
import com.gerardo.wurf.data.LibraryRepository
import com.gerardo.wurf.data.Track
import com.gerardo.wurf.data.identityKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    private val context = app.applicationContext

    val tracks = MutableStateFlow<List<Track>>(emptyList())
    val permissionGranted = MutableStateFlow(LibraryRepository.hasAudioPermission(context))
    val scanning = MutableStateFlow(false)
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 5)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            scanning.value = true
            val granted = LibraryRepository.hasAudioPermission(context)
            permissionGranted.value = granted
            tracks.value = load()
            scanning.value = false
        }
    }

    fun checkPermission() {
        val granted = LibraryRepository.hasAudioPermission(context)
        if (granted != permissionGranted.value) {
            permissionGranted.value = granted
            if (granted) refresh()
        }
    }

    fun setPermission(granted: Boolean) {
        permissionGranted.value = granted
        if (granted) refresh()
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            scanning.value = true
            val result = withContext(Dispatchers.IO) {
                LibraryRepository.importUris(context, uris)
            }
            tracks.value = load()
            scanning.value = false
            announceImport(result)
        }
    }

    fun importTree(treeUri: Uri) {
        viewModelScope.launch {
            scanning.value = true
            messages.tryEmit(context.getString(R.string.toast_scanning))
            val result = withContext(Dispatchers.IO) {
                LibraryRepository.importTree(context, treeUri)
            }
            tracks.value = load()
            scanning.value = false
            announceImport(result)
        }
    }

    fun removeTrack(track: Track) {
        if (track.source != Track.Source.SAF) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                LibraryRepository.removeSaved(context, track.id)
            }
            tracks.value = load()
            messages.tryEmit(context.getString(R.string.toast_removed))
        }
    }

    fun clearImported() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                LibraryRepository.clearSaved(context)
            }
            refresh()
        }
    }

    private suspend fun load(): List<Track> = withContext(Dispatchers.IO) {
        merge(
            LibraryRepository.scanMediaStore(context),
            LibraryRepository.loadSaved(context)
        )
    }

    private fun merge(mediaStore: List<Track>, saved: List<Track>): List<Track> {
        val map = LinkedHashMap<String, Track>()
        (mediaStore + saved).forEach { track ->
            map.putIfAbsent(track.identityKey(), track)
        }
        return map.values.sortedWith(
            compareBy({ it.title.lowercase() }, { it.displayArtist.lowercase() })
        )
    }

    private fun announceImport(result: LibraryRepository.ImportResult) {
        val message = when {
            result.added > 0 && result.failed > 0 ->
                context.getString(
                    R.string.toast_imported_partial,
                    result.added,
                    result.failed
                )
            result.added > 0 -> context.getString(R.string.toast_imported, result.added)
            result.duplicates > 0 -> context.getString(R.string.toast_already)
            else -> context.getString(R.string.toast_none)
        }
        messages.tryEmit(message)
    }
}
