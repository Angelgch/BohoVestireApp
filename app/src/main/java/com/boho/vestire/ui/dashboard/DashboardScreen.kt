package com.boho.vestire.ui.dashboard

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.saldo
import com.boho.vestire.ui.clients.PagoDialog
import com.boho.vestire.ui.components.AvatarCliente
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.GraficoBarras
import com.boho.vestire.ui.components.IconoOjo
import com.boho.vestire.ui.components.LeyendaBarras
import com.boho.vestire.ui.components.tarjeta
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.Privacidad
import com.boho.vestire.util.formatSoles
import com.boho.vestire.util.respaldoVencido
import com.boho.vestire.util.textoUltimoRespaldo

@Composable
fun DashboardScreen(
    onNuevoProducto: () -> Unit,
    onNuevoCliente: () -> Unit,
    onAbrirCliente: (Long) -> Unit,
    onIrARespaldo: () -> Unit,
    onIrAContrasena: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as BohoApplication
    val vm: DashboardViewModel = viewModel(factory = viewModelFactory { initializer { DashboardViewModel(app.repository) } })
    val c = Boho.colors
    val d by vm.datos.collectAsState()
    val ultimoRespaldo by app.ajustes.ultimoRespaldo.collectAsState()
    val claveInicial = remember { app.credenciales.claveInicial }
    var elegirCliente by remember { mutableStateOf(false) }
    var clientePago by remember { mutableStateOf<ClienteConSaldo?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Hola,", style = MaterialTheme.typography.labelSmall, color = c.mute)
                Text("Gin Admin", style = MaterialTheme.typography.headlineMedium, color = c.ink)
            }
            // Modo privado: oculta todos los montos de la app
            OutlinedIconButton(
                onClick = { app.ajustes.setModoPrivado(!Privacidad.activo) },
                modifier = Modifier.size(44.dp).semantics {
                    contentDescription = if (Privacidad.activo) "Mostrar montos" else "Ocultar montos"
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.ink),
            ) { IconoOjo(tachado = Privacidad.activo, color = c.ink) }
        }

        // Aviso semanal de respaldo (solo si ya hay datos y pasaron 7 días o nunca se hizo)
        if (respaldoVencido(ultimoRespaldo) && (d.clientes.isNotEmpty() || d.invertidoStock > 0)) {
            Column(
                Modifier.fillMaxWidth().tarjeta().clickable(onClick = onIrARespaldo).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Toca hacer tu respaldo semanal", style = MaterialTheme.typography.titleMedium, color = c.debt)
                Text(
                    "Último respaldo: ${textoUltimoRespaldo(ultimoRespaldo)}. Toca aquí para hacerlo.",
                    style = MaterialTheme.typography.labelSmall, color = c.mute,
                )
            }
        }

        // Mientras siga la contraseña de fábrica, se avisa que la cambie
        if (claveInicial) {
            Column(
                Modifier.fillMaxWidth().tarjeta().clickable(onClick = onIrAContrasena).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Cambia tu contraseña inicial", style = MaterialTheme.typography.titleMedium, color = c.debt)
                Text(
                    "Todavía usas la contraseña de fábrica. Toca aquí para poner una tuya.",
                    style = MaterialTheme.typography.labelSmall, color = c.mute,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaDato("Por cobrar", d.porCobrar, c.debt, Modifier.weight(1f))
            TarjetaDato("Cobrado este mes", d.cobradoMes, c.ok, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaDato("Invertido en stock", d.invertidoStock, c.ink, Modifier.weight(1f))
            TarjetaDato("Ganancia este mes", d.gananciaMes, if (d.gananciaMes < 0) c.debt else c.ink, Modifier.weight(1f))
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BohoButton("+ Producto", onNuevoProducto, Modifier.weight(1f), relleno = false)
                BohoButton("+ Cliente", onNuevoCliente, Modifier.weight(1f), relleno = false)
            }
            BohoButton("Registrar pago", { elegirCliente = true }, Modifier.fillMaxWidth())
        }

        Column(Modifier.fillMaxWidth().tarjeta().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Gastado vs cobrado · este mes", style = MaterialTheme.typography.titleMedium, color = c.ink)
            GraficoBarras(d.barrasMes)
            LeyendaBarras()
        }

        Text("Quién te debe", style = MaterialTheme.typography.titleMedium, color = c.ink)
        if (d.deudores.isEmpty()) {
            Text("Nadie te debe nada por ahora.", style = MaterialTheme.typography.bodyMedium, color = c.mute)
        }
        d.deudores.forEach { cs ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable { onAbrirCliente(cs.cliente.id) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(cs.cliente.nombre, style = MaterialTheme.typography.bodyMedium, color = c.ink, maxLines = 1, modifier = Modifier.weight(1f))
                Text(formatSoles(cs.saldo), style = MaterialTheme.typography.titleMedium, color = c.debt)
            }
        }
    }

    if (elegirCliente) {
        ElegirClienteDialog(
            clientes = d.clientes,
            onElegir = { clientePago = it; elegirCliente = false },
            onCerrar = { elegirCliente = false },
        )
    }
    clientePago?.let { cs ->
        PagoDialog(
            inicial = null, saldo = cs.saldo, onEliminar = null,
            onGuardar = { monto, nota -> vm.registrarPago(cs.cliente.id, monto, nota); clientePago = null },
            onCerrar = { clientePago = null },
        )
    }
}

@Composable
private fun TarjetaDato(titulo: String, valor: Long, colorValor: Color, modifier: Modifier) {
    val c = Boho.colors
    Column(modifier.tarjeta().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelSmall, color = c.mute)
        Text(formatSoles(valor), style = MaterialTheme.typography.headlineMedium, color = colorValor)
    }
}

/** Para "Registrar pago" desde Inicio: primero se elige el cliente. */
@Composable
private fun ElegirClienteDialog(clientes: List<ClienteConSaldo>, onElegir: (ClienteConSaldo) -> Unit, onCerrar: () -> Unit) {
    val c = Boho.colors
    var busqueda by remember { mutableStateOf("") }
    val lista = clientes.filter { busqueda.isBlank() || it.cliente.nombre.contains(busqueda.trim(), ignoreCase = true) }

    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth().heightIn(max = 560.dp)
                .clip(RoundedCornerShape(20.dp)).background(c.card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("¿Quién te pagó?", style = MaterialTheme.typography.titleMedium, color = c.ink)
            BohoTextField(busqueda, { busqueda = it }, "Buscar cliente", Modifier.fillMaxWidth())
            if (lista.isEmpty()) {
                Text(
                    if (clientes.isEmpty()) "Aún no tienes clientes." else "Sin resultados.",
                    style = MaterialTheme.typography.bodyMedium, color = c.mute,
                )
            }
            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(lista, key = { it.cliente.id }) { cs ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(10.dp)).clickable { onElegir(cs) }.padding(4.dp),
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
    }
}