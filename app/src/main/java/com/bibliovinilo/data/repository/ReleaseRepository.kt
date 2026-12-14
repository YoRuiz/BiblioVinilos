package com.bibliovinilo.data.repository

import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.db.ReleaseDao
import com.bibliovinilo.data.db.ReleaseEntity
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Instantáneas locales de ediciones (P-04).
 *
 * El paso desde la ficha del catálogo está en [toSnapshot] y el alta con portada en
 * [CollectionService] (T-41).
 */
@Singleton
class ReleaseRepository @Inject constructor(
    private val releaseDao: ReleaseDao,
) {

    /**
     * Guarda la instantánea y devuelve su id local. Si la edición ya estaba guardada
     * (misma fuente e id externo) se conserva la copia existente, que es la nuestra (P-04),
     * y se devuelve su id. El `id` de [snapshot] se ignora: se genera uno nuevo.
     */
    suspend fun saveSnapshot(snapshot: ReleaseEntity): String {
        releaseDao.findByExternalId(snapshot.source, snapshot.externalId)?.let { return it.id }
        val id = UUID.randomUUID().toString()
        releaseDao.insert(snapshot.copy(id = id))
        return id
    }

    suspend fun getById(id: String): ReleaseEntity? = releaseDao.getById(id)

    suspend fun findByExternalId(source: CatalogSource, externalId: String): ReleaseEntity? =
        releaseDao.findByExternalId(source, externalId)

    /** Anota la portada descargada (RNF-10). */
    suspend fun setCoverPath(id: String, path: String) {
        releaseDao.getById(id)?.let { releaseDao.update(it.copy(coverLocalPath = path)) }
    }

    /**
     * Borra las instantáneas que no están en ninguna lista y las devuelve, para que
     * quien llame borre también sus imágenes locales (T-41). Llamar solo cuando ya no
     * haya un "Deshacer" pendiente (RF-08).
     */
    suspend fun purgeOrphans(): List<ReleaseEntity> {
        val orphans = releaseDao.getOrphans()
        orphans.forEach { releaseDao.delete(it) }
        return orphans
    }
}
