package com.bibliovinilo.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Base de datos local (P-01). Esquema exportado en `app/schemas` para testear
 * cada migración y no perder datos en las actualizaciones (RNF-11).
 */
@Database(
    entities = [ReleaseEntity::class, CollectionItemEntity::class],
    version = 2,
    exportSchema = true,
    // 1 → 2: columnas del enlace de Spotify en `release` (RF-11), nulas en las filas que ya había.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Converters::class)
abstract class BiblioDatabase : RoomDatabase() {
    abstract fun releaseDao(): ReleaseDao
    abstract fun collectionDao(): CollectionDao

    companion object {
        const val NAME = "bibliovinilo.db"
    }
}
