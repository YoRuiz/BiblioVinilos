package com.bibliovinilo.di

import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.data.repository.CollectionService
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
}
