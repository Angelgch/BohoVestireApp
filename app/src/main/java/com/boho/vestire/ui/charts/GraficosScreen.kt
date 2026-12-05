package com.boho.vestire.ui.charts

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.data.NOMBRES_MESES
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoDesplegable
import com.boho.vestire.ui.components.GraficoBarras
import com.boho.vestire.ui.components.LeyendaBarras
import com.boho.vestire.ui.components.RankingBarras
import com.boho.vestire.ui.components.tarjeta
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.formatSoles
import kotlinx.coroutines.launch

@Composable
fun GraficosScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as BohoApplication
    val vm: GraficosViewModel = viewModel(factory = viewModelFactory { initializer { GraficosViewModel(app.repository) } })
    val c = Boho.colors
    val scope = rememberCoroutineScope()
    val anio by vm.anio.collectAsState()
    val mes by vm.mes.collectAsState()
    val anios by vm.anios.collectAsState()
    val gananciaPor by vm.gananciaPor.collectAsState()
    val ordenDeuda by vm.ordenDeuda.collectAsState()
    val resumen by vm.resumen.collectAsState()
    val deudores by vm.deudores.collectAsState()
    var exportando by remember { mutableStateOf(false) }

    // Filtro de mes: "esta semana" (solo en el año actual), todos los meses, y los 12 meses
    val opcionesMes = buildList {
        if (anio == vm.anioActual) add("Esta semana" to -1)
        add("Todos los meses" to 0)
        NOMBRES_MESES.forEachIndexed { i, nombre -> add(nombre to i + 1) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Gráficos", style = MaterialTheme.typography.headlineMedium, color = c.ink)
            // Excel con los datos y el gráfico del período elegido
            BohoButton(
                if (exportando) "Preparando…" else "Excel",
                {
                    if (!exportando) scope.launch {
                        exportando = true
                        try {
                            val (periodo, desplazamiento) = vm.periodoElegido()
                            val archivo = app.exportador.exportarGraficos(periodo, desplazamiento)
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
                            val enviar = Intent(Intent.ACTION_SEND).apply {
                                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "Boho Store · Gráficos")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(enviar, "Enviar Excel de gráficos"))
                        } catch (e: Exception) {
                            Toast.makeText(context, "No se pudo crear el Excel", Toast.LENGTH_SHORT).show()
                        }
                        exportando = false
                    }
                },
                relleno = false,
            )
        }

        // Los dos filtros trabajan juntos: mes + año
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BohoDesplegable(opcionesMes, mes, vm::setMes, Modifier.weight(1.6f))
            BohoDesplegable(anios.map { it.toString() to it }, anio, vm::setAnio, Modifier.weight(1f))
        }

        val r = resumen
        if (r == null) {
            Text("Cargando…", style = MaterialTheme.typography.bodyMedium, color = c.mute)
            return@Column
        }

        Text(r.titulo, style = MaterialTheme.typography.titleMedium, color = c.ink)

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

        // ---------- Ganancias por producto o por cliente (del período elegido) ----------
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Ganancias por", style = MaterialTheme.typography.titleMedium, color = c.ink)
            BohoDesplegable(
                listOf("Producto" to GananciaPor.PRODUCTO, "Cliente" to GananciaPor.CLIENTE),
                gananciaPor, vm::setGananciaPor, Modifier.weight(1f),
            )
        }
        Text("Ganancia de lo que vendiste en este período", style = MaterialTheme.typography.labelSmall, color = c.mute)
        val ganancias = if (gananciaPor == GananciaPor.PRODUCTO) r.porProducto else r.porCliente
        if (ganancias.isEmpty()) {
            Text("No hay ventas en este período.", style = MaterialTheme.typography.bodyMedium, color = c.mute)
        } else {
            RankingBarras(ganancias, c.bar3)
        }

        // ---------- Clientes: quién debe más / quién debe menos ----------
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Clientes", style = MaterialTheme.typography.titleMedium, color = c.ink)
            BohoDesplegable(
                listOf("Quién debe más" to OrdenDeuda.MAS, "Quién debe menos" to OrdenDeuda.MENOS),
                ordenDeuda, vm::setOrdenDeuda, Modifier.weight(1f),
            )
        }
        Text("Saldo pendiente de hoy", style = MaterialTheme.typography.labelSmall, color = c.mute)
        if (deudores.isEmpty()) {
            Text("Nadie te debe nada por ahora.", style = MaterialTheme.typography.bodyMedium, color = c.mute)
        } else {
            RankingBarras(deudores, c.debt)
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