package com.jejs.trakvibe.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Añadimos las nuevas entidades y subimos la versión a 2
@Database(entities = [FavoriteEntity::class, PlaylistEntity::class, PlaylistTrackCrossRef::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao // Nuevo

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "trakvibe_database"
                ).fallbackToDestructiveMigration().build() // Añadido fallback para no crashear al cambiar versión
                INSTANCE = instance
                instance
            }
        }
    }
}