package com.boho.vestire.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class Periodo(val etiqueta: String) { SEMANA("Semana"), MES("Mes"), ANIO("Año") }

/** Una barra del gráfico: lo gastado en compras y lo cobrado en pagos dentro de un tramo (día, semana o mes). */
data class Barra(val etiqueta: String, val gastado: Long, val cobrado: Long)

data class ResumenPeriodo(
    val titulo: String,
    val barras: List<Barra>,
    val totalGastado: Long,                    // compras de productos hechas en el período
    val totalCobrado: Long,                    // pagos recibidos en el período
    val ganancia: Long,                        // (precio vendido - precio compra) de lo vendido en el período
    val porProducto: List<Pair<String, Long>>, // ganancia por producto, de mayor a menor
    val porCliente: List<Pair<String, Long>>,  // ganancia por cliente, de mayor a menor
    val desde: LocalDate,                      // primer día del período
    val hasta: LocalDate,                      // día en que termina (NO incluido)
)

private val MESES = listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre")
private val MESES_CORTOS = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")
private val DIAS_SEMANA = listOf("L", "M", "M", "J", "V", "S", "D")

private data class Tramo(val etiqueta: String, val desde: LocalDate, val hasta: LocalDate) // hasta NO incluido

/**
 * Calcula todo lo que muestran Inicio y Gráficos.
 * `desplazamiento`: 0 = período actual, -1 = el anterior, -2 = el anterior a ese, etc.
 */
fun calcularResumen(
    periodo: Periodo,
    desplazamiento: Int,
    productos: List<Producto>,
    pagos: List<Pago>,
    nombresClientes: Map<Long, String>,
    hoy: LocalDate = LocalDate.now(),
): ResumenPeriodo {
    val zona = ZoneId.systemDefault()
    fun dia(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zona).toLocalDate()

    val (titulo, tramos) = when (periodo) {
        Periodo.SEMANA -> {
            val lunes = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(desplazamiento.toLong())
            val domingo = lunes.plusDays(6)
            val t = "Semana del ${lunes.dayOfMonth} ${MESES_CORTOS[lunes.monthValue - 1].lowercase()} " +
                    "al ${domingo.dayOfMonth} ${MESES_CORTOS[domingo.monthValue - 1].lowercase()}"
            t to List(7) { i -> Tramo(DIAS_SEMANA[i], lunes.plusDays(i.toLong()), lunes.plusDays(i + 1L)) }
        }
        Periodo.MES -> {
            val primero = hoy.withDayOfMonth(1).plusMonths(desplazamiento.toLong())
            val fin = primero.plusMonths(1)
            val lista = mutableListOf<Tramo>()
            var inicio = primero
            while (inicio.isBefore(fin)) {
                val siete = inicio.plusDays(7)
                val hasta = if (siete.isAfter(fin)) fin else siete
                lista += Tramo("${inicio.dayOfMonth}-${hasta.minusDays(1).dayOfMonth}", inicio, hasta)
                inicio = hasta
            }
            "${MESES[primero.monthValue - 1]} ${primero.year}" to lista.toList()
        }
        Periodo.ANIO -> {
            val anio = hoy.year + desplazamiento
            "$anio" to List(12) { m ->
                val desde = LocalDate.of(anio, m + 1, 1)
                Tramo(MESES_CORTOS[m], desde, desde.plusMonths(1))
            }
        }
    }

    val desde = tramos.first().desde
    val hasta = tramos.last().hasta
    fun enRango(d: LocalDate) = !d.isBefore(desde) && d.isBefore(hasta)
    fun enTramo(d: LocalDate, t: Tramo) = !d.isBefore(t.desde) && d.isBefore(t.hasta)

    val barras = tramos.map { t ->
        Barra(
            t.etiqueta,
            gastado = productos.filter { enTramo(dia(it.creadoEn), t) }.sumOf { it.precioCompra * it.cantidad },
            cobrado = pagos.filter { enTramo(dia(it.fecha), t) }.sumOf { it.monto },
        )
    }

    val vendidos = productos.filter { p ->
        p.clienteId != null && p.precioVendido != null && p.fechaVenta?.let { enRango(dia(it)) } == true
    }
    fun gananciaDe(p: Producto) = ((p.precioVendido ?: 0L) - p.precioCompra) * p.cantidad

    return ResumenPeriodo(
        titulo = titulo,
        barras = barras,
        totalGastado = barras.sumOf { it.gastado },
        totalCobrado = barras.sumOf { it.cobrado },
        ganancia = vendidos.sumOf { gananciaDe(it) },
        // Si vendió el mismo producto varias veces, se junta en una sola línea
        porProducto = vendidos.groupBy { it.nombre.trim().lowercase() }
            .map { (_, lista) -> lista.first().nombre to lista.sumOf { gananciaDe(it) } }
            .sortedByDescending { it.second }.take(5),
        porCliente = vendidos.groupBy { it.clienteId }
            .map { (id, lista) -> (nombresClientes[id] ?: "Cliente") to lista.sumOf { gananciaDe(it) } }
            .sortedByDescending { it.second }.take(5),
        desde = desde,
        hasta = hasta,
    )
}

/** Los 12 meses, para los filtros. */
val NOMBRES_MESES: List<String> get() = MESES

/**
 * Traduce lo que elige en los filtros (año + mes) al período que entiende calcularResumen.
 * mes: -1 = esta semana, 0 = todos los meses del año, 1..12 = ese mes.
 */
fun periodoDe(anio: Int, mes: Int, hoy: LocalDate = LocalDate.now()): Pair<Periodo, Int> = when (mes) {
    -1 -> Periodo.SEMANA to 0
    0 -> Periodo.ANIO to (anio - hoy.year)
    else -> Periodo.MES to ((anio - hoy.year) * 12 + (mes - hoy.monthValue))
}