package com.boho.vestire.ui.payments

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.boho.vestire.data.MedioPago
import com.boho.vestire.util.Imagenes
import java.io.File

/** Texto ordenado de una cuenta (el * pone negrita en WhatsApp). */
fun textoMedio(m: MedioPago): String = buildString {
    append("*${m.nombre}*")
    if (m.titular.isNotBlank()) append("\nTitular: ${m.titular}")
    if (m.numero.isNotBlank()) append("\nNúmero: ${m.numero}")
    if (!m.cci.isNullOrBlank()) append("\nCCI: ${m.cci}")
}

/** Manda la cuenta: la imagen del QR (si tiene) con los datos como texto. */
fun compartirMedioPago(context: Context, m: MedioPago) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        val qr = m.qrPath?.let { Imagenes.archivo(context, it) }?.takeIf { it.exists() }
        if (qr != null) {
            // se copia a la carpeta temporal para poder compartirla
            val carpeta = File(context.cacheDir, "estados").apply { mkdirs() }
            val copia = File(carpeta, "qr_${m.id}.jpg")
            qr.copyTo(copia, overwrite = true)
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copia))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = "text/plain"
        }
        putExtra(Intent.EXTRA_TEXT, textoMedio(m))
    }
    context.startActivity(Intent.createChooser(intent, "Compartir ${m.nombre}"))
}

/** "Pásame tus cuentas": todas las cuentas activas en un solo mensaje de texto. */
fun compartirTodosLosMedios(context: Context, medios: List<MedioPago>) {
    val activos = medios.filter { it.activo }
    if (activos.isEmpty()) return
    val texto = "Medios de pago · Boho Store\n\n" + activos.joinToString("\n\n") { textoMedio(it) }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir mis cuentas"))
}