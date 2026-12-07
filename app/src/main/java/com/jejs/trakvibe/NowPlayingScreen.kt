package com.jejs.trakvibe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    viewModel: PlayerViewModel,
    onClose: () -> Unit
) {
    val accentCyan = Color(0xFF00E5FF)
    val accentGreen = Color(0xFF00FF88)
    val bgColor = Color(0xFF0F0F0F)

    var showEqSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val currentTrackId = viewModel.currentTrackId
    val isFavorite = viewModel.favoriteIds.collectAsState().value.contains(currentTrackId)

    var waveformData by remember { mutableStateOf<List<Int>>(emptyList()) }
    LaunchedEffect(viewModel.currentTrackPath) {
        viewModel.currentTrackPath?.let { path ->
            waveformData = viewModel.loadWaveform(path)
        }
    }

    var sliderPosition by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val duration = viewModel.getDuration().coerceAtLeast(1L)

    LaunchedEffect(viewModel.isPlaying) {
        while (viewModel.isPlaying) {
            if (!isDragging) {
                sliderPosition = viewModel.getCurrentPosition().toFloat() / duration
            }
            delay(250)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1A1A), bgColor)))
            .safeDrawingPadding() // Evita que los botones se oculten tras los controles del teléfono
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
            // SIN Arrangement.SpaceBetween para evitar huecos gigantes
        ) {
            // --- BARRA SUPERIOR ---
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.KeyboardArrowDown, "Cerrar", tint = Color.White, modifier = Modifier.size(36.dp))
                }
                Text("REPRODUCIENDO", color = accentCyan, style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp)
                Row {
                    IconButton(onClick = { showQueueSheet = true }) {
                        Icon(Icons.Default.QueueMusic, "Cola", tint = Color.White)
                    }
                    IconButton(onClick = { showEqSheet = true }) {
                        Icon(Icons.Default.GraphicEq, "Ecualizador", tint = Color.White)
                    }
                }
            }

            // --- CARÁTULA ADAPTATIVA ---
            // weight(1f) hace que ocupe todo el espacio vertical sobrante, sin empujar los botones abajo.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = viewModel.currentArtwork,
                    contentDescription = "Carátula",
                    placeholder = painterResource(R.drawable.trakvibe_mark),
                    error = painterResource(R.drawable.trakvibe_mark),
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(1f) // Se mantiene cuadrada y grande
                        .clip(RoundedCornerShape(24.dp))
                        .shadow(16.dp, RoundedCornerShape(24.dp))
                )
            }

            // --- TEXTOS (Título, Artista y Like) ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp), // Reducido el espacio de abajo
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = viewModel.currentTitle ?: "Desconocido",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = viewModel.currentArtist ?: "Artista",
                        color = Color.Gray,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (currentTrackId != null) {
                    IconButton(onClick = { viewModel.toggleFavorite(currentTrackId) }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorito",
                            tint = if (isFavorite) Color(0xFFFF4081) else Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // --- WAVES (Justo debajo de los textos) ---
            WaveformProgressBar(
                progress = sliderPosition,
                waveformData = waveformData,
                activeColor = accentGreen,
                inactiveColor = Color.DarkGray,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp) // Altura compacta
            ) { newProgress ->
                isDragging = false
                viewModel.seekTo((newProgress * duration).toLong())
                sliderPosition = newProgress
            }

            // Tiempos
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime((sliderPosition * duration).toLong()), color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                Text(formatTime(duration), color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            }

            // --- CONTROLES (Abajo pero a salvo) ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 16.dp), // Espacio justo para que respiren
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.toggleShuffle() }) {
                    Icon(Icons.Default.Shuffle, "Aleatorio", tint = if (viewModel.isShuffleOn) accentGreen else Color.Gray)
                }
                IconButton(onClick = { viewModel.previousTrack() }) {
                    Icon(Icons.Default.SkipPrevious, "Anterior", tint = Color.White, modifier = Modifier.size(48.dp))
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.linearGradient(listOf(accentCyan, accentGreen)))
                        .clickable { viewModel.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (viewModel.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pausa",
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp)
                    )
                }

                IconButton(onClick = { viewModel.nextTrack() }) {
                    Icon(Icons.Default.SkipNext, "Siguiente", tint = Color.White, modifier = Modifier.size(48.dp))
                }
                IconButton(onClick = { viewModel.toggleRepeat() }) {
                    Icon(Icons.Default.Repeat, "Repetir", tint = if (viewModel.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF) accentGreen else Color.Gray)
                }
            }
        }
    }

    // --- MODAL DEL ECUALIZADOR ---
    if (showEqSheet) {
        ModalBottomSheet(onDismissRequest = { showEqSheet = false }, containerColor = Color(0xFF121212)) {
            Column(modifier = Modifier.padding(24.dp).padding(bottom = 32.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Ecualizador", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Switch(
                        checked = viewModel.eqEnabled,
                        onCheckedChange = { viewModel.toggleEqualizer() },
                        colors = SwitchDefaults.colors(checkedThumbColor = accentCyan)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                if (viewModel.eqEnabled) {
                    viewModel.eqBandLevels.forEachIndexed { index, level ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Banda ${index + 1}", color = Color.Gray, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(60.dp))
                            Slider(
                                value = level.toFloat(),
                                onValueChange = { viewModel.setBandLevel(index, it.toInt().toShort()) },
                                valueRange = -1500f..1500f,
                                colors = SliderDefaults.colors(thumbColor = accentCyan, activeTrackColor = accentGreen)
                            )
                        }
                    }
                } else {
                    Text("Activa el ecualizador para ajustar el sonido.", color = Color.Gray)
                }
            }
        }
    }

    // --- MODAL DE LA COLA DE REPRODUCCIÓN ---
    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }, containerColor = Color(0xFF121212)) {
            Column(modifier = Modifier.padding(16.dp).padding(bottom = 32.dp)) {
                Text("A continuación", color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 16.dp))
                LazyColumn(modifier = Modifier.fillMaxHeight(0.8f)) {
                    itemsIndexed(viewModel.queue) { index, item ->
                        val isCurrent = index == viewModel.currentQueueIndex
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = if (isCurrent) Color(0xFF282828) else Color.Transparent),
                            headlineContent = { Text(item.mediaMetadata.title?.toString() ?: "Desconocido", color = if (isCurrent) accentCyan else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = { Text(item.mediaMetadata.artist?.toString() ?: "", color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingContent = { AsyncImage(model = item.mediaMetadata.artworkUri, contentDescription = null, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(6.dp))) },
                            modifier = Modifier.clickable {
                                viewModel.playQueueIndex(index)
                                showQueueSheet = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WaveformProgressBar(
    progress: Float,
    waveformData: List<Int>,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    onSeek: (Float) -> Unit
) {
    val displayData = remember(waveformData) {
        if (waveformData.isEmpty()) {
            List(50) { 50 + (0..20).random() }
        } else {
            val step = (waveformData.size / 80).coerceAtLeast(1)
            waveformData.filterIndexed { index, _ -> index % step == 0 }
        }
    }

    val barWidth = 3.dp

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val newProgress = (offset.x / size.width).coerceIn(0f, 1f)
                    onSeek(newProgress)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {},
                    onDragEnd = {},
                    onHorizontalDrag = { change, _ ->
                        val newProgress = (change.position.x / size.width).coerceIn(0f, 1f)
                        onSeek(newProgress)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barWidthPx = barWidth.toPx()
            val spacing = size.width / displayData.size
            val centerY = size.height / 2

            val maxAmp = (displayData.maxOrNull() ?: 1).toFloat().coerceAtLeast(1f)

            displayData.forEachIndexed { index, amplitude ->
                val barX = index * spacing + (spacing / 2)
                val normalizedAmp = (amplitude.toFloat() / maxAmp)
                val barHeight = (normalizedAmp * size.height).coerceAtLeast(4.dp.toPx())

                val isActive = (barX / size.width) <= progress
                val color = if (isActive) activeColor else inactiveColor

                drawLine(
                    color = color,
                    start = Offset(barX, centerY - barHeight / 2),
                    end = Offset(barX, centerY + barHeight / 2),
                    strokeWidth = barWidthPx,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}