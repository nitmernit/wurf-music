package com.gerardo.wurf.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gerardo.wurf.R
import com.gerardo.wurf.data.SettingsRepo
import com.gerardo.wurf.data.Track
import com.gerardo.wurf.playback.PlayerUiState
import com.gerardo.wurf.ui.components.AddMusicCard
import com.gerardo.wurf.ui.components.EmptyState
import com.gerardo.wurf.ui.components.PermissionCard
import com.gerardo.wurf.ui.components.SectionHeader
import com.gerardo.wurf.ui.components.TrackArtwork
import com.gerardo.wurf.ui.components.TrackRow
import com.gerardo.wurf.ui.components.trackSubtitle
import java.util.Calendar

@Composable
fun HomeScreen(
    tracks: List<Track>,
    recentIds: List<String>,
    favorites: Set<String>,
    lastSession: SettingsRepo.LastSession?,
    state: PlayerUiState,
    showPermissionCard: Boolean,
    onPlay: (Track, List<Track>) -> Unit,
    onPlayShuffled: (List<Track>) -> Unit,
    onPlayLast: (SettingsRepo.LastSession, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddFiles: () -> Unit,
    onAddFolder: () -> Unit,
    onSeeAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recentTracks = remember(recentIds, tracks) {
        recentIds.mapNotNull { id -> tracks.firstOrNull { it.id == id } }.take(12)
    }
    val favoriteTracks = remember(favorites, tracks) {
        tracks.filter { it.id in favorites }.take(12)
    }
    val greeting = greetingText()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.songs_count, tracks.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (showPermissionCard) {
            item {
                PermissionCard(
                    onGrant = onRequestPermission,
                    onPickFiles = onAddFiles
                )
            }
        }

        if (tracks.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(R.string.home_empty_title),
                    subtitle = stringResource(R.string.home_empty_sub),
                    onAddFiles = onAddFiles,
                    onAddFolder = onAddFolder,
                    onGrant = if (showPermissionCard) onRequestPermission else null
                )
            }
            return@LazyColumn
        }

        if (lastSession != null) {
            item {
                Spacer(Modifier.height(6.dp))
                SectionHeader(title = stringResource(R.string.home_continue))
                ContinueCard(
                    last = lastSession,
                    onPlay = { onPlayLast(lastSession, tracks) }
                )
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(10.dp))
                SectionHeader(title = stringResource(R.string.home_recent))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(recentTracks, key = { _, t -> t.id }) { index, track ->
                        TrackCard(
                            track = track,
                            onClick = { onPlay(track, recentTracks) },
                            onLongClick = { onPlay(track, recentTracks.drop(index).ifEmpty { recentTracks }) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader(title = stringResource(R.string.home_mixes))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MixCard(
                    title = stringResource(R.string.mix_all),
                    subtitle = stringResource(R.string.mix_all_sub),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { onPlayShuffled(tracks) }
                )
                MixCard(
                    title = stringResource(R.string.mix_favorites),
                    subtitle = stringResource(R.string.mix_favorites_sub),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = {
                        val favs = tracks.filter { it.id in favorites }
                        if (favs.isNotEmpty()) onPlayShuffled(favs) else onPlayShuffled(tracks)
                    }
                )
            }
        }

        if (favoriteTracks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                SectionHeader(title = stringResource(R.string.home_favorites))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favoriteTracks, key = { it.id }) { track ->
                        TrackCard(
                            track = track,
                            onClick = { onPlay(track, favoriteTracks) },
                            onLongClick = { onToggleFavorite(track) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            SectionHeader(
                title = stringResource(R.string.home_library),
                action = stringResource(R.string.see_all),
                onAction = onSeeAll
            )
        }

        items(tracks.take(7), key = { it.id }) { track ->
            TrackRow(
                track = track,
                isCurrent = state.current?.id == track.id,
                isPlaying = state.isPlaying,
                isFavorite = track.id in favorites,
                onPlay = { onPlay(track, tracks) },
                onToggleFavorite = { onToggleFavorite(track) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) }
            )
        }

        item {
            Spacer(Modifier.height(14.dp))
            AddMusicCard(onAddFiles = onAddFiles, onAddFolder = onAddFolder)
        }
    }
}

@Composable
private fun greetingText(): String {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    return stringResource(
        when (hour) {
            in 5..11 -> R.string.greeting_morning
            in 12..18 -> R.string.greeting_afternoon
            in 19..22 -> R.string.greeting_evening
            else -> R.string.greeting_night
        }
    )
}

@Composable
private fun ContinueCard(
    last: SettingsRepo.LastSession,
    onPlay: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            )
            .clickable(onClick = onPlay)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArtwork(
            artworkUri = last.artworkUri,
            seed = last.trackId,
            modifier = Modifier.size(62.dp),
            corner = 12.dp
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = last.title.ifBlank { stringResource(R.string.player_no_track) },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = last.artist.ifBlank { stringResource(R.string.unknown_artist) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.action_play),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun TrackCard(
    track: Track,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
    ) {
        TrackArtwork(
            artworkUri = track.artworkUri,
            seed = track.id,
            modifier = Modifier.size(136.dp),
            corner = 14.dp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.displayArtist.ifBlank { stringResource(R.string.unknown_artist) },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MixCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
