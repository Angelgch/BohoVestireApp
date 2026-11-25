package com.boho.vestire.ui.payments

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import com.boho.vestire.BohoApplication
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoChip
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.DialogoFoto
import com.boho.vestire.ui.components.rememberFotoPicker
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.Imagenes

@Composable
fun MedioPagoFormScreen(medioId: Long?, onTerminar: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BohoApplication
    val vm: MedioPagoFormViewModel = viewModel(
        key = "medio_form_${medioId ?: "nuevo"}",
        factory = viewModelFactory { initializer { MedioPagoFormViewModel(app.repository, medioId, app.applicationContext) } },
    )
    val c = Boho.colors
    val s by vm.estado.collectAsState()
    var dialogoFoto by rememberSaveable { mutableStateOf(false) }
    var dialogoEliminar by rememberSaveable { mutableStateOf(false) }
    val picker = rememberFotoPicker { vm.fotoDesdeUri(it) }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BohoButton("‹ Volver", onTerminar, relleno = false)
            Text(if (vm.esEdicion) "Editar cuenta" else "Nueva cuenta", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        }

        // 1) Tipo
        Text("Tipo", style = MaterialTheme.typography.labelSmall, color = c.mute)
        TipoMedio.entries.chunked(3).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { t -> BohoChip(t.etiqueta, s.tipo == t.clave) { vm.onTipo(t.clave) } }
            }
        }
        if (s.tipo == TipoMedio.OTRO.clave) {
            BohoTextField(s.nombre, vm::onNombre, "Nombre (ej. Mercado Pago)", Modifier.fillMaxWidth())
        }

        // 2) Foto del QR
        Text("Código QR (opcional)", style = MaterialTheme.typography.labelSmall, color = c.mute)
        Box(
            Modifier.fillMaxWidth(0.6f).aspectRatio(1f).align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, c.line, RoundedCornerShape(16.dp))
                .clickable { dialogoFoto = true }
                .semantics { contentDescription = "Subir o cambiar el código QR" },
            contentAlignment = Alignment.Center,
        ) {
            val qr = s.qr
            if (qr != null) {
                AsyncImage(
                    model = Imagenes.archivo(context, qr), contentDescription = "Código QR",
                    contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp),
                )
            } else {
                Text(
                    "Toca para subir el QR\n(captura de tu galería)", style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF676767), textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp),
                )
            }
        }

        // 3) Datos
        BohoTextField(s.titular, vm::onTitular, "Titular (nombre de la cuenta)", Modifier.fillMaxWidth())
        BohoTextField(s.numero, vm::onNumero, "Número de celular o de cuenta", Modifier.fillMaxWidth(), KeyboardType.Phone)
        BohoTextField(s.cci, vm::onCci, "CCI (opcional)", Modifier.fillMaxWidth(), KeyboardType.Number)

        s.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.debt) }
        BohoButton("Guardar", { vm.guardar(onTerminar) }, Modifier.fillMaxWidth())
        if (vm.esEdicion) BohoButton("Eliminar cuenta", { dialogoEliminar = true }, Modifier.fillMaxWidth(), relleno = false)
    }

    if (dialogoFoto) {
        DialogoFoto(
            picker, tieneFoto = s.qr != null, onQuitar = vm::quitarFoto,
            onCerrar = { dialogoFoto = false }, fotoArchivo = s.qr,
        )
    }

    if (dialogoEliminar) {
        AlertDialog(
            onDismissRequest = { dialogoEliminar = false },
            containerColor = c.card,
            title = { Text("¿Eliminar esta cuenta?", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = { Text("Se borra definitivamente. Si solo quieres dejar de compartirla, apágala con el interruptor en la lista.", style = MaterialTheme.typography.bodyMedium, color = c.ink) },
            confirmButton = { TextButton(onClick = { dialogoEliminar = false; vm.eliminar(onTerminar) }) { Text("Eliminar", color = c.debt) } },
            dismissButton = { TextButton(onClick = { dialogoEliminar = false }) { Text("Cancelar", color = c.mute) } },
        )
    }
}