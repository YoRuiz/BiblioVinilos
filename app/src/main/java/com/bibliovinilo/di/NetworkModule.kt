package com.bibliovinilo.di

import com.bibliovinilo.BuildConfig
import com.bibliovinilo.data.network.HttpClientFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /** Un único cliente para toda la app: así el limitador de peticiones es compartido. */
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = HttpClientFactory.create(
        userAgent = BuildConfig.USER_AGENT,
        discogsToken = BuildConfig.DISCOGS_TOKEN,
    )
}
