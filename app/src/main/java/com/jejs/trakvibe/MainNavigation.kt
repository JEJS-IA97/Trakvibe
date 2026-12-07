package com.jejs.trakvibe

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.jejs.trakvibe.data.ScannedTrack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LibrarySort(val label: String) {
    TITLE("Título · A–Z"),
    ARTIST("Artista · A–Z"),
    ALBUM("Álbum · A–Z"),
    DURATION("Duración")
}

@Composable
fun MainNavigation(viewModel: PlayerViewModel) {
    val navController = rememberNavController()
    var showNowPlaying by remember { mutableStateOf(false) }

    BackHandler(enabled = showNowPlaying) {
        showNowPlaying = false
    }

    if (showNowPlaying) {
        NowPlayingScreen(viewModel = viewModel, onClose = { showNowPlaying = false })
        return
    }

    Scaffold(
        containerColor = Color(0xFF121212),
        bottomBar = {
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
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") { HomeScreen(viewModel, navController) }
            composable("settings") { SettingsScreen(viewModel, navController) }
            composable("search") { SearchScreen(viewModel, navController) }
            composable("playlist/{playlistId}") { backStackEntry ->
                val playlistId = backStackEntry.arguments?.getString("playlistId")?.toLongOrNull()
                if (playlistId != null) {
                    PlaylistDetailScreen(viewModel, playlistId, navController)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: PlayerViewModel, navController: NavController) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Canciones", "Favoritos", "Playlists")

    Scaffold(
        containerColor = Color(0xFF121212),
        topBar = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = R.drawable.trakvibe_mark,
                            contentDescription = "TrakVibe",
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "TrakVibe",
                            color = Color.White,
                            fontFamily = FontFamily(Font(R.font.conthrax_semibold, FontWeight.SemiBold)),
                            fontSize = 18.sp
                        )
                    }
                    Row {
                        IconButton(onClick = { navController.navigate("search") }) {
                            Icon(Icons.Default.Search, contentDescription = "Buscar", tint = Color.White)
                        }
                        IconButton(onClick = { navController.navigate("settings") }) {
                            Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = Color.White)
                        }
                    }
                }
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF121212),
                    contentColor = Color(0xFF00E5FF),
                    divider = {}
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) },
                            selectedContentColor = Color(0xFF00E5FF),
                            unselectedContentColor = Color.Gray
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> SongsScreen(viewModel)
                1 -> FavoritesScreen(viewModel)
                2 -> PlaylistsScreen(viewModel, navController)
            }
        }
    }
}

@Composable
fun SongsScreen(viewModel: PlayerViewModel) {
    val favorites = viewModel.favoriteIds.collectAsState().value
    var trackToAddToPlaylist by remember { mutableStateOf<Long?>(null) }
    var selectedTrackForOptions by remember { mutableStateOf<ScannedTrack?>(null) }
    var sortBy by remember { mutableStateOf(LibrarySort.TITLE) }
    var sortDescending by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val sortedTracks = remember(viewModel.allTracks, sortBy, sortDescending) {
        val sorted = when (sortBy) {
            LibrarySort.TITLE -> viewModel.allTracks.sortedBy { it.title.lowercase() }
            LibrarySort.ARTIST -> viewModel.allTracks.sortedWith(compareBy<ScannedTrack> { it.artist.lowercase() }.thenBy { it.title.lowercase() })
            LibrarySort.ALBUM -> viewModel.allTracks.sortedWith(compareBy<ScannedTrack> { it.album.lowercase() }.thenBy { it.title.lowercase() })
            LibrarySort.DURATION -> viewModel.allTracks.sortedBy { it.durationMs }
        }
        if (sortDescending) sorted.asReversed() else sorted
    }

    if (trackToAddToPlaylist != null) {
        AddToPlaylistDialog(viewModel, trackToAddToPlaylist!!, onDismiss = { trackToAddToPlaylist = null })
    }

    if (selectedTrackForOptions != null) {
        TrackOptionsBottomSheet(
            track = selectedTrackForOptions!!,
            viewModel = viewModel,
            onAddToPlaylistClick = { trackId -> trackToAddToPlaylist = trackId },
            onDismiss = { selectedTrackForOptions = null }
        )
    }

    if (viewModel.isLoadingLibrary) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFF00E5FF)) }
    } else {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${sortedTracks.size} canciones", color = Color.Gray, style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { sortDescending = !sortDescending }) {
                        Icon(Icons.Default.SwapVert, contentDescription = "Orden", tint = Color(0xFF00FF88))
                    }
                    Box {
                        TextButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.Default.Sort, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(sortBy.label)
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            LibrarySort.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = { sortBy = option; showSortMenu = false }
                                )
                            }
                        }
                    }
                }
            }

            if (sortedTracks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No hay canciones. Ve a Ajustes para elegir una carpeta.", color = Color.Gray)
                }
            } else {
                TrackList(
                    title = "",
                    tracks = sortedTracks,
                    favorites = favorites,
                    onTrackClick = { index -> viewModel.playTracks(sortedTracks, index) },
                    onFavClick = { viewModel.toggleFavorite(it) },
                    onAddToPlaylistClick = { trackId -> trackToAddToPlaylist = trackId },
                    onTrackLongClick = { track -> selectedTrackForOptions = track }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: PlayerViewModel, navController: NavController) {
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) viewModel.setMusicFolder(uri) }

    var showSleepTimerDialog by remember { mutableStateOf(false) }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            onTimerSet = { minutes ->
                viewModel.startSleepTimer(minutes)
                showSleepTimerDialog = false
            },
            onCancel = {
                viewModel.cancelSleepTimer()
                showSleepTimerDialog = false
            },
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    Scaffold(
        containerColor = Color(0xFF121212),
        topBar = {
            TopAppBar(
                title = { Text("Ajustes", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF121212))
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Carpeta de música", color = Color.White) },
                supportingContent = {
                    Text(viewModel.selectedFolderRelativePath.substringAfterLast('/').ifBlank { "Música (Predeterminada)" }, color = Color.Gray)
                },
                leadingContent = { Icon(Icons.Default.Folder, contentDescription = null, tint = Color(0xFF00E5FF)) },
                modifier = Modifier.clickable { folderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color.DarkGray)

            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Temporizador para dormir", color = Color.White) },
                supportingContent = {
                    val text = if (viewModel.sleepTimerEndsAt != null) {
                        val timeLeft = viewModel.sleepTimerEndsAt!! - System.currentTimeMillis()
                        val minutes = (timeLeft / 60000).coerceAtLeast(0)
                        "Apagando en $minutes min"
                    } else "Desactivado"
                    Text(text, color = Color.Gray)
                },
                leadingContent = { Icon(Icons.Default.Timer, contentDescription = null, tint = if (viewModel.sleepTimerEndsAt != null) Color(0xFF00FF88) else Color.Gray) },
                modifier = Modifier.clickable { showSleepTimerDialog = true }
            )
            HorizontalDivider(color = Color.DarkGray)

            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Tema de la app", color = Color.White) },
                supportingContent = { Text("Oscuro (Predeterminado)", color = Color.Gray) },
                leadingContent = { Icon(Icons.Default.Palette, contentDescription = null, tint = Color.Gray) }
            )
        }
    }
}

@Composable
fun SleepTimerDialog(onTimerSet: (Int) -> Unit, onCancel: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Temporizador", color = Color.White) },
        text = {
            Column {
                listOf(15, 30, 45, 60).forEach { minutes ->
                    ListItem(
                        headlineContent = { Text("$minutes minutos", color = Color.White) },
                        modifier = Modifier.clickable { onTimerSet(minutes) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) { Text("Cancelar temporizador", color = Color.Red) }
        },
        containerColor = Color(0xFF1E1E1E)
    )
}

@Composable
fun SpeedDialog(currentSpeed: Float, onSpeedSelected: (Float) -> Unit, onDismiss: () -> Unit) {
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Velocidad de reproducción", color = Color.White) },
        text = {
            Column {
                speeds.forEach { speed ->
                    ListItem(
                        headlineContent = { Text("${speed}x", color = if (speed == currentSpeed) Color(0xFF00E5FF) else Color.White) },
                        modifier = Modifier.clickable { onSpeedSelected(speed) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar", color = Color.Gray) }
        },
        containerColor = Color(0xFF1E1E1E)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(viewModel: PlayerViewModel, navController: NavController) {
    var searchText by remember { mutableStateOf("") }
    var selectedTrackForOptions by remember { mutableStateOf<ScannedTrack?>(null) }
    var trackToAddToPlaylist by remember { mutableStateOf<Long?>(null) }
    val favorites = viewModel.favoriteIds.collectAsState().value

    val searchResults = remember(searchText, viewModel.allTracks) {
        if (searchText.isBlank()) emptyList()
        else viewModel.allTracks.filter {
            it.title.contains(searchText, ignoreCase = true) ||
                    it.artist.contains(searchText, ignoreCase = true) ||
                    it.album.contains(searchText, ignoreCase = true)
        }
    }

    if (selectedTrackForOptions != null) {
        TrackOptionsBottomSheet(
            track = selectedTrackForOptions!!,
            viewModel = viewModel,
            onAddToPlaylistClick = { trackId -> trackToAddToPlaylist = trackId },
            onDismiss = { selectedTrackForOptions = null }
        )
    }
    if (trackToAddToPlaylist != null) {
        AddToPlaylistDialog(viewModel, trackToAddToPlaylist!!, onDismiss = { trackToAddToPlaylist = null })
    }

    Scaffold(
        containerColor = Color(0xFF121212),
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp, start = 4.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Atrás", tint = Color.White)
                }
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    placeholder = { Text("Buscar canciones, artistas...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchText.isNotEmpty()) {
                            IconButton(onClick = { searchText = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Borrar")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color(0xFF424247)
                    )
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            if (searchText.isNotBlank() && searchResults.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No se encontraron resultados", color = Color.Gray)
                }
            } else if (searchResults.isNotEmpty()) {
                TrackList(
                    title = "Resultados",
                    tracks = searchResults,
                    favorites = favorites,
                    onTrackClick = { index -> viewModel.playTracks(searchResults, index) },
                    onFavClick = { viewModel.toggleFavorite(it) },
                    onAddToPlaylistClick = { trackId -> trackToAddToPlaylist = trackId },
                    onTrackLongClick = { track -> selectedTrackForOptions = track }
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Escribe algo para buscar...", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(viewModel: PlayerViewModel) {
    val favorites = viewModel.favoriteIds.collectAsState().value
    val favTracks = viewModel.allTracks.filter { favorites.contains(it.id) }
    var trackToAddToPlaylist by remember { mutableStateOf<Long?>(null) }
    var selectedTrackForOptions by remember { mutableStateOf<ScannedTrack?>(null) }

    if (trackToAddToPlaylist != null) {
        AddToPlaylistDialog(viewModel, trackToAddToPlaylist!!, onDismiss = { trackToAddToPlaylist = null })
    }
    if (selectedTrackForOptions != null) {
        TrackOptionsBottomSheet(
            track = selectedTrackForOptions!!,
            viewModel = viewModel,
            onAddToPlaylistClick = { trackId -> trackToAddToPlaylist = trackId },
            onDismiss = { selectedTrackForOptions = null }
        )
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
            onAddToPlaylistClick = { trackId -> trackToAddToPlaylist = trackId },
            onTrackLongClick = { track -> selectedTrackForOptions = track }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
                }) { Text("Crear", color = Color(0xFF00E5FF)) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar", color = Color.Gray) } },
            containerColor = Color(0xFF1E1E1E)
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Tus Playlists", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { showCreateDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))) {
                Icon(Icons.Default.Add, contentDescription = "Crear", tint = Color.Black)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(viewModel: PlayerViewModel, playlistId: Long, navController: NavController) {
    var playlistTracks by remember { mutableStateOf<List<ScannedTrack>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTrackForOptions by remember { mutableStateOf<ScannedTrack?>(null) }
    val favorites = viewModel.favoriteIds.collectAsState().value

    LaunchedEffect(playlistId) {
        viewModel.getTracksForPlaylist(playlistId) { tracks ->
            playlistTracks = tracks
            isLoading = false
        }
    }

    if (selectedTrackForOptions != null) {
        TrackOptionsBottomSheet(
            track = selectedTrackForOptions!!,
            viewModel = viewModel,
            onAddToPlaylistClick = { /* Ya está en playlist */ },
            onDismiss = { selectedTrackForOptions = null }
        )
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
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFF00E5FF)) }
        } else if (playlistTracks.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Esta playlist está vacía", color = Color.Gray) }
        } else {
            TrackList(
                title = "",
                tracks = playlistTracks,
                favorites = favorites,
                onTrackClick = { index -> viewModel.playTracks(playlistTracks, index) },
                onFavClick = { viewModel.toggleFavorite(it) },
                onAddToPlaylistClick = { /* Ya está en playlist */ },
                onTrackLongClick = { track -> selectedTrackForOptions = track }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar", color = Color(0xFF00E5FF)) } },
        containerColor = Color(0xFF1E1E1E)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackList(
    title: String,
    tracks: List<ScannedTrack>,
    favorites: List<Long>,
    onTrackClick: (Int) -> Unit,
    onFavClick: (Long) -> Unit,
    onAddToPlaylistClick: (Long) -> Unit,
    onTrackLongClick: (ScannedTrack) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (title.isNotEmpty()) {
            item {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(16.dp)
                )
            }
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
                modifier = Modifier.combinedClickable(
                    onClick = { onTrackClick(index) },
                    onLongClick = { onTrackLongClick(track) }
                )
            )
        }
    }
}

@Composable
fun MiniPlayer(title: String, artist: String, artworkUri: String?, isPlaying: Boolean, onPlayPauseClick: () -> Unit, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
    ) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: ScannedTrack,
    viewModel: PlayerViewModel,
    onAddToPlaylistClick: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sheetState = rememberModalBottomSheetState()

    // Estados internos para los diálogos
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    if (showSpeedDialog) {
        SpeedDialog(
            currentSpeed = viewModel.playbackSpeed,
            onSpeedSelected = {
                viewModel.setPlaybackSpeed(it)
                showSpeedDialog = false
            },
            onDismiss = { showSpeedDialog = false }
        )
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            onTimerSet = {
                viewModel.startSleepTimer(it)
                showSleepTimerDialog = false
            },
            onCancel = {
                viewModel.cancelSleepTimer()
                showSleepTimerDialog = false
            },
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1E1E1E)
    ) {
        Column(modifier = Modifier.padding(16.dp).padding(bottom = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 16.dp)) {
                AsyncImage(
                    model = track.albumArtUri,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(track.title, color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = Color.Gray, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = Color.DarkGray, modifier = Modifier.padding(bottom = 8.dp))

            SheetOption(icon = Icons.Default.PlaylistAdd, text = "Agregar a la lista de reproducción") {
                onAddToPlaylistClick(track.id)
                onDismiss()
            }
            SheetOption(icon = Icons.Default.Share, text = "Compartir") {
                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "audio/*"
                    putExtra(android.content.Intent.EXTRA_STREAM, track.contentUri)
                }
                context.startActivity(android.content.Intent.createChooser(shareIntent, "Compartir canción"))
            }
            SheetOption(icon = Icons.Default.Speed, text = "Velocidad de reproducción") {
                showSpeedDialog = true
            }
            SheetOption(icon = Icons.Default.Notifications, text = "Establecer como tono de llamada") {
                try {
                    android.media.RingtoneManager.setActualDefaultRingtoneUri(
                        context,
                        android.media.RingtoneManager.TYPE_RINGTONE,
                        track.contentUri
                    )
                    android.widget.Toast.makeText(context, "Tono establecido", android.widget.Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "Error al establecer el tono", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            SheetOption(icon = Icons.Default.Timer, text = "Temporizador para dormir") {
                showSleepTimerDialog = true
            }

            HorizontalDivider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 8.dp))

            SheetOption(icon = Icons.Default.VisibilityOff, text = "Ocultar") { /* Próximamente */ }
            SheetOption(icon = Icons.Default.Delete, text = "Borrar", tint = Color.Red) { /* Próximamente */ }
        }
    }
}

@Composable
fun SheetOption(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color = Color.LightGray, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text, color = Color.White, style = MaterialTheme.typography.bodyLarge)
    }
}