package com.bibliovinilo.data.db

import androidx.room.TypeConverter

/**
 * Los enums se guardan con el valor en texto del plan técnico §4 ('discogs', 'library'…),
 * no con el nombre de Kotlin, para que renombrar una constante no rompa los datos (RNF-11).
 */
class Converters {
    @TypeConverter
    fun sourceToDb(value: CatalogSource): String = value.dbValue

    @TypeConverter
    fun sourceFromDb(value: String): CatalogSource = CatalogSource.fromDb(value)

    @TypeConverter
    fun listToDb(value: CollectionList): String = value.dbValue

    @TypeConverter
    fun listFromDb(value: String): CollectionList = CollectionList.fromDb(value)
}
