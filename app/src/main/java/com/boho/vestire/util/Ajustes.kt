package com.boho.vestire.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferencias simples guardadas en el celular. Más adelante aquí vive también el PIN. */
class Ajustes(context: Context) {
    private val prefs = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    // ---- % de ganancia por defecto ----
    private val _porcentaje = MutableStateFlow(prefs.getInt("porcentaje", 50))
    val porcentajePorDefecto: StateFlow<Int> = _porcentaje.asStateFlow()

    fun setPorcentajePorDefecto(valor: Int) {
        prefs.edit().putInt("porcentaje", valor).apply()
        _porcentaje.value = valor
    }

    // ---- Modo privado (el estado vive en Privacidad.activo; aquí solo se recuerda) ----
    fun iniciar() { Privacidad.activo = prefs.getBoolean("privado", false) }

    fun setModoPrivado(valor: Boolean) {
        prefs.edit().putBoolean("privado", valor).apply()
        Privacidad.activo = valor
    }

    // ---- Último respaldo (0 = nunca) ----
    private val _ultimoRespaldo = MutableStateFlow(prefs.getLong("ultimo_respaldo", 0L))
    val ultimoRespaldo: StateFlow<Long> = _ultimoRespaldo.asStateFlow()

    fun marcarRespaldoHecho() {
        val ahora = System.currentTimeMillis()
        prefs.edit().putLong("ultimo_respaldo", ahora).apply()
        _ultimoRespaldo.value = ahora
    }

    // ---- Entrar con huella ----
    private val _huella = MutableStateFlow(prefs.getBoolean("huella", false))
    val huella: StateFlow<Boolean> = _huella.asStateFlow()

    fun setHuella(valor: Boolean) {
        prefs.edit().putBoolean("huella", valor).apply()
        _huella.value = valor
    }

    // ---- Estilo visual (se guarda el nombre: "LOGO", "CALIDO"...) ----
    private val _estilo = MutableStateFlow(prefs.getString("estilo", "LOGO") ?: "LOGO")
    val estilo: StateFlow<String> = _estilo.asStateFlow()

    fun setEstilo(nombre: String) {
        prefs.edit().putString("estilo", nombre).apply()
        _estilo.value = nombre
    }
}