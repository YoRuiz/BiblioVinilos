package com.bibliovinilo.di

import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.data.repository.CollectionService
import com.bibliovinilo.data.repository.CachedSpotifyLinkResolver
import com.bibliovinilo.data.catalog.musicbrainz.MusicBrainzSpotifyFinder
import com.bibliovinilo.domain.spotify.SpotifyAlbumFinder
import com.bibliovinilo.domain.spotify.SpotifyLinkResolver
import com.bibliovinilo.domain.CollectionActions
import com.bibliovinilo.domain.CollectionStatusReader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindCollectionActions(service: CollectionService): CollectionActions

    @Binds
    abstract fun bindCollectionStatusReader(repository: CollectionRepository): CollectionStatusReader

    /** Enlace de Spotify vía MusicBrainz, con caché en la edición guardada (RF-11, ADR-009). */
    @Binds
    abstract fun bindSpotifyAlbumFinder(finder: MusicBrainzSpotifyFinder): SpotifyAlbumFinder

    @Binds
    abstract fun bindSpotifyLinkResolver(resolver: CachedSpotifyLinkResolver): SpotifyLinkResolver
}
