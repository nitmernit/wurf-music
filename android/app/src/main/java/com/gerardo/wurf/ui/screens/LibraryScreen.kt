package com.gerardo.wurf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gerardo.wurf.R
import com.gerardo.wurf.data.Track
import com.gerardo.wurf.playback.PlayerUiState
import com.gerardo.wurf.ui.components.EmptyState
import com.gerardo.wurf.ui.components.PermissionCard
import com.gerardo.wurf.ui.components.TrackArtwork
import com.gerardo.wurf.ui.components.TrackRow

private data class AlbumGroup(
    val key: String,
    val name: String,
    val artist: String,
    val tracks: List<Track>,
    val artworkUri: String?
)

private data class ArtistGroup(
    val name: String,
    val tracks: List<Track>,
    val artworkUri: String?
)

private data class FolderGroup(
    val path: String,
    val name: String,
    val tracks: List<Track>
)

@Composable
fun LibraryScreen(
    tracks: List<Track>,
    favorites: Set<String>,
    state: PlayerUiState,
    permissionGranted: Boolean,
    scanning: Boolean,
    onPlay: (Track, List<Track>) -> Unit,
    onPlayShuffled: (List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRemove: (Track) -> Unit,
    onAddFiles: () -> Unit,
    onAddFolder: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by rememberSaveable { mutableStateOf(0) }
    var sortMode by rememberSaveable { mutableIntStateOf(0) }
    var selectedAlbum by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedArtist by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var sortMenu by remember { mutableStateOf(false) }
    var addMenu by remember { mutableStateOf(false) }

    val sortedTracks = remember(tracks, sortMode) {
        when (sortMode) {
            1 -> tracks.sortedWith(
                compareBy({ it.displayArtist.lowercase() }, { it.title.lowercase() })
            )
            2 -> tracks.sortedWith(
                compareBy({ it.displayAlbum.lowercase() }, { it.title.lowercase() })
            )
            3 -> tracks.sortedByDescending { it.durationMs }
            4 -> tracks.sortedByDescending { it.addedAt }
            5 -> tracks.sortedWith(
                compareBy({ it.folder.orEmpty().lowercase() }, { it.title.lowercase() })
            )
            else -> tracks.sortedBy { it.title.lowercase() }
        }
    }

    val unknownAlbum = stringResource(R.string.unknown_album)
    val unknownArtist = stringResource(R.string.unknown_artist)

    val albums = remember(sortedTracks, unknownAlbum, unknownArtist) {
        sortedTracks.groupBy { t ->
            val album = t.displayAlbum.ifBlank { unknownAlbum }
            val artist = t.displayArtist.ifBlank { unknownArtist }
            album to artist
        }.map { (pair, list) ->
            AlbumGroup(
                key = pair.first + "\u0001" + pair.second,
                name = pair.first,
                artist = pair.second,
                tracks = list,
                artworkUri = list.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
            )
        }.sortedBy { it.name.lowercase() }
    }
    val artists = remember(sortedTracks, unknownArtist) {
        sortedTracks.groupBy { it.displayArtist.ifBlank { unknownArtist } }
            .map { (name, list) ->
                ArtistGroup(
                    name = name,
                    tracks = list,
                    artworkUri = list.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
                )
            }
            .sortedBy { it.name.lowercase() }
    }
    val favoriteTracks = remember(sortedTracks, favorites) {
        sortedTracks.filter { it.id in favorites }
    }
    val folders = remember(sortedTracks) {
        sortedTracks.groupBy { track ->
            track.folder?.trimEnd('/')?.takeIf { it.isNotBlank() } ?: ""
        }.map { (path, list) ->
            FolderGroup(
                path = path,
                name = path.substringAfterLast('/').ifBlank {
                    "Importadas"
                },
                tracks = list
            )
        }.sortedBy { it.name.lowercase() }
    }

    BackHandler(enabled = selectedAlbum != null || selectedArtist != null || selectedFolder != null) {
        selectedAlbum = null
        selectedArtist = null
        selectedFolder = null
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.songs_count, tracks.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { sortMenu = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Sort,
                        contentDescription = stringResource(R.string.library_sort),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    listOf(
                        stringResource(R.string.sort_title),
                        stringResource(R.string.sort_artist),
                        stringResource(R.string.sort_album),
                        stringResource(R.string.sort_duration),
                        stringResource(R.string.sort_added),
                        stringResource(R.string.sort_folder)
                    ).forEachIndexed { index, label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                sortMode = index
                                sortMenu = false
                            }
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { addMenu = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_add),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_files)) },
                        leadingIcon = { Icon(Icons.Rounded.LibraryMusic, null) },
                        onClick = {
                            addMenu = false
                            onAddFiles()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_folder)) },
                        leadingIcon = { Icon(Icons.Rounded.Folder, null) },
                        onClick = {
                            addMenu = false
                            onAddFolder()
                        }
                    )
                }
            }
        }

        if (scanning) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant
            )
        }

        if (!permissionGranted) {
            PermissionCard(onGrant = onRequestPermission, onPickFiles = onAddFiles)
        }

        if (tracks.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.library_empty_title),
                subtitle = stringResource(R.string.library_empty_sub),
                onAddFiles = onAddFiles,
                onAddFolder = onAddFolder,
                onGrant = if (!permissionGranted) onRequestPermission else null
            )
            return@Column
        }

        if (selectedAlbum == null && selectedArtist == null && selectedFolder == null) {
            val labels = listOf(
                stringResource(R.string.library_songs),
                stringResource(R.string.library_albums),
                stringResource(R.string.library_artists),
                stringResource(R.string.library_favorites),
                stringResource(R.string.library_folders)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(labels.size) { index ->
                    FilterChip(
                        selected = filter == index,
                        onClick = { filter = index },
                        label = { Text(labels[index]) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        Box(Modifier.weight(1f)) {
            when {
                selectedAlbum != null -> {
                    val group = albums.firstOrNull { it.key == selectedAlbum }
                    GroupDetail(
                        title = group?.name ?: "",
                        subtitle = stringResource(R.string.songs_count, group?.tracks?.size ?: 0),
                        tracks = group?.tracks.orEmpty(),
                        state = state,
                        favorites = favorites,
                        onBack = { selectedAlbum = null },
                        onPlay = onPlay,
                        onPlayShuffled = onPlayShuffled,
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onRemove = onRemove
                    )
                }

                selectedArtist != null -> {
                    val group = artists.firstOrNull { it.name == selectedArtist }
                    GroupDetail(
                        title = group?.name ?: "",
                        subtitle = stringResource(R.string.songs_count, group?.tracks?.size ?: 0),
                        tracks = group?.tracks.orEmpty(),
                        state = state,
                        favorites = favorites,
                        onBack = { selectedArtist = null },
                        onPlay = onPlay,
                        onPlayShuffled = onPlayShuffled,
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onRemove = onRemove
                    )
                }

                selectedFolder != null -> {
                    val group = folders.firstOrNull { it.path == selectedFolder }
                    GroupDetail(
                        title = group?.name ?: "",
                        subtitle = stringResource(R.string.songs_count, group?.tracks?.size ?: 0),
                        tracks = group?.tracks.orEmpty(),
                        state = state,
                        favorites = favorites,
                        onBack = { selectedFolder = null },
                        onPlay = onPlay,
                        onPlayShuffled = onPlayShuffled,
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onRemove = onRemove
                    )
                }

                filter == 1 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(albums, key = { it.key }) { album ->
                            AlbumCard(
                                album = album,
                                onClick = { selectedAlbum = album.key }
                            )
                        }
                    }
                }

                filter == 2 -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(artists, key = { it.name }) { artist ->
                            ArtistRow(
                                artist = artist,
                                onClick = { selectedArtist = artist.name }
                            )
                        }
                    }
                }

                filter == 3 -> {
                    if (favoriteTracks.isEmpty()) {
                        Text(
                            text = stringResource(R.string.library_empty_favorites),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    } else {
                        TracksList(
                            tracks = favoriteTracks,
                            state = state,
                            favorites = favorites,
                            onPlay = onPlay,
                            onPlayShuffled = onPlayShuffled,
                            onToggleFavorite = onToggleFavorite,
                            onPlayNext = onPlayNext,
                            onAddToQueue = onAddToQueue,
                            onRemove = onRemove
                        )
                    }
                }

                filter == 4 -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(folders, key = { it.path }) { folder ->
                            FolderRow(
                                folder = folder,
                                onClick = { selectedFolder = folder.path }
                            )
                        }
                    }
                }

                else -> {
                    TracksList(
                        tracks = sortedTracks,
                        state = state,
                        favorites = favorites,
                        onPlay = onPlay,
                        onPlayShuffled = onPlayShuffled,
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onRemove = onRemove
                    )
                }
            }
        }
    }
}

@Composable
private fun TracksList(
    tracks: List<Track>,
    state: PlayerUiState,
    favorites: Set<String>,
    onPlay: (Track, List<Track>) -> Unit,
    onPlayShuffled: (List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRemove: (Track) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { onPlayShuffled(tracks) }) {
                    Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_shuffle))
                }
                TextButton(onClick = { tracks.firstOrNull()?.let { onPlay(it, tracks) } }) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_play_all))
                }
            }
        }
        items(tracks, key = { it.id }) { track ->
            TrackRow(
                track = track,
                isCurrent = state.current?.id == track.id,
                isPlaying = state.isPlaying,
                isFavorite = track.id in favorites,
                onPlay = { onPlay(track, tracks) },
                onToggleFavorite = { onToggleFavorite(track) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
                onRemove = if (track.source == Track.Source.SAF) {
                    { onRemove(track) }
                } else null
            )
        }
    }
}

@Composable
private fun GroupDetail(
    title: String,
    subtitle: String,
    tracks: List<Track>,
    state: PlayerUiState,
    favorites: Set<String>,
    onBack: () -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onPlayShuffled: (List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRemove: (Track) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TracksList(
            tracks = tracks,
            state = state,
            favorites = favorites,
            onPlay = onPlay,
            onPlayShuffled = onPlayShuffled,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onRemove = onRemove
        )
    }
}

@Composable
private fun FolderRow(folder: FolderGroup, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = folder.path.ifBlank {
                    stringResource(R.string.library_imported)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = stringResource(R.string.songs_count, folder.tracks.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AlbumCard(album: AlbumGroup, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        TrackArtwork(
            artworkUri = album.artworkUri,
            seed = album.key,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            corner = 14.dp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = album.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ArtistRow(artist: ArtistGroup, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArtwork(
            artworkUri = artist.artworkUri,
            seed = artist.name,
            modifier = Modifier.size(52.dp),
            corner = 100.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.songs_count, artist.tracks.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
