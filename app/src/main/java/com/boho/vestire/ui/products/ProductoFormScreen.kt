package com.boho.vestire.ui.products

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boho.vestire.BohoApplication
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.components.DialogoFoto
import com.boho.vestire.ui.components.FotoImagen
import com.boho.vestire.ui.components.rememberFotoPicker
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.DIAS_ALERTA_STOCK
import com.boho.vestire.util.Privacidad
import com.boho.vestire.util.diasEnStock
import com.boho.vestire.util.formatSoles
import com.boho.vestire.util.porcentajeGanancia
import com.boho.vestire.util.solesACentimos
import com.boho.vestire.util.textoDiasEnStock
import kotlinx.coroutines.launch

@Composable
fun ProductoFormScreen(productoId: Long?, onTerminar: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BohoApplication
    val vm: ProductoFormViewModel = viewModel(
        key = "producto_form_${productoId ?: "nuevo"}",
        factory = viewModelFactory {
            initializer { ProductoFormViewModel(app.repository, app.ajustes, productoId, app.applicationContext) }
        },
    )
    val c = Boho.colors
    val s by vm.estado.collectAsState()
    val clientes by vm.clientes.collectAsState()
    val categorias by vm.categorias.collectAsState()
    var dialogoFoto by rememberSaveable { mutableStateOf(false) }
    var dialogoEliminar by rememberSaveable { mutableStateOf(false) }
    var dialogoVender by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var generando by remember { mutableStateOf(false) }
    var indiceFoto by rememberSaveable { mutableStateOf(-1) } // -1 = foto nueva; 0..2 = cambiar esa foto
    val picker = rememberFotoPicker { uri ->
        val i = indiceFoto
        if (i in s.fotos.indices) vm.reemplazarFoto(i, uri) else vm.agregarFoto(uri)
    }

    val compra = solesACentimos(s.compra)
    val venta = solesACentimos(s.venta)

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BohoButton("‹ Volver", onTerminar, relleno = false)
            Text(if (vm.esEdicion) "Editar producto" else "Nuevo producto", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        }

        // Fotos (hasta 3). La primera es la principal y la que se ve en las listas.
        Text("Fotos (${s.fotos.size}/$MAX_FOTOS)", style = MaterialTheme.typography.labelSmall, color = c.mute)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(MAX_FOTOS) { i ->
                val foto = s.fotos.getOrNull(i)
                val habilitada = foto != null || i == s.fotos.size // las vacías se llenan en orden
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FotoImagen(
                        foto, "Foto ${i + 1}",
                        Modifier.fillMaxWidth().aspectRatio(1f).alpha(if (habilitada) 1f else 0.35f)
                            .clip(RoundedCornerShape(14.dp)).border(1.dp, c.line, RoundedCornerShape(14.dp))
                            .clickable(enabled = habilitada) { indiceFoto = if (foto != null) i else -1; dialogoFoto = true }
                            .semantics { contentDescription = if (foto != null) "Cambiar foto ${i + 1}" else "Agregar foto" },
                        inicial = "+",
                    )
                    Text(if (i == 0) "Principal" else "Foto ${i + 1}", style = MaterialTheme.typography.labelSmall, color = c.mute)
                }
            }
        }

        BohoTextField(s.nombre, vm::onNombre, "Nombre del producto", Modifier.fillMaxWidth())
        CampoCategoria(categorias, s.categoriaId, vm::onCategoria, vm::crearCategoria)
        // Unidades iguales (misma prenda y talla). Si son tallas distintas, son productos distintos.
        if (!s.yaVendido) {
            BohoTextField(s.cantidad, vm::onCantidad, "Cantidad (unidades iguales)", Modifier.fillMaxWidth(), KeyboardType.Number)
        }
        if (s.puedeVender && s.creadoEn > 0) {
            val dias = diasEnStock(s.creadoEn)
            val alerta = dias >= DIAS_ALERTA_STOCK
            Text(
                textoDiasEnStock(dias) + if (alerta) " · ¿Hora de rebajarlo?" else "",
                style = MaterialTheme.typography.labelSmall,
                color = if (alerta) c.debt else c.mute,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BohoTextField(s.compra, vm::onCompra, "Precio de compra", Modifier.weight(1f), KeyboardType.Decimal, prefijo = "S/", ocultar = Privacidad.activo)
            BohoTextField(s.porcentaje, vm::onPorcentaje, "Ganancia", Modifier.weight(0.7f), KeyboardType.Number, sufijo = "%", ocultar = Privacidad.activo)
        }
        BohoTextField(s.venta, vm::onVenta, "Precio de venta (puedes cambiarlo)", Modifier.fillMaxWidth(), KeyboardType.Decimal, prefijo = "S/")

        // Ganancia en vivo
        if (compra != null && venta != null) {
            val g = venta - compra
            val pct = porcentajeGanancia(compra, venta)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Ganas ${formatSoles(g)}" + (pct?.let { if (Privacidad.activo) "" else " ($it%)" } ?: ""),
                    style = MaterialTheme.typography.titleMedium, color = if (g < 0) c.debt else c.ok,
                )
                if (venta < compra) {
                    Text("Estás vendiendo por debajo de lo que pagaste.", style = MaterialTheme.typography.labelSmall, color = c.debt)
                }
            }
        }

        s.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.debt) }

        BohoButton("Guardar", { vm.guardar(onTerminar) }, Modifier.fillMaxWidth())
        if (s.puedeVender) BohoButton("Vender a un cliente…", { dialogoVender = true }, Modifier.fillMaxWidth(), relleno = false)
        if (vm.esEdicion) {
            // Imagen con las fotos, el nombre y el precio de venta (sin precio de compra ni % de ganancia)
            BohoButton(
                if (generando) "Preparando imagen…" else "Compartir producto",
                {
                    if (!generando) {
                        if (venta == null) {
                            Toast.makeText(context, "Escribe el precio de venta", Toast.LENGTH_SHORT).show()
                        } else {
                            scope.launch {
                                generando = true
                                try {
                                    val archivo = app.fichaProducto.generar(s.nombre.trim(), venta, s.fotos, c)
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
                                    val enviar = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_TEXT, "${s.nombre.trim()} · ${formatSoles(venta, ocultable = false)}\nBoho Vestire")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(enviar, "Compartir producto"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "No se pudo crear la imagen", Toast.LENGTH_SHORT).show()
                                }
                                generando = false
                            }
                        }
                    }
                },
                Modifier.fillMaxWidth(), relleno = false,
            )
        }
        if (s.yaVendido) {
            Text(
                "Este producto ya está vendido. Cambia su precio o devuélvelo al stock desde el perfil del cliente.",
                style = MaterialTheme.typography.labelSmall, color = c.mute,
            )
        }
        if (vm.esEdicion) BohoButton("Eliminar producto", { dialogoEliminar = true }, Modifier.fillMaxWidth(), relleno = false)
    }

    if (dialogoVender) {
        VenderAClienteDialog(
            clientes = clientes,
            nombreProducto = s.nombre,
            precioCompra = compra ?: 0L,
            precioInicial = venta ?: 0L,
            disponibles = s.disponibles,
            onCrearCliente = vm::crearCliente,
            onVender = { clienteId, precio, cantidad -> dialogoVender = false; vm.vender(clienteId, precio, cantidad, onTerminar) },
            onCerrar = { dialogoVender = false },
        )
    }

    if (dialogoFoto) {
        val i = indiceFoto
        val esPrincipalPosible = i > 0 && i in s.fotos.indices
        DialogoFoto(
            picker = picker,
            tieneFoto = i in s.fotos.indices,
            fotoArchivo = s.fotos.getOrNull(i),
            fotosGaleria = s.fotos,
            indiceInicial = i,
            onQuitar = { vm.quitarFoto(i) },
            onCerrar = { dialogoFoto = false },
            onHacerPrincipal = if (esPrincipalPosible) fun() { vm.hacerPrincipal(i) } else null,
        )
    }

    if (dialogoEliminar) {
        AlertDialog(
            onDismissRequest = { dialogoEliminar = false },
            containerColor = c.card,
            title = { Text("¿Eliminar producto?", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = { Text("Se guardará 7 días en la papelera por si te arrepientes.", style = MaterialTheme.typography.bodyMedium, color = c.ink) },
            confirmButton = {
                TextButton(onClick = { dialogoEliminar = false; vm.eliminar(onTerminar) }) { Text("Eliminar", color = c.debt) }
            },
            dismissButton = { TextButton(onClick = { dialogoEliminar = false }) { Text("Cancelar", color = c.mute) } },
        )
    }
}