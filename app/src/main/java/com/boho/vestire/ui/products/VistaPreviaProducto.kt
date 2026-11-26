package com.boho.vestire.ui.products

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.boho.vestire.data.Producto
import com.boho.vestire.ui.components.FotoImagen
import kotlinx.coroutines.delay

/**
 * Qué producto se está viendo en grande ahora mismo (null = ninguno).
 * Vive aquí, y no dentro de la pantalla, para que BohoApp la dibuje por encima de TODO (también de la barra de arriba).
 */
object VistaPreviaGlobal {
    var producto by mutableStateOf<Producto?>(null)
}

/**
 * Vista previa grande de las fotos del producto, mientras se mantiene presionada su tarjeta.
 * No muestra precios ni datos. Si hay 2 o 3 fotos, pasa sola de una a otra cada 2 segundos.
 */
@Composable
fun VistaPreviaProducto(producto: Producto, modifier: Modifier = Modifier) {
    val fotos = listOfNotNull(producto.fotoPath, producto.foto2, producto.foto3)
    var indice by remember(producto.id) { mutableIntStateOf(0) }

    LaunchedEffect(producto.id) {
        if (fotos.size > 1) {
            while (true) {
                delay(2_000)
                indice = (indice + 1) % fotos.size
            }
        }
    }

    Box(
        modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Crossfade(targetState = indice, label = "foto") { i ->
                FotoImagen(
                    fotos.getOrNull(i), producto.nombre,
                    Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)),
                    producto.nombre.take(1).uppercase(),
                )
            }
            if (fotos.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(fotos.size) { i ->
                        Box(
                            Modifier.size(8.dp).clip(CircleShape)
                                .background(if (i == indice) Color.White else Color.White.copy(alpha = 0.35f)),
                        )
                    }
                }
            }
        }
    }
}