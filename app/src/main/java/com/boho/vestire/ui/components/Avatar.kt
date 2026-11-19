package com.boho.vestire.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp

/** Foto redonda del cliente; si no tiene foto, muestra su inicial. */
@Composable
fun AvatarCliente(nombre: String, fotoArchivo: String?, tamano: Dp, modifier: Modifier = Modifier) {
    FotoImagen(fotoArchivo, "Foto de $nombre", modifier.size(tamano).clip(CircleShape), nombre.take(1).uppercase())
}