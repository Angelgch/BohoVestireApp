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

/** Qué hay que hacer en la base de datos al devolver unidades al stock. */
class PlanDevolucion(
    val actualizar: List<Producto>, // registros que cambian
    val insertar: List<Producto>,   // registros nuevos
    val borrar: List<Long>,         // registros que desaparecen
)

/**
 * Devuelve `cantidad` unidades de un registro vendido (p) al stock.
 * - Si el producto original (raiz) sigue en stock, las unidades se le suman a él.
 * - Si no, las unidades devueltas forman un registro nuevo de stock.
 * - Si se devuelven todas, el registro de venta desaparece (o pasa a stock si no hay original).
 */
fun planDevolucion(p: Producto, cantidad: Int, raiz: Producto?): PlanDevolucion {
    val n = cantidad.coerceIn(1, p.cantidad.coerceAtLeast(1))
    val todo = n >= p.cantidad
    val original = raiz?.takeIf { it.id != p.id && it.clienteId == null && it.eliminadoEn == null }
    return when {
        original != null && todo ->
            PlanDevolucion(listOf(original.copy(cantidad = original.cantidad + n)), emptyList(), listOf(p.id))
        original != null ->
            PlanDevolucion(listOf(original.copy(cantidad = original.cantidad + n), p.copy(cantidad = p.cantidad - n)), emptyList(), emptyList())
        todo ->
            PlanDevolucion(listOf(p.copy(clienteId = null, precioVendido = null, fechaVenta = null)), emptyList(), emptyList())
        else ->
            PlanDevolucion(
                listOf(p.copy(cantidad = p.cantidad - n)),
                listOf(p.copy(id = 0, cantidad = n, clienteId = null, precioVendido = null, fechaVenta = null)),
                emptyList(),
            )
    }
}