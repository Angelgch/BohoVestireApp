package com.boho.vestire.ui.products

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.boho.vestire.data.Categoria
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.theme.Boho

/** Desplegable para filtrar la lista de productos por categoría. */
@Composable
fun FiltroCategoria(
    categorias: List<Categoria>,
    seleccionada: Long?,
    onElegir: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    alAdministrar: (() -> Unit)? = null, // abre la ventana para editar y borrar categorías
) {
    val c = Boho.colors
    var abierto by remember { mutableStateOf(false) }
    val nombre = categorias.firstOrNull { it.id == seleccionada }?.nombre ?: "Todas"
    Box(modifier) {
        BohoButton("Categoría: $nombre  ▾", { abierto = true }, Modifier.fillMaxWidth(), relleno = false)
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, containerColor = c.card) {
            DropdownMenuItem(text = { Text("Todas", color = c.ink) }, onClick = { onElegir(null); abierto = false })
            categorias.forEach { cat ->
                DropdownMenuItem(text = { Text(cat.nombre, color = c.ink) }, onClick = { onElegir(cat.id); abierto = false })
            }
            if (alAdministrar != null && categorias.isNotEmpty()) {
                HorizontalDivider(color = c.line)
                DropdownMenuItem(text = { Text("Administrar categorías…", color = c.ink) }, onClick = { abierto = false; alAdministrar() })
            }
        }
    }
}

/** Desplegable del formulario del producto: elegir categoría o crear una nueva en el momento. */
@Composable
fun CampoCategoria(categorias: List<Categoria>, seleccionada: Long?, onElegir: (Long?) -> Unit, onNueva: (String) -> Unit) {
    val c = Boho.colors
    var abierto by remember { mutableStateOf(false) }
    var dialogo by remember { mutableStateOf(false) }
    val nombre = categorias.firstOrNull { it.id == seleccionada }?.nombre ?: "Sin categoría"

    Box(Modifier.fillMaxWidth()) {
        BohoButton("Categoría: $nombre  ▾", { abierto = true }, Modifier.fillMaxWidth(), relleno = false)
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, containerColor = c.card) {
            DropdownMenuItem(text = { Text("Sin categoría", color = c.mute) }, onClick = { onElegir(null); abierto = false })
            categorias.forEach { cat ->
                DropdownMenuItem(text = { Text(cat.nombre, color = c.ink) }, onClick = { onElegir(cat.id); abierto = false })
            }
            HorizontalDivider(color = c.line)
            DropdownMenuItem(text = { Text("+ Nueva categoría…", color = c.ink) }, onClick = { abierto = false; dialogo = true })
        }
    }

    if (dialogo) {
        var texto by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { dialogo = false },
            containerColor = c.card,
            title = { Text("Nueva categoría", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = { BohoTextField(texto, { texto = it }, "Nombre (ej. Vestidos)", Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    if (texto.isNotBlank()) { onNueva(texto.trim()); dialogo = false }
                }) { Text("Crear", color = c.ink) }
            },
            dismissButton = { TextButton(onClick = { dialogo = false }) { Text("Cancelar", color = c.mute) } },
        )
    }
}