package com.boho.vestire.ui.clients

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.core.content.FileProvider
import com.boho.vestire.BohoApplication
import com.boho.vestire.data.EstadoPago
import com.boho.vestire.data.Pago
import com.boho.vestire.data.ProductoConEstado
import com.boho.vestire.data.saldo
import com.boho.vestire.ui.components.AvatarCliente
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.FotoImagen
import com.boho.vestire.ui.components.tarjeta
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.formatFechaHora
import com.boho.vestire.util.formatSoles
import kotlinx.coroutines.launch

@Composable
fun ClienteDetalleScreen(clienteId: Long, onVolver: () -> Unit, onEditar: () -> Unit) {
    val app = LocalContext.current.applicationContext as BohoApplication
    val vm: ClienteDetalleViewModel = viewModel(
        key = "cliente_$clienteId",
        factory = viewModelFactory { initializer { ClienteDetalleViewModel(app.repository, clienteId) } },
    )
    val c = Boho.colors
    val cliente by vm.cliente.collectAsState()
    val productos by vm.productos.collectAsState()
    val pagos by vm.pagos.collectAsState()
    val stock by vm.stock.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var generando by remember { mutableStateOf(false) }

    var pagoNuevo by remember { mutableStateOf(false) }
    var pagoEditando by remember { mutableStateOf<Pago?>(null) }
    var vender by remember { mutableStateOf(false) }
    var productoSel by remember { mutableStateOf<ProductoConEstado?>(null) }

    val cs = cliente
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BohoButton("‹ Clientes", onVolver, relleno = false)
            BohoButton("Editar", onEditar, relleno = false)
        }

        if (cs == null) {
            Text("Cargando…", style = MaterialTheme.typography.bodyMedium, color = c.mute)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AvatarCliente(cs.cliente.nombre, cs.cliente.fotoPath, 64.dp)
                Text(cs.cliente.nombre, style = MaterialTheme.typography.headlineMedium, color = c.ink)
            }

            // Resumen de plata
            Column(Modifier.fillMaxWidth().tarjeta().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilaMonto("Total vendido", formatSoles(cs.totalVendido), c.ink)
                FilaMonto("Pagado", formatSoles(cs.totalPagado), c.ok)
                HorizontalDivider(color = c.line)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Saldo", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Text(
                        if (cs.saldo <= 0) "Al día" else formatSoles(cs.saldo),
                        fontSize = 22.sp, color = if (cs.saldo > 0) c.debt else c.ok,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BohoButton("Registrar pago", { pagoNuevo = true }, Modifier.weight(1f))
                BohoButton("Vender producto", { vender = true }, Modifier.weight(1f), relleno = false)
            }

            // Estado de cuenta: imagen lista para mandar por WhatsApp
            BohoButton(
                if (generando) "Preparando imagen…" else "Compartir estado de cuenta",
                {
                    if (!generando) scope.launch {
                        generando = true
                        try {
                            val archivo = app.estadoCuenta.generar(cs, productos, pagos, c)
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
                            val enviar = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Estado de cuenta · Boho Store\n" +
                                            if (cs.saldo > 0) "Saldo pendiente: ${formatSoles(cs.saldo, ocultable = false)}" else "Estás al día, ¡gracias!",
                                )
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(enviar, "Compartir estado de cuenta"))
                        } catch (e: Exception) {
                            Toast.makeText(context, "No se pudo crear la imagen", Toast.LENGTH_SHORT).show()
                        }
                        generando = false
                    }
                },
                Modifier.fillMaxWidth(), relleno = false,
            )

            // Productos
            Text("Productos", style = MaterialTheme.typography.titleMedium, color = c.ink)
            if (productos.isEmpty()) {
                Text("Todavía no le has vendido nada. Toca \"Vender producto\".", style = MaterialTheme.typography.bodyMedium, color = c.mute)
            }
            productos.forEach { item -> ProductoFila(item) { productoSel = item } }

            // Pagos
            Text("Historial de pagos", style = MaterialTheme.typography.titleMedium, color = c.ink)
            if (pagos.isEmpty()) {
                Text("Aún no hay pagos registrados.", style = MaterialTheme.typography.bodyMedium, color = c.mute)
            }
            pagos.forEach { pago -> PagoFila(pago) { pagoEditando = pago } }
        }
    }

    val saldo = cs?.saldo ?: 0L

    if (pagoNuevo) {
        PagoDialog(
            inicial = null, saldo = saldo, onEliminar = null,
            onGuardar = { monto, nota -> vm.registrarPago(monto, nota); pagoNuevo = false },
            onCerrar = { pagoNuevo = false },
        )
    }
    pagoEditando?.let { pago ->
        PagoDialog(
            inicial = pago, saldo = saldo,
            onGuardar = { monto, nota -> vm.editarPago(pago, monto, nota); pagoEditando = null },
            onEliminar = { vm.eliminarPago(pago); pagoEditando = null },
            onCerrar = { pagoEditando = null },
        )
    }
    if (vender) {
        VenderDialog(
            stock = stock,
            onVender = { producto, precio, cantidad -> vm.vender(producto, precio, cantidad); vender = false },
            onCerrar = { vender = false },
        )
    }
    productoSel?.let { item ->
        ProductoVendidoDialog(
            item = item,
            onCambiarPrecio = { precio -> vm.cambiarPrecioVendido(item.producto, precio); productoSel = null },
            onDevolver = { cantidad -> vm.devolverAStock(item.producto, cantidad); productoSel = null },
            onCerrar = { productoSel = null },
        )
    }
}

@Composable
private fun FilaMonto(etiqueta: String, valor: String, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = Boho.colors.mute)
        Text(valor, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun ProductoFila(item: ProductoConEstado, onClick: () -> Unit) {
    val c = Boho.colors
    val p = item.producto
    val (etiqueta, color) = when (item.estado) {
        EstadoPago.PAGADO -> "Pagado" to c.ok
        EstadoPago.PARCIAL -> "Parcial" to c.ink
        EstadoPago.PENDIENTE -> "Pendiente" to c.debt
    }
    Row(
        Modifier.fillMaxWidth().tarjeta().clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FotoImagen(p.fotoPath, p.nombre, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), p.nombre.take(1).uppercase())
        Column(Modifier.weight(1f)) {
            Text(if (p.cantidad > 1) "${p.nombre} ×${p.cantidad}" else p.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
            Text(
                if (item.estado == EstadoPago.PARCIAL) "Pagado ${formatSoles(item.pagado)} de ${formatSoles(item.precio)}" else formatSoles(item.precio),
                style = MaterialTheme.typography.labelSmall, color = c.mute,
            )
        }
        Text(
            etiqueta, style = MaterialTheme.typography.labelSmall, color = color,
            modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(c.chip).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PagoFila(pago: Pago, onClick: () -> Unit) {
    val c = Boho.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(formatSoles(pago.monto), style = MaterialTheme.typography.titleMedium, color = c.ok)
            pago.nota?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.mute, maxLines = 1) }
        }
        Text(formatFechaHora(pago.fecha), style = MaterialTheme.typography.labelSmall, color = c.mute)
    }
}