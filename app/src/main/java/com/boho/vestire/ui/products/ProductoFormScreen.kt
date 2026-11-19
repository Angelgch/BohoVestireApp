package com.boho.vestire.ui.products

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.FotoImagen
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.Imagenes
import com.boho.vestire.util.formatSoles
import com.boho.vestire.util.porcentajeGanancia
import com.boho.vestire.util.solesACentimos

@Composable
fun ProductoFormScreen(productoId: Long?, onTerminar: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BohoApplication
    val vm: ProductoFormViewModel = viewModel(
        key = "producto_form_${productoId ?: "nuevo"}",
        factory = viewModelFactory {
            initializer { ProductoFormViewModel(app.repository, app.ajustes, productoId, app.applicationContext) }
        },
    )
    val c = Boho.colors
    val s by vm.estado.collectAsState()
    var dialogoFoto by rememberSaveable { mutableStateOf(false) }
    var dialogoEliminar by rememberSaveable { mutableStateOf(false) }
    var uriCamara by rememberSaveable { mutableStateOf<Uri?>(null) }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { vm.fotoDesdeUri(it) }
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) uriCamara?.let { vm.fotoDesdeUri(it) }
    }

    val compra = solesACentimos(s.compra)
    val venta = solesACentimos(s.venta)

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BohoButton("‹ Volver", onTerminar, relleno = false)
            Text(if (vm.esEdicion) "Editar producto" else "Nuevo producto", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        }

        // Foto
        FotoImagen(
            s.fotoArchivo, "Foto del producto",
            Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp))
                .border(1.dp, c.line, RoundedCornerShape(14.dp))
                .clickable { dialogoFoto = true }
                .semantics { contentDescription = "Agregar o cambiar foto" },
            inicial = "Toca para agregar foto",
        )

        BohoTextField(s.nombre, vm::onNombre, "Nombre del producto", Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BohoTextField(s.compra, vm::onCompra, "Precio de compra", Modifier.weight(1f), KeyboardType.Decimal, prefijo = "S/")
            BohoTextField(s.porcentaje, vm::onPorcentaje, "Ganancia", Modifier.weight(0.7f), KeyboardType.Number, sufijo = "%")
        }
        BohoTextField(s.venta, vm::onVenta, "Precio de venta (puedes cambiarlo)", Modifier.fillMaxWidth(), KeyboardType.Decimal, prefijo = "S/")

        // Ganancia en vivo
        if (compra != null && venta != null) {
            val g = venta - compra
            val pct = porcentajeGanancia(compra, venta)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Ganas ${formatSoles(g)}" + (pct?.let { " ($it%)" } ?: ""),
                    style = MaterialTheme.typography.titleMedium, color = if (g < 0) c.debt else c.ok,
                )
                if (venta < compra) {
                    Text("Estás vendiendo por debajo de lo que pagaste.", style = MaterialTheme.typography.labelSmall, color = c.debt)
                }
            }
        }

        s.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.debt) }

        BohoButton("Guardar", { vm.guardar(onTerminar) }, Modifier.fillMaxWidth())
        if (vm.esEdicion) BohoButton("Eliminar producto", { dialogoEliminar = true }, Modifier.fillMaxWidth(), relleno = false)
    }

    if (dialogoFoto) {
        AlertDialog(
            onDismissRequest = { dialogoFoto = false },
            containerColor = c.card,
            title = { Text("Foto del producto", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = {
                Column {
                    TextButton(onClick = {
                        dialogoFoto = false
                        val uri = Imagenes.nuevaUriCamara(context)
                        uriCamara = uri
                        camara.launch(uri)
                    }) { Text("Tomar foto", color = c.ink) }
                    TextButton(onClick = {
                        dialogoFoto = false
                        galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Elegir de la galería", color = c.ink) }
                    if (s.fotoArchivo != null) {
                        TextButton(onClick = { dialogoFoto = false; vm.quitarFoto() }) { Text("Quitar foto", color = c.debt) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { dialogoFoto = false }) { Text("Cancelar", color = c.mute) } },
        )
    }

    if (dialogoEliminar) {
        AlertDialog(
            onDismissRequest = { dialogoEliminar = false },
            containerColor = c.card,
            title = { Text("¿Eliminar producto?", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = { Text("Se guardará 7 días en la papelera por si te arrepientes.", style = MaterialTheme.typography.bodyMedium, color = c.ink) },
            confirmButton = {
                TextButton(onClick = { dialogoEliminar = false; vm.eliminar(onTerminar) }) { Text("Eliminar", color = c.debt) }
            },
            dismissButton = { TextButton(onClick = { dialogoEliminar = false }) { Text("Cancelar", color = c.mute) } },
        )
    }
}