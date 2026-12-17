package com.boho.vestire.ui.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.Pago
import com.boho.vestire.data.Producto
import com.boho.vestire.data.ProductoConEstado
import com.boho.vestire.data.asignarPagos
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ClienteDetalleViewModel(private val repo: BohoRepository, private val clienteId: Long) : ViewModel() {
    private val activo = SharingStarted.WhileSubscribed(5_000)

    val cliente: StateFlow<ClienteConSaldo?> = repo.clienteConSaldo(clienteId).stateIn(viewModelScope, activo, null)

    /** Productos del cliente con su estado (pagado / parcial / pendiente) ya calculado. */
    val productos: StateFlow<List<ProductoConEstado>> =
        combine(repo.productosDeCliente(clienteId), cliente) { lista, c -> asignarPagos(lista, c?.totalPagado ?: 0L) }
            .stateIn(viewModelScope, activo, emptyList())

    val pagos: StateFlow<List<Pago>> = repo.pagosDeCliente(clienteId).stateIn(viewModelScope, activo, emptyList())
    val stock: StateFlow<List<Producto>> = repo.productosEnStock().stateIn(viewModelScope, activo, emptyList())

    fun registrarPago(monto: Long, nota: String) {
        viewModelScope.launch { repo.registrarPago(clienteId, monto, nota.trim().ifBlank { null }) }
    }

    fun editarPago(pago: Pago, monto: Long, nota: String) {
        viewModelScope.launch { repo.actualizarPago(pago.copy(monto = monto, nota = nota.trim().ifBlank { null })) }
    }

    fun eliminarPago(pago: Pago) {
        viewModelScope.launch { repo.eliminarPago(pago.id) }
    }

    fun vender(producto: Producto, precio: Long, cantidad: Int) {
        viewModelScope.launch { repo.venderProducto(producto.id, clienteId, precio, cantidad) }
    }

    fun cambiarPrecioVendido(producto: Producto, precio: Long) {
        viewModelScope.launch { repo.actualizarProducto(producto.copy(precioVendido = precio)) }
    }

    fun devolverAStock(producto: Producto, cantidad: Int) {
        viewModelScope.launch { repo.devolverAStock(producto.id, cantidad) }
    }
}