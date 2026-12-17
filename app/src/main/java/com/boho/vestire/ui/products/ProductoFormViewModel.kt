package com.boho.vestire.ui.products

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Categoria
import com.boho.vestire.data.ClienteConSaldo
import com.boho.vestire.data.Producto
import com.boho.vestire.util.Ajustes
import com.boho.vestire.util.Imagenes
import com.boho.vestire.util.centimosATexto
import com.boho.vestire.util.precioSugerido
import com.boho.vestire.util.solesACentimos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val MAX_FOTOS = 3

data class ProductoFormState(
    val nombre: String = "",
    val fotos: List<String> = emptyList(), // hasta 3 archivos; la primera es la foto principal (la de las listas)
    val compra: String = "",
    val porcentaje: String = "",
    val venta: String = "",
    val categoriaId: Long? = null,
    val creadoEn: Long = 0L, // cuándo se registró (para contar los días en stock)
    val ventaManual: Boolean = false, // true = ella escribió el precio; ya no lo recalculamos
    val error: String? = null,
    val puedeVender: Boolean = false, // producto ya guardado y todavía en stock
    val cantidad: String = "1",      // unidades iguales que tiene en stock
    val disponibles: Int = 1,         // unidades guardadas (las que se pueden vender)
    val yaVendido: Boolean = false,
)

class ProductoFormViewModel(
    private val repo: BohoRepository,
    ajustes: Ajustes,
    private val productoId: Long?,
    private val appContext: Context,
) : ViewModel() {

    private val _estado = MutableStateFlow(ProductoFormState(porcentaje = ajustes.porcentajePorDefecto.value.toString()))
    val estado: StateFlow<ProductoFormState> = _estado.asStateFlow()

    val esEdicion = productoId != null

    /** Para el diálogo "Vender a…". */
    val clientes: StateFlow<List<ClienteConSaldo>> =
        repo.clientesConSaldo().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categorias: StateFlow<List<Categoria>> =
        repo.categorias().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var original: Producto? = null
    private val fotosOriginales: List<String>
        get() = listOfNotNull(original?.fotoPath, original?.foto2, original?.foto3)

    init {
        if (productoId != null) {
            viewModelScope.launch {
                repo.obtenerProducto(productoId)?.let { p ->
                    original = p
                    _estado.value = ProductoFormState(
                        nombre = p.nombre, fotos = listOfNotNull(p.fotoPath, p.foto2, p.foto3),
                        compra = centimosATexto(p.precioCompra), porcentaje = p.porcentaje.toString(),
                        venta = centimosATexto(p.precioVenta), ventaManual = true,
                        puedeVender = p.clienteId == null, yaVendido = p.clienteId != null,
                        categoriaId = p.categoriaId, creadoEn = p.creadoEn,
                        cantidad = p.cantidad.toString(), disponibles = p.cantidad,
                    )
                }
            }
        }
    }

    private fun recalcular(s: ProductoFormState): ProductoFormState {
        if (s.ventaManual) return s
        val compra = solesACentimos(s.compra)
        val pct = s.porcentaje.toIntOrNull()
        return if (compra != null && pct != null) s.copy(venta = centimosATexto(precioSugerido(compra, pct))) else s
    }

    fun onNombre(t: String) = _estado.update { it.copy(nombre = t, error = null) }
    fun onCompra(t: String) = _estado.update { recalcular(it.copy(compra = t, error = null)) }
    fun onPorcentaje(t: String) = _estado.update {
        recalcular(it.copy(porcentaje = t.filter(Char::isDigit).take(4), ventaManual = false, error = null))
    }
    fun onCategoria(id: Long?) = _estado.update { it.copy(categoriaId = id) }

    /** Crea la categoría y la deja elegida para este producto. */
    fun crearCategoria(nombre: String) {
        viewModelScope.launch {
            val id = repo.crearCategoria(nombre)
            _estado.update { it.copy(categoriaId = id) }
        }
    }

    fun onCantidad(t: String) = _estado.update { it.copy(cantidad = t.filter(Char::isDigit).take(4), error = null) }

    fun onVenta(t: String) = _estado.update { it.copy(venta = t, ventaManual = true, error = null) }

    // ---------------- Fotos (máximo 3) ----------------

    /** Borra el archivo solo si es una foto nueva que todavía no se guardó en el producto. */
    private fun borrarSiEsNueva(nombre: String) {
        if (nombre !in fotosOriginales) Imagenes.borrar(appContext, nombre)
    }

    fun agregarFoto(uri: Uri) {
        if (_estado.value.fotos.size >= MAX_FOTOS) return
        viewModelScope.launch {
            val nombre = Imagenes.guardarFoto(appContext, uri)
            if (nombre == null) {
                _estado.update { it.copy(error = "No se pudo cargar la foto") }
            } else {
                _estado.update {
                    if (it.fotos.size >= MAX_FOTOS) { Imagenes.borrar(appContext, nombre); it }
                    else it.copy(fotos = it.fotos + nombre, error = null)
                }
            }
        }
    }

    fun reemplazarFoto(indice: Int, uri: Uri) {
        viewModelScope.launch {
            val nombre = Imagenes.guardarFoto(appContext, uri)
            if (nombre == null) {
                _estado.update { it.copy(error = "No se pudo cargar la foto") }
            } else {
                _estado.value.fotos.getOrNull(indice)?.let { borrarSiEsNueva(it) }
                _estado.update {
                    val lista = it.fotos.toMutableList()
                    if (indice in lista.indices) lista[indice] = nombre else lista.add(nombre)
                    it.copy(fotos = lista.take(MAX_FOTOS), error = null)
                }
            }
        }
    }

    fun quitarFoto(indice: Int) {
        val quitada = _estado.value.fotos.getOrNull(indice) ?: return
        borrarSiEsNueva(quitada)
        _estado.update { it.copy(fotos = it.fotos.filterIndexed { i, _ -> i != indice }) }
    }

    fun hacerPrincipal(indice: Int) {
        _estado.update {
            val elegida = it.fotos.getOrNull(indice) ?: return@update it
            it.copy(fotos = listOf(elegida) + it.fotos.filterIndexed { i, _ -> i != indice })
        }
    }

    // ---------------- Guardar / vender / eliminar ----------------

    fun guardar(onListo: () -> Unit) {
        val s = _estado.value
        val compra = solesACentimos(s.compra)
        val venta = solesACentimos(s.venta)
        val pct = s.porcentaje.toIntOrNull() ?: 0
        val cant = (s.cantidad.toIntOrNull() ?: 1).coerceIn(1, 9999)
        if (s.nombre.isBlank()) { _estado.update { it.copy(error = "Escribe el nombre del producto") }; return }
        if (compra == null || compra < 0) { _estado.update { it.copy(error = "Escribe el precio de compra") }; return }
        if (venta == null || venta < 0) { _estado.update { it.copy(error = "Escribe el precio de venta") }; return }

        viewModelScope.launch {
            val o = original
            val foto1 = s.fotos.getOrNull(0)
            val foto2 = s.fotos.getOrNull(1)
            val foto3 = s.fotos.getOrNull(2)
            if (o == null) {
                repo.crearProducto(
                    Producto(
                        nombre = s.nombre.trim(), fotoPath = foto1, foto2 = foto2, foto3 = foto3, categoriaId = s.categoriaId,
                        cantidad = cant, precioCompra = compra, porcentaje = pct, precioVenta = venta,
                    ),
                )
            } else {
                repo.actualizarProducto(
                    o.copy(
                        nombre = s.nombre.trim(), fotoPath = foto1, foto2 = foto2, foto3 = foto3, categoriaId = s.categoriaId,
                        cantidad = if (s.yaVendido) o.cantidad else cant, // lo ya vendido no cambia de cantidad
                        precioCompra = compra, porcentaje = pct, precioVenta = venta,
                    ),
                )
                fotosOriginales.filter { it !in s.fotos }.forEach { if (!repo.fotoEnUso(it)) Imagenes.borrar(appContext, it) } // las que quitó (si otra venta no las usa)
            }
            onListo()
        }
    }

    /** Vende este producto al cliente indicado (se guarda la fecha y el precio final). */
    fun vender(clienteId: Long, precio: Long, cantidad: Int, onListo: () -> Unit) {
        val o = original ?: return
        viewModelScope.launch { repo.venderProducto(o.id, clienteId, precio, cantidad); onListo() }
    }

    /** Crea un cliente nuevo desde el diálogo de venta y entrega su id. */
    fun crearCliente(nombre: String, alCrear: (Long) -> Unit) {
        viewModelScope.launch { alCrear(repo.crearCliente(nombre)) }
    }

    fun eliminar(onListo: () -> Unit) {
        val o = original ?: return
        viewModelScope.launch { repo.eliminarProducto(o.id); onListo() } // va a la papelera 7 días
    }
}