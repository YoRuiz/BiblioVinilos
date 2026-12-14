package com.bibliovinilo.di

import com.bibliovinilo.data.catalog.discogs.DiscogsApi
import com.bibliovinilo.data.catalog.discogs.DiscogsCatalogProvider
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
    fun provideDiscogsApi(client: OkHttpClient, json: Json): DiscogsApi = Retrofit.Builder()
        .baseUrl(DiscogsApi.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(DiscogsApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogBindings {
    /** Por ahora solo Discogs; T-22 añade MusicBrainz como respaldo. */
    @Binds
    abstract fun bindCatalogProvider(impl: DiscogsCatalogProvider): CatalogProvider
}
