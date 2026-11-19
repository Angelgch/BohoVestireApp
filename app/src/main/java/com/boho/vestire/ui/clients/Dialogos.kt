package com.boho.vestire.ui.clients

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.boho.vestire.data.EstadoPago
import com.boho.vestire.data.Pago
import com.boho.vestire.data.Producto
import com.boho.vestire.data.ProductoConEstado
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.FotoImagen
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.centimosATexto
import com.boho.vestire.util.formatSoles
import com.boho.vestire.util.solesACentimos

/** Registrar un pago nuevo (inicial = null) o editar uno existente. */
@Composable
fun PagoDialog(
    inicial: Pago?,
    saldo: Long,
    onGuardar: (monto: Long, nota: String) -> Unit,
    onEliminar: (() -> Unit)?,
    onCerrar: () -> Unit,
) {
    val c = Boho.colors
    var monto by remember { mutableStateOf(inicial?.let { centimosATexto(it.monto) } ?: "") }
    var nota by remember { mutableStateOf(inicial?.nota ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val montoCent = solesACentimos(monto)

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = c.card,
        title = { Text(if (inicial == null) "Registrar pago" else "Editar pago", style = MaterialTheme.typography.titleMedium, color = c.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BohoTextField(monto, { monto = it; error = null }, "Monto que pagó", Modifier.fillMaxWidth(), KeyboardType.Decimal, prefijo = "S/")
                BohoTextField(nota, { nota = it }, "Nota (opcional)", Modifier.fillMaxWidth())
                if (inicial == null && montoCent != null && montoCent > saldo) {
                    Text("Es más que el saldo actual (${formatSoles(saldo)}).", style = MaterialTheme.typography.labelSmall, color = c.debt)
                }
                error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.debt) }
                if (onEliminar != null) {
                    TextButton(onClick = onEliminar) { Text("Eliminar este pago", color = c.debt) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (montoCent == null || montoCent <= 0) error = "Escribe un monto mayor a 0" else onGuardar(montoCent, nota)
            }) { Text("Guardar", color = c.ink) }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar", color = c.mute) } },
    )
}

/** Elegir un producto del stock y ponerle el precio final al que se lo vende al cliente. */
@Composable
fun VenderDialog(stock: List<Producto>, onVender: (Producto, Long) -> Unit, onCerrar: () -> Unit) {
    val c = Boho.colors
    var busqueda by remember { mutableStateOf("") }
    var elegido by remember { mutableStateOf<Producto?>(null) }
    var precio by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth().heightIn(max = 560.dp)
                .clip(RoundedCornerShape(20.dp)).background(c.card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val e = elegido
            if (e == null) {
                Text("Vender producto", style = MaterialTheme.typography.titleMedium, color = c.ink)
                BohoTextField(busqueda, { busqueda = it }, "Buscar en tu stock", Modifier.fillMaxWidth())
                val lista = stock.filter { busqueda.isBlank() || it.nombre.contains(busqueda.trim(), ignoreCase = true) }
                if (lista.isEmpty()) {
                    Text(
                        if (stock.isEmpty()) "No tienes productos en stock." else "Sin resultados.",
                        style = MaterialTheme.typography.bodyMedium, color = c.mute,
                    )
                }
                LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(lista, key = { it.id }) { p ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(10.dp))
                                .clickable { elegido = p; precio = centimosATexto(p.precioVenta) }.padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FotoImagen(p.fotoPath, p.nombre, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), p.nombre.take(1).uppercase())
                            Column(Modifier.weight(1f)) {
                                Text(p.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
                                Text(formatSoles(p.precioVenta), style = MaterialTheme.typography.labelSmall, color = c.mute)
                            }
                        }
                    }
                }
                BohoButton("Cancelar", onCerrar, Modifier.fillMaxWidth(), relleno = false)
            } else {
                Text(e.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink)
                Text("Lo compraste a ${formatSoles(e.precioCompra)}.", style = MaterialTheme.typography.labelSmall, color = c.mute)
                BohoTextField(precio, { precio = it; error = null }, "Precio al que se lo vendes", Modifier.fillMaxWidth(), KeyboardType.Decimal, prefijo = "S/")
                val p = solesACentimos(precio)
                if (p != null && p < e.precioCompra) {
                    Text("Estás vendiendo por debajo de lo que pagaste.", style = MaterialTheme.typography.labelSmall, color = c.debt)
                }
                error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.debt) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BohoButton("Atrás", { elegido = null }, Modifier.weight(1f), relleno = false)
                    BohoButton("Vender", {
                        if (p == null || p < 0) error = "Escribe el precio de venta" else onVender(e, p)
                    }, Modifier.weight(1f))
                }
            }
        }
    }
}

/** Opciones de un producto ya vendido: cambiar el precio o devolverlo al stock. */
@Composable
fun ProductoVendidoDialog(
    item: ProductoConEstado,
    onCambiarPrecio: (Long) -> Unit,
    onDevolver: () -> Unit,
    onCerrar: () -> Unit,
) {
    val c = Boho.colors
    var precio by remember { mutableStateOf(centimosATexto(item.precio)) }
    var error by remember { mutableStateOf<String?>(null) }
    val estado = when (item.estado) {
        EstadoPago.PAGADO -> "Pagado"
        EstadoPago.PARCIAL -> "Parcial: ${formatSoles(item.pagado)} de ${formatSoles(item.precio)}"
        EstadoPago.PENDIENTE -> "Pendiente de pago"
    }
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = c.card,
        title = { Text(item.producto.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(estado, style = MaterialTheme.typography.labelSmall, color = c.mute)
                BohoTextField(precio, { precio = it; error = null }, "Precio vendido", Modifier.fillMaxWidth(), KeyboardType.Decimal, prefijo = "S/")
                error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.debt) }
                TextButton(onClick = onDevolver) { Text("Devolver al stock", color = c.debt) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = solesACentimos(precio)
                if (p == null || p < 0) error = "Escribe un precio válido" else onCambiarPrecio(p)
            }) { Text("Guardar precio", color = c.ink) }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cerrar", color = c.mute) } },
    )
}