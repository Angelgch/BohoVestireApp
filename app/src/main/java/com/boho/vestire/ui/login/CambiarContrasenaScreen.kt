package com.boho.vestire.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.boho.vestire.BohoApplication
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.theme.Boho
import kotlinx.coroutines.launch

@Composable
fun CambiarContrasenaScreen() {
    val app = LocalContext.current.applicationContext as BohoApplication
    val c = Boho.colors
    val scope = rememberCoroutineScope()

    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var exito by remember { mutableStateOf(false) }
    var ocupado by remember { mutableStateOf(false) }

    fun guardar() {
        if (ocupado) return
        when {
            nueva.length < 4 -> { exito = false; mensaje = "La nueva contraseña debe tener al menos 4 caracteres." }
            nueva != repetir -> { exito = false; mensaje = "Las contraseñas nuevas no coinciden." }
            nueva == actual -> { exito = false; mensaje = "La nueva contraseña debe ser distinta a la actual." }
            else -> scope.launch {
                ocupado = true
                if (app.credenciales.cambiar(actual, nueva)) {
                    exito = true
                    mensaje = "Contraseña actualizada. La usarás la próxima vez que entres."
                    actual = ""; nueva = ""; repetir = ""
                } else {
                    exito = false
                    mensaje = "La contraseña actual no es correcta."
                }
                ocupado = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Cambiar contraseña", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        Text(
            "Usuario: ${app.credenciales.usuario}. Elige una contraseña que recuerdes y que nadie más conozca.",
            style = MaterialTheme.typography.labelSmall, color = c.mute,
        )
        BohoTextField(actual, { actual = it; mensaje = null }, "Contraseña actual", Modifier.fillMaxWidth(), KeyboardType.Password, ocultar = true, accion = ImeAction.Next)
        BohoTextField(nueva, { nueva = it; mensaje = null }, "Contraseña nueva", Modifier.fillMaxWidth(), KeyboardType.Password, ocultar = true, accion = ImeAction.Next)
        BohoTextField(
            repetir, { repetir = it; mensaje = null }, "Repite la contraseña nueva", Modifier.fillMaxWidth(),
            KeyboardType.Password, ocultar = true, accion = ImeAction.Done, alTerminar = ::guardar,
        )
        mensaje?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = if (exito) c.ok else c.debt) }
        BohoButton(if (ocupado) "Guardando…" else "Guardar contraseña", ::guardar, Modifier.fillMaxWidth())
    }
}