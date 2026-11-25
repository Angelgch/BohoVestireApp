package com.boho.vestire.ui.payments

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.MedioPago
import com.boho.vestire.util.Imagenes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MedioPagoFormState(
    val tipo: String = TipoMedio.YAPE.clave,
    val nombre: String = "",   // solo se usa cuando el tipo es "Otro"
    val titular: String = "",
    val numero: String = "",
    val cci: String = "",
    val qr: String? = null,
    val error: String? = null,
)

class MedioPagoFormViewModel(
    private val repo: BohoRepository,
    private val medioId: Long?,
    private val appContext: Context,
) : ViewModel() {
    private val _estado = MutableStateFlow(MedioPagoFormState())
    val estado: StateFlow<MedioPagoFormState> = _estado.asStateFlow()
    val esEdicion = medioId != null
    private var original: MedioPago? = null

    init {
        if (medioId != null) {
            viewModelScope.launch {
                repo.obtenerMedioPago(medioId)?.let { m ->
                    original = m
                    _estado.value = MedioPagoFormState(
                        tipo = m.tipo, nombre = if (m.tipo == TipoMedio.OTRO.clave) m.nombre else "",
                        titular = m.titular, numero = m.numero, cci = m.cci ?: "", qr = m.qrPath,
                    )
                }
            }
        }
    }

    fun onTipo(clave: String) = _estado.update { it.copy(tipo = clave, error = null) }
    fun onNombre(t: String) = _estado.update { it.copy(nombre = t, error = null) }
    fun onTitular(t: String) = _estado.update { it.copy(titular = t, error = null) }
    fun onNumero(t: String) = _estado.update { it.copy(numero = t, error = null) }
    fun onCci(t: String) = _estado.update { it.copy(cci = t, error = null) }

    fun fotoDesdeUri(uri: Uri) {
        viewModelScope.launch {
            val nombre = Imagenes.guardarFoto(appContext, uri, "qr")
            if (nombre == null) {
                _estado.update { it.copy(error = "No se pudo cargar la imagen") }
            } else {
                val anterior = _estado.value.qr
                if (anterior != null && anterior != original?.qrPath) Imagenes.borrar(appContext, anterior)
                _estado.update { it.copy(qr = nombre, error = null) }
            }
        }
    }

    fun quitarFoto() {
        val actual = _estado.value.qr
        if (actual != null && actual != original?.qrPath) Imagenes.borrar(appContext, actual)
        _estado.update { it.copy(qr = null) }
    }

    fun guardar(onListo: () -> Unit) {
        val s = _estado.value
        val tipo = TipoMedio.desde(s.tipo)
        val nombre = if (tipo == TipoMedio.OTRO) s.nombre.trim() else tipo.etiqueta
        if (nombre.isEmpty()) { _estado.update { it.copy(error = "Escribe el nombre del medio de pago") }; return }
        if (s.numero.isBlank() && s.qr == null) { _estado.update { it.copy(error = "Pon el número o sube el QR") }; return }

        viewModelScope.launch {
            val base = original ?: MedioPago(tipo = tipo.clave, nombre = nombre)
            repo.guardarMedioPago(
                base.copy(
                    tipo = tipo.clave, nombre = nombre, titular = s.titular.trim(), numero = s.numero.trim(),
                    cci = s.cci.trim().ifEmpty { null }, qrPath = s.qr,
                ),
            )
            val viejo = original?.qrPath
            if (viejo != null && viejo != s.qr) Imagenes.borrar(appContext, viejo) // el QR que reemplazó o quitó
            onListo()
        }
    }

    fun eliminar(onListo: () -> Unit) {
        val o = original ?: return
        viewModelScope.launch {
            repo.eliminarMedioPago(o.id)
            Imagenes.borrar(appContext, o.qrPath)
            onListo()
        }
    }
}