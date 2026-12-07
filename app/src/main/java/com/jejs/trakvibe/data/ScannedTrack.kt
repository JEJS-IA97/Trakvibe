package com.jejs.trakvibe.data

import android.net.Uri

data class ScannedTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val filePath: String,
    val contentUri: Uri,
    val albumArtUri: Uri?
)
