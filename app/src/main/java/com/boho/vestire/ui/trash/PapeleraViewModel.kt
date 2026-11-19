package com.boho.vestire.ui.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Cliente
import com.boho.vestire.data.Pago
import com.boho.vestire.data.Producto
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PapeleraDatos(
    val clientes: List<Cliente> = emptyList(),
    val productos: List<Producto> = emptyList(),
    val pagos: List<Pair<Pago, String>> = emptyList(), // pago + nombre de su cliente
) {
    val vacia get() = clientes.isEmpty() && productos.isEmpty() && pagos.isEmpty()
}

class PapeleraViewModel(private val repo: BohoRepository) : ViewModel() {
    val datos: StateFlow<PapeleraDatos> = combine(
        repo.papeleraClientes(), repo.papeleraProductos(), repo.papeleraPagos(), repo.clientesConSaldo(),
    ) { clientes, productos, pagos, activos ->
        val nombres = activos.associate { it.cliente.id to it.cliente.nombre }
        // Los pagos de un cliente borrado vuelven junto con el cliente, así que aquí solo van los pagos sueltos.
        PapeleraDatos(clientes, productos, pagos.mapNotNull { p -> nombres[p.clienteId]?.let { p to it } })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PapeleraDatos())

    fun restaurarCliente(id: Long) { viewModelScope.launch { repo.restaurarCliente(id) } }
    fun restaurarProducto(id: Long) { viewModelScope.launch { repo.restaurarProducto(id) } }
    fun restaurarPago(id: Long) { viewModelScope.launch { repo.restaurarPago(id) } }
}