package com.boho.vestire.estado

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.boho.vestire.R
import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.EstadoPago
import com.boho.vestire.data.Pago
import com.boho.vestire.data.ProductoConEstado
import com.boho.vestire.data.saldo
import com.boho.vestire.ui.theme.BohoColors
import com.boho.vestire.util.Imagenes
import com.boho.vestire.util.formatFechaHora
import com.boho.vestire.util.formatSoles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

/**
 * Dibuja el "estado de cuenta" de un cliente como una imagen PNG lista para mandar por WhatsApp.
 * Usa los colores del estilo que esté activo. Siempre muestra los montos reales (aunque el modo privado esté activado).
 */
class GeneradorEstadoCuenta(private val context: Context) {

    suspend fun generar(
        cliente: ClienteConSaldo,
        productos: List<ProductoConEstado>,
        pagos: List<Pago>,
        colores: BohoColors,
    ): File = withContext(Dispatchers.Default) {
        val plantilla = Plantilla(context, cliente, productos, pagos, colores)
        val alto = plantilla.dibujar(null) // 1.ª pasada: solo mide cuánto va a medir la imagen
        val bitmap = Bitmap.createBitmap(ANCHO, alto, Bitmap.Config.ARGB_8888)
        plantilla.dibujar(Canvas(bitmap)) // 2.ª pasada: dibuja de verdad

        val carpeta = File(context.cacheDir, "estados").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val nombre = Normalizer.normalize(cliente.cliente.nombre, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "cliente" }
        val archivo = File(carpeta, "estado_${nombre}_${LocalDate.now()}.png")
        FileOutputStream(archivo).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        archivo
    }

    companion object {
        const val ANCHO = 1080
        const val MARGEN = 64
        const val MAX_PRODUCTOS = 40
        const val MAX_PAGOS = 15
    }
}

private class Plantilla(
    private val context: Context,
    private val cliente: ClienteConSaldo,
    private val productos: List<ProductoConEstado>,
    private val pagos: List<Pago>,
    colores: BohoColors,
) {
    private val colFondo = colores.bg.toArgb()
    private val colTarjeta = colores.card.toArgb()
    private val colTexto = colores.ink.toArgb()
    private val colSuave = colores.mute.toArgb()
    private val colLinea = colores.line.toArgb()
    private val colChip = colores.chip.toArgb()
    private val colOk = colores.ok.toArgb()
    private val colDeuda = colores.debt.toArgb()

    private fun fuente(id: Int): Typeface = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT
    private val ligera = fuente(R.font.montserrat_light)
    private val normal = fuente(R.font.montserrat_regular)
    private val negrita = fuente(R.font.montserrat_semibold)

    private fun pincel(tamano: Float, color: Int, tipo: Typeface, alinear: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = tamano; this.color = color; typeface = tipo; textAlign = alinear
        }

    private val pMarca = pincel(46f, colTexto, ligera)
    private val pSub = pincel(28f, colSuave, normal)
    private val pFecha = pincel(26f, colSuave, normal, Paint.Align.RIGHT)
    private val pNombre = pincel(46f, colTexto, negrita)
    private val pInicial = pincel(56f, colSuave, negrita, Paint.Align.CENTER)
    private val pEtiqueta = pincel(28f, colSuave, normal)
    private val pValor = pincel(32f, colTexto, negrita, Paint.Align.RIGHT)
    private val pSaldoEtq = pincel(34f, colTexto, negrita)
    private val pSaldo = pincel(54f, colTexto, negrita, Paint.Align.RIGHT)
    private val pSeccion = pincel(34f, colTexto, negrita)
    private val pProducto = pincel(30f, colTexto, negrita)
    private val pPrecio = pincel(30f, colTexto, normal, Paint.Align.RIGHT)
    private val pEstado = pincel(26f, colTexto, normal)
    private val pPago = pincel(30f, colOk, negrita, Paint.Align.RIGHT)
    private val pPie = pincel(24f, colSuave, normal, Paint.Align.CENTER)

    private val trazo = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pBitmap = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val logo: Bitmap? by lazy { BitmapFactory.decodeResource(context.resources, R.drawable.logo_boho) }

    private fun dinero(v: Long) = formatSoles(v, ocultable = false)
    private fun recortar(texto: String, p: TextPaint, max: Float) =
        TextUtils.ellipsize(texto, p, max, TextUtils.TruncateAt.END).toString()

    /** Foto cuadrada del archivo guardado, o null si no hay. */
    private fun foto(nombre: String?, lado: Int): Bitmap? {
        if (nombre == null) return null
        return try {
            val archivo = Imagenes.archivo(context, nombre)
            if (!archivo.exists()) return null
            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(archivo.path, medidas)
            var muestreo = 1
            while (min(medidas.outWidth, medidas.outHeight) / muestreo > lado * 2) muestreo *= 2
            val bmp = BitmapFactory.decodeFile(archivo.path, BitmapFactory.Options().apply { inSampleSize = muestreo })
                ?: return null
            val corte = min(bmp.width, bmp.height)
            Bitmap.createBitmap(bmp, (bmp.width - corte) / 2, (bmp.height - corte) / 2, corte, corte)
        } catch (e: Exception) {
            null
        }
    }

    private fun imagenRedondeada(c: Canvas, bmp: Bitmap, x: Float, y: Float, lado: Float, radio: Float) {
        val area = RectF(x, y, x + lado, y + lado)
        val forma = Path().apply { addRoundRect(area, radio, radio, Path.Direction.CW) }
        c.save()
        c.clipPath(forma)
        c.drawBitmap(bmp, null, area, pBitmap)
        c.restore()
    }

    private fun recuadroConInicial(c: Canvas, x: Float, y: Float, lado: Float, radio: Float, inicial: String) {
        trazo.style = Paint.Style.FILL
        trazo.color = colChip
        c.drawRoundRect(RectF(x, y, x + lado, y + lado), radio, radio, trazo)
        c.drawText(inicial, x + lado / 2, y + lado / 2 + 20f, pInicial)
    }

    private fun linea(c: Canvas?, y: Float, color: Int, desde: Float = MARGEN.toFloat(), hasta: Float = (ANCHO - MARGEN).toFloat()) {
        if (c == null) return
        trazo.style = Paint.Style.STROKE
        trazo.strokeWidth = 2f
        trazo.color = color
        c.drawLine(desde, y, hasta, y, trazo)
    }

    /** Dibuja todo y devuelve el alto final. Con `c = null` solo calcula el alto. */
    fun dibujar(c: Canvas?): Int {
        val izq = MARGEN.toFloat()
        val der = (ANCHO - MARGEN).toFloat()
        val ancho = der - izq
        var y = MARGEN.toFloat()
        c?.drawColor(colFondo)

        // ---------- Encabezado ----------
        if (c != null) logo?.let { imagenRedondeada(c, it, izq, y, 112f, 28f) }
        c?.drawText("BOHO.store", izq + 140f, y + 50f, pMarca)
        c?.drawText("Estado de cuenta", izq + 140f, y + 96f, pSub)
        c?.drawText(
            LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-PE"))),
            der, y + 50f, pFecha,
        )
        y += 112f + 40f
        linea(c, y, colLinea)
        y += 44f

        // ---------- Cliente ----------
        val avatar = 120f
        if (c != null) {
            val bmp = foto(cliente.cliente.fotoPath, 240)
            if (bmp != null) {
                imagenRedondeada(c, bmp, izq, y, avatar, avatar / 2)
            } else {
                trazo.style = Paint.Style.FILL
                trazo.color = colChip
                c.drawCircle(izq + avatar / 2, y + avatar / 2, avatar / 2, trazo)
                c.drawText(cliente.cliente.nombre.take(1).uppercase(), izq + avatar / 2, y + avatar / 2 + 20f, pInicial)
            }
        }
        c?.drawText(recortar(cliente.cliente.nombre, pNombre, ancho - avatar - 32f), izq + avatar + 32f, y + 72f, pNombre)
        y += avatar + 48f

        // ---------- Resumen de plata ----------
        val altoTarjeta = 300f
        if (c != null) {
            val caja = RectF(izq, y, der, y + altoTarjeta)
            trazo.style = Paint.Style.FILL; trazo.color = colTarjeta
            c.drawRoundRect(caja, 28f, 28f, trazo)
            trazo.style = Paint.Style.STROKE; trazo.strokeWidth = 2f; trazo.color = colLinea
            c.drawRoundRect(caja, 28f, 28f, trazo)
        }
        c?.drawText("Total vendido", izq + 40f, y + 84f, pEtiqueta)
        pValor.color = colTexto
        c?.drawText(dinero(cliente.totalVendido), der - 40f, y + 84f, pValor)
        c?.drawText("Pagado", izq + 40f, y + 148f, pEtiqueta)
        pValor.color = colOk
        c?.drawText(dinero(cliente.totalPagado), der - 40f, y + 148f, pValor)
        linea(c, y + 184f, colLinea, izq + 40f, der - 40f)
        val saldo = cliente.saldo
        val (saldoTexto, saldoColor) = when {
            saldo > 0 -> dinero(saldo) to colDeuda
            saldo == 0L -> "Al día" to colOk
            else -> "A favor ${dinero(-saldo)}" to colOk
        }
        c?.drawText("Saldo pendiente", izq + 40f, y + 252f, pSaldoEtq)
        pSaldo.color = saldoColor
        c?.drawText(saldoTexto, der - 40f, y + 256f, pSaldo)
        y += altoTarjeta + 56f

        // ---------- Productos ----------
        c?.drawText("Productos", izq, y + 34f, pSeccion)
        y += 70f
        if (productos.isEmpty()) {
            c?.drawText("Todavía no hay productos registrados.", izq, y + 30f, pEtiqueta)
            y += 70f
        }
        val lado = 96f
        productos.take(GeneradorEstadoCuenta.MAX_PRODUCTOS).forEach { item ->
            val p = item.producto
            if (c != null) {
                val bmp = foto(p.fotoPath, 192)
                if (bmp != null) imagenRedondeada(c, bmp, izq, y, lado, 20f)
                else recuadroConInicial(c, izq, y, lado, 20f, p.nombre.take(1).uppercase())
            }
            val precio = dinero(item.precio)
            val disponible = ancho - lado - 28f - pPrecio.measureText(precio) - 24f
            c?.drawText(recortar(if (p.cantidad > 1) "${p.nombre} ×${p.cantidad}" else p.nombre, pProducto, disponible), izq + lado + 28f, y + 38f, pProducto)
            c?.drawText(precio, der, y + 38f, pPrecio)
            val (textoEstado, colorEstado) = when (item.estado) {
                EstadoPago.PAGADO -> "Pagado" to colOk
                EstadoPago.PARCIAL -> "Parcial · pagado ${dinero(item.pagado)} de ${dinero(item.precio)}" to colTexto
                EstadoPago.PENDIENTE -> "Pendiente" to colDeuda
            }
            pEstado.color = colorEstado
            c?.drawText(textoEstado, izq + lado + 28f, y + 82f, pEstado)
            y += lado + 20f
            linea(c, y - 8f, colLinea)
            y += 14f
        }
        if (productos.size > GeneradorEstadoCuenta.MAX_PRODUCTOS) {
            c?.drawText("y ${productos.size - GeneradorEstadoCuenta.MAX_PRODUCTOS} productos más", izq, y + 30f, pEtiqueta)
            y += 56f
        }

        // ---------- Pagos ----------
        y += 30f
        c?.drawText("Pagos recibidos", izq, y + 34f, pSeccion)
        y += 70f
        if (pagos.isEmpty()) {
            c?.drawText("Aún no hay pagos registrados.", izq, y + 30f, pEtiqueta)
            y += 64f
        }
        pagos.take(GeneradorEstadoCuenta.MAX_PAGOS).forEach { pago ->
            c?.drawText(formatFechaHora(pago.fecha), izq, y + 34f, pEtiqueta)
            c?.drawText(dinero(pago.monto), der, y + 36f, pPago)
            y += 64f
        }
        if (pagos.size > GeneradorEstadoCuenta.MAX_PAGOS) {
            c?.drawText("y ${pagos.size - GeneradorEstadoCuenta.MAX_PAGOS} pagos anteriores", izq, y + 30f, pEtiqueta)
            y += 56f
        }

        // ---------- Pie ----------
        y += 24f
        linea(c, y, colLinea)
        y += 60f
        c?.drawText("Gracias por tu confianza · Boho Store", ANCHO / 2f, y, pPie)
        return (y + MARGEN).toInt()
    }

    private companion object {
        const val MARGEN = GeneradorEstadoCuenta.MARGEN
        const val ANCHO = GeneradorEstadoCuenta.ANCHO
    }
}