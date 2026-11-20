package com.boho.vestire

import android.app.Application
import com.boho.vestire.data.BohoDatabase
import com.boho.vestire.data.BohoRepository
import com.boho.vestire.estado.GeneradorCatalogo
import com.boho.vestire.estado.GeneradorEstadoCuenta
import com.boho.vestire.estado.GeneradorFichaProducto
import com.boho.vestire.excel.ExportadorExcel
import com.boho.vestire.seguridad.Credenciales
import com.boho.vestire.seguridad.Sesion
import com.boho.vestire.util.Ajustes
import com.boho.vestire.util.RespaldoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BohoApplication : Application() {
    val database by lazy { BohoDatabase.crear(this) }
    val repository by lazy { BohoRepository(database) }
    val ajustes by lazy { Ajustes(this) }
    val respaldos by lazy { RespaldoManager(this, database, ajustes) }
    val exportador by lazy { ExportadorExcel(this, repository) }
    val estadoCuenta by lazy { GeneradorEstadoCuenta(this) }
    val fichaProducto by lazy { GeneradorFichaProducto(this) }
    val catalogo by lazy { GeneradorCatalogo(this) }
    val credenciales by lazy { Credenciales(this) }
    val sesion = Sesion()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ajustes.iniciar() // recuerda si el modo privado estaba activado
        scope.launch { credenciales } // prepara la contraseña en segundo plano (la primera vez tarda un poquito)
        scope.launch { repository.purgarPapelera() } // limpia lo que lleva +7 días en la papelera
    }
}