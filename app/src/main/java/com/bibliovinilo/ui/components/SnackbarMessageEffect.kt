package com.bibliovinilo.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * Muestra [text] en el snackbar cada vez que llega un [message] nuevo y avisa con [onShown].
 * El snackbar se lanza en un ámbito propio: al dar por visto el mensaje pasa a `null`, y eso
 * no debe cancelar el que se está mostrando (fallo encontrado en T-41).
 */
@Composable
fun SnackbarMessageEffect(message: Any?, text: String?, snackbar: SnackbarHostState, onShown: () -> Unit) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(message) {
        if (message != null && text != null) {
            scope.launch { snackbar.showSnackbar(text) }
            onShown()
        }
    }
}
