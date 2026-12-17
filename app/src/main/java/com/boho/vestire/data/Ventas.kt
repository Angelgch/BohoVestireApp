package com.boho.vestire.data

/** Resultado de vender: lo que queda en stock (null si se vendió todo) y el registro de lo vendido. */
class ResultadoVenta(val restante: Producto?, val vendido: Producto)

/**
 * Reparte una venta de `cantidad` unidades de un producto.
 * - Se vende todo: el mismo registro pasa a "vendido" (restante = null).
 * - Quedan unidades: el registro original baja su cantidad y se crea otro (id = 0) con lo vendido.
 */
fun dividirVenta(p: Producto, cantidad: Int, clienteId: Long, precioUnitario: Long, fecha: Long): ResultadoVenta {
    val n = cantidad.coerceIn(1, p.cantidad.coerceAtLeast(1))
    return if (n >= p.cantidad) {
        ResultadoVenta(null, p.copy(clienteId = clienteId, precioVendido = precioUnitario, fechaVenta = fecha))
    } else {
        ResultadoVenta(
            restante = p.copy(cantidad = p.cantidad - n),
            vendido = p.copy(
                id = 0, cantidad = n, clienteId = clienteId, precioVendido = precioUnitario,
                fechaVenta = fecha, origenId = p.origenId ?: p.id,
            ),
        )
    }
}