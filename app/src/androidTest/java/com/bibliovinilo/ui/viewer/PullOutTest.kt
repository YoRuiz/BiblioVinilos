package com.bibliovinilo.ui.viewer

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/** T-62 / RF-10: el vinilo sale de la funda al abrir el visor y vuelve a salir al cambiar de disco. */
@RunWith(AndroidJUnit4::class)
class PullOutTest {

    @get:Rule
    val compose = createComposeRule()

    private val key = mutableIntStateOf(1)

    private fun show() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val progress = rememberPullOut(key.intValue)
            Text(String.format(Locale.ROOT, "p=%.2f", progress.value))
        }
    }

    @Test
    fun theVinylStartsInsideTheSleeveAndComesOut() {
        show()
        compose.onNodeWithText("p=0.00").assertExists()
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText("p=1.00").assertExists()
    }

    @Test
    fun anotherRecordIsPulledOutAgain() {
        show()
        compose.mainClock.advanceTimeBy(5_000)
        key.intValue = 2
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("p=0.00").assertExists()
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText("p=1.00").assertExists()
    }
}
