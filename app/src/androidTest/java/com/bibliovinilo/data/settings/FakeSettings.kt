package com.bibliovinilo.data.settings

import com.bibliovinilo.domain.settings.AppSettings
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import kotlinx.coroutines.flow.MutableStateFlow

/** Ajustes en memoria para las pruebas. */
class FakeSettings(
    sort: CollectionSort = CollectionSort.ARTIST,
    view: CollectionView = CollectionView.SHELF,
) : AppSettings {
    override val defaultSort = MutableStateFlow(sort)
    override val defaultView = MutableStateFlow(view)
    override val coverShareNoticeAccepted = MutableStateFlow(false)

    override suspend fun acceptCoverShareNotice() {
        coverShareNoticeAccepted.value = true
    }

    override suspend fun setDefaultSort(sort: CollectionSort) {
        defaultSort.value = sort
    }

    override suspend fun setDefaultView(view: CollectionView) {
        defaultView.value = view
    }
}
