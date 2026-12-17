package com.boho.vestire.ui.products

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.data.Producto
import com.boho.vestire.data.enStock
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoDesplegable
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.FotoImagen
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.DIAS_ALERTA_STOCK
import com.boho.vestire.util.Privacidad
import com.boho.vestire.util.diasEnStock
import com.boho.vestire.util.formatSoles
import com.boho.vestire.util.porcentajeGanancia
import com.boho.vestire.util.textoDiasEnStock
import kotlinx.coroutines.launch

/** WhatsApp deja mandar hasta 30 imágenes juntas. */
private const val MAX_FICHAS_POR_ENVIO = 30

@Composable
fun ProductosScreen(onNuevo: () -> Unit, onEditar: (Long) -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BohoApplication
    val vm: ProductosViewModel = viewModel(
        factory = viewModelFactory { initializer { ProductosViewModel(app.repository, app.ajustes) } },
    )
    val c = Boho.colors
    val productos by vm.productos.collectAsState()
    val busqueda by vm.busqueda.collectAsState()
    val filtro by vm.filtro.collectAsState()
    val porcentaje by vm.porcentajeDefecto.collectAsState()
    val categorias by vm.categorias.collectAsState()
    val categoriaSel by vm.categoria.collectAsState()
    val ordenAntiguos by vm.ordenAntiguos.collectAsState()
    val conteos by vm.conteos.collectAsState()
    var dialogoCategorias by remember { mutableStateOf(false) }
    var dialogoPorcentaje by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var generando by remember { mutableStateOf(false) }
    var dialogoCatalogo by remember { mutableStateOf(false) }
    val haptico = LocalHapticFeedback.current
    DisposableEffect(Unit) { onDispose { VistaPreviaGlobal.producto = null } }

    // Arma las imágenes del catálogo y abre el menú de compartir
    fun compartirCatalogo(conPrecios: Boolean, unaPorProducto: Boolean) {
        if (generando) return
        scope.launch {
            generando = true
            try {
                val (titulo, lista) = vm.paraCatalogo()
                if (lista.isEmpty()) {
                    Toast.makeText(context, "No hay productos en stock para el catálogo", Toast.LENGTH_SHORT).show()
                } else {
                    val archivos = if (unaPorProducto) {
                        if (lista.size > MAX_FICHAS_POR_ENVIO) {
                            Toast.makeText(
                                context, "Se comparten los primeros $MAX_FICHAS_POR_ENVIO de ${lista.size}. Filtra por categoría para el resto.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                        app.fichaProducto.generarVarias(lista.take(MAX_FICHAS_POR_ENVIO), c, conPrecios)
                    } else {
                        app.catalogo.generar(titulo, lista, c, conPrecios)
                    }
                    val uris = ArrayList(archivos.map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) })
                    val enviar = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
                        type = "image/png"
                        if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris[0])
                        else putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                        clipData = ClipData.newUri(context.contentResolver, "Catálogo", uris[0]).also { clip ->
                            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                        }
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(enviar, "Compartir catálogo"))
                }
            } catch (e: Exception) {
                Toast.makeText(context, "No se pudo crear el catálogo", Toast.LENGTH_SHORT).show()
            }
            generando = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Productos", style = MaterialTheme.typography.headlineMedium, color = c.ink)
                // Catálogo: imágenes con foto, nombre y precio de lo que hay en stock (de la categoría elegida)
                BohoButton(
                    if (generando) "Preparando…" else "Catálogo",
                    { if (!generando) dialogoCatalogo = true },
                    relleno = false,
                )
            }
            BohoTextField(busqueda, vm::onBusqueda, "Buscar producto", Modifier.fillMaxWidth())
            // Dos filtros desplegables en una fila: qué mostrar (por defecto "En stock") y en qué orden (por defecto "Recientes")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BohoDesplegable(FiltroProductos.entries.map { it.etiqueta to it }, filtro, vm::onFiltro, Modifier.weight(1f))
                BohoDesplegable(listOf("Recientes" to false, "Más antiguos" to true), ordenAntiguos, vm::onOrdenAntiguos, Modifier.weight(1f))
            }
            FiltroCategoria(categorias, categoriaSel, vm::onCategoria, Modifier.fillMaxWidth(), alAdministrar = { dialogoCategorias = true })
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Ganancia por defecto: ${if (Privacidad.activo) "••" else porcentaje.toString()}%", style = MaterialTheme.typography.labelSmall, color = c.mute)
                TextButton(onClick = { dialogoPorcentaje = true }) {
                    Text("Cambiar", style = MaterialTheme.typography.bodyMedium, color = c.ink)
                }
            }
            if (productos.isEmpty()) {
                Text(
                    if (busqueda.isBlank()) "Aquí aparecerán tus productos. Toca + para agregar el primero."
                    else "No se encontró ningún producto con ese nombre.",
                    style = MaterialTheme.typography.bodyMedium, color = c.mute,
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(productos, key = { it.id }) { p ->
                        ProductoCard(
                            p,
                            alAbrir = { onEditar(p.id) },
                            alMantener = { haptico.performHapticFeedback(HapticFeedbackType.LongPress); VistaPreviaGlobal.producto = p },
                            alSoltar = { VistaPreviaGlobal.producto = null },
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onNuevo,
            containerColor = c.btn, contentColor = c.btnInk,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).semantics { contentDescription = "Agregar producto" },
        ) { Text("+", fontSize = 26.sp) }
    }

    if (dialogoCategorias) {
        CategoriasDialog(
            categorias = categorias,
            conteos = conteos,
            alRenombrar = vm::renombrarCategoria,
            alEliminar = vm::eliminarCategoria,
            alCerrar = { dialogoCategorias = false },
        )
    }

    if (dialogoCatalogo) {
        AlertDialog(
            onDismissRequest = { dialogoCatalogo = false },
            containerColor = c.card,
            title = { Text("Compartir catálogo", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = {
                Column {
                    Text("Varios productos por imagen", style = MaterialTheme.typography.labelSmall, color = c.mute)
                    TextButton(onClick = { dialogoCatalogo = false; compartirCatalogo(true, false) }) { Text("Con precios", color = c.ink) }
                    TextButton(onClick = { dialogoCatalogo = false; compartirCatalogo(false, false) }) { Text("Sin precios", color = c.ink) }
                    Text("Una imagen por producto (máx. $MAX_FICHAS_POR_ENVIO)", style = MaterialTheme.typography.labelSmall, color = c.mute)
                    TextButton(onClick = { dialogoCatalogo = false; compartirCatalogo(true, true) }) { Text("Con precios", color = c.ink) }
                    TextButton(onClick = { dialogoCatalogo = false; compartirCatalogo(false, true) }) { Text("Sin precios", color = c.ink) }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { dialogoCatalogo = false }) { Text("Cancelar", color = c.mute) } },
        )
    }

    if (dialogoPorcentaje) {
        var texto by remember { mutableStateOf(porcentaje.toString()) }
        AlertDialog(
            onDismissRequest = { dialogoPorcentaje = false },
            containerColor = c.card,
            title = { Text("Ganancia por defecto", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = {
                BohoTextField(texto, { texto = it.filter(Char::isDigit).take(4) }, "Porcentaje", keyboardType = KeyboardType.Number, sufijo = "%")
            },
            confirmButton = {
                TextButton(onClick = {
                    texto.toIntOrNull()?.let { vm.cambiarPorcentaje(it) }
                    dialogoPorcentaje = false
                }) { Text("Guardar", color = c.ink) }
            },
            dismissButton = { TextButton(onClick = { dialogoPorcentaje = false }) { Text("Cancelar", color = c.mute) } },
        )
    }
}

@Composable
private fun ProductoCard(p: Producto, alAbrir: () -> Unit, alMantener: () -> Unit, alSoltar: () -> Unit) {
    val c = Boho.colors
    val forma = RoundedCornerShape(14.dp)
    val venta = p.precioVendido ?: p.precioVenta
    val ganancia = venta - p.precioCompra
    val pct = porcentajeGanancia(p.precioCompra, venta)

    Column(
        Modifier.clip(forma).background(c.card, forma).border(1.dp, c.line, forma).pointerInput(p.id) {
            detectTapGestures(
                onPress = { tryAwaitRelease(); alSoltar() },
                onLongPress = { alMantener() },
                onTap = { alAbrir() },
            )
        }
            .semantics { onClick(label = "Abrir ${p.nombre}") { alAbrir(); true } }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FotoImagen(p.fotoPath, p.nombre, Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)), p.nombre.take(1).uppercase())
        Text(p.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
        Text("Compra ${formatSoles(p.precioCompra)} · Venta ${formatSoles(venta, ocultable = false)}", style = MaterialTheme.typography.labelSmall, color = c.mute)
        Text(
            "Ganas ${formatSoles(ganancia)}" + (pct?.let { if (Privacidad.activo) "" else " ($it%)" } ?: ""),
            style = MaterialTheme.typography.labelSmall,
            color = if (ganancia < 0) c.debt else c.ok,
        )
        if (p.enStock) {
            // Días sin venderse; en rojo cuando ya van varias semanas (candidato a rebajar)
            val dias = diasEnStock(p.creadoEn)
            Text(
                textoDiasEnStock(dias),
                style = MaterialTheme.typography.labelSmall,
                color = if (dias >= DIAS_ALERTA_STOCK) c.debt else c.mute,
            )
        }
        val etiquetaEstado = when {
            p.enStock && p.cantidad > 1 -> "En stock · ${p.cantidad} unid."
            p.enStock -> "En stock"
            p.cantidad > 1 -> "Vendido ×${p.cantidad}"
            else -> "Vendido"
        }
        Text(
            etiquetaEstado,
            style = MaterialTheme.typography.labelSmall, color = c.ink,
            modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(c.chip).padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}