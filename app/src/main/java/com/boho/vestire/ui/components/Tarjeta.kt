package com.boho.vestire.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.boho.vestire.ui.theme.Boho

/** Fondo de tarjeta con borde suave, según el estilo activo. */
@Composable
fun Modifier.tarjeta(): Modifier {
    val c = Boho.colors
    val forma = RoundedCornerShape(14.dp)
    return this.clip(forma).background(c.card, forma).border(1.dp, c.line, forma)
}