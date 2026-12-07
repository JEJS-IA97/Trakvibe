package com.jejs.trakvibe

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import androidx.media3.common.Player
import com.linc.audiowaveform.AudioWaveform
import com.linc.audiowaveform.model.AmplitudeType
import com.linc.audiowaveform.model.WaveformAlignment

private val PlayerAccent = Color(0xFFFFB86C)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(viewModel: PlayerViewModel, onClose: () -> Unit) {
    var sliderPosition by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showPlayerMenu by remember { mutableStateOf(false) }
    var showVinyl by remember { mutableStateOf(false) }
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var waveform by remember(viewModel.currentTrackPath) { mutableStateOf<List<Int>>(emptyList()) }

    val duration = viewModel.getDuration().coerceAtLeast(1L)
    val currentTrackId = viewModel.currentTrackId
    val favorites by viewModel.favoriteIds.collectAsState()
    val isFavorite = currentTrackId != null && favorites.contains(currentTrackId)
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(viewModel.currentTrackPath) {
        waveform = viewModel.currentTrackPath?.takeIf(String::isNotBlank)?.let { viewModel.loadWaveform(it) } ?: emptyList()
    }

    LaunchedEffect(viewModel.sleepTimerEndsAt) {
        while (viewModel.sleepTimerEndsAt != null) {
            clockNow = System.currentTimeMillis()
            delay(1_000)
        }
    }

    LaunchedEffect(currentTrackId, duration) {
        sliderPosition = (viewModel.getCurrentPosition().toFloat() / duration).coerceIn(0f, 1f)
    }

    LaunchedEffect(viewModel.isPlaying, currentTrackId, duration) {
        while (viewModel.isPlaying) {
            if (!isDragging) {
                sliderPosition = (viewModel.getCurrentPosition().toFloat() / duration).coerceIn(0f, 1f)
            }
            delay(400)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF222126), Color(0xFF111115), Color(0xFF0C0C10)))
        )
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val compactHeight = maxHeight < 720.dp
            val artworkSize = minOf(
                maxWidth * 0.82f,
                maxHeight * if (compactHeight) 0.32f else 0.40f,
                360.dp
            ).coerceAtLeast(120.dp)
            Column(
                modifier = (if (compactHeight) {
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxSize()
                }).padding(horizontal = 22.dp, vertical = if (compactHeight) 4.dp else 8.dp),
                verticalArrangement = if (compactHeight) Arrangement.spacedBy(12.dp) else Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(if (compactHeight) 48.dp else 54.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimizar reproductor", tint = colors.onSurface)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("REPRODUCIENDO", color = colors.onSurface, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text("Desde tu biblioteca", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                    Box {
                        IconButton(onClick = { showPlayerMenu = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones", tint = colors.onSurface)
                        }
                        DropdownMenu(expanded = showPlayerMenu, onDismissRequest = { showPlayerMenu = false }) {
                            val remaining = viewModel.sleepTimerEndsAt?.let { ((it - clockNow).coerceAtLeast(0L) / 1_000L) }
                            DropdownMenuItem(
                                text = { Text(remaining?.let { "Temporizador · ${formatTime(it * 1_000L)}" } ?: "Temporizador de apagado") },
                                leadingIcon = { Icon(Icons.Default.Bedtime, contentDescription = null) },
                                onClick = {
                                    showPlayerMenu = false
                                    showSleepTimer = true
                                }
                            )
                        }
                    }
                }

                FlippingArtwork(
                    artworkUri = viewModel.currentArtwork,
                    title = viewModel.currentTitle ?: "la canción",
                    size = artworkSize,
                    showVinyl = showVinyl,
                    isPlaying = viewModel.isPlaying,
                    onClick = { showVinyl = !showVinyl }
                )

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.size(48.dp))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            viewModel.currentTitle ?: "Sin canción",
                            color = colors.onSurface,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            listOfNotNull(viewModel.currentArtist, viewModel.currentAlbum)
                                .filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Artista desconocido" },
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { currentTrackId?.let(viewModel::toggleFavorite) },
                        enabled = currentTrackId != null,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                            tint = if (isFavorite) PlayerAccent else colors.onSurfaceVariant
                        )
                    }
                }

                AudioWaveProgress(
                    value = sliderPosition,
                    amplitudes = waveform,
                    onValueChange = { isDragging = true; sliderPosition = it },
                    onValueChangeFinished = {
                        isDragging = false
                        viewModel.seekTo((sliderPosition * duration).toLong())
                    }
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime((sliderPosition * duration).toLong()), color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    Text(formatTime(duration), color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.toggleShuffle() }) {
                        Icon(
                            Icons.Default.Shuffle,
                            contentDescription = if (viewModel.isShuffleOn) "Aleatorio activado" else "Aleatorio desactivado",
                            tint = if (viewModel.isShuffleOn) PlayerAccent else colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.previousTrack() }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", tint = colors.onSurface, modifier = Modifier.size(34.dp))
                    }
                    FilledIconButton(
                        onClick = { viewModel.togglePlayPause() },
                        modifier = Modifier.size(68.dp),
                        shape = RoundedCornerShape(50),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = PlayerAccent, contentColor = Color(0xFF21170D))
                    ) {
                        Icon(if (viewModel.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (viewModel.isPlaying) "Pausar" else "Reproducir", modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = { viewModel.nextTrack() }) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Siguiente", tint = colors.onSurface, modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = { viewModel.toggleRepeat() }) {
                        val repeatOne = viewModel.repeatMode == Player.REPEAT_MODE_ONE
                        val repeatOn = viewModel.repeatMode != Player.REPEAT_MODE_OFF
                        Icon(
                            imageVector = if (repeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = when (viewModel.repeatMode) {
                                Player.REPEAT_MODE_ONE -> "Repetir canción activado"
                                Player.REPEAT_MODE_ALL -> "Repetir cola activado"
                                else -> "Repetir desactivado"
                            },
                            tint = if (repeatOn) PlayerAccent else colors.onSurfaceVariant
                        )
                    }
                }

            }
        }
    }

    if (showSleepTimer) {
        AlertDialog(
            onDismissRequest = { showSleepTimer = false },
            title = { Text("Temporizador de apagado") },
            text = {
                Column {
                    Text("Pausar la música después de:", color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        TextButton(
                            onClick = {
                                viewModel.startSleepTimer(minutes)
                                showSleepTimer = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("$minutes minutos", modifier = Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = {
                if (viewModel.sleepTimerEndsAt != null) {
                    TextButton(onClick = {
                        viewModel.cancelSleepTimer()
                        showSleepTimer = false
                    }) { Text("Cancelar temporizador") }
                } else {
                    TextButton(onClick = { showSleepTimer = false }) { Text("Cerrar") }
                }
            },
            containerColor = colors.surfaceContainerHigh
        )
    }
}

@Composable
private fun FlippingArtwork(
    artworkUri: String?,
    title: String,
    size: androidx.compose.ui.unit.Dp,
    showVinyl: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (showVinyl) 180f else 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "coverFlip"
    )
    val transition = rememberInfiniteTransition(label = "vinylSpin")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7_000, easing = LinearEasing), RepeatMode.Restart),
        label = "vinylRotation"
    )
    val vinylRotation = if (showVinyl && isPlaying) spin else 0f

    Box(Modifier.size(size).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                rotationY = rotation
                cameraDistance = 12 * density
            }.clip(RoundedCornerShape(24.dp)).background(Color(0xFF202024)),
            contentAlignment = Alignment.Center
        ) {
            if (rotation <= 90f) {
                AsyncImage(
                    model = artworkUri,
                    placeholder = painterResource(R.drawable.trakvibe_mark),
                    error = painterResource(R.drawable.trakvibe_mark),
                    contentDescription = "Carátula de $title. Toca para voltear y ver el disco",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                VinylRecord(Modifier.fillMaxSize(0.90f).graphicsLayer { rotationZ = vinylRotation }, PlayerAccent)
            }
        }
    }
}

@Composable
private fun VinylRecord(modifier: Modifier = Modifier, accent: Color) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.Album,
            contentDescription = "Disco de vinilo",
            tint = Color(0xFF36373C),
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize(0.28f)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.fillMaxSize(0.13f).clip(CircleShape).background(Color(0xFF19191C)))
        }
    }
}

@Composable
private fun AudioWaveProgress(
    value: Float,
    amplitudes: List<Int>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
        if (amplitudes.isNotEmpty()) {
            AudioWaveform(
                amplitudes = amplitudes,
                progress = value,
                modifier = Modifier.fillMaxSize(),
                waveformBrush = SolidColor(PlayerAccent.copy(alpha = 0.34f)),
                progressBrush = SolidColor(PlayerAccent.copy(alpha = 0.78f)),
                waveformAlignment = WaveformAlignment.Center,
                amplitudeType = AmplitudeType.Max,
                spikeWidth = 2.dp,
                spikePadding = 2.dp,
                spikeRadius = 1.dp,
                onProgressChange = onValueChange,
                onProgressChangeFinished = onValueChangeFinished
            )
            Canvas(Modifier.fillMaxSize()) {
                val x = size.width * value.coerceIn(0f, 1f)
                drawLine(
                    color = PlayerAccent,
                    start = Offset(x, size.height * 0.08f),
                    end = Offset(x, size.height * 0.92f),
                    strokeWidth = with(density) { 2.dp.toPx() }
                )
            }
        } else {
            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(thumbColor = PlayerAccent, activeTrackColor = PlayerAccent, inactiveTrackColor = colors.onSurfaceVariant.copy(alpha = 0.35f))
            )
        }
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
