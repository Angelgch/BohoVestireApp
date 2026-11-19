package com.boho.vestire.seguridad

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Dice si Gin ya entró. Se bloquea sola si la app estuvo fuera de la pantalla más de MINUTOS_BLOQUEO minutos.
 * (Para cambiar el tiempo, cambia el número de abajo. Con 0 pide la contraseña cada vez que sales de la app.)
 */
class Sesion {
    var autenticada by mutableStateOf(false)
        private set

    private var salioEn = 0L

    fun iniciar() { autenticada = true; salioEn = 0L }
    fun cerrar() { autenticada = false }

    /** La app dejó de verse (se fue a segundo plano). */
    fun alSalirDeLaApp() {
        if (autenticada) salioEn = SystemClock.elapsedRealtime()
    }

    /** La app volvió a verse: si pasó demasiado tiempo, vuelve a pedir la contraseña. */
    fun alVolverALaApp() {
        if (autenticada && salioEn != 0L && SystemClock.elapsedRealtime() - salioEn > MINUTOS_BLOQUEO * 60_000L) {
            autenticada = false
        }
        salioEn = 0L
    }

    companion object {
        const val MINUTOS_BLOQUEO = 5
    }
}