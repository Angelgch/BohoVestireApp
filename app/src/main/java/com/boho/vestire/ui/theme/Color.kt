package com.boho.vestire.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Todos los colores de la app viven aquí como "tokens". Las pantallas nunca usan hex directo. */
@Immutable
data class BohoColors(
    val bg: Color,      // fondo
    val card: Color,    // tarjetas
    val ink: Color,     // texto principal
    val mute: Color,    // texto secundario
    val line: Color,    // bordes
    val chip: Color,    // fondos suaves (etiquetas, fotos vacías)
    val btn: Color,     // botón / acento
    val btnInk: Color,  // texto sobre botón
    val ok: Color,      // pagado
    val debt: Color,    // deuda
    val bar1: Color,    // gráficos: gastado
    val bar2: Color,    // gráficos: cobrado
    val bar3: Color,    // gráficos: rankings
)

// Estilo A: colores del logo (monocromo)
val LogoColors = BohoColors(
    bg = Color(0xFFFFFEFE), card = Color(0xFFFFFEFE), ink = Color(0xFF444343),
    mute = Color(0xFF676767), line = Color(0xFFDADADA), chip = Color(0xFFE9E8E8),
    btn = Color(0xFF444343), btnInk = Color(0xFFFFFEFE),
    ok = Color(0xFF4F6B45), debt = Color(0xFF9A4A32),
    bar1 = Color(0xFF444343), bar2 = Color(0xFF9B9A9A), bar3 = Color(0xFF616161),
)

// Estilo B: boho cálido
val CalidoColors = BohoColors(
    bg = Color(0xFFF9F6F0), card = Color(0xFFFFFFFF), ink = Color(0xFF444343),
    mute = Color(0xFF6A6159), line = Color(0xFFE8DFD2), chip = Color(0xFFF2EBE1),
    btn = Color(0xFFC27A5E), btnInk = Color(0xFF2A2423),
    ok = Color(0xFF4F6B45), debt = Color(0xFF9A4A32),
    bar1 = Color(0xFFC27A5E), bar2 = Color(0xFF8B9D83), bar3 = Color(0xFFC27A5E),
)

// Más adelante: val OscuroColors = BohoColors(...) y listo.