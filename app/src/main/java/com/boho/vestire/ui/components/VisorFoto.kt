package com.boho.vestire.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.boho.vestire.util.Imagenes

/**
 * Foto en pantalla completa. Se amplía con dos dedos o con doble toque, y se mueve arrastrando.
 * El botón "Volver" (o el botón atrás del celular) cierra el visor.
 */
@Composable
fun VisorFoto(nombreArchivo: String, onVolver: () -> Unit) {
    val context = LocalContext.current
    var escala by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(Offset.Zero) }
    var tamano by remember { mutableStateOf(IntSize.Zero) }

    Dialog(onDismissRequest = onVolver, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(
                model = Imagenes.archivo(context, nombreArchivo),
                contentDescription = "Foto ampliada",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { tamano = it }
                    .pointerInput(Unit) {
                        // doble toque: acerca o vuelve al tamaño normal
                        detectTapGestures(onDoubleTap = {
                            if (escala > 1f) { escala = 1f; desplazamiento = Offset.Zero } else escala = 2.5f
                        })
                    }
                    .pointerInput(Unit) {
                        // dos dedos: zoom; un dedo: mover (sin dejar que la foto se salga de la pantalla)
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nueva = (escala * zoom).coerceIn(1f, 5f)
                            val limiteX = tamano.width * (nueva - 1f) / 2f
                            val limiteY = tamano.height * (nueva - 1f) / 2f
                            escala = nueva
                            desplazamiento = Offset(
                                (desplazamiento.x + pan.x).coerceIn(-limiteX, limiteX),
                                (desplazamiento.y + pan.y).coerceIn(-limiteY, limiteY),
                            )
                        }
                    }
                    .graphicsLayer {
                        scaleX = escala; scaleY = escala
                        translationX = desplazamiento.x; translationY = desplazamiento.y
                    },
            )
            Box(
                Modifier.align(Alignment.TopStart).padding(16.dp).heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.92f))
                    .clickable(onClick = onVolver).padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("‹ Volver", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF444343))
            }
        }
    }
}