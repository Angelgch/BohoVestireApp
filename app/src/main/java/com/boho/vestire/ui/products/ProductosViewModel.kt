package com.boho.vestire.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Producto
import com.boho.vestire.util.Ajustes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class FiltroProductos(val etiqueta: String) {
    STOCK("En stock"), VENDIDOS("Vendidos"), TODOS("Todos")
}

class ProductosViewModel(repo: BohoRepository, private val ajustes: Ajustes) : ViewModel() {
    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private val _filtro = MutableStateFlow(FiltroProductos.STOCK)
    val filtro: StateFlow<FiltroProductos> = _filtro.asStateFlow()

    val porcentajeDefecto: StateFlow<Int> = ajustes.porcentajePorDefecto

    val productos: StateFlow<List<Producto>> = combine(
        repo.productosEnStock(), repo.productosVendidos(), _busqueda, _filtro,
    ) { stock, vendidos, texto, filtro ->
        val base = when (filtro) {
            FiltroProductos.STOCK -> stock
            FiltroProductos.VENDIDOS -> vendidos
            FiltroProductos.TODOS -> (stock + vendidos).sortedByDescending { it.creadoEn }
        }
        if (texto.isBlank()) base else base.filter { it.nombre.contains(texto.trim(), ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onBusqueda(texto: String) { _busqueda.value = texto }
    fun onFiltro(filtro: FiltroProductos) { _filtro.value = filtro }
    fun cambiarPorcentaje(valor: Int) = ajustes.setPorcentajePorDefecto(valor)
}