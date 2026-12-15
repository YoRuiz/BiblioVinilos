package com.bibliovinilo.di

import com.bibliovinilo.data.export.AndroidWishlistExporter
import com.bibliovinilo.domain.export.WishlistPdfExporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ExportModule {
    @Binds
    abstract fun bindWishlistPdfExporter(impl: AndroidWishlistExporter): WishlistPdfExporter
}
