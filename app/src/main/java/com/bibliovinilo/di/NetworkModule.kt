package com.bibliovinilo.di

import android.content.Context
import com.bibliovinilo.BuildConfig
import com.bibliovinilo.data.auth.EncryptedTokenStore
import com.bibliovinilo.data.auth.KeystoreTokenCipher
import com.bibliovinilo.domain.DiscogsTokenStore
import dagger.hilt.android.qualifiers.ApplicationContext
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
    fun provideOkHttpClient(tokens: DiscogsTokenStore): OkHttpClient = HttpClientFactory.create(
        userAgent = BuildConfig.USER_AGENT,
        discogsToken = tokens::current,
        onTokenRejected = tokens::markRejected,
    )

    /** T-15: el token de cada persona, cifrado en el dispositivo (ADR-006). */
    @Provides
    @Singleton
    fun provideTokenStore(@ApplicationContext context: Context): DiscogsTokenStore = EncryptedTokenStore(
        prefs = context.getSharedPreferences(EncryptedTokenStore.PREFS_NAME, Context.MODE_PRIVATE),
        cipher = KeystoreTokenCipher(),
    )
}
