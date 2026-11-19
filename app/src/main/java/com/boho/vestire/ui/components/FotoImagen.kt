package com.boho.vestire.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.Imagenes

/** Muestra la foto guardada, o un recuadro con la inicial si todavía no tiene foto. */
@Composable
fun FotoImagen(nombreArchivo: String?, descripcion: String?, modifier: Modifier = Modifier, inicial: String = "") {
    val c = Boho.colors
    val context = LocalContext.current
    Box(modifier.background(c.chip), contentAlignment = Alignment.Center) {
        if (nombreArchivo != null) {
            AsyncImage(
                model = Imagenes.archivo(context, nombreArchivo),
                contentDescription = descripcion,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(inicial, style = MaterialTheme.typography.headlineMedium, color = c.mute)
        }
    }
}