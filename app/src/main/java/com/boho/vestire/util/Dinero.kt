package com.boho.vestire.util

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

/** Interruptor global del modo privado. Al cambiarlo, todas las pantallas que muestran montos se redibujan solas. */
object Privacidad {
    var activo by mutableStateOf(false)
}

/** 11500 -> "S/ 115"   |   4550 -> "S/ 45.50"   |   -250 -> "-S/ 2.50" */
fun formatSoles(centimos: Long, ocultable: Boolean = true): String {
    if (ocultable && Privacidad.activo) return "S/ ••••" // para Excel y estados de cuenta se llama con ocultable = false
    val signo = if (centimos < 0) "-" else ""
    val soles = abs(centimos) / 100
    val cts = abs(centimos) % 100
    val miles = String.format(Locale.US, "%,d", soles)
    return if (cts == 0L) "${signo}S/ $miles" else "${signo}S/ $miles.${cts.toString().padStart(2, '0')}"
}

/** Lo que escribe ella ("45", "45.5" o "45,50") -> céntimos. Devuelve null si no es un número. */
fun solesACentimos(texto: String): Long? {
    val num = texto.trim().replace(",", ".").toBigDecimalOrNull() ?: return null
    return num.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
}

/** Precio sugerido = compra + porcentaje. Ej: compra 4000 (S/40) con 75% -> 7000 (S/70). */
fun precioSugerido(compra: Long, porcentaje: Int): Long = compra + (compra * porcentaje + 50) / 100

/** 4000 -> "40"   |   4550 -> "45.50"  (para mostrar dentro de un campo de texto) */
fun centimosATexto(centimos: Long): String {
    val soles = centimos / 100
    val cts = centimos % 100
    return if (cts == 0L) "$soles" else "$soles.${cts.toString().padStart(2, '0')}"
}

/** Ganancia en % sobre lo que pagó. Ej: compra 4000, venta 7000 -> 75. Null si la compra es 0. */
fun porcentajeGanancia(compra: Long, venta: Long): Int? =
    if (compra > 0) Math.round((venta - compra) * 100.0 / compra).toInt() else null