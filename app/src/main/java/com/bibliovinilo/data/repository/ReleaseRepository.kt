package com.bibliovinilo.data.repository

import com.bibliovinilo.data.db.ReleaseDao
import com.bibliovinilo.data.db.ReleaseEntity
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Instantáneas locales de ediciones (P-04).
 *
 * Por ahora trabaja con [ReleaseEntity]; el paso desde los modelos de catálogo
 * se añadirá con los adaptadores (T-21) y el alta con imágenes (T-41).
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
