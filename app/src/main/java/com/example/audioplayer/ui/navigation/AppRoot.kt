package com.example.audioplayer.ui.navigation

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.example.audioplayer.data.fromRouteKey
import com.example.audioplayer.data.toRouteKey
import com.example.audioplayer.player.PlaybackManager
import com.example.audioplayer.ui.common.AddToPlaylistSheet
import com.example.audioplayer.ui.library.AlbumScreen
import com.example.audioplayer.ui.library.AlbumsTab
import com.example.audioplayer.ui.library.ArtistScreen
import com.example.audioplayer.ui.library.HomeTab
import com.example.audioplayer.ui.library.LibraryViewModel
import com.example.audioplayer.ui.library.PlaylistScreen
import com.example.audioplayer.ui.library.PlaylistsTab
import com.example.audioplayer.ui.library.TracksTab
import com.example.audioplayer.ui.player.PlayerScreen
import com.example.audioplayer.ui.search.SearchScreen
import com.example.audioplayer.ui.stats.StatsScreen
import com.example.audioplayer.util.hasAudioPermission
import com.example.audioplayer.util.requiredPermissions
import kotlin.math.roundToInt
import androidx.compose.material.icons.filled.Menu
import androidx.compose.foundation.layout.statusBarsPadding
import com.example.audioplayer.ui.player.ExpandingPlayerHost
import androidx.compose.ui.geometry.Rect

object Routes {
    const val HOME = "home"
    const val ALBUMS = "albums"
    const val TRACKS = "tracks"
    const val PLAYLISTS = "playlists"
    const val STATS = "stats"
    const val SEARCH = "search"
    const val ALBUM = "album/{albumId}"
    const val ARTIST = "artist/{key}"
    const val PLAYLIST = "playlist/{playlistId}"
}

private val TAB_ROUTES = setOf(Routes.HOME, Routes.ALBUMS, Routes.TRACKS, Routes.PLAYLISTS, Routes.STATS)

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val vm: LibraryViewModel = viewModel()
    val pendingAdd by vm.pendingAdd.collectAsState()
    val playlists by vm.playlists.collectAsState()

    var playerOpen by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = playerOpen) { playerOpen = false }

    var hasAudio by remember { mutableStateOf(context.hasAudioPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasAudio = context.hasAudioPermission() }
    val requestPermissions: () -> Unit = { permissionLauncher.launch(requiredPermissions()) }

    LaunchedEffect(Unit) { if (!hasAudio) requestPermissions() }
    LaunchedEffect(hasAudio) { if (hasAudio) vm.rescan() }

    val isTab = currentRoute in TAB_ROUTES
    val isSearch = currentRoute == Routes.SEARCH

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                if (isTab) Box(modifier = Modifier.statusBarsPadding()) {
                    SearchPill(onClick = { navController.navigate(Routes.SEARCH) })
                }
            },
            bottomBar = {
                if (!isSearch) {
                    Column {
                        MiniPlayer(onOpen = { playerOpen = true })
                        MainBottomBar(
                            selected = currentRoute,
                            onSelect = { navigateTab(navController, it) },
                        )
                    }
                }
            },
        ) { padding ->
            if (!hasAudio) {
                Box(modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()) {
                    PermissionGate(onRequest = requestPermissions)
                }
            } else {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.padding(padding),
                ) {
                    composable(Routes.HOME) {
                        HomeTab(
                            vm = vm,
                            onOpenAlbum = { navController.navigate("album/$it") },
                            onOpenArtist = { navController.navigate("artist/${it.toRouteKey()}") },
                        )
                    }
                    composable(Routes.ALBUMS) {
                        AlbumsTab(vm = vm, onOpen = { navController.navigate("album/$it") })
                    }
                    composable(Routes.TRACKS) {
                        TracksTab(vm = vm)
                    }
                    composable(Routes.PLAYLISTS) {
                        PlaylistsTab(vm = vm, onOpen = { navController.navigate("playlist/$it") })
                    }
                    composable(Routes.STATS) { StatsScreen() }

                    composable(Routes.SEARCH) {
                        SearchScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            onOpenAlbum = { navController.navigate("album/$it") },
                            onOpenArtist = { navController.navigate("artist/${it.toRouteKey()}") },
                        )
                    }

                    composable(
                        route = Routes.ALBUM,
                        arguments = listOf(navArgument("albumId") { type = NavType.LongType }),
                    ) { entry ->
                        AlbumScreen(
                            vm = vm,
                            albumId = entry.arguments?.getLong("albumId") ?: -1L,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = Routes.ARTIST,
                        arguments = listOf(navArgument("key") { type = NavType.StringType }),
                    ) { entry ->
                        val name = runCatching {
                            entry.arguments?.getString("key").orEmpty().fromRouteKey()
                        }.getOrDefault("")
                        ArtistScreen(
                            vm = vm,
                            name = name,
                            onBack = { navController.popBackStack() },
                            onOpenAlbum = { navController.navigate("album/$it") },
                        )
                    }

                    composable(
                        route = Routes.PLAYLIST,
                        arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
                    ) { entry ->
                        PlaylistScreen(
                            playlistId = entry.arguments?.getLong("playlistId") ?: -1L,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }

        // Полный плеер всплывает снизу и сворачивается свайпом вниз
        AnimatedVisibility(
            visible = playerOpen,
            modifier = Modifier.fillMaxSize(),
            enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(250)) { it } + fadeOut(tween(250)),
        ) {
            var miniArtRect by remember { mutableStateOf<Rect?>(null) }

// В MiniPlayer, на Modifier обложки:
// Modifier.onGloballyPositioned { miniArtRect = it.boundsInRoot() }

            ExpandingPlayerHost(
                open = showPlayer,
                origin = miniArtRect,
                onClosed = { showPlayer = false }
            ) { collapse ->
                PlayerScreen(
                    // ...прежние параметры...
                    onCollapse = collapse
                )
            }
        }
    }

    pendingAdd?.let { tracks ->
        AddToPlaylistSheet(
            playlists = playlists,
            trackCount = tracks.size,
            onDismiss = { vm.dismissAdd() },
            onPick = { vm.addPendingToPlaylist(it) },
            onCreate = { vm.createPlaylistWithPending(it) },
        )
    }
}

/** Пилюля «Поиск музыки» вверху на вкладках. Нажатие открывает отдельный экран поиска. */
@Composable
private fun SearchPill(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(52.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Menu, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Поиск музыки",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Нижняя панель: подпись видна только у выбранной вкладки. */
@Composable
private fun MainBottomBar(selected: String?, onSelect: (String) -> Unit) {
    val items = listOf(
        Triple(Routes.HOME, "Главная", Icons.Default.Home),
        Triple(Routes.ALBUMS, "Альбомы", Icons.Default.Album),
        Triple(Routes.TRACKS, "Треки", Icons.Default.MusicNote),
        Triple(Routes.PLAYLISTS, "Плейлисты", Icons.Default.PlaylistPlay),
        Triple(Routes.STATS, "Статистика", Icons.Default.BarChart),
    )
    NavigationBar {
        items.forEach { (route, label, icon) ->
            NavigationBarItem(
                selected = selected == route,
                onClick = { onSelect(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                alwaysShowLabel = false,
            )
        }
    }
}

@Composable
private fun FullPlayerOverlay(onClose: () -> Unit) {
    var dragY by remember { mutableFloatStateOf(0f) }
    val dragState = rememberDraggableState { delta ->
        dragY = (dragY + delta).coerceAtLeast(0f)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, dragY.roundToInt()) }
            .background(MaterialTheme.colorScheme.background)
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStopped = {
                    if (dragY > 200f) onClose()
                    dragY = 0f
                },
            ),
    ) {
        PlayerScreen(onBack = onClose)
    }
}

@Composable
private fun PermissionGate(onRequest: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Для поиска музыки нужен доступ к аудиофайлам")
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRequest) { Text("Выдать доступ") }
    }
}

private fun navigateTab(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Мини-плеер над нижней панелью. */
@Composable
fun MiniPlayer(onOpen: () -> Unit) {
    val context = LocalContext.current
    val player = remember { PlaybackManager.get(context) }
    val state by player.state.collectAsState()

    if (state.mediaId != null) {
        Surface(
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = state.artworkUri?.takeIf { it.isNotBlank() },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                ) {
                    Text(
                        text = state.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = state.artist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { player.togglePlayPause() }) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "Пауза" else "Играть",
                    )
                }
                IconButton(onClick = { player.next() }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Следующий трек")
                }
            }
        }
    }
}