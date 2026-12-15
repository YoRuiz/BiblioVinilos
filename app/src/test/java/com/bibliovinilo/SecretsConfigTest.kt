package com.bibliovinilo

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-01 / P-08: los secretos llegan a BuildConfig desde secrets(.defaults).properties. */
class SecretsConfigTest {
    @Test
    fun `user agent identifies the app`() {
        assertTrue(BuildConfig.USER_AGENT.startsWith("BiblioVinilo/"))
    }

    @Test
    fun `the development token field exists in debug`() {
        // Solo se comprueba que el campo existe; su valor nunca se imprime (CLAUDE.md).
        assertNotNull(BuildConfig.DEV_DISCOGS_TOKEN)
    }
}
