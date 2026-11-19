package com.boho.vestire

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    private val sesion get() = (application as BohoApplication).sesion

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BohoApp() }
    }

    // Si la app se queda fuera de la pantalla más de 5 minutos, al volver pide la contraseña.
    override fun onStop() {
        super.onStop()
        sesion.alSalirDeLaApp()
    }

    override fun onStart() {
        super.onStart()
        sesion.alVolverALaApp()
    }
}