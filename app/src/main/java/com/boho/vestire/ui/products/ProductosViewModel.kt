package com.boho.vestire.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Categoria
import com.boho.vestire.data.Producto
import com.boho.vestire.util.Ajustes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn

enum class FiltroProductos(val etiqueta: String) {
    STOCK("En stock"), VENDIDOS("Vendidos"), TODOS("Todos")
}

class ProductosViewModel(private val repo: BohoRepository, private val ajustes: Ajustes) : ViewModel() {
    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private val _filtro = MutableStateFlow(FiltroProductos.STOCK)
    val filtro: StateFlow<FiltroProductos> = _filtro.asStateFlow()

    private val _categoria = MutableStateFlow<Long?>(null) // null = todas las categorías
    val categoria: StateFlow<Long?> = _categoria.asStateFlow()

    val categorias: StateFlow<List<Categoria>> =
        repo.categorias().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val porcentajeDefecto: StateFlow<Int> = ajustes.porcentajePorDefecto

    val productos: StateFlow<List<Producto>> = combine(
        repo.productosEnStock(), repo.productosVendidos(), _busqueda, _filtro, _categoria,
    ) { stock, vendidos, texto, filtro, categoria ->
        val base = when (filtro) {
            FiltroProductos.STOCK -> stock
            FiltroProductos.VENDIDOS -> vendidos
            FiltroProductos.TODOS -> (stock + vendidos).sortedByDescending { it.creadoEn }
        }
        val deLaCategoria = if (categoria == null) base else base.filter { it.categoriaId == categoria }
        if (texto.isBlank()) deLaCategoria else deLaCategoria.filter { it.nombre.contains(texto.trim(), ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Lo que va al catálogo: los productos EN STOCK (de la categoría elegida, si hay una). Devuelve (título, lista). */
    suspend fun paraCatalogo(): Pair<String, List<Producto>> {
        val stock = repo.productosEnStock().first()
        val cat = _categoria.value
        val lista = if (cat == null) stock else stock.filter { it.categoriaId == cat }
        val nombre = categorias.value.firstOrNull { it.id == cat }?.nombre
        return (nombre ?: "Disponible ahora") to lista
    }

    fun onBusqueda(texto: String) { _busqueda.value = texto }
    fun onFiltro(filtro: FiltroProductos) { _filtro.value = filtro }
    fun onCategoria(id: Long?) { _categoria.value = id }
    fun cambiarPorcentaje(valor: Int) = ajustes.setPorcentajePorDefecto(valor)
}