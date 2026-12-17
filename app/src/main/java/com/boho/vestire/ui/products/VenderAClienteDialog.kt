package com.boho.vestire.ui.products

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.saldo
import com.boho.vestire.ui.components.AvatarCliente
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.centimosATexto
import com.boho.vestire.util.formatSoles
import com.boho.vestire.util.solesACentimos

private enum class PasoVenta { LISTA, NUEVO, PRECIO }

/** "Vender a…": elegir cliente (o crear uno nuevo en el momento), poner el precio final y vender. */
@Composable
fun VenderAClienteDialog(
    clientes: List<ClienteConSaldo>,
    nombreProducto: String,
    precioCompra: Long,
    precioInicial: Long,
    disponibles: Int,
    onCrearCliente: (String, (Long) -> Unit) -> Unit,
    onVender: (clienteId: Long, precio: Long, cantidad: Int) -> Unit,
    onCerrar: () -> Unit,
) {
    val c = Boho.colors
    var paso by remember { mutableStateOf(PasoVenta.LISTA) }
    var busqueda by remember { mutableStateOf("") }
    var nombreNuevo by remember { mutableStateOf("") }
    var clienteId by remember { mutableStateOf(0L) }
    var clienteNombre by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf(if (precioInicial > 0) centimosATexto(precioInicial) else "") }
    var cantidadTxt by remember { mutableStateOf("1") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth().heightIn(max = 560.dp)
                .clip(RoundedCornerShape(20.dp)).background(c.card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (paso) {
                PasoVenta.LISTA -> {
                    Text("Vender ${nombreProducto.ifBlank { "producto" }} a…", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    BohoTextField(busqueda, { busqueda = it }, "Buscar cliente", Modifier.fillMaxWidth())
                    BohoButton("+ Cliente nuevo", { nombreNuevo = busqueda; error = null; paso = PasoVenta.NUEVO }, Modifier.fillMaxWidth(), relleno = false)
                    val lista = clientes.filter { busqueda.isBlank() || it.cliente.nombre.contains(busqueda.trim(), ignoreCase = true) }
                    if (lista.isEmpty()) {
                        Text(
                            if (clientes.isEmpty()) "Aún no tienes clientes. Crea el primero con el botón de arriba." else "Sin resultados.",
                            style = MaterialTheme.typography.bodyMedium, color = c.mute,
                        )
                    }
                    LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(lista, key = { it.cliente.id }) { cs ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(10.dp))
                                    .clickable { clienteId = cs.cliente.id; clienteNombre = cs.cliente.nombre; error = null; paso = PasoVenta.PRECIO }
                                    .padding(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AvatarCliente(cs.cliente.nombre, cs.cliente.fotoPath, 44.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(cs.cliente.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
                                    Text(
                                        if (cs.saldo > 0) "Debe ${formatSoles(cs.saldo)}" else "Al día",
                                        style = MaterialTheme.typography.labelSmall, color = if (cs.saldo > 0) c.debt else c.ok,
                                    )
                                }
                            }
                        }
                    }
                    BohoButton("Cancelar", onCerrar, Modifier.fillMaxWidth(), relleno = false)
                }

                PasoVenta.NUEVO -> {
                    Text("Cliente nuevo", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    BohoTextField(nombreNuevo, { nombreNuevo = it; error = null }, "Nombre del cliente", Modifier.fillMaxWidth())
                    error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.debt) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BohoButton("Atrás", { paso = PasoVenta.LISTA }, Modifier.weight(1f), relleno = false)
                        BohoButton("Crear", {
                            val nombre = nombreNuevo.trim()
                            if (nombre.isEmpty()) {
                                error = "Escribe el nombre"
                            } else {
                                onCrearCliente(nombre) { id ->
                                    clienteId = id
                                    clienteNombre = nombre
                                    paso = PasoVenta.PRECIO
                                }
                            }
                        }, Modifier.weight(1f))
                    }
                }

                PasoVenta.PRECIO -> {
                    Text("Vender a $clienteNombre", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Text("Lo compraste a ${formatSoles(precioCompra)}.", style = MaterialTheme.typography.labelSmall, color = c.mute)
                    BohoTextField(precio, { precio = it; error = null }, "Precio al que se lo vendes (c/u)", Modifier.fillMaxWidth(), KeyboardType.Decimal, prefijo = "S/")
                    if (disponibles > 1) {
                        BohoTextField(
                            cantidadTxt, { cantidadTxt = it.filter(Char::isDigit).take(4); error = null },
                            "Cantidad a vender (hay $disponibles)", Modifier.fillMaxWidth(), KeyboardType.Number,
                        )
                    }
                    val p = solesACentimos(precio)
                    if (p != null && p < precioCompra) {
                        Text("Estás vendiendo por debajo de lo que pagaste.", style = MaterialTheme.typography.labelSmall, color = c.debt)
                    }
                    error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.debt) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BohoButton("Atrás", { paso = PasoVenta.LISTA }, Modifier.weight(1f), relleno = false)
                        BohoButton("Vender", {
                            val n = if (disponibles > 1) (cantidadTxt.toIntOrNull() ?: 0) else 1
                            if (p == null || p < 0) error = "Escribe el precio de venta"
                            else if (n < 1 || n > disponibles) error = "Puedes vender de 1 a $disponibles"
                            else onVender(clienteId, p, n)
                        }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}