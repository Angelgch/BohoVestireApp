package com.boho.vestire.ui.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.saldo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class FiltroClientes(val etiqueta: String) { TODOS("Todos"), CON_DEUDA("Con deuda"), AL_DIA("Al día") }

class ClientesViewModel(repo: BohoRepository) : ViewModel() {
    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private val _filtro = MutableStateFlow(FiltroClientes.TODOS)
    val filtro: StateFlow<FiltroClientes> = _filtro.asStateFlow()

    val clientes: StateFlow<List<ClienteConSaldo>> = combine(repo.clientesConSaldo(), _busqueda, _filtro) { lista, texto, filtro ->
        lista
            .filter {
                when (filtro) {
                    FiltroClientes.TODOS -> true
                    FiltroClientes.CON_DEUDA -> it.saldo > 0
                    FiltroClientes.AL_DIA -> it.saldo <= 0
                }
            }
            .filter { texto.isBlank() || it.cliente.nombre.contains(texto.trim(), ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Suma de lo que te deben todos los clientes. */
    val porCobrar: StateFlow<Long> = repo.clientesConSaldo()
        .map { lista -> lista.sumOf { it.saldo.coerceAtLeast(0L) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    fun onBusqueda(texto: String) { _busqueda.value = texto }
    fun onFiltro(filtro: FiltroClientes) { _filtro.value = filtro }
}