package com.boho.vestire.ui.clients

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Cliente
import com.boho.vestire.data.saldo
import com.boho.vestire.util.Imagenes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClienteFormState(
    val nombre: String = "",
    val fotoArchivo: String? = null,
    val saldo: Long = 0L,
    val error: String? = null,
)

class ClienteFormViewModel(
    private val repo: BohoRepository,
    private val clienteId: Long?,
    private val appContext: Context,
) : ViewModel() {
    private val _estado = MutableStateFlow(ClienteFormState())
    val estado: StateFlow<ClienteFormState> = _estado.asStateFlow()
    val esEdicion = clienteId != null
    private var original: Cliente? = null

    init {
        if (clienteId != null) {
            viewModelScope.launch {
                repo.clienteConSaldo(clienteId).first()?.let { cs ->
                    original = cs.cliente
                    _estado.value = ClienteFormState(cs.cliente.nombre, cs.cliente.fotoPath, cs.saldo)
                }
            }
        }
    }

    fun onNombre(t: String) = _estado.update { it.copy(nombre = t, error = null) }

    fun fotoDesdeUri(uri: Uri) {
        viewModelScope.launch {
            val nombre = Imagenes.guardarFoto(appContext, uri, "cli")
            if (nombre == null) {
                _estado.update { it.copy(error = "No se pudo cargar la foto") }
            } else {
                val anterior = _estado.value.fotoArchivo
                if (anterior != null && anterior != original?.fotoPath) Imagenes.borrar(appContext, anterior)
                _estado.update { it.copy(fotoArchivo = nombre, error = null) }
            }
        }
    }

    fun quitarFoto() {
        val actual = _estado.value.fotoArchivo
        if (actual != null && actual != original?.fotoPath) Imagenes.borrar(appContext, actual)
        _estado.update { it.copy(fotoArchivo = null) }
    }

    fun guardar(onListo: () -> Unit) {
        val s = _estado.value
        if (s.nombre.isBlank()) { _estado.update { it.copy(error = "Escribe el nombre del cliente") }; return }
        viewModelScope.launch {
            val o = original
            if (o == null) {
                repo.crearCliente(s.nombre, s.fotoArchivo)
            } else {
                repo.actualizarCliente(o.copy(nombre = s.nombre.trim(), fotoPath = s.fotoArchivo))
                if (o.fotoPath != null && o.fotoPath != s.fotoArchivo) Imagenes.borrar(appContext, o.fotoPath)
            }
            onListo()
        }
    }

    fun eliminar(onListo: () -> Unit) {
        val o = original ?: return
        viewModelScope.launch { repo.eliminarCliente(o.id); onListo() } // va a la papelera 7 días, con sus pagos
    }
}