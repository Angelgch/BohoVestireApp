package com.boho.vestire.excel

import java.io.OutputStream
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/*
 * Escritor de archivos Excel (.xlsx) hecho a mano: no necesita ninguna librería externa.
 * Un .xlsx es un .zip con archivos XML. Aquí armamos solo lo necesario: hojas con texto,
 * números, fechas, formato de dinero e imágenes.
 */

/** Números de estilo (están definidos en ESTILOS_XML, abajo). */
object Estilo {
    const val NORMAL = 0
    const val ENCABEZADO = 1
    const val DINERO = 2
    const val FECHA = 3
    const val DINERO_NEGRITA = 4
    const val TEXTO_NEGRITA = 5
    const val PORCENTAJE = 6
    const val TITULO = 7
    const val CLIENTE_TEXTO = 8
    const val CLIENTE_DINERO = 9
}

sealed interface Celda
class Texto(val valor: String, val estilo: Int = Estilo.NORMAL) : Celda
class Numero(val valor: Double, val estilo: Int = Estilo.NORMAL) : Celda
data object Vacia : Celda

class Hoja internal constructor(
    val nombre: String,
    internal val anchos: List<Double>,
    internal val congelarEncabezado: Boolean,
) {
    internal class Fila(val celdas: List<Celda>, val altoPt: Double?)
    internal class Imagen(val fila: Int, val columna: Int, val medio: Int, val anchoPx: Int, val altoPx: Int)

    internal val filas = mutableListOf<Fila>()
    internal val imagenes = mutableListOf<Imagen>()

    /** Agrega una fila y devuelve su número (empezando en 0). */
    fun fila(celdas: List<Celda>, altoPt: Double? = null): Int {
        filas += Fila(celdas, altoPt)
        return filas.size - 1
    }

    /** Pone una imagen (ya agregada con LibroXlsx.agregarMedio) sobre una celda. */
    fun imagen(fila: Int, columna: Int, medio: Int, anchoPx: Int = 76, altoPx: Int = 76) {
        imagenes += Imagen(fila, columna, medio, anchoPx, altoPx)
    }
}

class LibroXlsx {
    private val hojas = mutableListOf<Hoja>()
    private val medios = mutableListOf<ByteArray>()

    fun hoja(nombre: String, anchos: List<Double>, congelarEncabezado: Boolean = true): Hoja {
        val limpio = nombre.replace(Regex("[\\[\\]:*?/\\\\]"), " ").trim().take(31).ifEmpty { "Hoja" }
        var final = limpio
        var n = 2
        while (hojas.any { it.nombre.equals(final, ignoreCase = true) }) { final = limpio.take(27) + " ($n)"; n++ }
        return Hoja(final, anchos, congelarEncabezado).also { hojas += it }
    }

    /** Guarda una imagen JPEG dentro del libro y devuelve su número. */
    fun agregarMedio(jpeg: ByteArray): Int { medios += jpeg; return medios.size }

    fun escribir(salida: OutputStream) {
        require(hojas.isNotEmpty()) { "El libro necesita al menos una hoja" }
        val conDibujo = hojas.filter { it.imagenes.isNotEmpty() }
        ZipOutputStream(salida).use { zip ->
            fun parte(nombre: String, contenido: String) {
                zip.putNextEntry(ZipEntry(nombre)); zip.write(contenido.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            }
            parte("[Content_Types].xml", contentTypes(conDibujo.size))
            parte("_rels/.rels", RELS_RAIZ)
            parte("xl/workbook.xml", workbookXml())
            parte("xl/_rels/workbook.xml.rels", workbookRels())
            parte("xl/styles.xml", ESTILOS_XML)
            hojas.forEachIndexed { i, h ->
                val idDibujo = if (h.imagenes.isEmpty()) 0 else conDibujo.indexOf(h) + 1
                parte("xl/worksheets/sheet${i + 1}.xml", hojaXml(h, seleccionada = i == 0, conDibujo = idDibujo > 0))
                if (idDibujo > 0) {
                    parte("xl/worksheets/_rels/sheet${i + 1}.xml.rels", relsHoja(idDibujo))
                    parte("xl/drawings/drawing$idDibujo.xml", dibujoXml(h))
                    parte("xl/drawings/_rels/drawing$idDibujo.xml.rels", relsDibujo(h))
                }
            }
            medios.forEachIndexed { i, bytes ->
                zip.putNextEntry(ZipEntry("xl/media/image${i + 1}.jpeg")); zip.write(bytes); zip.closeEntry()
            }
        }
    }

    // ---------------- piezas XML ----------------

    private fun contentTypes(dibujos: Int): String = buildString {
        append(CABECERA)
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Default Extension="jpeg" ContentType="image/jpeg"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..hojas.size) append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        for (i in 1..dibujos) append("""<Override PartName="/xl/drawings/drawing$i.xml" ContentType="application/vnd.openxmlformats-officedocument.drawing+xml"/>""")
        append("</Types>")
    }

    private fun workbookXml(): String = buildString {
        append(CABECERA)
        append("""<workbook xmlns="$NS_MAIN" xmlns:r="$NS_R"><sheets>""")
        hojas.forEachIndexed { i, h -> append("""<sheet name="${esc(h.nombre)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>""") }
        append("</sheets></workbook>")
    }

    private fun workbookRels(): String = buildString {
        append(CABECERA)
        append("""<Relationships xmlns="$NS_REL">""")
        hojas.indices.forEach { i -> append("""<Relationship Id="rId${i + 1}" Type="$TIPO_HOJA" Target="worksheets/sheet${i + 1}.xml"/>""") }
        append("""<Relationship Id="rId${hojas.size + 1}" Type="$TIPO_ESTILOS" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun relsHoja(idDibujo: Int): String =
        """$CABECERA<Relationships xmlns="$NS_REL"><Relationship Id="rId1" Type="$TIPO_DIBUJO" Target="../drawings/drawing$idDibujo.xml"/></Relationships>"""

    private fun relsDibujo(h: Hoja): String = buildString {
        append(CABECERA)
        append("""<Relationships xmlns="$NS_REL">""")
        h.imagenes.forEachIndexed { k, img ->
            append("""<Relationship Id="rId${k + 1}" Type="$TIPO_IMAGEN" Target="../media/image${img.medio}.jpeg"/>""")
        }
        append("</Relationships>")
    }

    private fun hojaXml(h: Hoja, seleccionada: Boolean, conDibujo: Boolean): String = buildString {
        append(CABECERA)
        append("""<worksheet xmlns="$NS_MAIN" xmlns:r="$NS_R">""")
        append("""<sheetViews><sheetView workbookViewId="0"${if (seleccionada) """ tabSelected="1"""" else ""}>""")
        if (h.congelarEncabezado) append("""<pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/><selection pane="bottomLeft"/>""")
        append("</sheetView></sheetViews>")
        append("""<sheetFormatPr defaultRowHeight="15"/>""")
        append("<cols>")
        h.anchos.forEachIndexed { i, a -> append("""<col min="${i + 1}" max="${i + 1}" width="$a" customWidth="1"/>""") }
        append("</cols><sheetData>")
        h.filas.forEachIndexed { r, fila ->
            append("""<row r="${r + 1}"""")
            if (fila.altoPt != null) append(""" ht="${fila.altoPt}" customHeight="1"""")
            append(">")
            fila.celdas.forEachIndexed { c, celda ->
                val ref = "${letra(c)}${r + 1}"
                when (celda) {
                    is Texto -> append("""<c r="$ref" s="${celda.estilo}" t="inlineStr"><is><t xml:space="preserve">${esc(celda.valor)}</t></is></c>""")
                    is Numero -> append("""<c r="$ref" s="${celda.estilo}"><v>${BigDecimal.valueOf(celda.valor).toPlainString()}</v></c>""")
                    Vacia -> {}
                }
            }
            append("</row>")
        }
        append("</sheetData>")
        if (conDibujo) append("""<drawing r:id="rId1"/>""")
        append("</worksheet>")
    }

    private fun dibujoXml(h: Hoja): String = buildString {
        append(CABECERA)
        append("""<xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="$NS_R">""")
        h.imagenes.forEachIndexed { k, img ->
            val cx = img.anchoPx * EMU_POR_PX
            val cy = img.altoPx * EMU_POR_PX
            val margen = 4 * EMU_POR_PX
            append("<xdr:oneCellAnchor>")
            append("<xdr:from><xdr:col>${img.columna}</xdr:col><xdr:colOff>$margen</xdr:colOff><xdr:row>${img.fila}</xdr:row><xdr:rowOff>$margen</xdr:rowOff></xdr:from>")
            append("""<xdr:ext cx="$cx" cy="$cy"/>""")
            append("<xdr:pic><xdr:nvPicPr>")
            append("""<xdr:cNvPr id="${k + 2}" name="Foto ${k + 1}"/>""")
            append("""<xdr:cNvPicPr><a:picLocks noChangeAspect="1"/></xdr:cNvPicPr></xdr:nvPicPr>""")
            append("""<xdr:blipFill><a:blip r:embed="rId${k + 1}"/><a:stretch><a:fillRect/></a:stretch></xdr:blipFill>""")
            append("""<xdr:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></xdr:spPr>""")
            append("</xdr:pic><xdr:clientData/></xdr:oneCellAnchor>")
        }
        append("</xdr:wsDr>")
    }

    private companion object {
        const val EMU_POR_PX = 9525
        const val CABECERA = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
        const val NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
        const val NS_R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
        const val NS_REL = "http://schemas.openxmlformats.org/package/2006/relationships"
        const val TIPO_HOJA = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet"
        const val TIPO_ESTILOS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles"
        const val TIPO_DIBUJO = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing"
        const val TIPO_IMAGEN = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/image"
        const val RELS_RAIZ = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""

        /*
         * 0 normal | 1 encabezado | 2 dinero | 3 fecha | 4 dinero negrita | 5 texto negrita
         * 6 porcentaje | 7 título | 8 fila de cliente (texto) | 9 fila de cliente (dinero)
         */
        const val ESTILOS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="3"><numFmt numFmtId="164" formatCode="&quot;S/ &quot;#,##0.00"/><numFmt numFmtId="165" formatCode="dd/mm/yyyy\ hh:mm"/><numFmt numFmtId="166" formatCode="0&quot;%&quot;"/></numFmts><fonts count="3"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="14"/><name val="Calibri"/></font></fonts><fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFE9E8E8"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="10"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0" applyAlignment="1"><alignment vertical="center"/></xf><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf><xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment vertical="center"/></xf><xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment vertical="center"/></xf><xf numFmtId="164" fontId="1" fillId="0" borderId="0" xfId="0" applyNumberFormat="1" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf><xf numFmtId="166" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment vertical="center"/></xf><xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf><xf numFmtId="164" fontId="1" fillId="2" borderId="0" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""

        /** 0 -> A, 25 -> Z, 26 -> AA ... */
        fun letra(indice: Int): String {
            var n = indice
            val sb = StringBuilder()
            do { sb.append('A' + n % 26); n = n / 26 - 1 } while (n >= 0)
            return sb.reverse().toString()
        }

        /** Escapa símbolos especiales de XML y quita caracteres de control que romperían el archivo. */
        fun esc(texto: String): String = buildString {
            for (ch in texto) when {
                ch == '&' -> append("&amp;")
                ch == '<' -> append("&lt;")
                ch == '>' -> append("&gt;")
                ch == '"' -> append("&quot;")
                ch.code < 0x20 && ch != '\t' && ch != '\n' && ch != '\r' -> {}
                else -> append(ch)
            }
        }
    }
}