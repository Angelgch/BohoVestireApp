package com.boho.vestire.ui.charts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.data.Periodo
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoChip
import com.boho.vestire.ui.components.GraficoBarras
import com.boho.vestire.ui.components.LeyendaBarras
import com.boho.vestire.ui.components.RankingBarras
import com.boho.vestire.ui.components.tarjeta
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.formatSoles

@Composable
fun GraficosScreen() {
    val app = LocalContext.current.applicationContext as BohoApplication
    val vm: GraficosViewModel = viewModel(factory = viewModelFactory { initializer { GraficosViewModel(app.repository) } })
    val c = Boho.colors
    val periodo by vm.periodo.collectAsState()
    val desp by vm.desplazamiento.collectAsState()
    val vista by vm.vista.collectAsState()
    val resumen by vm.resumen.collectAsState()
    val deudores by vm.deudores.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Gráficos", style = MaterialTheme.typography.headlineMedium, color = c.ink)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Periodo.entries.forEach { p -> BohoChip(p.etiqueta, periodo == p) { vm.setPeriodo(p) } }
        }

        val r = resumen
        if (r == null) {
            Text("Cargando…", style = MaterialTheme.typography.bodyMedium, color = c.mute)
            return@Column
        }

        // Navegador de períodos: ‹ Noviembre 2026 ›
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            BohoButton("‹", vm::anterior, relleno = false)
            Text(r.titulo, style = MaterialTheme.typography.titleMedium, color = c.ink)
            if (desp < 0) BohoButton("›", vm::siguiente, relleno = false) else Spacer(Modifier.width(64.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Resumen("Gastado", r.totalGastado, c.ink, Modifier.weight(1f))
            Resumen("Cobrado", r.totalCobrado, c.ok, Modifier.weight(1f))
            Resumen("Ganancia", r.ganancia, if (r.ganancia < 0) c.debt else c.ink, Modifier.weight(1f))
        }

        Column(Modifier.fillMaxWidth().tarjeta().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Gastado vs cobrado", style = MaterialTheme.typography.titleMedium, color = c.ink)
            GraficoBarras(r.barras)
            LeyendaBarras()
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VistaRanking.entries.forEach { v -> BohoChip(v.etiqueta, vista == v) { vm.setVista(v) } }
        }

        val (items, nota, color) = when (vista) {
            VistaRanking.PRODUCTO -> Triple(r.porProducto, "Ganancia de lo que vendiste en este período", c.bar3)
            VistaRanking.CLIENTE -> Triple(r.porCliente, "Ganancia de lo que vendiste en este período", c.bar3)
            VistaRanking.DEUDA -> Triple(deudores, "Saldo pendiente de hoy", c.debt)
        }
        Text(nota, style = MaterialTheme.typography.labelSmall, color = c.mute)
        if (items.isEmpty()) {
            Text(
                if (vista == VistaRanking.DEUDA) "Nadie te debe nada por ahora." else "No hay ventas en este período.",
                style = MaterialTheme.typography.bodyMedium, color = c.mute,
            )
        } else {
            RankingBarras(items, color)
        }
    }
}

@Composable
private fun Resumen(titulo: String, valor: Long, colorValor: Color, modifier: Modifier) {
    Column(modifier.tarjeta().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelSmall, color = Boho.colors.mute)
        Text(formatSoles(valor), style = MaterialTheme.typography.titleMedium, color = colorValor)
    }
}