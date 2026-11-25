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
import java.text.Normalizer
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/**
 * Imagen del producto para mandar a clientas: sus fotos (1, 2 o 3), el nombre y el precio de venta.
 * NO incluye el precio de compra ni el % de ganancia.
 */
class GeneradorFichaProducto(private val context: Context) {

    /** Una imagen de un solo producto (la del botón "Compartir producto"). */
    suspend fun generar(nombre: String, precioVenta: Long, fotos: List<String>, colores: BohoColors, conPrecios: Boolean = true): File =
        withContext(Dispatchers.Default) {
            dibujarEnArchivo(carpetaLimpia(), "producto", nombre, precioVenta, fotos, colores, conPrecios)
        }

    /** Una imagen por cada producto de la lista (para compartir todo el stock, cada uno con la suya). */
    suspend fun generarVarias(productos: List<Producto>, colores: BohoColors, conPrecios: Boolean): List<File> =
        withContext(Dispatchers.Default) {
            val carpeta = carpetaLimpia()
            productos.mapIndexed { i, p ->
                dibujarEnArchivo(
                    carpeta, "producto_${(i + 1).toString().padStart(2, '0')}", p.nombre, p.precioVenta,
                    listOfNotNull(p.fotoPath, p.foto2, p.foto3), colores, conPrecios,
                )
            }
        }

    private fun carpetaLimpia(): File =
        File(context.cacheDir, "estados").apply { mkdirs(); listFiles()?.forEach { it.delete() } }

    private fun dibujarEnArchivo(
        carpeta: File, prefijo: String, nombre: String, precioVenta: Long,
        fotos: List<String>, colores: BohoColors, conPrecios: Boolean,
    ): File {
        val existentes = fotos.filter { Imagenes.archivo(context, it).exists() }.take(3)
        val ficha = Ficha(context, nombre, precioVenta, existentes, colores, conPrecios)
        val alto = ficha.dibujar(null) // 1.ª pasada: mide
        val bitmap = Bitmap.createBitmap(ANCHO, alto, Bitmap.Config.ARGB_8888)
        ficha.dibujar(Canvas(bitmap)) // 2.ª pasada: dibuja

        val limpio = Normalizer.normalize(nombre, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
            .lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(30).ifEmpty { "producto" }
        val archivo = File(carpeta, "${prefijo}_$limpio.png")
        FileOutputStream(archivo).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return archivo
    }

    companion object {
        const val ANCHO = 1080
        const val MARGEN = 64
    }
}

private class Ficha(
    private val context: Context,
    private val nombre: String,
    private val precioVenta: Long,
    private val fotos: List<String>,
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
    private val pNombre = pincel(54f, colTexto, negrita)
    private val pPrecio = pincel(88f, colTexto, negrita)
    private val pPie = pincel(24f, colSuave, normal, Paint.Align.CENTER)

    private val trazo = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pBitmap = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val logo: Bitmap? by lazy { BitmapFactory.decodeResource(context.resources, R.drawable.logo_boho) }

    private fun cargar(nombreArchivo: String): Bitmap? = try {
        val f = Imagenes.archivo(context, nombreArchivo)
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, medidas)
        var muestreo = 1
        while (max(medidas.outWidth, medidas.outHeight) / muestreo > 2400) muestreo *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = muestreo })
    } catch (e: Exception) {
        null
    }

    /** Dibuja la foto llenando todo el recuadro (recortando lo que sobre), con esquinas redondeadas. */
    private fun foto(c: Canvas, nombreArchivo: String, area: RectF, radio: Float) {
        val forma = Path().apply { addRoundRect(area, radio, radio, Path.Direction.CW) }
        val bmp = cargar(nombreArchivo)
        c.save()
        c.clipPath(forma)
        if (bmp == null) {
            trazo.style = Paint.Style.FILL; trazo.color = colChip
            c.drawRect(area, trazo)
        } else {
            val escala = max(area.width() / bmp.width, area.height() / bmp.height)
            val anchoOrigen = area.width() / escala
            val altoOrigen = area.height() / escala
            val x = (bmp.width - anchoOrigen) / 2
            val y = (bmp.height - altoOrigen) / 2
            c.drawBitmap(bmp, Rect(x.toInt(), y.toInt(), (x + anchoOrigen).toInt(), (y + altoOrigen).toInt()), area, pBitmap)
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
        c?.drawText("Disponible", izq + 140f, y + 96f, pSub)
        y += 112f + 40f
        linea(c, y)
        y += 44f

        // ---------- Fotos: se adaptan a cuántas haya (0, 1, 2 o 3) ----------
        val gap = 16f
        val mitad = (ancho - gap) / 2f
        when (fotos.size) {
            1 -> {
                c?.let { foto(it, fotos[0], RectF(izq, y, der, y + ancho), 28f) }
                y += ancho + 40f
            }
            2 -> {
                c?.let {
                    foto(it, fotos[0], RectF(izq, y, izq + mitad, y + mitad), 28f)
                    foto(it, fotos[1], RectF(izq + mitad + gap, y, der, y + mitad), 28f)
                }
                y += mitad + 40f
            }
            3 -> {
                val grande = 700f
                c?.let {
                    foto(it, fotos[0], RectF(izq, y, der, y + grande), 28f)
                    foto(it, fotos[1], RectF(izq, y + grande + gap, izq + mitad, y + grande + gap + mitad), 28f)
                    foto(it, fotos[2], RectF(izq + mitad + gap, y + grande + gap, der, y + grande + gap + mitad), 28f)
                }
                y += grande + gap + mitad + 40f
            }
        }

        // ---------- Nombre (hasta 2 líneas) ----------
        val texto = nombre.ifBlank { "Producto" }
        val diseno = StaticLayout.Builder.obtain(texto, 0, texto.length, pNombre, ancho.toInt())
            .setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        if (c != null) { c.save(); c.translate(izq, y); diseno.draw(c); c.restore() }
        y += diseno.height + 24f

        // ---------- Precio de venta (nada más) ----------
        if (conPrecios) {
            c?.drawText(formatSoles(precioVenta, ocultable = false), izq, y + 80f, pPrecio)
            y += 80f + 48f
        } else {
            y += 16f
        }

        // ---------- Pie ----------
        linea(c, y)
        y += 60f
        c?.drawText("Gracias por tu confianza · Boho Vestire", ANCHO / 2f, y, pPie)
        return (y + MARGEN).toInt()
    }

    private companion object {
        const val MARGEN = GeneradorFichaProducto.MARGEN
        const val ANCHO = GeneradorFichaProducto.ANCHO
    }
}