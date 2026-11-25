package com.boho.vestire.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.positionChanged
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
 * Fotos en pantalla completa. Si hay más de una, se pasa de una a otra deslizando a izquierda o derecha.
 * Con 1 foto no hay nada que deslizar. Se amplía con dos dedos o doble toque.
 */
@Composable
fun VisorFoto(fotos: List<String>, indiceInicial: Int = 0, onVolver: () -> Unit) {
    val inicio = indiceInicial.coerceIn(0, (fotos.size - 1).coerceAtLeast(0))
    val estado = rememberPagerState(initialPage = inicio) { fotos.size }
    var ampliada by remember { mutableStateOf(false) } // mientras está ampliada, el dedo mueve la foto y no cambia de foto

    Dialog(onDismissRequest = onVolver, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = estado, userScrollEnabled = !ampliada, modifier = Modifier.fillMaxSize()) { pagina ->
                PaginaConZoom(fotos[pagina]) { ampliada = it }
            }
            Box(
                Modifier.align(Alignment.TopStart).padding(16.dp).heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.92f))
                    .clickable(onClick = onVolver).padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("‹ Volver", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF444343))
            }
            if (fotos.size > 1) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(16.dp).heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${estado.currentPage + 1} de ${fotos.size}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun PaginaConZoom(nombreArchivo: String, alAmpliar: (Boolean) -> Unit) {
    val context = LocalContext.current
    var escala by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(Offset.Zero) }
    var tamano by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(escala) { alAmpliar(escala > 1f) }
    DisposableEffect(Unit) { onDispose { alAmpliar(false) } }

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
                // Zoom con dos dedos, o mover si ya está ampliada. Con un dedo y sin zoom NO se consume el gesto:
                // así el deslizar a los lados llega al visor y cambia de foto.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val evento = awaitPointerEvent()
                        val dosDedos = evento.changes.count { it.pressed } >= 2
                        if (dosDedos || escala > 1f) {
                            val nueva = (escala * evento.calculateZoom()).coerceIn(1f, 5f)
                            val pan = evento.calculatePan()
                            val limiteX = tamano.width * (nueva - 1f) / 2f
                            val limiteY = tamano.height * (nueva - 1f) / 2f
                            escala = nueva
                            desplazamiento = if (nueva == 1f) Offset.Zero else Offset(
                                (desplazamiento.x + pan.x).coerceIn(-limiteX, limiteX),
                                (desplazamiento.y + pan.y).coerceIn(-limiteY, limiteY),
                            )
                            evento.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (evento.changes.any { it.pressed })
                }
            }
            .graphicsLayer {
                scaleX = escala; scaleY = escala
                translationX = desplazamiento.x; translationY = desplazamiento.y
            },
    )
}