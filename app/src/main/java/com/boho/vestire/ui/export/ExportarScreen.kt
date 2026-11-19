package com.boho.vestire.ui.export

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import com.boho.vestire.BohoApplication
import com.boho.vestire.excel.TipoExportacion
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.tarjeta
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.reiniciarApp
import com.boho.vestire.util.respaldoVencido
import com.boho.vestire.util.textoUltimoRespaldo
import kotlinx.coroutines.launch

@Composable
fun ExportarScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as BohoApplication
    val scope = rememberCoroutineScope()
    val c = Boho.colors
    val ultimo by app.ajustes.ultimoRespaldo.collectAsState()
    var ocupado by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var porRestaurar by remember { mutableStateOf<android.net.Uri?>(null) }

    val guardarComo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            ocupado = true
            mensaje = app.respaldos.guardarEn(uri)
            ocupado = false
        }
    }
    val elegirArchivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) porRestaurar = uri
    }

    // Genera el Excel y abre el menú de compartir (WhatsApp, Drive, correo, guardar en archivos...)
    val exportar: (TipoExportacion) -> Unit = { tipo ->
        scope.launch {
            ocupado = true
            mensaje = null
            try {
                val archivo: File = app.exportador.exportar(tipo)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
                val enviar = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Boho Vestire · ${tipo.nombreArchivo}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(enviar, "Enviar Excel"))
            } catch (e: Exception) {
                mensaje = "No se pudo exportar: ${e.message}"
            }
            ocupado = false
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Exportar y respaldo", style = MaterialTheme.typography.headlineMedium, color = c.ink)

        Column(Modifier.fillMaxWidth().tarjeta().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Respaldo", style = MaterialTheme.typography.titleMedium, color = c.ink)
            Text(
                "Todo está guardado solo en este celular. Si se pierde o se resetea, sin respaldo se pierde todo. " +
                        "Haz uno una vez por semana y guárdalo en Drive o mándalo por WhatsApp.",
                style = MaterialTheme.typography.bodyMedium, color = c.ink,
            )
            Text(
                "Último respaldo: ${textoUltimoRespaldo(ultimo)}",
                style = MaterialTheme.typography.titleMedium,
                color = if (respaldoVencido(ultimo)) c.debt else c.ok,
            )

            BohoButton("Crear respaldo y compartir", {
                scope.launch {
                    ocupado = true
                    try {
                        val zip = app.respaldos.crearArchivo()
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zip)
                        val enviar = Intent(Intent.ACTION_SEND).apply {
                            type = "application/zip"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Respaldo Boho Vestire")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(enviar, "Enviar respaldo"))
                        app.ajustes.marcarRespaldoHecho()
                        mensaje = null
                    } catch (e: Exception) {
                        mensaje = "No se pudo crear el respaldo: ${e.message}"
                    }
                    ocupado = false
                }
            }, Modifier.fillMaxWidth())
            BohoButton("Guardar respaldo en el celular", { guardarComo.launch(app.respaldos.nombreSugerido()) }, Modifier.fillMaxWidth(), relleno = false)
            BohoButton("Restaurar respaldo", { elegirArchivo.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth(), relleno = false)

            if (ocupado) CircularProgressIndicator(color = c.ink)
            mensaje?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.ink) }
        }

        Column(Modifier.fillMaxWidth().tarjeta().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Exportar a Excel", style = MaterialTheme.typography.titleMedium, color = c.ink)
            Text(
                "Se genera un archivo de Excel con las fotos incluidas y se abre el menú para enviarlo o guardarlo.",
                style = MaterialTheme.typography.bodyMedium, color = c.mute,
            )
            BohoButton("Exportar productos", { exportar(TipoExportacion.PRODUCTOS) }, Modifier.fillMaxWidth(), relleno = false)
            BohoButton("Exportar clientes y sus listas", { exportar(TipoExportacion.CLIENTES) }, Modifier.fillMaxWidth(), relleno = false)
            BohoButton("Exportar pagos", { exportar(TipoExportacion.PAGOS) }, Modifier.fillMaxWidth(), relleno = false)
            BohoButton("Exportar todo (Excel completo)", { exportar(TipoExportacion.TODO) }, Modifier.fillMaxWidth())
            if (ocupado) CircularProgressIndicator(color = c.ink)
        }
    }

    porRestaurar?.let { uri ->
        AlertDialog(
            onDismissRequest = { porRestaurar = null },
            containerColor = c.card,
            title = { Text("¿Restaurar este respaldo?", style = MaterialTheme.typography.titleMedium, color = c.ink) },
            text = {
                Text(
                    "Se reemplazará TODO lo que hay ahora en la app (productos, clientes, pagos y fotos) por lo que trae el respaldo. La app se reiniciará.",
                    style = MaterialTheme.typography.bodyMedium, color = c.ink,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    porRestaurar = null
                    scope.launch {
                        ocupado = true
                        val error = app.respaldos.restaurar(uri)
                        ocupado = false
                        if (error == null) reiniciarApp(context) else mensaje = error
                    }
                }) { Text("Restaurar", color = c.debt) }
            },
            dismissButton = { TextButton(onClick = { porRestaurar = null }) { Text("Cancelar", color = c.mute) } },
        )
    }
}