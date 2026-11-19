package com.boho.vestire.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boho.vestire.data.Barra
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.formatSoles
import kotlin.math.abs

/** Barras dobles por tramo: gastado (bar1) y cobrado (bar2). */
@Composable
fun GraficoBarras(barras: List<Barra>, modifier: Modifier = Modifier, alto: Dp = 120.dp) {
    val c = Boho.colors
    val maximo = (barras.maxOfOrNull { maxOf(it.gastado, it.cobrado) } ?: 1L).coerceAtLeast(1L)
    val descripcion = "Gráfico de barras. Gastado ${formatSoles(barras.sumOf { it.gastado })}, cobrado ${formatSoles(barras.sumOf { it.cobrado })}."

    Row(modifier.fillMaxWidth().semantics { contentDescription = descripcion }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        barras.forEach { b ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    Modifier.fillMaxWidth().height(alto),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BarraSimple(b.gastado, maximo, alto, c.bar1, Modifier.weight(1f))
                    BarraSimple(b.cobrado, maximo, alto, c.bar2, Modifier.weight(1f))
                }
                Text(b.etiqueta, fontSize = 10.sp, color = c.mute, maxLines = 1)
            }
        }
    }
}

@Composable
private fun BarraSimple(valor: Long, maximo: Long, alto: Dp, color: Color, modifier: Modifier) {
    val altura = if (valor <= 0) 0.dp else (alto * (valor.toFloat() / maximo)).coerceAtLeast(3.dp)
    Box(modifier.height(altura).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(color))
}

@Composable
fun LeyendaBarras(modifier: Modifier = Modifier) {
    val c = Boho.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c.bar1))
            Text("Gastado", style = MaterialTheme.typography.labelSmall, color = c.mute)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c.bar2))
            Text("Cobrado", style = MaterialTheme.typography.labelSmall, color = c.mute)
        }
    }
}

/** Lista con barra horizontal proporcional (para "ganancia por producto", "quién debe más", etc.). */
@Composable
fun RankingBarras(items: List<Pair<String, Long>>, colorBarra: Color, modifier: Modifier = Modifier) {
    val c = Boho.colors
    val maximo = (items.maxOfOrNull { abs(it.second) } ?: 1L).coerceAtLeast(1L)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (nombre, valor) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(nombre, style = MaterialTheme.typography.bodyMedium, color = c.ink, maxLines = 1, modifier = Modifier.weight(1f))
                    Text(formatSoles(valor), style = MaterialTheme.typography.titleMedium, color = if (valor < 0) c.debt else c.ink)
                }
                Box(
                    Modifier.fillMaxWidth((abs(valor).toFloat() / maximo).coerceIn(0.02f, 1f)).height(8.dp)
                        .clip(RoundedCornerShape(4.dp)).background(if (valor < 0) c.debt else colorBarra),
                )
            }
        }
    }
}