package com.jejs.trakvibe

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.jejs.trakvibe.data.ScannedTrack

@Composable
fun MainNavigation(viewModel: PlayerViewModel) {
    val navController = rememberNavController()
    var showNowPlaying by remember { mutableStateOf(false) }

    val items = listOf(
        Triple("songs", "Canciones", Icons.Default.MusicNote),
        Triple("favorites", "Favoritos", Icons.Default.Favorite),
        Triple("playlists", "Playlists", Icons.Default.QueueMusic)
    )

    if (showNowPlaying) {
        NowPlayingScreen(viewModel = viewModel, onClose = { showNowPlaying = false })
        return
    }

    Scaffold(
        containerColor = Color(0xFF121212),
        bottomBar = {
            Column {
                if (viewModel.currentTitle != null) {
                    MiniPlayer(
                        title = viewModel.currentTitle!!,
                        artist = viewModel.currentArtist ?: "Desconocido",
                        artworkUri = viewModel.currentArtwork,
                        isPlaying = viewModel.isPlaying,
                        onPlayPauseClick = { viewModel.togglePlayPause() },
                        onClick = { showNowPlaying = true }
                    )
                }
                NavigationBar(containerColor = Color(0xFF1E1E1E)) {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination

                    items.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            selected = currentDestination?.hierarchy?.any { it.route == route } == true,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFFFF8A65),
                                selectedTextColor = Color(0xFFFF8A65),
                                unselectedIconColor = Color.Gray,
                                unselectedTextColor = Color.Gray,
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(navController = navController, startDestination = "songs", modifier = Modifier.padding(padding)) {
            composable("songs") { SongsScreen(viewModel) }
            composable("favorites") { FavoritesScreen(viewModel) }
            composable("playlists") { PlaylistsScreen(viewModel, navController) }
            composable("playlist/{playlistId}") { backStackEntry ->
                val playlistId = backStackEntry.arguments?.getString("playlistId")?.toLongOrNull()
                if (playlistId != null) {
                    PlaylistDetailScreen(viewModel, playlistId, navController)
                }
            }
        }
    }
}

@Composable
fun SongsScreen(viewModel: PlayerViewModel) {
    val favorites = viewModel.favoriteIds.collectAsState().value
    var trackToAddToPlaylist by remember { mutableStateOf<Long?>(null) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) viewModel.setMusicFolder(uri) }

    if (trackToAddToPlaylist != null) {
        AddToPlaylistDialog(viewModel, trackToAddToPlaylist!!, onDismiss = { trackToAddToPlaylist = null })
    }

    if (viewModel.isLoadingLibrary) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFFFF8A65)) }
    } else {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = R.drawable.trakvibe_mark,
                    contentDescription = "TrakVibe",
                    modifier = Modifier.size(38.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "TrakVibe",
                    color = Color.White,
                    fontFamily = FontFamily(Font(R.font.conthrax_semibold, FontWeight.SemiBold)),
                    fontSize = 19.sp
                )
            }
            Button(
                onClick = { folderPickerLauncher.launch(null) },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282828))
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = Color(0xFFFF8A65))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Elegir carpeta de música", color = Color.White)
            }

            TrackList(
                title = "Mi Música",
                tracks = viewModel.allTracks,
                favorites = favorites,
                onTrackClick = { index -> viewModel.playTracks(viewModel.allTracks, index) },
                onFavClick = { viewModel.toggleFavorite(it) },
                onAddToPlaylistClick = { trackId -> trackToAddToPlaylist = trackId }
            )
        }
    }
}

@Composable
fun FavoritesScreen(viewModel: PlayerViewModel) {
    val favorites = viewModel.favoriteIds.collectAsState().value
    val favTracks = viewModel.allTracks.filter { favorites.contains(it.id) }
    var trackToAddToPlaylist by remember { mutableStateOf<Long?>(null) }

    if (trackToAddToPlaylist != null) {
        AddToPlaylistDialog(viewModel, trackToAddToPlaylist!!, onDismiss = { trackToAddToPlaylist = null })
    }

    if (favTracks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No tienes favoritos aún", color = Color.Gray) }
    } else {
        TrackList(
            title = "Tus Favoritos",
            tracks = favTracks,
            favorites = favorites,
            onTrackClick = { index -> viewModel.playTracks(favTracks, index) },
            onFavClick = { viewModel.toggleFavorite(it) },
            onAddToPlaylistClick = { trackId -> trackToAddToPlaylist = trackId }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class) // <--- PERMISO AÑADIDO AQUÍ
@Composable
fun PlaylistsScreen(viewModel: PlayerViewModel, navController: NavController) {
    val playlists = viewModel.playlists.collectAsState().value
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Nueva Playlist", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Nombre de la lista") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        viewModel.createPlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreateDialog = false
                    }
                }) { Text("Crear", color = Color(0xFFFF8A65)) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar", color = Color.Gray) } },
            containerColor = Color(0xFF1E1E1E)
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Tus Playlists", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { showCreateDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A65))) {
                Icon(Icons.Default.Add, contentDescription = "Crear", tint = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn {
            items(playlists.size) { index ->
                val playlist = playlists[index]
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(playlist.name, color = Color.White) },
                    leadingContent = {
                        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF282828)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.QueueMusic, contentDescription = null, tint = Color.Gray)
                        }
                    },
                    modifier = Modifier.clickable { navController.navigate("playlist/${playlist.id}") }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class) // <--- PERMISO AÑADIDO AQUÍ
@Composable
fun PlaylistDetailScreen(viewModel: PlayerViewModel, playlistId: Long, navController: NavController) {
    var playlistTracks by remember { mutableStateOf<List<ScannedTrack>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val favorites = viewModel.favoriteIds.collectAsState().value

    LaunchedEffect(playlistId) {
        viewModel.getTracksForPlaylist(playlistId) { tracks ->
            playlistTracks = tracks
            isLoading = false
        }
    }

    Scaffold(
        containerColor = Color(0xFF121212),
        topBar = {
            TopAppBar(
                title = { Text("Canciones de la lista", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF121212))
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFFFF8A65)) }
        } else if (playlistTracks.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Esta playlist está vacía", color = Color.Gray) }
        } else {
            TrackList(
                title = "",
                tracks = playlistTracks,
                favorites = favorites,
                onTrackClick = { index -> viewModel.playTracks(playlistTracks, index) },
                onFavClick = { viewModel.toggleFavorite(it) },
                onAddToPlaylistClick = { /* Ya está en una playlist */ }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class) // <--- PERMISO AÑADIDO AQUÍ
@Composable
fun AddToPlaylistDialog(viewModel: PlayerViewModel, trackId: Long, onDismiss: () -> Unit) {
    val playlists = viewModel.playlists.collectAsState().value

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir a Playlist", color = Color.White) },
        text = {
            if (playlists.isEmpty()) {
                Text("No tienes playlists creadas.", color = Color.Gray)
            } else {
                LazyColumn {
                    items(playlists.size) { index ->
                        val playlist = playlists[index]
                        ListItem(
                            headlineContent = { Text(playlist.name, color = Color.White) },
                            leadingContent = { Icon(Icons.Default.QueueMusic, contentDescription = null, tint = Color.Gray) },
                            modifier = Modifier.clickable {
                                viewModel.addTrackToPlaylist(playlist.id, trackId)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar", color = Color(0xFFFF8A65)) } },
        containerColor = Color(0xFF1E1E1E)
    )
}

@Composable
fun TrackList(
    title: String,
    tracks: List<ScannedTrack>,
    favorites: List<Long>,
    onTrackClick: (Int) -> Unit,
    onFavClick: (Long) -> Unit,
    onAddToPlaylistClick: (Long) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Text(text = title, color = Color.White, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(16.dp))
        }
        items(tracks.size) { index ->
            val track = tracks[index]
            val isFav = favorites.contains(track.id)
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(track.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                supportingContent = { Text(track.artist, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = {
                    AsyncImage(
                        model = track.albumArtUri,
                        placeholder = painterResource(R.drawable.trakvibe_mark),
                        error = painterResource(R.drawable.trakvibe_mark),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                    )
                },
                trailingContent = {
                    Row {
                        IconButton(onClick = { onFavClick(track.id) }) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Fav",
                                tint = if (isFav) Color(0xFFFF4081) else Color.Gray
                            )
                        }
                        IconButton(onClick = { onAddToPlaylistClick(track.id) }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Opciones", tint = Color.Gray)
                        }
                    }
                },
                modifier = Modifier.clickable { onTrackClick(index) }
            )
        }
    }
}

@Composable
fun MiniPlayer(title: String, artist: String, artworkUri: String?, isPlaying: Boolean, onPlayPauseClick: () -> Unit, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = artworkUri,
                placeholder = painterResource(R.drawable.trakvibe_mark),
                error = painterResource(R.drawable.trakvibe_mark),
                contentDescription = "Abrir canción",
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).clickable { onClick() }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).clickable { onClick() }) {
                Text(text = title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = artist, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onPlayPauseClick) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
