package com.boho.vestire.ui.payments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Los medios de pago más usados, cada uno con su color para reconocerlo de un vistazo. */
enum class TipoMedio(val clave: String, val etiqueta: String, val color: Color) {
    YAPE("YAPE", "Yape", Color(0xFF742284)),
    PLIN("PLIN", "Plin", Color(0xFF008C95)),
    BCP("BCP", "BCP", Color(0xFF002A8D)),
    BBVA("BBVA", "BBVA", Color(0xFF004481)),
    INTERBANK("INTERBANK", "Interbank", Color(0xFF008A3E)),
    OTRO("OTRO", "Otro", Color(0xFF616161));

    companion object {
        fun desde(clave: String): TipoMedio = entries.firstOrNull { it.clave == clave } ?: OTRO
    }
}

/** Cuadrito de color con las iniciales del medio de pago. */
@Composable
fun InsigniaMedio(tipo: TipoMedio, nombre: String) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(tipo.color),
        contentAlignment = Alignment.Center,
    ) {
        Text(nombre.take(2).uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}