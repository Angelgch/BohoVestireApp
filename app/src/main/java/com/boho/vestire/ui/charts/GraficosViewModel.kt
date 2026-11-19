package com.boho.vestire.ui.charts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Periodo
import com.boho.vestire.data.ResumenPeriodo
import com.boho.vestire.data.calcularResumen
import com.boho.vestire.data.saldo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class VistaRanking(val etiqueta: String) {
    PRODUCTO("Por producto"), CLIENTE("Por cliente"), DEUDA("Quién debe más")
}

class GraficosViewModel(repo: BohoRepository) : ViewModel() {
    private val activo = SharingStarted.WhileSubscribed(5_000)

    private val _periodo = MutableStateFlow(Periodo.MES)
    val periodo: StateFlow<Periodo> = _periodo.asStateFlow()

    private val _desplazamiento = MutableStateFlow(0) // 0 = actual, -1 = anterior...
    val desplazamiento: StateFlow<Int> = _desplazamiento.asStateFlow()

    private val _vista = MutableStateFlow(VistaRanking.PRODUCTO)
    val vista: StateFlow<VistaRanking> = _vista.asStateFlow()

    val resumen: StateFlow<ResumenPeriodo?> = combine(
        repo.clientesConSaldo(), repo.productosActivos(), repo.pagosActivos(), _periodo, _desplazamiento,
    ) { clientes, productos, pagos, periodo, desp ->
        calcularResumen(periodo, desp, productos, pagos, clientes.associate { it.cliente.id to it.cliente.nombre })
    }.stateIn(viewModelScope, activo, null)

    val deudores: StateFlow<List<Pair<String, Long>>> = repo.clientesConSaldo().map { lista ->
        lista.filter { it.saldo > 0 }.sortedByDescending { it.saldo }.take(8).map { it.cliente.nombre to it.saldo }
    }.stateIn(viewModelScope, activo, emptyList())

    fun setPeriodo(p: Periodo) { _periodo.value = p; _desplazamiento.value = 0 }
    fun anterior() { _desplazamiento.update { it - 1 } }
    fun siguiente() { _desplazamiento.update { minOf(it + 1, 0) } } // no se puede ir al futuro
    fun setVista(v: VistaRanking) { _vista.value = v }
}