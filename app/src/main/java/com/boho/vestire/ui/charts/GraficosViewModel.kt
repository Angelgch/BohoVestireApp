package com.boho.vestire.ui.charts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.Periodo
import com.boho.vestire.data.ResumenPeriodo
import com.boho.vestire.data.calcularResumen
import com.boho.vestire.data.periodoDe
import com.boho.vestire.data.saldo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class GananciaPor { PRODUCTO, CLIENTE }

enum class OrdenDeuda { MAS, MENOS } // quién debe más / quién debe menos

class GraficosViewModel(repo: BohoRepository) : ViewModel() {
    private val activo = SharingStarted.WhileSubscribed(5_000)
    private val hoy = LocalDate.now()
    val anioActual = hoy.year

    // Filtro de año, y filtro de mes: -1 = esta semana · 0 = todos los meses · 1..12 = ese mes
    private val _anio = MutableStateFlow(hoy.year)
    val anio: StateFlow<Int> = _anio.asStateFlow()

    private val _mes = MutableStateFlow(hoy.monthValue)
    val mes: StateFlow<Int> = _mes.asStateFlow()

    private val _gananciaPor = MutableStateFlow(GananciaPor.PRODUCTO)
    val gananciaPor: StateFlow<GananciaPor> = _gananciaPor.asStateFlow()

    private val _ordenDeuda = MutableStateFlow(OrdenDeuda.MAS)
    val ordenDeuda: StateFlow<OrdenDeuda> = _ordenDeuda.asStateFlow()

    /** Los años que se pueden elegir: desde el primer movimiento que hay registrado hasta el año actual. */
    val anios: StateFlow<List<Int>> = combine(repo.productosActivos(), repo.pagosActivos()) { productos, pagos ->
        val zona = ZoneId.systemDefault()
        fun anioDe(ms: Long) = Instant.ofEpochMilli(ms).atZone(zona).year
        val fechas = productos.flatMap { listOfNotNull(it.creadoEn, it.fechaVenta) } + pagos.map { it.fecha }
        val primero = minOf(fechas.minOfOrNull { anioDe(it) } ?: hoy.year, hoy.year)
        (hoy.year downTo primero).toList()
    }.stateIn(viewModelScope, activo, listOf(hoy.year))

    /** Los dos filtros se aplican juntos: por ejemplo año 2025 + mes noviembre. */
    val resumen: StateFlow<ResumenPeriodo?> = combine(
        repo.clientesConSaldo(), repo.productosActivos(), repo.pagosActivos(), _anio, _mes,
    ) { clientes, productos, pagos, anio, mes ->
        val (periodo, desplazamiento) = periodoDe(anio, mes, hoy)
        calcularResumen(periodo, desplazamiento, productos, pagos, clientes.associate { it.cliente.id to it.cliente.nombre }, hoy)
    }.stateIn(viewModelScope, activo, null)

    /** Clientes que deben algo, del que más debe al que menos (o al revés, según el filtro). */
    val deudores: StateFlow<List<Pair<String, Long>>> = combine(repo.clientesConSaldo(), _ordenDeuda) { lista, orden ->
        val conDeuda = lista.filter { it.saldo > 0 }
        val ordenados = if (orden == OrdenDeuda.MAS) conDeuda.sortedByDescending { it.saldo } else conDeuda.sortedBy { it.saldo }
        ordenados.take(10).map { it.cliente.nombre to it.saldo }
    }.stateIn(viewModelScope, activo, emptyList())

    fun setAnio(valor: Int) {
        _anio.value = valor
        // "Esta semana" solo existe en el año actual
        if (valor != hoy.year && _mes.value == -1) _mes.value = 0
    }

    fun setMes(valor: Int) { _mes.value = valor }
    fun setGananciaPor(valor: GananciaPor) { _gananciaPor.value = valor }
    fun setOrdenDeuda(valor: OrdenDeuda) { _ordenDeuda.value = valor }

    /** El período que está elegido ahora, para exportarlo a Excel. */
    fun periodoElegido(): Pair<Periodo, Int> = periodoDe(_anio.value, _mes.value, hoy)
}