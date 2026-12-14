package com.bibliovinilo.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T-10 / RNF-11: el esquema exportado (app/schemas) coincide con las entidades.
 * Cada migración futura añadirá aquí un test N → N+1 con datos reales.
 */
@RunWith(AndroidJUnit4::class)
class SchemaTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        BiblioDatabase::class.java,
    )

    @Test
    fun version1SchemaIsExportedAndHasTheUniqueConstraints() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND sql LIKE 'CREATE UNIQUE INDEX%' ORDER BY name",
            ).use { cursor ->
                val names = buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
                assertEquals(
                    listOf("index_collection_item_release_id", "index_release_source_external_id"),
                    names,
                )
            }
        }
        // Abre con Room y valida el esquema contra las entidades.
        helper.runMigrationsAndValidate(TEST_DB, 1, true)
    }

    private companion object {
        const val TEST_DB = "schema-test.db"
    }
}
