package com.boho.vestire.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.boho.vestire.ui.theme.Boho

/** Filtro desplegable genérico: un botón con el valor elegido y, al tocarlo, la lista de opciones. */
@Composable
fun <T> BohoDesplegable(
    opciones: List<Pair<String, T>>,
    seleccionado: T,
    alElegir: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Boho.colors
    var abierto by remember { mutableStateOf(false) }
    val etiqueta = opciones.firstOrNull { it.second == seleccionado }?.first ?: ""
    Box(modifier) {
        BohoButton("$etiqueta  ▾", { abierto = true }, Modifier.fillMaxWidth(), relleno = false)
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, containerColor = c.card) {
            opciones.forEach { (texto, valor) ->
                DropdownMenuItem(text = { Text(texto, color = c.ink) }, onClick = { alElegir(valor); abierto = false })
            }
        }
    }
}