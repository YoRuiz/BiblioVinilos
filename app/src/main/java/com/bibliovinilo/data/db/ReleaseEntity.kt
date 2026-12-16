package com.bibliovinilo.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Instantánea de una edición tal como se obtuvo del catálogo (P-04, plan técnico §4).
 * Los campos `*_json` guardan JSON en texto; su interpretación vive en las capas superiores.
 */
@Entity(
    tableName = "release",
    indices = [Index(value = ["source", "external_id"], unique = true)],
)
data class ReleaseEntity(
    @PrimaryKey val id: String,
    val source: CatalogSource,
    @ColumnInfo(name = "external_id") val externalId: String,
    @ColumnInfo(name = "master_id") val masterId: String? = null,
    val title: String,
    @ColumnInfo(name = "artist_display") val artistDisplay: String,
    @ColumnInfo(name = "artist_sort") val artistSort: String,
    @ColumnInfo(name = "is_various", defaultValue = "0") val isVarious: Boolean = false,
    val year: Int? = null,
    @ColumnInfo(name = "original_year") val originalYear: Int? = null,
    val country: String? = null,
    @ColumnInfo(name = "labels_json") val labelsJson: String? = null,
    @ColumnInfo(name = "barcodes_json") val barcodesJson: String? = null,
    @ColumnInfo(name = "format_json") val formatJson: String? = null,
    @ColumnInfo(name = "vinyl_color") val vinylColor: String? = null,
    @ColumnInfo(name = "vinyl_color_hex") val vinylColorHex: String? = null,
    @ColumnInfo(name = "particularities_json") val particularitiesJson: String? = null,
    @ColumnInfo(name = "title_sort") val titleSort: String,
    @ColumnInfo(name = "genres_json") val genresJson: String? = null,
    @ColumnInfo(name = "styles_json") val stylesJson: String? = null,
    @ColumnInfo(name = "tracklist_json") val tracklistJson: String? = null,
    @ColumnInfo(name = "credits_json") val creditsJson: String? = null,
    val notes: String? = null,
    @ColumnInfo(name = "cover_local_path") val coverLocalPath: String? = null,
    @ColumnInfo(name = "label_image_local_path") val labelImageLocalPath: String? = null,
    @ColumnInfo(name = "images_json") val imagesJson: String? = null,
    @ColumnInfo(name = "raw_json") val rawJson: String? = null,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    /** Enlace del álbum en Spotify (RF-11); nulo si no se encontró o no se ha buscado. */
    @ColumnInfo(name = "spotify_album_url") val spotifyAlbumUrl: String? = null,
    /** Última búsqueda del enlace de Spotify (epoch ms); nula si nunca se buscó (RF-11). */
    @ColumnInfo(name = "spotify_checked_at") val spotifyCheckedAt: Long? = null,
)
