package com.boho.vestire.excel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Periodo
import com.boho.vestire.data.calcularResumen
import com.boho.vestire.util.Imagenes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.math.min

/** Junta los datos, arma el libro de Excel y lo deja como archivo temporal listo para compartir. */
class ExportadorExcel(private val context: Context, private val repo: BohoRepository) {

    suspend fun exportar(tipo: TipoExportacion): File = withContext(Dispatchers.IO) {
        val datos = DatosExport(
            productos = repo.productosActivos().first(),
            clientes = repo.clientesConSaldo().first(),
            pagos = repo.pagosActivos().first(),
        )
        val libro = construirLibro(tipo, datos, FotosMiniatura { nombre -> miniatura(nombre) })
        val carpeta = File(context.cacheDir, "exportaciones").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val archivo = File(carpeta, "boho_${tipo.nombreArchivo}_${LocalDate.now()}.xlsx")
        FileOutputStream(archivo).use { libro.escribir(it) }
        archivo
    }

    /** Excel de los gráficos del período elegido (un mes, un año o la semana), con sus datos y su gráfico. */
    suspend fun exportarGraficos(periodo: Periodo, desplazamiento: Int): File = withContext(Dispatchers.IO) {
        val productos = repo.productosActivos().first()
        val pagos = repo.pagosActivos().first()
        val clientes = repo.clientesConSaldo().first()
        val resumen = calcularResumen(periodo, desplazamiento, productos, pagos, clientes.associate { it.cliente.id to it.cliente.nombre })
        val libro = construirLibroGraficos(resumen, productos, pagos, clientes)
        val carpeta = File(context.cacheDir, "exportaciones").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val etiqueta = resumen.titulo.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val archivo = File(carpeta, "boho_graficos_$etiqueta.xlsx")
        FileOutputStream(archivo).use { libro.escribir(it) }
        archivo
    }

    /** Foto cuadrada de 160 px (~10-15 KB) para que el Excel no pese cientos de MB. */
    private fun miniatura(nombre: String, lado: Int = 160): ByteArray? {
        return try {
            val archivo = Imagenes.archivo(context, nombre)
            if (!archivo.exists()) return null

            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(archivo.path, medidas)
            var muestreo = 1
            while (min(medidas.outWidth, medidas.outHeight) / muestreo > lado * 2) muestreo *= 2

            val bitmap = BitmapFactory.decodeFile(archivo.path, BitmapFactory.Options().apply { inSampleSize = muestreo })
                ?: return null
            val corte = min(bitmap.width, bitmap.height)
            val cuadrado = Bitmap.createBitmap(bitmap, (bitmap.width - corte) / 2, (bitmap.height - corte) / 2, corte, corte)
            val pequena = Bitmap.createScaledBitmap(cuadrado, lado, lado, true)
            val salida = ByteArrayOutputStream()
            pequena.compress(Bitmap.CompressFormat.JPEG, 75, salida)
            salida.toByteArray()
        } catch (e: Exception) {
            null // si una foto falla, esa fila queda sin imagen pero el Excel se genera igual
        }
    }
}