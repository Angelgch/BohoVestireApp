package com.boho.vestire.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoFechaHora = DateTimeFormatter.ofPattern("d MMM · h:mm a", Locale.forLanguageTag("es-PE"))

/** 1731436200000 -> "12 nov · 4:30 p. m." */
fun formatFechaHora(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(formatoFechaHora)

/** Días que le quedan a algo en la papelera antes de borrarse para siempre (0 = hoy). */
fun diasRestantesPapelera(eliminadoEn: Long, ahora: Long = System.currentTimeMillis(), dias: Int = 7): Int {
    val msDia = 86_400_000.0
    val restantes = (eliminadoEn + dias * 86_400_000L - ahora) / msDia
    return Math.ceil(restantes).toInt().coerceAtLeast(0)
}