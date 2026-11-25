package com.boho.vestire.ui.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.data.MedioPago
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MediosPagoViewModel(private val repo: BohoRepository) : ViewModel() {
    val medios: StateFlow<List<MedioPago>> =
        repo.mediosPago().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Activa u oculta una cuenta sin borrarla. */
    fun cambiarActivo(medio: MedioPago, activo: Boolean) {
        viewModelScope.launch { repo.cambiarActivoMedio(medio.id, activo) }
    }
}