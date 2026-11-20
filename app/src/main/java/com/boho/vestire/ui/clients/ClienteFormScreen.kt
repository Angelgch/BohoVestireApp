package com.boho.vestire.ui.clients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.ui.components.AvatarCliente
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.DialogoFoto
import com.boho.vestire.ui.components.rememberFotoPicker
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.formatSoles

@Composable
fun ClienteFormScreen(clienteId: Long?, onTerminar: () -> Unit, onEliminado: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BohoApplication
    val vm: ClienteFormViewModel = viewModel(
        key = "cliente_form_${clienteId ?: "nuevo"}",
        factory = viewModelFactory { initializer { ClienteFormViewModel(app.repository, clienteId, app.applicationContext) } },
    )
    val c = Boho.colors
    val s by vm.estado.collectAsState()
    var dialogoFoto by rememberSaveable { mutableStateOf(false) }
    var dialogoEliminar by rememberSaveable { mutableStateOf(false) }
    val picker = rememberFotoPicker { vm.fotoDesdeUri(it) }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BohoButton("‹ Volver", onTerminar, relleno = false)
            Text(if (vm.esEdicion) "Editar cliente" else "Nuevo cliente", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        }

        AvatarCliente(
            s.nombre.ifBlank { "+" }, s.fotoArchivo, 120.dp,
            Modifier.clickable { dialogoFoto = true }.semantics { contentDescription = "Agregar o cambiar foto del cliente" },
        )
        Text("Toca la foto para cambiarla (opcional)", style = MaterialTheme.typography.labelSmall, color = c.mute)

        BohoTextField(s.nombre, vm::onNombre, "Nombre del cliente", Modifier.fillMaxWidth())
        s.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.debt) }

        BohoButton("Guardar", { vm.guardar(onTerminar) }, Modifier.fillMaxWidth())
        if (vm.esEdicion) BohoButton("Eliminar cliente", { dialogoEliminar = true }, Modifier.fillMaxWidth(), relleno = false)
    }

    if (dialogoFoto) {
        DialogoFoto(
            picker, tieneFoto = s.fotoArchivo != null, onQuitar = vm::quitarFoto,
            onCerrar = { dialogoFoto = false }, fotoArchivo = s.fotoArchivo,
        )
    }

    if (dialogoEliminar) {
        AlertDialog(
            onDismissRequest = { dialogoEliminar = false },
            containerColor = c.card,
            title = { Text("¿Eliminar cliente?", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = {
                Text(
                    (if (s.saldo > 0) "Este cliente todavía debe ${formatSoles(s.saldo)}. " else "") +
                            "Se guardará 7 días en la papelera junto con sus pagos.",
                    style = MaterialTheme.typography.bodyMedium, color = c.ink,
                )
            },
            confirmButton = {
                TextButton(onClick = { dialogoEliminar = false; vm.eliminar(onEliminado) }) { Text("Eliminar", color = c.debt) }
            },
            dismissButton = { TextButton(onClick = { dialogoEliminar = false }) { Text("Cancelar", color = c.mute) } },
        )
    }
}