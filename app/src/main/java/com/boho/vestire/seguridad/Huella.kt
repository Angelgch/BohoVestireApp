package com.boho.vestire.seguridad

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

/**
 * Huella dactilar con el sistema de Android (no necesita librerías extra).
 * Funciona en Android 10 o más nuevo; en celulares más viejos la opción simplemente no aparece.
 */
object Huella {

    /** true si el celular tiene lector de huella y al menos una huella registrada. */
    fun disponible(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return disponibleApi29(context)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun disponibleApi29(context: Context): Boolean {
        val manager = context.getSystemService(BiometricManager::class.java) ?: return false
        val resultado = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION") manager.canAuthenticate()
        }
        return resultado == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Muestra el cuadro de "pon tu dedo".
     * alExito: la huella coincidió.  alFallar: se canceló (mensaje = null) o hubo un problema (mensaje con el motivo).
     */
    fun pedir(
        context: Context,
        titulo: String,
        subtitulo: String,
        textoCancelar: String,
        alExito: () -> Unit,
        alFallar: (String?) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            alFallar("Este celular no permite usar la huella aquí.")
            return
        }
        pedirApi28(context, titulo, subtitulo, textoCancelar, alExito, alFallar)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun pedirApi28(
        context: Context,
        titulo: String,
        subtitulo: String,
        textoCancelar: String,
        alExito: () -> Unit,
        alFallar: (String?) -> Unit,
    ) {
        val ejecutor = ContextCompat.getMainExecutor(context)
        val constructor = BiometricPrompt.Builder(context)
            .setTitle(titulo)
            .setSubtitle(subtitulo)
            .setNegativeButton(textoCancelar, ejecutor) { _, _ -> alFallar(null) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            constructor.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        }
        constructor.build().authenticate(
            CancellationSignal(), ejecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    alExito()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    // 5 = cancelado, 10 = el usuario canceló, 13 = tocó "Usar contraseña": no hay que mostrar error
                    if (errorCode == 5 || errorCode == 10 || errorCode == 13) alFallar(null) else alFallar(errString?.toString())
                }
            },
        )
    }
}