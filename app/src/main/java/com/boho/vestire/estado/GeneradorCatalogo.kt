package com.boho.vestire.estado

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.boho.vestire.R
import com.boho.vestire.data.Producto
import com.boho.vestire.ui.theme.BohoColors
import com.boho.vestire.util.Imagenes
import com.boho.vestire.util.formatSoles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

/**
 * Catálogo para mandar por WhatsApp: una imagen por cada 6 productos, con su foto principal, nombre y precio de venta.
 * No incluye precios de compra ni % de ganancia.
 */
class GeneradorCatalogo(private val context: Context) {

    suspend fun generar(titulo: String, productos: List<Producto>, colores: BohoColors, conPrecios: Boolean = true): List<File> =
        withContext(Dispatchers.Default) {
            val paginas = productos.take(MAX_PRODUCTOS).chunked(POR_PAGINA)
            val carpeta = File(context.cacheDir, "estados").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            paginas.mapIndexed { i, grupo ->
                val pagina = Pagina(context, titulo, grupo, i + 1, paginas.size, colores, conPrecios)
                val alto = pagina.dibujar(null) // 1.ª pasada: mide
                val bitmap = Bitmap.createBitmap(ANCHO, alto, Bitmap.Config.ARGB_8888)
                pagina.dibujar(Canvas(bitmap)) // 2.ª pasada: dibuja
                val archivo = File(carpeta, "catalogo_${i + 1}_de_${paginas.size}.png")
                FileOutputStream(archivo).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
                archivo
            }
        }

    companion object {
        const val ANCHO = 1080
        const val MARGEN = 64
        const val POR_PAGINA = 6
        const val MAX_PRODUCTOS = 48
    }
}

private class Pagina(
    private val context: Context,
    private val titulo: String,
    private val productos: List<Producto>,
    private val numero: Int,
    private val total: Int,
    colores: BohoColors,
    private val conPrecios: Boolean,
) {
    private val colFondo = colores.bg.toArgb()
    private val colTexto = colores.ink.toArgb()
    private val colSuave = colores.mute.toArgb()
    private val colLinea = colores.line.toArgb()
    private val colChip = colores.chip.toArgb()

    private fun fuente(id: Int): Typeface = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT
    private val ligera = fuente(R.font.montserrat_light)
    private val normal = fuente(R.font.montserrat_regular)
    private val negrita = fuente(R.font.montserrat_semibold)

    private fun pincel(tam: Float, color: Int, tipo: Typeface, alinear: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = tam; this.color = color; typeface = tipo; textAlign = alinear }

    private val pMarca = pincel(46f, colTexto, ligera)
    private val pSub = pincel(28f, colSuave, normal)
    private val pFecha = pincel(26f, colSuave, normal, Paint.Align.RIGHT)
    private val pNombre = pincel(30f, colTexto, negrita)
    private val pPrecio = pincel(40f, colTexto, negrita)
    private val pInicial = pincel(96f, colSuave, negrita, Paint.Align.CENTER)
    private val pPie = pincel(24f, colSuave, normal, Paint.Align.CENTER)

    private val trazo = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pBitmap = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val logo: Bitmap? by lazy { BitmapFactory.decodeResource(context.resources, R.drawable.logo_boho) }

    private fun cargar(nombreArchivo: String?): Bitmap? {
        if (nombreArchivo == null) return null
        return try {
            val f = Imagenes.archivo(context, nombreArchivo)
            if (!f.exists()) return null
            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, medidas)
            var muestreo = 1
            while (max(medidas.outWidth, medidas.outHeight) / muestreo > 1400) muestreo *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = muestreo })
        } catch (e: Exception) {
            null
        }
    }

    /** Foto cuadrada llenando el recuadro (recorta lo que sobre); si no hay foto, un recuadro con la inicial. */
    private fun foto(c: Canvas, p: Producto, area: RectF) {
        val forma = Path().apply { addRoundRect(area, 24f, 24f, Path.Direction.CW) }
        val bmp = cargar(p.fotoPath)
        c.save()
        c.clipPath(forma)
        if (bmp == null) {
            trazo.style = Paint.Style.FILL; trazo.color = colChip
            c.drawRect(area, trazo)
            c.drawText(p.nombre.take(1).uppercase(), area.left + area.width() / 2, area.top + area.height() / 2 + 34f, pInicial)
        } else {
            val escala = max(area.width() / bmp.width, area.height() / bmp.height)
            val an = area.width() / escala
            val al = area.height() / escala
            val x = (bmp.width - an) / 2
            val y = (bmp.height - al) / 2
            c.drawBitmap(bmp, Rect(x.toInt(), y.toInt(), (x + an).toInt(), (y + al).toInt()), area, pBitmap)
        }
        c.restore()
    }

    private fun linea(c: Canvas?, y: Float) {
        if (c == null) return
        trazo.style = Paint.Style.STROKE; trazo.strokeWidth = 2f; trazo.color = colLinea
        c.drawLine(MARGEN.toFloat(), y, (ANCHO - MARGEN).toFloat(), y, trazo)
    }

    fun dibujar(c: Canvas?): Int {
        val izq = MARGEN.toFloat()
        val der = (ANCHO - MARGEN).toFloat()
        val ancho = der - izq
        var y = MARGEN.toFloat()
        c?.drawColor(colFondo)

        // ---------- Encabezado ----------
        if (c != null) logo?.let { l ->
            val area = RectF(izq, y, izq + 112f, y + 112f)
            val forma = Path().apply { addRoundRect(area, 28f, 28f, Path.Direction.CW) }
            c.save(); c.clipPath(forma); c.drawBitmap(l, null, area, pBitmap); c.restore()
        }
        c?.drawText("BOHO.vestire", izq + 140f, y + 50f, pMarca)
        c?.drawText("Catálogo · $titulo", izq + 140f, y + 96f, pSub)
        c?.drawText(LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-PE"))), der, y + 50f, pFecha)
        if (total > 1) c?.drawText("$numero de $total", der, y + 96f, pFecha)
        y += 112f + 40f
        linea(c, y)
        y += 44f

        // ---------- Cuadrícula de 2 columnas ----------
        val gap = 24f
        val celda = (ancho - gap) / 2f
        val altoTextos = 16f + 2 * 38f + (if (conPrecios) 12f + 40f else 0f) // nombre (hasta 2 líneas) + precio (si va)
        val altoCelda = celda + altoTextos + 36f
        productos.forEachIndexed { i, p ->
            val col = i % 2
            val x = izq + col * (celda + gap)
            val arriba = y + (i / 2) * altoCelda
            if (c != null) {
                foto(c, p, RectF(x, arriba, x + celda, arriba + celda))
                val nombre = p.nombre.ifBlank { "Producto" }
                val diseno = StaticLayout.Builder.obtain(nombre, 0, nombre.length, pNombre, celda.toInt())
                    .setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
                c.save(); c.translate(x, arriba + celda + 16f); diseno.draw(c); c.restore()
                if (conPrecios) {
                    c.drawText(formatSoles(p.precioVenta, ocultable = false), x, arriba + celda + 16f + 2 * 38f + 12f + 34f, pPrecio)
                }
            }
        }
        y += ((productos.size + 1) / 2) * altoCelda

        // ---------- Pie ----------
        linea(c, y)
        y += 56f
        c?.drawText("Boho Vestire · Escríbenos para reservar tu prenda", ANCHO / 2f, y, pPie)
        return (y + MARGEN).toInt()
    }

    private companion object {
        const val MARGEN = GeneradorCatalogo.MARGEN
        const val ANCHO = GeneradorCatalogo.ANCHO
    }
}