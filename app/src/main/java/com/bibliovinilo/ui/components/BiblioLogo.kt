package com.bibliovinilo.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bibliovinilo.R
import com.bibliovinilo.ui.theme.BiblioPalette

/**
 * Logo placeholder (especificación §5): vinilo con etiqueta coral sobre amarillo sol
 * y el nombre "BiblioVinilo". Comparte dibujo con el icono adaptativo.
 */
@Composable
fun BiblioLogo(modifier: Modifier = Modifier, markSize: Dp = 48.dp) {
    val name = "BiblioVinilo"
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = name },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(markSize).clip(CircleShape).background(BiblioPalette.Sun),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                // El vinilo ocupa 60/108 del lienzo adaptativo; se amplía para llenar el círculo.
                modifier = Modifier.requiredSize(markSize * 1.5f),
            )
        }
        Text(
            text = name,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
