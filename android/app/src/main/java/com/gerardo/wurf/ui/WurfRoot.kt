package com.gerardo.wurf.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gerardo.wurf.R
import com.gerardo.wurf.data.Backgrounds
import com.gerardo.wurf.data.LibraryRepository
import com.gerardo.wurf.data.SettingsRepo
import com.gerardo.wurf.data.Track
import com.gerardo.wurf.playback.PlayerViewModel
import com.gerardo.wurf.ui.components.AppBackground
import com.gerardo.wurf.ui.components.MiniPlayer
import com.gerardo.wurf.ui.screens.EqualizerScreen
import com.gerardo.wurf.ui.screens.HomeScreen
import com.gerardo.wurf.ui.screens.LibraryScreen
import com.gerardo.wurf.ui.screens.OnboardingScreen
import com.gerardo.wurf.ui.screens.PlayerScreen
import com.gerardo.wurf.ui.screens.PlaylistsScreen
import com.gerardo.wurf.ui.screens.SearchScreen
import com.gerardo.wurf.ui.screens.SettingsScreen
import com.gerardo.wurf.ui.theme.WurfTheme
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun WurfRoot(libraryVm: LibraryViewModel, playerVm: PlayerViewModel) {
    val context = LocalContext.current
    val settings = remember { SettingsRepo.get() }
    val theme by settings.theme.collectAsState()
    val accent by settings.accent.collectAsState()
    val backgroundUri by settings.backgroundUri.collectAsState()
    val backgroundDim by settings.backgroundDim.collectAsState()
    val scope = rememberCoroutineScope()
    var onboarded by rememberSaveable { mutableStateOf(settings.onboardingDone) }
    var notificationsGranted by remember { mutableStateOf(notificationsAllowed(context)) }

    val openFiles = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            libraryVm.importUris(uris)
            if (!onboarded) {
                settings.onboardingDone = true
                onboarded = true
            }
        }
    }
    val openFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            libraryVm.importTree(uri)
            if (!onboarded) {
                settings.onboardingDone = true
                onboarded = true
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        libraryVm.setPermission(
            granted[LibraryRepository.audioPermission()] == true ||
                LibraryRepository.hasAudioPermission(context)
        )
        notificationsGranted = notificationsAllowed(context)
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notificationsGranted = notificationsAllowed(context)
    }
    val backgroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = Backgrounds.import(context, uri)
                if (path != null) settings.setBackgroundUri(path)
            }
        }
    }

    val pickFiles: () -> Unit = { openFiles.launch(LibraryRepository.PICKER_MIME_TYPES) }
    val pickFolder: () -> Unit = { openFolder.launch(null) }
    val requestPermission: () -> Unit = {
        val permissions = buildList {
            add(LibraryRepository.audioPermission())
            if (Build.VERSION.SDK_INT >= 33) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(permissions)
    }
    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val pickBackground: () -> Unit = {
        backgroundLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }
    val removeBackground: () -> Unit = {
        settings.setBackgroundUri(null)
        Backgrounds.delete(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                libraryVm.checkPermission()
                notificationsGranted = notificationsAllowed(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    WurfTheme(theme, accent) {
        if (!onboarded) {
            OnboardingScreen(
                onSelectLanguage = { tag ->
                    AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags(tag)
                    )
                },
                onPickFiles = pickFiles,
                onPickFolder = pickFolder,
                onRequestPermission = requestPermission,
                onFinish = {
                    settings.onboardingDone = true
                    onboarded = true
                }
            )
        } else {
            MainShell(
                libraryVm = libraryVm,
                playerVm = playerVm,
                notificationsGranted = notificationsGranted,
                accent = accent,
                backgroundUri = backgroundUri,
                backgroundDim = backgroundDim,
                onPickBackground = pickBackground,
                onRemoveBackground = removeBackground,
                onSetAccent = { settings.setAccent(it) },
                onSetBackgroundDim = { settings.setBackgroundDim(it) },
                onPickFiles = pickFiles,
                onPickFolder = pickFolder,
                onRequestPermission = requestPermission,
                onRequestNotifications = requestNotifications
            )
        }
    }
}

@Composable
private fun MainShell(
    libraryVm: LibraryViewModel,
    playerVm: PlayerViewModel,
    notificationsGranted: Boolean,
    accent: String,
    backgroundUri: String?,
    backgroundDim: Int,
    onPickBackground: () -> Unit,
    onRemoveBackground: () -> Unit,
    onSetAccent: (String) -> Unit,
    onSetBackgroundDim: (Int) -> Unit,
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onRequestPermission: () -> Unit,
    onRequestNotifications: () -> Unit
) {
    val settings = remember { SettingsRepo.get() }
    val tracks by libraryVm.tracks.collectAsState()
    val permissionGranted by libraryVm.permissionGranted.collectAsState()
    val scanning by libraryVm.scanning.collectAsState()
    val player by playerVm.state.collectAsState()
    val favorites by settings.favorites.collectAsState()
    val recents by settings.recents.collectAsState()
    val playlists by settings.playlists.collectAsState()
    val lastSession by settings.lastSessionFlow.collectAsState()
    val theme by settings.theme.collectAsState()
    val speed by settings.speed.collectAsState()
    val skipSilence by settings.skipSilence.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val overlayBlocker = remember { MutableInteractionSource() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var showEqualizer by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        libraryVm.messages.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        playerVm.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val play: (Track, List<Track>) -> Unit = { track, list ->
        val index = list.indexOfFirst { it.id == track.id }
        playerVm.play(list, if (index >= 0) index else 0)
    }
    val playShuffled: (List<Track>) -> Unit = { list -> playerVm.playShuffled(list) }
    val playPlaylistShuffled: (List<Track>) -> Unit = { list ->
        playerVm.playPlaylistShuffled(list)
    }
    val toggleFavorite: (Track) -> Unit = { track -> settings.toggleFavorite(track.id) }
    val playNext: (Track) -> Unit = { playerVm.playNext(it) }
    val addToQueue: (Track) -> Unit = { playerVm.addToQueue(it) }
    val removeTrack: (Track) -> Unit = { libraryVm.removeTrack(it) }

    val languageTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        .substringBefore(',')
        .substringBefore('-')
        .ifBlank { Locale.getDefault().language }
    val playerVisible = showPlayer && player.current != null

    Box(Modifier.fillMaxSize()) {
        AppBackground(path = backgroundUri, dim = backgroundDim) {
            Scaffold(
                containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            },
            bottomBar = {
                Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                    if (player.current != null) {
                        MiniPlayer(
                            state = player,
                            onExpand = { showPlayer = true },
                            onToggle = { playerVm.togglePlayPause() },
                            onNext = { playerVm.next() }
                        )
                    }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        val items = listOf(
                            Triple(Icons.Rounded.Home, R.string.tab_home, 0),
                            Triple(Icons.Rounded.Search, R.string.tab_search, 1),
                            Triple(Icons.Rounded.LibraryMusic, R.string.tab_library, 2),
                            Triple(Icons.AutoMirrored.Rounded.QueueMusic, R.string.tab_playlists, 3),
                            Triple(Icons.Rounded.Settings, R.string.tab_settings, 4)
                        )
                        items.forEach { (icon, labelRes, index) ->
                            NavigationBarItem(
                                selected = tab == index,
                                onClick = { tab = index },
                                icon = { Icon(icon, null) },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (tab) {
                    0 -> HomeScreen(
                        tracks = tracks,
                        recentIds = recents,
                        favorites = favorites,
                        lastSession = lastSession,
                        state = player,
                        showPermissionCard = !permissionGranted && tracks.isEmpty(),
                        onPlay = play,
                        onPlayShuffled = playShuffled,
                        onPlayLast = { last, context -> playerVm.playLast(last, context) },
                        onToggleFavorite = toggleFavorite,
                        onPlayNext = playNext,
                        onAddToQueue = addToQueue,
                        onAddFiles = onPickFiles,
                        onAddFolder = onPickFolder,
                        onSeeAll = { tab = 2 },
                        onOpenSettings = { tab = 4 },
                        onRequestPermission = onRequestPermission
                    )

                    1 -> SearchScreen(
                        tracks = tracks,
                        favorites = favorites,
                        state = player,
                        onPlay = play,
                        onPlayShuffled = playShuffled,
                        onToggleFavorite = toggleFavorite,
                        onPlayNext = playNext,
                        onAddToQueue = addToQueue,
                        onAddFiles = onPickFiles
                    )

                    2 -> LibraryScreen(
                        tracks = tracks,
                        favorites = favorites,
                        state = player,
                        permissionGranted = permissionGranted,
                        scanning = scanning,
                        onPlay = play,
                        onPlayShuffled = playShuffled,
                        onToggleFavorite = toggleFavorite,
                        onPlayNext = playNext,
                        onAddToQueue = addToQueue,
                        onRemove = removeTrack,
                        onAddFiles = onPickFiles,
                        onAddFolder = onPickFolder,
                        onRequestPermission = onRequestPermission
                    )

                    3 -> PlaylistsScreen(
                        playlists = playlists,
                        tracks = tracks,
                        state = player,
                        onPlay = play,
                        onPlayShuffled = playPlaylistShuffled,
                        onCreate = { settings.createPlaylist(it) },
                        onRename = { id, name -> settings.renamePlaylist(id, name) },
                        onDelete = { settings.deletePlaylist(it) },
                        onAddTracks = { id, ids -> settings.addTracksToPlaylist(id, ids) },
                        onRemoveTrack = { id, trackId ->
                            settings.removeTrackFromPlaylist(id, trackId)
                        }
                    )

                    else -> SettingsScreen(
                        tracks = tracks,
                        songCount = tracks.size,
                        safCount = tracks.count { it.source == Track.Source.SAF },
                        permissionGranted = permissionGranted,
                        notificationsGranted = notificationsGranted,
                        theme = theme,
                        accent = accent,
                        backgroundUri = backgroundUri,
                        backgroundDim = backgroundDim,
                        languageTag = languageTag,
                        speed = speed,
                        skipSilence = skipSilence,
                        onSetTheme = { settings.setTheme(it) },
                        onSetAccent = onSetAccent,
                        onPickBackground = onPickBackground,
                        onRemoveBackground = onRemoveBackground,
                        onSetBackgroundDim = onSetBackgroundDim,
                        onSetLanguage = {
                            AppCompatDelegate.setApplicationLocales(
                                LocaleListCompat.forLanguageTags(it)
                            )
                        },
                        onOpenEqualizer = { showEqualizer = true },
                        onAddFiles = onPickFiles,
                        onAddFolder = onPickFolder,
                        onRescan = { libraryVm.refresh() },
                        onRemoveImported = { libraryVm.clearImported() },
                        onRequestPermission = onRequestPermission,
                        onRequestNotifications = onRequestNotifications,
                        onSetSpeed = { playerVm.setSpeed(it) },
                        onSetSkipSilence = { playerVm.setSkipSilence(it) }
                    )
                }
            }
        }
        }

        if (playerVisible || showEqualizer) {
            // Capa invisible que impide que un toque en una zona vacía del
            // reproductor o del ecualizador llegue a la lista de detrás.
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = overlayBlocker,
                        indication = null,
                        onClick = {}
                    )
            )
        }

        AnimatedVisibility(
            visible = playerVisible,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            PlayerScreen(
                state = player,
                player = playerVm.controllerOrNull(),
                isFavorite = player.current?.id?.let { favorites.contains(it) } ?: false,
                onClose = { showPlayer = false },
                onTogglePlay = { playerVm.togglePlayPause() },
                onNext = { playerVm.next() },
                onPrevious = { playerVm.previous() },
                onSeek = { playerVm.seekTo(it) },
                onToggleShuffle = { playerVm.toggleShuffle() },
                onCycleRepeat = { playerVm.cycleRepeat() },
                onToggleFavorite = {
                    player.current?.id?.let { settings.toggleFavorite(it) }
                },
                onSetSpeed = { playerVm.setSpeed(it) },
                onSleepTimer = { minutes ->
                    playerVm.startSleepTimer(minutes)
                },
                onSeekQueue = { playerVm.seekToQueueIndex(it) },
                onOpenEqualizer = { showEqualizer = true }
            )
        }

        AnimatedVisibility(
            visible = showEqualizer,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                EqualizerScreen(onBack = { showEqualizer = false })
            }
        }
    }

    LaunchedEffect(playerVisible) {
        if (!playerVisible) showPlayer = false
    }
}

private fun notificationsAllowed(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 33) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
}
