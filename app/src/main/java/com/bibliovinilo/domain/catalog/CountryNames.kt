package com.bibliovinilo.domain.catalog

import java.util.Locale

/**
 * Nombre en español del país de una edición (RF-04). Discogs da nombres en inglés
 * ("UK", "Germany", "USA & Canada", "Europe") y MusicBrainz códigos ISO ("GB", "XE").
 * Las regiones compuestas se traducen por partes: "UK & Europe" → "Reino Unido y Europa".
 * Lo que no se reconoce se muestra tal cual.
 */
fun countryLabel(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    singleCountry(value)?.let { return it }
    val parts = value.split(Regex("\\s*(?:&|,)\\s*")).filter { it.isNotEmpty() }
    if (parts.size < 2) return value
    val translated = parts.map { singleCountry(it) ?: return value }
    return translated.dropLast(1).joinToString(", ") + " y " + translated.last()
}

private val spanish: Locale = Locale.forLanguageTag("es-ES")

/** Regiones y países históricos que no son códigos ISO actuales o que Discogs escribe a su manera. */
private val special = mapOf(
    "europe" to "Europa",
    "xe" to "Europa",
    "worldwide" to "Mundial",
    "xw" to "Mundial",
    "unknown" to "Desconocido",
    "xu" to "Desconocido",
    "scandinavia" to "Escandinavia",
    "benelux" to "Benelux",
    "uk" to "Reino Unido",
    "usa" to "Estados Unidos",
    "us" to "Estados Unidos",
    "ussr" to "URSS",
    "su" to "URSS",
    "yugoslavia" to "Yugoslavia",
    "yu" to "Yugoslavia",
    "czechoslovakia" to "Checoslovaquia",
    "cs" to "Checoslovaquia",
    "xc" to "Checoslovaquia",
    "east germany" to "Alemania del Este",
    "german democratic republic (gdr)" to "Alemania del Este",
    "xg" to "Alemania del Este",
    "dd" to "Alemania del Este",
    "west germany" to "Alemania Occidental",
    "russia" to "Rusia",
    "south korea" to "Corea del Sur",
    "north america (inc mexico)" to "Norteamérica",
    "north america" to "Norteamérica",
    "south america" to "Sudamérica",
    "central america" to "Centroamérica",
    "asia" to "Asia",
    "africa" to "África",
    "australasia" to "Australasia",
    "middle east" to "Oriente Medio",
    "gulf cooperation council" to "Países del Golfo",
    "czech republic" to "Chequia",
    "ireland" to "Irlanda",
)

/** Nombre en inglés (minúsculas) → código ISO, para los nombres de Discogs. */
private val byEnglishName: Map<String, String> by lazy {
    Locale.getISOCountries().associateBy { Locale.Builder().setRegion(it).build().getDisplayCountry(Locale.ENGLISH).lowercase() }
}

private fun singleCountry(value: String): String? {
    val key = value.lowercase()
    special[key]?.let { return it }
    val code = when {
        value.length == 2 && value.all { it.isUpperCase() } -> value
        else -> byEnglishName[key]
    } ?: return null
    val name = Locale.Builder().setRegion(code).build().getDisplayCountry(spanish)
    return name.takeIf { it.isNotBlank() && it != code }
}
