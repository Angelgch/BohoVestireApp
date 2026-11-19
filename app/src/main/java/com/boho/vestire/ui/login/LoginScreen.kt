package com.boho.vestire.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boho.vestire.BohoApplication
import com.boho.vestire.R
import com.boho.vestire.seguridad.Huella
import com.boho.vestire.seguridad.ResultadoLogin
import com.boho.vestire.ui.components.BohoButton
import com.boho.vestire.ui.components.BohoTextField
import com.boho.vestire.ui.theme.Boho
import kotlinx.coroutines.launch

@Composable
fun LoginScreen() {
    val app = LocalContext.current.applicationContext as BohoApplication
    val c = Boho.colors
    val scope = rememberCoroutineScope()

    var usuario by rememberSaveable { mutableStateOf("geraldine") }
    var clave by remember { mutableStateOf("") } // la contraseña no se guarda ni al girar la pantalla
    var mostrar by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var ocupado by remember { mutableStateOf(false) }

    fun entrar() {
        if (ocupado) return
        scope.launch {
            ocupado = true
            when (val r = app.credenciales.iniciarSesion(usuario, clave)) {
                ResultadoLogin.Ok -> app.sesion.iniciar()
                ResultadoLogin.Incorrecto -> { error = "Usuario o contraseña incorrectos"; clave = "" }
                is ResultadoLogin.Bloqueado -> { error = "Demasiados intentos. Espera ${r.segundos} segundos."; clave = "" }
            }
            ocupado = false
        }
    }

    // Huella: si está activada, se pide sola al aparecer el login y también hay un botón
    val context = LocalContext.current
    val huellaActiva by app.ajustes.huella.collectAsState()
    val huellaDisponible = remember { Huella.disponible(context) }
    val puedeUsarHuella = huellaActiva && huellaDisponible
    var yaPidioHuella by rememberSaveable { mutableStateOf(false) }

    fun pedirHuella() {
        Huella.pedir(
            context, "Entrar a Boho Vestire", "Pon tu dedo en el lector", "Usar contraseña",
            alExito = { app.sesion.iniciar() },
            alFallar = { mensaje -> if (mensaje != null) error = mensaje },
        )
    }

    LaunchedEffect(puedeUsarHuella) {
        if (puedeUsarHuella && !yaPidioHuella) {
            yaPidioHuella = true
            pedirHuella()
        }
    }

    Column(
        Modifier.fillMaxSize().background(c.bg).statusBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(R.drawable.logo_boho), contentDescription = "Logo Boho Vestire",
            modifier = Modifier.size(104.dp).clip(RoundedCornerShape(26.dp)), contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.height(16.dp))
        Text("BOHO", color = c.ink, fontSize = 34.sp, fontWeight = FontWeight.Light, letterSpacing = 8.sp)
        Text("vestire", style = MaterialTheme.typography.labelSmall, color = c.mute)
        Spacer(Modifier.height(32.dp))

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BohoTextField(usuario, { usuario = it; error = null }, "Usuario", Modifier.fillMaxWidth(), accion = ImeAction.Next)
            BohoTextField(
                clave, { clave = it; error = null }, "Contraseña", Modifier.fillMaxWidth(),
                keyboardType = KeyboardType.Password, ocultar = !mostrar,
                accion = ImeAction.Done, alTerminar = ::entrar,
                trailing = {
                    TextButton(onClick = { mostrar = !mostrar }) {
                        Text(if (mostrar) "Ocultar" else "Mostrar", style = MaterialTheme.typography.labelSmall, color = c.mute)
                    }
                },
            )
            error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.debt) }
            BohoButton(if (ocupado) "Entrando…" else "Entrar", ::entrar, Modifier.fillMaxWidth())
            if (puedeUsarHuella) BohoButton("Entrar con huella", ::pedirHuella, Modifier.fillMaxWidth(), relleno = false)
        }
    }
}