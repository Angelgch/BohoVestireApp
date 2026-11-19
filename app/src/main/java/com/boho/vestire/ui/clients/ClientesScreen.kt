package com.boho.vestire.ui.clients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.saldo
import com.boho.vestire.ui.components.AvatarCliente
import com.boho.vestire.ui.components.BohoChip
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.tarjeta
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.formatSoles

@Composable
fun ClientesScreen(onNuevo: () -> Unit, onAbrir: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as BohoApplication
    val vm: ClientesViewModel = viewModel(factory = viewModelFactory { initializer { ClientesViewModel(app.repository) } })
    val c = Boho.colors
    val clientes by vm.clientes.collectAsState()
    val busqueda by vm.busqueda.collectAsState()
    val filtro by vm.filtro.collectAsState()
    val porCobrar by vm.porCobrar.collectAsState()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Clientes", style = MaterialTheme.typography.headlineMedium, color = c.ink)
            Text("Por cobrar en total: ${formatSoles(porCobrar)}", style = MaterialTheme.typography.labelSmall, color = c.mute)
            BohoTextField(busqueda, vm::onBusqueda, "Buscar cliente", Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FiltroClientes.entries.forEach { f -> BohoChip(f.etiqueta, filtro == f) { vm.onFiltro(f) } }
            }
            if (clientes.isEmpty()) {
                Text(
                    if (busqueda.isBlank() && filtro == FiltroClientes.TODOS) "Aquí aparecerán tus clientes. Toca + para agregar el primero."
                    else "No hay clientes que coincidan.",
                    style = MaterialTheme.typography.bodyMedium, color = c.mute,
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(clientes, key = { it.cliente.id }) { cs -> ClienteFila(cs) { onAbrir(cs.cliente.id) } }
                }
            }
        }
        FloatingActionButton(
            onClick = onNuevo,
            containerColor = c.btn, contentColor = c.btnInk,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).semantics { contentDescription = "Agregar cliente" },
        ) { Text("+", fontSize = 26.sp) }
    }
}

@Composable
private fun ClienteFila(cs: ClienteConSaldo, onClick: () -> Unit) {
    val c = Boho.colors
    val saldo = cs.saldo
    val (texto, color) = when {
        cs.totalVendido == 0L && cs.totalPagado == 0L -> "Sin compras" to c.mute
        saldo > 0 -> "Debe ${formatSoles(saldo)}" to c.debt
        saldo == 0L -> "Al día" to c.ok
        else -> "Saldo a favor ${formatSoles(-saldo)}" to c.ok
    }
    Row(
        Modifier.fillMaxWidth().tarjeta().clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AvatarCliente(cs.cliente.nombre, cs.cliente.fotoPath, 48.dp)
        Column(Modifier.weight(1f)) {
            Text(cs.cliente.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
            Text(texto, style = MaterialTheme.typography.labelSmall, color = color)
        }
        Text("›", fontSize = 22.sp, color = c.mute)
    }
}