package com.boho.vestire.seguridad

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ResultadoLogin {
    data object Ok : ResultadoLogin
    data object Incorrecto : ResultadoLogin
    data class Bloqueado(val segundos: Int) : ResultadoLogin
}

/** Usuario y contraseña de la app. La primera vez, la contraseña es "12345" y se avisa que la cambie. */
class Credenciales(context: Context) {
    private val prefs = context.getSharedPreferences("seguridad", Context.MODE_PRIVATE)

    val usuario = "geraldine"

    init {
        if (!prefs.contains(CLAVE_HASH)) {
            prefs.edit().putString(CLAVE_HASH, HashClave.crear("12345")).putBoolean(CLAVE_INICIAL, true).apply()
        }
    }

    /** true mientras siga la contraseña de fábrica. */
    val claveInicial: Boolean get() = prefs.getBoolean(CLAVE_INICIAL, false)

    private var fallos = 0
    private var bloqueadoHasta = 0L

    private fun claveCorrecta(clave: String) = HashClave.verificar(clave, prefs.getString(CLAVE_HASH, "") ?: "")

    /** Tras 5 intentos fallidos seguidos hay que esperar 30 segundos. */
    suspend fun iniciarSesion(usuarioIngresado: String, clave: String): ResultadoLogin = withContext(Dispatchers.Default) {
        val ahora = SystemClock.elapsedRealtime()
        if (ahora < bloqueadoHasta) {
            return@withContext ResultadoLogin.Bloqueado(((bloqueadoHasta - ahora + 999) / 1000).toInt())
        }
        val usuarioOk = usuarioIngresado.trim().equals(usuario, ignoreCase = true)
        val claveOk = claveCorrecta(clave) // se calcula siempre para que tarde parecido acierte o no
        if (usuarioOk && claveOk) {
            fallos = 0
            ResultadoLogin.Ok
        } else {
            fallos++
            if (fallos >= 5) {
                fallos = 0
                bloqueadoHasta = ahora + 30_000
                ResultadoLogin.Bloqueado(30)
            } else {
                ResultadoLogin.Incorrecto
            }
        }
    }

    /** Devuelve false si la contraseña actual no es correcta. */
    suspend fun cambiar(actual: String, nueva: String): Boolean = withContext(Dispatchers.Default) {
        if (!claveCorrecta(actual)) {
            false
        } else {
            prefs.edit().putString(CLAVE_HASH, HashClave.crear(nueva)).putBoolean(CLAVE_INICIAL, false).apply()
            true
        }
    }

    private companion object {
        const val CLAVE_HASH = "clave_hash"
        const val CLAVE_INICIAL = "clave_inicial"
    }
}