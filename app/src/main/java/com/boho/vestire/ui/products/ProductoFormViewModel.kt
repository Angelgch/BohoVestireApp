package com.boho.vestire.ui.products

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Producto
import com.boho.vestire.util.Ajustes
import com.boho.vestire.util.Imagenes
import com.boho.vestire.util.centimosATexto
import com.boho.vestire.util.precioSugerido
import com.boho.vestire.util.solesACentimos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductoFormState(
    val nombre: String = "",
    val fotoArchivo: String? = null,
    val compra: String = "",
    val porcentaje: String = "",
    val venta: String = "",
    val ventaManual: Boolean = false, // true = ella escribió el precio; ya no lo recalculamos
    val error: String? = null,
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
    private var original: Producto? = null

    init {
        if (productoId != null) {
            viewModelScope.launch {
                repo.obtenerProducto(productoId)?.let { p ->
                    original = p
                    _estado.value = ProductoFormState(
                        nombre = p.nombre, fotoArchivo = p.fotoPath,
                        compra = centimosATexto(p.precioCompra), porcentaje = p.porcentaje.toString(),
                        venta = centimosATexto(p.precioVenta), ventaManual = true,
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
    fun onVenta(t: String) = _estado.update { it.copy(venta = t, ventaManual = true, error = null) }

    fun fotoDesdeUri(uri: Uri) {
        viewModelScope.launch {
            val nombre = Imagenes.guardarFoto(appContext, uri)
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
        val compra = solesACentimos(s.compra)
        val venta = solesACentimos(s.venta)
        val pct = s.porcentaje.toIntOrNull() ?: 0
        if (s.nombre.isBlank()) { _estado.update { it.copy(error = "Escribe el nombre del producto") }; return }
        if (compra == null || compra < 0) { _estado.update { it.copy(error = "Escribe el precio de compra") }; return }
        if (venta == null || venta < 0) { _estado.update { it.copy(error = "Escribe el precio de venta") }; return }

        viewModelScope.launch {
            val o = original
            if (o == null) {
                repo.crearProducto(
                    Producto(nombre = s.nombre.trim(), fotoPath = s.fotoArchivo, precioCompra = compra, porcentaje = pct, precioVenta = venta),
                )
            } else {
                repo.actualizarProducto(
                    o.copy(nombre = s.nombre.trim(), fotoPath = s.fotoArchivo, precioCompra = compra, porcentaje = pct, precioVenta = venta),
                )
                if (o.fotoPath != null && o.fotoPath != s.fotoArchivo) Imagenes.borrar(appContext, o.fotoPath)
            }
            onListo()
        }
    }

    fun eliminar(onListo: () -> Unit) {
        val o = original ?: return
        viewModelScope.launch { repo.eliminarProducto(o.id); onListo() } // va a la papelera 7 días
    }
}