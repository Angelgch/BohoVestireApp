package com.boho.vestire.ui.products

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.data.Producto
import com.boho.vestire.data.enStock
import com.boho.vestire.ui.components.BohoChip
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.FotoImagen
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.formatSoles
import com.boho.vestire.util.porcentajeGanancia

@Composable
fun ProductosScreen(onNuevo: () -> Unit, onEditar: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as BohoApplication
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
    var dialogoPorcentaje by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Productos", style = MaterialTheme.typography.headlineMedium, color = c.ink)
            BohoTextField(busqueda, vm::onBusqueda, "Buscar producto", Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FiltroProductos.entries.forEach { f -> BohoChip(f.etiqueta, filtro == f) { vm.onFiltro(f) } }
            }
            FiltroCategoria(categorias, categoriaSel, vm::onCategoria, Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Ganancia por defecto: $porcentaje%", style = MaterialTheme.typography.labelSmall, color = c.mute)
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
                    items(productos, key = { it.id }) { p -> ProductoCard(p) { onEditar(p.id) } }
                }
            }
        }
        FloatingActionButton(
            onClick = onNuevo,
            containerColor = c.btn, contentColor = c.btnInk,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).semantics { contentDescription = "Agregar producto" },
        ) { Text("+", fontSize = 26.sp) }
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
private fun ProductoCard(p: Producto, onClick: () -> Unit) {
    val c = Boho.colors
    val forma = RoundedCornerShape(14.dp)
    val venta = p.precioVendido ?: p.precioVenta
    val ganancia = venta - p.precioCompra
    val pct = porcentajeGanancia(p.precioCompra, venta)

    Column(
        Modifier.clip(forma).background(c.card, forma).border(1.dp, c.line, forma).clickable(onClick = onClick).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FotoImagen(p.fotoPath, p.nombre, Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)), p.nombre.take(1).uppercase())
        Text(p.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
        Text("Compra ${formatSoles(p.precioCompra)} · Venta ${formatSoles(venta)}", style = MaterialTheme.typography.labelSmall, color = c.mute)
        Text(
            "Ganas ${formatSoles(ganancia)}" + (pct?.let { " ($it%)" } ?: ""),
            style = MaterialTheme.typography.labelSmall,
            color = if (ganancia < 0) c.debt else c.ok,
        )
        Text(
            if (p.enStock) "En stock" else "Vendido",
            style = MaterialTheme.typography.labelSmall, color = c.ink,
            modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(c.chip).padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}