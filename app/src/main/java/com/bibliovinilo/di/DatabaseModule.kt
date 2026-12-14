package com.bibliovinilo.di

import android.content.Context
import androidx.room.Room
import com.bibliovinilo.data.db.BiblioDatabase
import com.bibliovinilo.data.images.CoverStore
import okhttp3.OkHttpClient
import java.io.File
import com.bibliovinilo.data.db.CollectionDao
import com.bibliovinilo.data.db.ReleaseDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // Sin fallbackToDestructiveMigration: una migración que falte debe fallar, nunca borrar datos (P-02).
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BiblioDatabase =
        Room.databaseBuilder(context, BiblioDatabase::class.java, BiblioDatabase.NAME).build()

    /** Portadas guardadas (RNF-10) en el almacenamiento privado de la app. */
    @Provides
    @Singleton
    fun provideCoverStore(@ApplicationContext context: Context, client: OkHttpClient): CoverStore =
        CoverStore(File(context.filesDir, CoverStore.DIR_NAME), client)

    @Provides
    fun provideReleaseDao(db: BiblioDatabase): ReleaseDao = db.releaseDao()

    @Provides
    fun provideCollectionDao(db: BiblioDatabase): CollectionDao = db.collectionDao()
}
