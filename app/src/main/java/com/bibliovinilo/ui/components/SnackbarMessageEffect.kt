package com.bibliovinilo.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
fun SnackbarMessageEffect(
    message: Any?,
    text: String?,
    snackbar: SnackbarHostState,
    onShown: () -> Unit,
    actionLabel: String? = null,
    /**
     * Con [actionLabel]: true si se pulsó la acción; false si el aviso se fue sin pulsarla,
     * lo tapó otro o la pantalla dejó de mostrarse.
     */
    onResult: (actionPerformed: Boolean) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(message) {
        if (message != null && text != null) {
            // Un aviso nuevo sustituye al anterior en vez de esperar a que termine.
            snackbar.currentSnackbarData?.dismiss()
            scope.launch {
                var performed = false
                try {
                    val duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
                    performed = snackbar.showSnackbar(text, actionLabel, duration = duration) == SnackbarResult.ActionPerformed
                } finally {
                    onResult(performed)
                }
            }
            onShown()
        }
    }
}
