package com.boho.vestire.data

enum class EstadoPago { PAGADO, PARCIAL, PENDIENTE }

data class ProductoConEstado(
    val producto: Producto,
    val precio: Long,   // total de esta venta (unidades x precio por unidad)
    val pagado: Long,   // cuánto de ese precio ya está cubierto
    val estado: EstadoPago,
)

/**
 * Los pagos del cliente se reparten sobre sus productos del más antiguo al más nuevo.
 * Ella solo registra "me pagó S/40" y la app decide qué productos quedan pagados, parciales o pendientes.
 * `productos` debe venir ordenado del más antiguo al más nuevo (así lo entrega la base de datos).
 */
fun asignarPagos(productos: List<Producto>, totalPagado: Long): List<ProductoConEstado> {
    var restante = totalPagado.coerceAtLeast(0L)
    return productos.map { p ->
        val precio = (p.precioVendido ?: 0L) * p.cantidad // total de este registro (unidades x precio por unidad)
        val cubierto = minOf(restante, precio)
        restante -= cubierto
        val estado = when {
            cubierto >= precio -> EstadoPago.PAGADO
            cubierto > 0 -> EstadoPago.PARCIAL
            else -> EstadoPago.PENDIENTE
        }
        ProductoConEstado(p, precio, cubierto, estado)
    }
}