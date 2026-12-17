package com.boho.vestire.excel

import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.EstadoPago
import com.boho.vestire.data.Pago
import com.boho.vestire.data.Producto
import com.boho.vestire.data.asignarPagos
import com.boho.vestire.data.saldo
import java.util.Locale
import java.util.TimeZone

enum class TipoExportacion(val nombreArchivo: String) {
    PRODUCTOS("productos"), CLIENTES("clientes"), PAGOS("pagos"), TODO("completo")
}

class DatosExport(val productos: List<Producto>, val clientes: List<ClienteConSaldo>, val pagos: List<Pago>)

/** Entrega la miniatura (JPEG pequeño) de una foto guardada, o null si no existe. */
fun interface FotosMiniatura { fun obtener(nombreArchivo: String): ByteArray? }

private const val ALTO_FILA_CON_FOTO = 64.0

private fun din(centimos: Long, estilo: Int = Estilo.DINERO) = Numero(centimos / 100.0, estilo)
private fun fecha(ms: Long) = Numero((ms + TimeZone.getDefault().getOffset(ms)) / 86_400_000.0 + 25569.0, Estilo.FECHA)
private fun encabezado(vararg t: String): List<Celda> = t.map { Texto(it, Estilo.ENCABEZADO) }
private fun soles(c: Long) = "S/ " + String.format(Locale.US, "%,.2f", c / 100.0)

/** Mete cada foto una sola vez en el libro aunque aparezca en varias hojas. */
private class Fotos(private val libro: LibroXlsx, private val origen: FotosMiniatura) {
    private val ids = HashMap<String, Int>()
    fun id(nombre: String?): Int? {
        if (nombre == null) return null
        val guardado = ids[nombre]
        if (guardado != null) return guardado.takeIf { it > 0 }
        val bytes = origen.obtener(nombre)
        val id = if (bytes == null) 0 else libro.agregarMedio(bytes)
        ids[nombre] = id
        return id.takeIf { it > 0 }
    }
}

fun construirLibro(
    tipo: TipoExportacion,
    datos: DatosExport,
    fotosOrigen: FotosMiniatura,
    ahora: Long = System.currentTimeMillis(),
): LibroXlsx {
    val libro = LibroXlsx()
    val fotos = Fotos(libro, fotosOrigen)
    val nombres = datos.clientes.associate { it.cliente.id to it.cliente.nombre }
    when (tipo) {
        TipoExportacion.PRODUCTOS -> hojaProductos(libro, datos, fotos, nombres)
        TipoExportacion.CLIENTES -> { hojaClientes(libro, datos, fotos); hojaListas(libro, datos, fotos) }
        TipoExportacion.PAGOS -> hojaPagos(libro, datos, nombres)
        TipoExportacion.TODO -> {
            hojaResumen(libro, datos, ahora)
            hojaProductos(libro, datos, fotos, nombres)
            hojaClientes(libro, datos, fotos)
            hojaListas(libro, datos, fotos)
            hojaPagos(libro, datos, nombres)
        }
    }
    return libro
}

private fun hojaProductos(libro: LibroXlsx, datos: DatosExport, fotos: Fotos, nombres: Map<Long, String>) {
    val h = libro.hoja("Productos", listOf(13.0, 28.0, 10.0, 14.0, 12.0, 14.0, 12.0, 22.0, 16.0, 18.0, 18.0, 18.0))
    h.fila(
        encabezado("Foto", "Producto", "Cantidad", "Compra (c/u)", "Ganancia %", "Venta (c/u)", "Estado", "Cliente", "Vendido a (c/u)", "Ganancia total (real o estimada)", "Registrado", "Vendido el"),
        32.0,
    )
    datos.productos.sortedByDescending { it.creadoEn }.forEach { p ->
        val vendido = p.clienteId != null
        val precioFinal = if (vendido) (p.precioVendido ?: p.precioVenta) else p.precioVenta
        val fila = h.fila(
            listOf(
                Vacia,
                Texto(p.nombre),
                Numero(p.cantidad.toDouble()),
                din(p.precioCompra),
                Numero(p.porcentaje.toDouble(), Estilo.PORCENTAJE),
                din(p.precioVenta),
                Texto(if (vendido) "Vendido" else "En stock"),
                p.clienteId?.let { id -> Texto(nombres[id] ?: "") } ?: Vacia,
                p.precioVendido?.let { din(it) } ?: Vacia,
                din((precioFinal - p.precioCompra) * p.cantidad),
                fecha(p.creadoEn),
                p.fechaVenta?.let { fecha(it) } ?: Vacia,
            ),
            ALTO_FILA_CON_FOTO,
        )
        fotos.id(p.fotoPath)?.let { h.imagen(fila, 0, it) }
    }
}

private fun hojaClientes(libro: LibroXlsx, datos: DatosExport, fotos: Fotos) {
    val h = libro.hoja("Clientes", listOf(13.0, 28.0, 16.0, 16.0, 16.0, 16.0))
    h.fila(encabezado("Foto", "Cliente", "Total vendido", "Pagado", "Saldo", "Estado"), 32.0)
    datos.clientes.sortedByDescending { it.saldo }.forEach { cs ->
        val estado = when {
            cs.totalVendido == 0L && cs.totalPagado == 0L -> "Sin compras"
            cs.saldo > 0 -> "Debe"
            cs.saldo == 0L -> "Al día"
            else -> "Saldo a favor"
        }
        val fila = h.fila(
            listOf(Vacia, Texto(cs.cliente.nombre), din(cs.totalVendido), din(cs.totalPagado), din(cs.saldo), Texto(estado)),
            ALTO_FILA_CON_FOTO,
        )
        fotos.id(cs.cliente.fotoPath)?.let { h.imagen(fila, 0, it) }
    }
    h.fila(
        listOf(
            Vacia, Texto("TOTAL", Estilo.TEXTO_NEGRITA),
            din(datos.clientes.sumOf { it.totalVendido }, Estilo.DINERO_NEGRITA),
            din(datos.clientes.sumOf { it.totalPagado }, Estilo.DINERO_NEGRITA),
            din(datos.clientes.sumOf { it.saldo }, Estilo.DINERO_NEGRITA),
        ),
        26.0,
    )
}

/** "Clientes y sus listas": cada cliente con sus productos y si ya están pagados. */
private fun hojaListas(libro: LibroXlsx, datos: DatosExport, fotos: Fotos) {
    val h = libro.hoja("Clientes y sus listas", listOf(13.0, 32.0, 16.0, 16.0, 22.0, 18.0))
    h.fila(encabezado("Foto", "Cliente / Producto", "Precio", "Pagado", "Estado", "Fecha de venta"), 32.0)
    datos.clientes.sortedBy { it.cliente.nombre.lowercase() }.forEach { cs ->
        h.fila(
            listOf(
                Texto("", Estilo.CLIENTE_TEXTO), Texto(cs.cliente.nombre, Estilo.CLIENTE_TEXTO),
                din(cs.totalVendido, Estilo.CLIENTE_DINERO), din(cs.totalPagado, Estilo.CLIENTE_DINERO),
                Texto(if (cs.saldo > 0) "Debe ${soles(cs.saldo)}" else "Al día", Estilo.CLIENTE_TEXTO),
                Texto("", Estilo.CLIENTE_TEXTO),
            ),
            24.0,
        )
        val suyos = datos.productos
            .filter { it.clienteId == cs.cliente.id }
            .sortedWith(compareBy({ it.fechaVenta ?: 0L }, { it.id }))
        asignarPagos(suyos, cs.totalPagado).forEach { item ->
            val fila = h.fila(
                listOf(
                    Vacia, Texto(if (item.producto.cantidad > 1) "${item.producto.nombre} ×${item.producto.cantidad}" else item.producto.nombre), din(item.precio), din(item.pagado),
                    Texto(
                        when (item.estado) {
                            EstadoPago.PAGADO -> "Pagado"
                            EstadoPago.PARCIAL -> "Parcial"
                            EstadoPago.PENDIENTE -> "Pendiente"
                        },
                    ),
                    item.producto.fechaVenta?.let { fecha(it) } ?: Vacia,
                ),
                ALTO_FILA_CON_FOTO,
            )
            fotos.id(item.producto.fotoPath)?.let { h.imagen(fila, 0, it) }
        }
        h.fila(listOf(), 10.0) // espacio entre clientes
    }
}

private fun hojaPagos(libro: LibroXlsx, datos: DatosExport, nombres: Map<Long, String>) {
    val h = libro.hoja("Pagos", listOf(20.0, 28.0, 16.0, 36.0))
    h.fila(encabezado("Fecha y hora", "Cliente", "Monto", "Nota"), 28.0)
    datos.pagos.sortedByDescending { it.fecha }.forEach { p ->
        h.fila(listOf(fecha(p.fecha), Texto(nombres[p.clienteId] ?: ""), din(p.monto), Texto(p.nota ?: "")))
    }
    h.fila(listOf(Texto("TOTAL", Estilo.TEXTO_NEGRITA), Vacia, din(datos.pagos.sumOf { it.monto }, Estilo.DINERO_NEGRITA)), 24.0)
}

private fun hojaResumen(libro: LibroXlsx, datos: DatosExport, ahora: Long) {
    val h = libro.hoja("Resumen", listOf(36.0, 20.0), congelarEncabezado = false)
    val vendidos = datos.productos.filter { it.clienteId != null }
    val enStock = datos.productos.filter { it.clienteId == null }
    h.fila(listOf(Texto("Boho Store · Resumen", Estilo.TITULO)), 28.0)
    h.fila(listOf(Texto("Generado el"), fecha(ahora)))
    h.fila(listOf())
    h.fila(listOf(Texto("Invertido en stock (sin vender)"), din(enStock.sumOf { it.precioCompra * it.cantidad }, Estilo.DINERO_NEGRITA)))
    h.fila(listOf(Texto("Total vendido"), din(vendidos.sumOf { (it.precioVendido ?: 0L) * it.cantidad }, Estilo.DINERO_NEGRITA)))
    h.fila(listOf(Texto("Total cobrado"), din(datos.pagos.sumOf { it.monto }, Estilo.DINERO_NEGRITA)))
    h.fila(listOf(Texto("Por cobrar"), din(datos.clientes.sumOf { it.saldo.coerceAtLeast(0L) }, Estilo.DINERO_NEGRITA)))
    h.fila(listOf(Texto("Ganancia en ventas"), din(vendidos.sumOf { ((it.precioVendido ?: 0L) - it.precioCompra) * it.cantidad }, Estilo.DINERO_NEGRITA)))
    h.fila(listOf())
    h.fila(listOf(Texto("Unidades en stock"), Numero(enStock.sumOf { it.cantidad }.toDouble())))
    h.fila(listOf(Texto("Unidades vendidas"), Numero(vendidos.sumOf { it.cantidad }.toDouble())))
    h.fila(listOf(Texto("Clientes"), Numero(datos.clientes.size.toDouble())))
}