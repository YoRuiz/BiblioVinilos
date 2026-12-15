package com.bibliovinilo.di

import com.bibliovinilo.ui.viewer.DeviceViewerSupport
import com.bibliovinilo.ui.viewer.ViewerSupport
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ViewerModule {
    @Binds
    abstract fun bindViewerSupport(impl: DeviceViewerSupport): ViewerSupport
}
