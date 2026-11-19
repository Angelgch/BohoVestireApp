package com.boho.vestire.seguridad

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * La contraseña NUNCA se guarda: se guarda una "huella" irreversible (PBKDF2 + sal aleatoria).
 * Aunque alguien abra los archivos de la app, no puede leer la contraseña.
 * Formato guardado:  pbkdf2$iteraciones$sal$huella
 */
object HashClave {
    private const val ITERACIONES = 100_000
    private const val LARGO_BITS = 256
    private const val SEPARADOR = "$"

    private fun derivar(clave: String, sal: ByteArray, iteraciones: Int): ByteArray {
        val spec = PBEKeySpec(clave.toCharArray(), sal, iteraciones, LARGO_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun crear(clave: String): String {
        val sal = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val b64 = Base64.getEncoder()
        return listOf("pbkdf2", ITERACIONES.toString(), b64.encodeToString(sal), b64.encodeToString(derivar(clave, sal, ITERACIONES)))
            .joinToString(SEPARADOR)
    }

    fun verificar(clave: String, guardado: String): Boolean {
        val partes = guardado.split(SEPARADOR)
        if (partes.size != 4 || partes[0] != "pbkdf2") return false
        val iteraciones = partes[1].toIntOrNull() ?: return false
        return try {
            val b64 = Base64.getDecoder()
            val esperado = b64.decode(partes[3])
            MessageDigest.isEqual(esperado, derivar(clave, b64.decode(partes[2]), iteraciones))
        } catch (e: Exception) {
            false
        }
    }
}