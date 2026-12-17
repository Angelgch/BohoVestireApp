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
import kotlinx.coroutines.launch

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

    private val _ordenAntiguos = MutableStateFlow(false) // true = los que llevan más tiempo primero
    val ordenAntiguos: StateFlow<Boolean> = _ordenAntiguos.asStateFlow()

    /** Cuántos productos tiene cada categoría. */
    val conteos: StateFlow<Map<Long, Int>> =
        repo.conteoCategorias().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val categorias: StateFlow<List<Categoria>> =
        repo.categorias().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val porcentajeDefecto: StateFlow<Int> = ajustes.porcentajePorDefecto

    private class Parametros(val texto: String, val filtro: FiltroProductos, val categoria: Long?, val antiguos: Boolean)

    private val parametros = combine(_busqueda, _filtro, _categoria, _ordenAntiguos) { texto, filtro, categoria, antiguos ->
        Parametros(texto, filtro, categoria, antiguos)
    }

    val productos: StateFlow<List<Producto>> = combine(
        repo.productosEnStock(), repo.productosVendidos(), parametros,
    ) { stock, vendidos, p ->
        val base = when (p.filtro) {
            FiltroProductos.STOCK -> stock
            FiltroProductos.VENDIDOS -> vendidos
            FiltroProductos.TODOS -> (stock + vendidos).sortedByDescending { it.creadoEn }
        }
        val deLaCategoria = if (p.categoria == null) base else base.filter { it.categoriaId == p.categoria }
        val buscados = if (p.texto.isBlank()) deLaCategoria else deLaCategoria.filter { it.nombre.contains(p.texto.trim(), ignoreCase = true) }
        if (p.antiguos) buscados.sortedBy { it.creadoEn } else buscados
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

    /** `resultado` recibe false si el nombre está vacío o ya existe. */
    fun renombrarCategoria(id: Long, nombre: String, resultado: (Boolean) -> Unit) {
        viewModelScope.launch { resultado(repo.renombrarCategoria(id, nombre)) }
    }

    fun eliminarCategoria(id: Long) {
        viewModelScope.launch {
            repo.eliminarCategoria(id)
            if (_categoria.value == id) _categoria.value = null // si estaba filtrando por ella, vuelve a "Todas"
        }
    }
    fun onOrdenAntiguos(activo: Boolean) { _ordenAntiguos.value = activo }
    fun cambiarPorcentaje(valor: Int) = ajustes.setPorcentajePorDefecto(valor)
}