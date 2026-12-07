package com.jejs.trakvibe.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreScanner(private val context: Context) {

    suspend fun scanAudio(folderRelativePath: String? = "Music"): List<ScannedTrack> = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        else
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA // Necesario para filtrar por carpeta
        )

        val selection = StringBuilder("${MediaStore.Audio.Media.IS_MUSIC} != 0")
        val selectionArgs = mutableListOf<String>()
        val relativePath = folderRelativePath
            ?.replace('\\', '/')
            ?.trim('/')
            ?.takeIf(String::isNotBlank)

        if (relativePath != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val column = MediaStore.Audio.Media.RELATIVE_PATH
            selection.append(" AND ($column = ? OR $column LIKE ? ESCAPE '\\')")
            selectionArgs += "$relativePath/"
            selectionArgs += "${escapeLike(relativePath)}/%"
        } else if (relativePath != null) {
            val folder = java.io.File(Environment.getExternalStorageDirectory(), relativePath).absolutePath
            selection.append(" AND ${MediaStore.Audio.Media.DATA} LIKE ? ESCAPE '\\'")
            selectionArgs += "${escapeLike(folder)}/%"
        }

        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val result = mutableListOf<ScannedTrack>()

        context.contentResolver.query(collection, projection, selection.toString(), selectionArgs.toTypedArray(), sortOrder)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val albumId = c.getLong(albumIdCol)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"), albumId
                )

                result += ScannedTrack(
                    id = id,
                    title = c.getString(titleCol) ?: "Desconocido",
                    artist = c.getString(artistCol) ?: "Desconocido",
                    album = c.getString(albumCol) ?: "Desconocido",
                    albumId = albumId,
                    durationMs = c.getLong(durCol),
                    filePath = c.getString(dataCol).orEmpty(),
                    contentUri = contentUri,
                    albumArtUri = albumArtUri
                )
            }
        }
        result
    }

    private fun escapeLike(value: String): String = value
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
}
