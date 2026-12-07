package com.jejs.trakvibe

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.linc.amplituda.Amplituda
import com.linc.amplituda.Cache
import com.jejs.trakvibe.data.*
import com.jejs.trakvibe.playback.PlayerManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val playerManager = PlayerManager(application)
    private val db = AppDatabase.getDatabase(application)
    private val favDao = db.favoriteDao()
    private val playlistDao = db.playlistDao()
    private val scanner = MediaStoreScanner(application)
    private val libraryPreferences = application.getSharedPreferences("music_library", 0)

    var allTracks by mutableStateOf<List<ScannedTrack>>(emptyList()); private set
    var isLoadingLibrary by mutableStateOf(true)
    var selectedFolderUri by mutableStateOf(
        libraryPreferences.getString("folder_tree_uri", null)?.let(Uri::parse)
    ); private set
    var selectedFolderRelativePath by mutableStateOf(
        libraryPreferences.getString("folder_relative_path", "Music") ?: "Music"
    ); private set

    val favoriteIds = favDao.getFavoriteIds().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playlists = playlistDao.getAllPlaylists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var currentTitle by mutableStateOf<String?>(null); private set
    var currentArtist by mutableStateOf<String?>(null); private set
    var currentAlbum by mutableStateOf<String?>(null); private set
    var currentArtwork by mutableStateOf<String?>(null); private set
    var currentTrackPath by mutableStateOf<String?>(null); private set
    var isPlaying by mutableStateOf(false); private set
    var isShuffleOn by mutableStateOf(false); private set
    var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF); private set
    var currentTrackId by mutableStateOf<Long?>(null)
    var sleepTimerEndsAt by mutableStateOf<Long?>(null); private set
    private var sleepTimerJob: Job? = null
    private val waveformCache = mutableMapOf<String, List<Int>>()

    init {
        viewModelScope.launch {
            allTracks = scanner.scanAudio(selectedFolderRelativePath)
            isLoadingLibrary = false
        }

        viewModelScope.launch {
            playerManager.connect()
            playerManager.getController()?.addListener(object : Player.Listener {
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                    currentTitle = mediaMetadata.title?.toString()
                    currentArtist = mediaMetadata.artist?.toString()
                    currentAlbum = mediaMetadata.albumTitle?.toString()
                    currentArtwork = mediaMetadata.artworkUri?.toString()
                    currentTrackId = mediaMetadata.extras?.getLong("trackId")
                    currentTrackPath = mediaMetadata.extras?.getString("trackPath")
                }
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    isShuffleOn = playerManager.getController()?.shuffleModeEnabled ?: false
                    repeatMode = playerManager.getController()?.repeatMode ?: Player.REPEAT_MODE_OFF
                }
                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                    isShuffleOn = shuffleModeEnabled
                }
                override fun onRepeatModeChanged(repeatModeValue: Int) {
                    repeatMode = repeatModeValue
                }
            })
            playerManager.getController()?.let { controller ->
                isPlaying = controller.isPlaying
                isShuffleOn = controller.shuffleModeEnabled
                repeatMode = controller.repeatMode
            }
        }
    }

    fun setMusicFolder(uri: Uri) {
        selectedFolderUri = uri
        val relativePath = runCatching {
            DocumentsContract.getTreeDocumentId(uri)
                .substringAfter(':')
                .replace('\\', '/')
                .trim('/')
        }.getOrNull().orEmpty().ifBlank { "Music" }
        selectedFolderRelativePath = relativePath
        libraryPreferences.edit()
            .putString("folder_tree_uri", uri.toString())
            .putString("folder_relative_path", relativePath)
            .apply()
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        viewModelScope.launch {
            isLoadingLibrary = true
            allTracks = scanner.scanAudio(relativePath)
            isLoadingLibrary = false
        }
    }

    fun playTracks(tracks: List<ScannedTrack>, startIndex: Int) { playerManager.playTracks(tracks, startIndex) }
    fun togglePlayPause() { playerManager.getController()?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun nextTrack() { playerManager.getController()?.seekToNext() }
    fun previousTrack() { playerManager.getController()?.seekToPrevious() }
    fun seekTo(positionMs: Long) { playerManager.getController()?.seekTo(positionMs) }
    fun getCurrentPosition(): Long = playerManager.getController()?.currentPosition ?: 0L
    fun getDuration(): Long = playerManager.getController()?.duration ?: 0L

    suspend fun loadWaveform(filePath: String): List<Int> = withContext(Dispatchers.IO) {
        synchronized(waveformCache) { waveformCache[filePath] }?.let { return@withContext it }
        val amplitudes = runCatching {
            Amplituda(getApplication()).processAudio(
                filePath,
                Cache.withParams(Cache.REUSE, filePath.hashCode().toString())
            ).get().amplitudesAsList()
        }.getOrDefault(emptyList())
        synchronized(waveformCache) { waveformCache[filePath] = amplitudes }
        amplitudes
    }

    fun startSleepTimer(minutes: Int) {
        require(minutes > 0)
        sleepTimerJob?.cancel()
        sleepTimerEndsAt = System.currentTimeMillis() + minutes * 60_000L
        sleepTimerJob = viewModelScope.launch {
            delay(minutes * 60_000L)
            playerManager.getController()?.pause()
            sleepTimerEndsAt = null
            sleepTimerJob = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerEndsAt = null
    }

    fun toggleShuffle() {
        playerManager.getController()?.let {
            it.shuffleModeEnabled = !it.shuffleModeEnabled
            isShuffleOn = it.shuffleModeEnabled
        }
    }

    fun toggleRepeat() {
        playerManager.getController()?.let {
            val nextMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            it.repeatMode = nextMode
            repeatMode = nextMode
        }
    }

    fun toggleFavorite(trackId: Long) {
        viewModelScope.launch {
            if (favoriteIds.value.contains(trackId)) favDao.removeFavorite(trackId)
            else favDao.addFavorite(FavoriteEntity(trackId))
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch { playlistDao.insertPlaylist(PlaylistEntity(name = name)) }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch { playlistDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, trackId)) }
    }

    fun getTracksForPlaylist(playlistId: Long, onResult: (List<ScannedTrack>) -> Unit) {
        viewModelScope.launch {
            val trackIds = playlistDao.getTrackIdsForPlaylistOnce(playlistId)
            val playlistTracks = allTracks.filter { trackIds.contains(it.id) }
            onResult(playlistTracks)
        }
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        playerManager.release()
        super.onCleared()
    }
}
