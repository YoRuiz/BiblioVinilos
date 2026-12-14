package com.bibliovinilo.di

import com.bibliovinilo.data.catalog.FallbackCatalogProvider
import com.bibliovinilo.data.catalog.discogs.DiscogsApi
import com.bibliovinilo.data.catalog.musicbrainz.CoverArtArchiveApi
import com.bibliovinilo.data.catalog.musicbrainz.MusicBrainzApi
import com.bibliovinilo.domain.catalog.CatalogProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CatalogModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideDiscogsApi(client: OkHttpClient, json: Json): DiscogsApi =
        retrofit(DiscogsApi.BASE_URL, client, json).create(DiscogsApi::class.java)

    @Provides
    @Singleton
    fun provideMusicBrainzApi(client: OkHttpClient, json: Json): MusicBrainzApi =
        retrofit(MusicBrainzApi.BASE_URL, client, json).create(MusicBrainzApi::class.java)

    @Provides
    @Singleton
    fun provideCoverArtArchiveApi(client: OkHttpClient, json: Json): CoverArtArchiveApi =
        retrofit(CoverArtArchiveApi.BASE_URL, client, json).create(CoverArtArchiveApi::class.java)

    private fun retrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogBindings {
    /** Discogs con MusicBrainz de respaldo (RF-02). */
    @Binds
    abstract fun bindCatalogProvider(impl: FallbackCatalogProvider): CatalogProvider
}
