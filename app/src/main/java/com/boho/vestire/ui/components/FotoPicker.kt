package com.boho.vestire.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.util.Imagenes

class FotoPicker(val tomarFoto: () -> Unit, val elegirDeGaleria: () -> Unit)

/** Prepara cámara y galería. `onFoto` recibe la imagen elegida. */
@Composable
fun rememberFotoPicker(onFoto: (Uri) -> Unit): FotoPicker {
    val context = LocalContext.current
    var uriCamara by rememberSaveable { mutableStateOf<Uri?>(null) }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onFoto) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) uriCamara?.let(onFoto)
    }
    return FotoPicker(
        tomarFoto = {
            val uri = Imagenes.nuevaUriCamara(context)
            uriCamara = uri
            camara.launch(uri)
        },
        elegirDeGaleria = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
    )
}

@Composable
fun DialogoFoto(
    picker: FotoPicker,
    tieneFoto: Boolean,
    onQuitar: () -> Unit,
    onCerrar: () -> Unit,
    onHacerPrincipal: (() -> Unit)? = null,
    fotoArchivo: String? = null,            // la foto de este cuadro (para poder verla en grande)
    fotosGaleria: List<String> = emptyList(), // todas las fotos, para deslizar entre ellas
    indiceInicial: Int = 0,                   // con cuál empieza
) {
    val c = Boho.colors
    var viendo by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = c.card,
        title = { Text("Foto", style = MaterialTheme.typography.titleMedium, color = c.ink) },
        text = {
            Column {
                if (fotoArchivo != null) {
                    TextButton(onClick = { viendo = true }) { Text("Ver foto", color = c.ink) }
                } else {
                    TextButton(onClick = {}, enabled = false) { Text("Ver foto · no hay imagen", color = c.mute) }
                }
                TextButton(onClick = { onCerrar(); picker.tomarFoto() }) { Text("Tomar foto", color = c.ink) }
                TextButton(onClick = { onCerrar(); picker.elegirDeGaleria() }) { Text("Elegir de la galería", color = c.ink) }
                if (onHacerPrincipal != null) {
                    TextButton(onClick = { onCerrar(); onHacerPrincipal() }) { Text("Poner como foto principal", color = c.ink) }
                }
                if (tieneFoto) TextButton(onClick = { onCerrar(); onQuitar() }) { Text("Quitar foto", color = c.debt) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar", color = c.mute) } },
    )

    if (viendo && fotoArchivo != null) {
        val lista = if (fotosGaleria.isNotEmpty()) fotosGaleria else listOf(fotoArchivo)
        VisorFoto(lista, indiceInicial) { viendo = false }
    }
}