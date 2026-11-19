package com.boho.vestire.ui.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.ui.components.AvatarCliente
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.FotoImagen
import com.boho.vestire.ui.components.tarjeta
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.diasRestantesPapelera
import com.boho.vestire.util.formatFechaHora
import com.boho.vestire.util.formatSoles

@Composable
fun PapeleraScreen() {
    val app = LocalContext.current.applicationContext as BohoApplication
    val vm: PapeleraViewModel = viewModel(factory = viewModelFactory { initializer { PapeleraViewModel(app.repository) } })
    val c = Boho.colors
    val d by vm.datos.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Papelera", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        Text(
            "Lo que borres se guarda 7 días y después se elimina para siempre.",
            style = MaterialTheme.typography.labelSmall, color = c.mute,
        )
        if (d.vacia) {
            Text("La papelera está vacía.", style = MaterialTheme.typography.bodyMedium, color = c.mute)
        }

        if (d.clientes.isNotEmpty()) Text("Clientes", style = MaterialTheme.typography.titleMedium, color = c.ink)
        d.clientes.forEach { cli ->
            FilaPapelera(
                titulo = cli.nombre,
                detalle = textoDias(cli.eliminadoEn),
                onRestaurar = { vm.restaurarCliente(cli.id) },
            ) { AvatarCliente(cli.nombre, cli.fotoPath, 48.dp) }
        }

        if (d.productos.isNotEmpty()) Text("Productos", style = MaterialTheme.typography.titleMedium, color = c.ink)
        d.productos.forEach { p ->
            FilaPapelera(
                titulo = p.nombre,
                detalle = textoDias(p.eliminadoEn),
                onRestaurar = { vm.restaurarProducto(p.id) },
            ) { FotoImagen(p.fotoPath, p.nombre, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), p.nombre.take(1).uppercase()) }
        }

        if (d.pagos.isNotEmpty()) Text("Pagos", style = MaterialTheme.typography.titleMedium, color = c.ink)
        d.pagos.forEach { (pago, cliente) ->
            FilaPapelera(
                titulo = "${formatSoles(pago.monto)} · $cliente",
                detalle = "Del ${formatFechaHora(pago.fecha)} · ${textoDias(pago.eliminadoEn)}",
                onRestaurar = { vm.restaurarPago(pago.id) },
            ) { }
        }
    }
}

private fun textoDias(eliminadoEn: Long?): String {
    val dias = diasRestantesPapelera(eliminadoEn ?: return "")
    return when (dias) {
        0 -> "Se borra hoy"
        1 -> "Se borra en 1 día"
        else -> "Se borra en $dias días"
    }
}

@Composable
private fun FilaPapelera(titulo: String, detalle: String, onRestaurar: () -> Unit, inicio: @Composable () -> Unit) {
    val c = Boho.colors
    Row(
        Modifier.fillMaxWidth().tarjeta().padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        inicio()
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 2)
            Text(detalle, style = MaterialTheme.typography.labelSmall, color = c.mute)
        }
        BohoButton("Restaurar", onRestaurar, relleno = false)
    }
}