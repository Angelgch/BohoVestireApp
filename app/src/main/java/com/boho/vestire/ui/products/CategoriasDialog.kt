package com.boho.vestire.ui.products

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.boho.vestire.data.Categoria
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.theme.Boho

/**
 * Ventana para gestionar las categorías: cambiarles el nombre (por si te equivocaste en una letra) o borrarlas.
 * Al borrar una categoría, sus productos NO se borran: solo quedan "sin categoría".
 */
@Composable
fun CategoriasDialog(
    categorias: List<Categoria>,
    conteos: Map<Long, Int>,
    alRenombrar: (id: Long, nombre: String, resultado: (Boolean) -> Unit) -> Unit,
    alEliminar: (Long) -> Unit,
    alCerrar: () -> Unit,
) {
    val c = Boho.colors
    var editandoId by remember { mutableStateOf<Long?>(null) }
    var texto by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var porBorrar by remember { mutableStateOf<Categoria?>(null) }

    Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth().heightIn(max = 560.dp)
                .clip(RoundedCornerShape(20.dp)).background(c.card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Categorías", style = MaterialTheme.typography.titleMedium, color = c.ink)
            Text(
                "Cambia el nombre o borra las que no uses. Los productos no se borran.",
                style = MaterialTheme.typography.labelSmall, color = c.mute,
            )
            if (categorias.isEmpty()) {
                Text("Aún no tienes categorías.", style = MaterialTheme.typography.bodyMedium, color = c.mute)
            }
            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(categorias, key = { it.id }) { cat ->
                    val total = conteos[cat.id] ?: 0
                    if (editandoId == cat.id) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BohoTextField(texto, { texto = it; error = null }, "Nombre de la categoría", Modifier.fillMaxWidth())
                            error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.debt) }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BohoButton("Cancelar", { editandoId = null; error = null }, Modifier.weight(1f), relleno = false)
                                BohoButton("Guardar", {
                                    val nuevo = texto.trim()
                                    if (nuevo.isEmpty()) {
                                        error = "Escribe un nombre"
                                    } else {
                                        alRenombrar(cat.id, nuevo) { ok ->
                                            if (ok) { editandoId = null; error = null } else error = "Ya existe una categoría con ese nombre"
                                        }
                                    }
                                }, Modifier.weight(1f))
                            }
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(cat.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
                                Text(
                                    when (total) { 0 -> "Sin productos"; 1 -> "1 producto"; else -> "$total productos" },
                                    style = MaterialTheme.typography.labelSmall, color = c.mute,
                                )
                            }
                            TextButton(onClick = { editandoId = cat.id; texto = cat.nombre; error = null }) { Text("Editar", color = c.ink) }
                            TextButton(onClick = { porBorrar = cat }) { Text("Borrar", color = c.debt) }
                        }
                        HorizontalDivider(color = c.line)
                    }
                }
            }
            BohoButton("Cerrar", alCerrar, Modifier.fillMaxWidth(), relleno = false)
        }
    }

    porBorrar?.let { cat ->
        val total = conteos[cat.id] ?: 0
        AlertDialog(
            onDismissRequest = { porBorrar = null },
            containerColor = c.card,
            title = { Text("¿Borrar «${cat.nombre}»?", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = {
                Text(
                    if (total > 0) "Sus $total productos NO se borran: quedarán sin categoría." else "Esta categoría no tiene productos.",
                    style = MaterialTheme.typography.bodyMedium, color = c.ink,
                )
            },
            confirmButton = { TextButton(onClick = { alEliminar(cat.id); porBorrar = null }) { Text("Borrar", color = c.debt) } },
            dismissButton = { TextButton(onClick = { porBorrar = null }) { Text("Cancelar", color = c.mute) } },
        )
    }
}