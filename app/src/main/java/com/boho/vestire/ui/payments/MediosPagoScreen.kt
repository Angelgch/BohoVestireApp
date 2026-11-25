package com.boho.vestire.ui.payments

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import com.boho.vestire.BohoApplication
import com.boho.vestire.data.MedioPago
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.FotoImagen
import com.boho.vestire.ui.components.VisorFoto
import com.boho.vestire.ui.components.tarjeta
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.Imagenes

@Composable
fun MediosPagoScreen(onNuevo: () -> Unit, onEditar: (Long) -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BohoApplication
    val vm: MediosPagoViewModel = viewModel(factory = viewModelFactory { initializer { MediosPagoViewModel(app.repository) } })
    val c = Boho.colors
    val medios by vm.medios.collectAsState()
    var qrEnGrande by remember { mutableStateOf<String?>(null) }

    fun copiar(texto: String) {
        val portapapeles = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        portapapeles.setPrimaryClip(ClipData.newPlainText("cuenta", texto))
        Toast.makeText(context, "Copiado", Toast.LENGTH_SHORT).show()
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text("Medios de pago", style = MaterialTheme.typography.headlineMedium, color = c.ink) }
            item {
                Text(
                    "Guarda aquí tus cuentas para que tus clientes te paguen, y compártelas con un toque.",
                    style = MaterialTheme.typography.labelSmall, color = c.mute,
                )
            }
            if (medios.any { it.activo }) {
                item {
                    BohoButton("Compartir todas mis cuentas", { compartirTodosLosMedios(context, medios) }, Modifier.fillMaxWidth(), relleno = false)
                }
            }
            if (medios.isEmpty()) {
                item { Text("Aún no tienes cuentas. Toca + para agregar la primera.", style = MaterialTheme.typography.bodyMedium, color = c.mute) }
            }
            items(medios, key = { it.id }) { m ->
                TarjetaMedio(
                    m,
                    alCopiar = ::copiar,
                    alVerQr = { qrEnGrande = it },
                    alCompartir = { compartirMedioPago(context, m) },
                    alEditar = { onEditar(m.id) },
                    alCambiarActivo = { vm.cambiarActivo(m, it) },
                )
            }
        }
        FloatingActionButton(
            onClick = onNuevo,
            containerColor = c.btn, contentColor = c.btnInk,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).semantics { contentDescription = "Agregar medio de pago" },
        ) { Text("+", fontSize = 26.sp) }
    }

    qrEnGrande?.let { VisorFoto(listOf(it)) { qrEnGrande = null } }
}

@Composable
private fun TarjetaMedio(
    m: MedioPago,
    alCopiar: (String) -> Unit,
    alVerQr: (String) -> Unit,
    alCompartir: () -> Unit,
    alEditar: () -> Unit,
    alCambiarActivo: (Boolean) -> Unit,
) {
    val c = Boho.colors
    val context = LocalContext.current
    val tipo = TipoMedio.desde(m.tipo)
    val qr = m.qrPath

    Column(
        Modifier.fillMaxWidth().tarjeta().alpha(if (m.activo) 1f else 0.55f).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InsigniaMedio(tipo, m.nombre)
            Column(Modifier.weight(1f)) {
                Text(m.nombre, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
                Text(if (m.activo) "Activo" else "Oculto", style = MaterialTheme.typography.labelSmall, color = c.mute)
            }
            Switch(
                checked = m.activo, onCheckedChange = alCambiarActivo,
                colors = SwitchDefaults.colors(checkedTrackColor = c.btn, checkedThumbColor = c.btnInk),
            )
        }

        // Recuadro del QR (blanco para que se escanee bien). Sin QR, se muestra el nombre.
        if (qr != null) {
            Box(
                Modifier.fillMaxWidth(0.62f).aspectRatio(1f).align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, c.line, RoundedCornerShape(16.dp))
                    .clickable { alVerQr(qr) }
                    .semantics { contentDescription = "Código QR de ${m.nombre}. Toca para verlo en grande" },
            ) {
                AsyncImage(
                    model = Imagenes.archivo(context, qr), contentDescription = null,
                    contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp),
                )
            }
            Text(
                "Toca el QR para verlo en grande", style = MaterialTheme.typography.labelSmall, color = c.mute,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        } else {
            FotoImagen(
                null, m.nombre,
                Modifier.fillMaxWidth(0.62f).aspectRatio(1f).align(Alignment.CenterHorizontally).clip(RoundedCornerShape(16.dp)),
                inicial = m.nombre,
            )
        }

        FilaDato("Titular", m.titular, alCopiar)
        FilaDato("Número", m.numero, alCopiar)
        FilaDato("CCI", m.cci, alCopiar)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BohoButton("Compartir", alCompartir, Modifier.weight(1f))
            BohoButton("Editar", alEditar, Modifier.weight(1f), relleno = false)
        }
    }
}

@Composable
private fun FilaDato(etiqueta: String, valor: String?, alCopiar: (String) -> Unit) {
    if (valor.isNullOrBlank()) return
    val c = Boho.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = c.mute)
            Text(valor, style = MaterialTheme.typography.titleMedium, color = c.ink)
        }
        TextButton(onClick = { alCopiar(valor) }) { Text("Copiar", color = c.ink) }
    }
}