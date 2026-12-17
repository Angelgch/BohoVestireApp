package com.boho.vestire.excel

import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.Pago
import com.boho.vestire.data.Producto
import com.boho.vestire.data.ResumenPeriodo
import com.boho.vestire.data.saldo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone

private fun din(centimos: Long, estilo: Int = Estilo.DINERO) = Numero(centimos / 100.0, estilo)
private fun fecha(ms: Long) = Numero((ms + TimeZone.getDefault().getOffset(ms)) / 86_400_000.0 + 25569.0, Estilo.FECHA)
private fun encabezado(vararg t: String): List<Celda> = t.map { Texto(it, Estilo.ENCABEZADO) }

/**
 * Excel de los gráficos de UN período (el que está elegido en los filtros: un mes, un año o la semana).
 * Hojas: Resumen · Gastado vs cobrado (con el gráfico) · Ventas · Ganancia por cliente · Compras · Pagos.
 */
fun construirLibroGraficos(
    resumen: ResumenPeriodo,
    productos: List<Producto>,
    pagos: List<Pago>,
    clientes: List<ClienteConSaldo>,
    ahora: Long = System.currentTimeMillis(),
): LibroXlsx {
    val zona = ZoneId.systemDefault()
    fun dia(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zona).toLocalDate()
    fun enPeriodo(ms: Long): Boolean { val d = dia(ms); return !d.isBefore(resumen.desde) && d.isBefore(resumen.hasta) }

    val nombres = clientes.associate { it.cliente.id to it.cliente.nombre }
    val ventas = productos
        .filter { it.clienteId != null && it.precioVendido != null && it.fechaVenta?.let { f -> enPeriodo(f) } == true }
        .sortedByDescending { it.fechaVenta ?: 0L }
    val compras = productos.filter { enPeriodo(it.creadoEn) }.sortedByDescending { it.creadoEn }
    val pagosPeriodo = pagos.filter { enPeriodo(it.fecha) }.sortedByDescending { it.fecha }
    fun ganancia(p: Producto) = ((p.precioVendido ?: 0L) - p.precioCompra) * p.cantidad

    val libro = LibroXlsx()

    // ---------- Resumen ----------
    libro.hoja("Resumen", listOf(38.0, 22.0), congelarEncabezado = false).apply {
        fila(listOf(Texto("Boho Store · Gráficos", Estilo.TITULO)), 28.0)
        fila(listOf(Texto("Período"), Texto(resumen.titulo, Estilo.TEXTO_NEGRITA)))
        fila(listOf(Texto("Generado el"), fecha(ahora)))
        fila(listOf())
        fila(listOf(Texto("Gastado (compras de productos)"), din(resumen.totalGastado, Estilo.DINERO_NEGRITA)))
        fila(listOf(Texto("Cobrado (pagos recibidos)"), din(resumen.totalCobrado, Estilo.DINERO_NEGRITA)))
        fila(listOf(Texto("Cobrado menos gastado"), din(resumen.totalCobrado - resumen.totalGastado, Estilo.DINERO_NEGRITA)))
        fila(listOf(Texto("Ganancia de lo vendido"), din(resumen.ganancia, Estilo.DINERO_NEGRITA)))
        fila(listOf())
        fila(listOf(Texto("Unidades compradas"), Numero(compras.sumOf { it.cantidad }.toDouble())))
        fila(listOf(Texto("Unidades vendidas"), Numero(ventas.sumOf { it.cantidad }.toDouble())))
        fila(listOf(Texto("Pagos recibidos"), Numero(pagosPeriodo.size.toDouble())))
        fila(listOf())
        fila(listOf(Texto("Por cobrar hoy (todos los clientes)"), din(clientes.sumOf { it.saldo.coerceAtLeast(0L) }, Estilo.DINERO_NEGRITA)))
    }

    // ---------- Gastado vs cobrado + gráfico ----------
    libro.hoja("Gastado vs cobrado", listOf(14.0, 16.0, 16.0)).apply {
        fila(encabezado("Tramo", "Gastado", "Cobrado"), 28.0)
        resumen.barras.forEach { fila(listOf(Texto(it.etiqueta), din(it.gastado), din(it.cobrado))) }
        fila(listOf(Texto("TOTAL", Estilo.TEXTO_NEGRITA), din(resumen.totalGastado, Estilo.DINERO_NEGRITA), din(resumen.totalCobrado, Estilo.DINERO_NEGRITA)), 24.0)
        graficoBarras(
            titulo = "Gastado vs cobrado · ${resumen.titulo}",
            colCategorias = 0, colsSeries = listOf(1, 2),
            filaEncabezado = 0, primeraFila = 1, ultimaFila = resumen.barras.size,
            filaAncla = 1, colAncla = 4,
        )
    }

    // ---------- Ventas ----------
    libro.hoja("Ventas del período", listOf(18.0, 28.0, 24.0, 10.0, 16.0, 16.0, 16.0)).apply {
        fila(encabezado("Fecha de venta", "Producto", "Cliente", "Cantidad", "Compra (total)", "Vendido (total)", "Ganancia"), 28.0)
        ventas.forEach { p ->
            fila(listOf(
                p.fechaVenta?.let { fecha(it) } ?: Vacia, Texto(p.nombre),
                Texto(p.clienteId?.let { nombres[it] } ?: ""), Numero(p.cantidad.toDouble()),
                din(p.precioCompra * p.cantidad), din((p.precioVendido ?: 0L) * p.cantidad), din(ganancia(p)),
            ))
        }
        fila(listOf(Texto("TOTAL", Estilo.TEXTO_NEGRITA), Vacia, Vacia, Numero(ventas.sumOf { it.cantidad }.toDouble(), Estilo.TEXTO_NEGRITA),
            din(ventas.sumOf { it.precioCompra * it.cantidad }, Estilo.DINERO_NEGRITA),
            din(ventas.sumOf { (it.precioVendido ?: 0L) * it.cantidad }, Estilo.DINERO_NEGRITA),
            din(ventas.sumOf { ganancia(it) }, Estilo.DINERO_NEGRITA)), 24.0)
    }

    // ---------- Ganancia por cliente ----------
    libro.hoja("Ganancia por cliente", listOf(28.0, 12.0, 18.0, 18.0)).apply {
        fila(encabezado("Cliente", "Unidades", "Total vendido", "Ganancia"), 28.0)
        ventas.groupBy { it.clienteId }
            .map { (id, lista) -> Triple(nombres[id] ?: "Cliente", lista, lista.sumOf { ganancia(it) }) }
            .sortedByDescending { it.third }
            .forEach { (nombre, lista, g) ->
                fila(listOf(Texto(nombre), Numero(lista.sumOf { it.cantidad }.toDouble()), din(lista.sumOf { (it.precioVendido ?: 0L) * it.cantidad }), din(g)))
            }
        fila(listOf(Texto("TOTAL", Estilo.TEXTO_NEGRITA), Numero(ventas.sumOf { it.cantidad }.toDouble(), Estilo.TEXTO_NEGRITA),
            din(ventas.sumOf { (it.precioVendido ?: 0L) * it.cantidad }, Estilo.DINERO_NEGRITA), din(ventas.sumOf { ganancia(it) }, Estilo.DINERO_NEGRITA)), 24.0)
    }

    // ---------- Compras (lo gastado) ----------
    libro.hoja("Compras (gastado)", listOf(18.0, 30.0, 10.0, 16.0, 14.0)).apply {
        fila(encabezado("Registrado el", "Producto", "Cantidad", "Costo total", "Estado"), 28.0)
        compras.forEach { p ->
            fila(listOf(fecha(p.creadoEn), Texto(p.nombre), Numero(p.cantidad.toDouble()), din(p.precioCompra * p.cantidad), Texto(if (p.clienteId != null) "Vendido" else "En stock")))
        }
        fila(listOf(Texto("TOTAL", Estilo.TEXTO_NEGRITA), Vacia, Numero(compras.sumOf { it.cantidad }.toDouble(), Estilo.TEXTO_NEGRITA),
            din(compras.sumOf { it.precioCompra * it.cantidad }, Estilo.DINERO_NEGRITA)), 24.0)
    }

    // ---------- Pagos ----------
    libro.hoja("Pagos del período", listOf(20.0, 28.0, 16.0, 36.0)).apply {
        fila(encabezado("Fecha y hora", "Cliente", "Monto", "Nota"), 28.0)
        pagosPeriodo.forEach { p -> fila(listOf(fecha(p.fecha), Texto(nombres[p.clienteId] ?: ""), din(p.monto), Texto(p.nota ?: ""))) }
        fila(listOf(Texto("TOTAL", Estilo.TEXTO_NEGRITA), Vacia, din(pagosPeriodo.sumOf { it.monto }, Estilo.DINERO_NEGRITA)), 24.0)
    }

    return libro
}