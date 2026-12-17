package com.boho.vestire.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.Barra
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.Periodo
import com.boho.vestire.data.calcularResumen
import com.boho.vestire.data.saldo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardDatos(
    val porCobrar: Long = 0,
    val cobradoMes: Long = 0,
    val invertidoStock: Long = 0,
    val gananciaMes: Long = 0,
    val barrasMes: List<Barra> = emptyList(),
    val deudores: List<ClienteConSaldo> = emptyList(),
    val clientes: List<ClienteConSaldo> = emptyList(),
)

class DashboardViewModel(private val repo: BohoRepository) : ViewModel() {
    val datos: StateFlow<DashboardDatos> = combine(
        repo.clientesConSaldo(), repo.productosActivos(), repo.pagosActivos(),
    ) { clientes, productos, pagos ->
        val nombres = clientes.associate { it.cliente.id to it.cliente.nombre }
        val mes = calcularResumen(Periodo.MES, 0, productos, pagos, nombres)
        DashboardDatos(
            porCobrar = clientes.sumOf { it.saldo.coerceAtLeast(0L) },
            cobradoMes = mes.totalCobrado,
            invertidoStock = productos.filter { it.clienteId == null }.sumOf { it.precioCompra * it.cantidad },
            gananciaMes = mes.ganancia,
            barrasMes = mes.barras,
            deudores = clientes.filter { it.saldo > 0 }.sortedByDescending { it.saldo }.take(3),
            clientes = clientes,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardDatos())

    fun registrarPago(clienteId: Long, monto: Long, nota: String) {
        viewModelScope.launch { repo.registrarPago(clienteId, monto, nota.trim().ifBlank { null }) }
    }
}