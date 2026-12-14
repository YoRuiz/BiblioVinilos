package com.bibliovinilo.ui.components

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-43 / RF-08: aviso con «Deshacer». */
@RunWith(AndroidJUnit4::class)
class SnackbarMessageEffectTest {

    @get:Rule
    val compose = createComposeRule()

    private val results = mutableListOf<Pair<String, Boolean>>()
    private var send: (String) -> Unit = {}

    private fun show() = compose.setContent {
        val snackbar = remember { SnackbarHostState() }
        var message by remember { mutableStateOf<String?>(null) }
        send = { message = it }
        val current = message
        SnackbarMessageEffect(
            message = current,
            text = current?.let { "«$it» borrado" },
            snackbar = snackbar,
            onShown = { message = null },
            actionLabel = "Deshacer",
            onResult = { results += requireNotNull(current) to it },
        )
        SnackbarHost(snackbar)
    }

    @Test
    fun pressingUndoReportsTheAction() {
        show()
        compose.runOnIdle { send("Abbey Road") }
        compose.onNodeWithText("«Abbey Road» borrado").assertExists()
        compose.onNodeWithText("Deshacer").performClick()
        compose.waitUntil(3_000) { results.isNotEmpty() }
        assertEquals(listOf("Abbey Road" to true), results)
    }

    @Test
    fun aNewMessageReplacesThePreviousOneWithoutUndo() {
        show()
        compose.runOnIdle { send("Abbey Road") }
        compose.onNodeWithText("«Abbey Road» borrado").assertExists()
        compose.runOnIdle { send("Help!") }
        compose.waitUntil(3_000) { results.isNotEmpty() }
        assertEquals(listOf("Abbey Road" to false), results)
        compose.onNodeWithText("«Help!» borrado").assertExists()
        assertEquals(0, compose.onAllNodesWithText("«Abbey Road» borrado").fetchSemanticsNodes().size)
    }
}
