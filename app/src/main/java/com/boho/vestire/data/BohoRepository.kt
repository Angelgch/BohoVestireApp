package com.boho.vestire.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Único punto de entrada a los datos. Las pantallas (ViewModels) hablan con esta clase,
 * nunca directo con la base de datos.
 */
class BohoRepository(private val db: BohoDatabase) {
    private val clientes = db.clienteDao()
    private val productos = db.productoDao()
    private val pagos = db.pagoDao()
    private val categoriasDao = db.categoriaDao()
    private val mediosDao = db.medioPagoDao()

    private fun ahora() = System.currentTimeMillis()

    companion object {
        const val DIAS_PAPELERA = 7
        private const val MS_DIA = 86_400_000L
    }

    // ---------- Clientes ----------
    fun clientesConSaldo(): Flow<List<ClienteConSaldo>> = clientes.observarConSaldo()
    fun clienteConSaldo(id: Long): Flow<ClienteConSaldo?> = clientes.observarConSaldo(id)

    suspend fun crearCliente(nombre: String, fotoPath: String? = null): Long =
        clientes.insertar(Cliente(nombre = nombre.trim(), fotoPath = fotoPath))

    suspend fun actualizarCliente(c: Cliente) = clientes.actualizar(c)

    suspend fun eliminarCliente(id: Long) {
        val ts = ahora()
        db.withTransaction {
            clientes.marcarEliminado(id, ts)
            pagos.marcarEliminadosDeCliente(id, ts)
        }
    }

    suspend fun restaurarCliente(id: Long) {
        val ts = clientes.obtener(id)?.eliminadoEn ?: return
        db.withTransaction {
            clientes.restaurar(id)
            pagos.restaurarDeCliente(id, ts)
        }
    }

    // ---------- Productos ----------
    fun productosEnStock(): Flow<List<Producto>> = productos.observarEnStock()
    fun productosVendidos(): Flow<List<Producto>> = productos.observarVendidos()
    fun productosDeCliente(clienteId: Long): Flow<List<Producto>> = productos.observarDeCliente(clienteId)
    fun productosActivos(): Flow<List<Producto>> = productos.observarTodosActivos()

    suspend fun obtenerProducto(id: Long): Producto? = productos.obtener(id)
    suspend fun crearProducto(p: Producto): Long = productos.insertar(p)
    suspend fun actualizarProducto(p: Producto) = productos.actualizar(p)
    suspend fun eliminarProducto(id: Long) = productos.marcarEliminado(id, ahora())
    suspend fun restaurarProducto(id: Long) = productos.restaurar(id)

    /**
     * Vende `cantidad` unidades (a `precioFinal` cada una). Si se vende todo, el producto pasa a "vendido".
     * Si quedan unidades, el producto sigue en stock con menos cantidad y se crea un registro aparte con lo vendido.
     */
    suspend fun venderProducto(productoId: Long, clienteId: Long, precioFinal: Long, cantidad: Int = 1) {
        db.withTransaction {
            val p = productos.obtener(productoId) ?: return@withTransaction
            val venta = dividirVenta(p, cantidad, clienteId, precioFinal, ahora())
            if (venta.restante == null) {
                productos.actualizar(venta.vendido)
            } else {
                productos.actualizar(venta.restante)
                productos.insertar(venta.vendido)
            }
        }
    }

    /** Devuelve `cantidad` unidades de una venta al stock (por defecto, todas). */
    suspend fun devolverAStock(productoId: Long, cantidad: Int = Int.MAX_VALUE) {
        db.withTransaction {
            val p = productos.obtener(productoId) ?: return@withTransaction
            val plan = planDevolucion(p, cantidad, p.origenId?.let { productos.obtener(it) })
            plan.actualizar.forEach { productos.actualizar(it) }
            plan.insertar.forEach { productos.insertar(it) }
            plan.borrar.forEach { productos.borrar(it) }
        }
    }

    /** true si algún producto todavía usa esa foto (para no borrar el archivo). */
    suspend fun fotoEnUso(nombre: String): Boolean = productos.contarUsosFoto(nombre) > 0

    // ---------- Medios de pago ----------
    fun mediosPago(): Flow<List<MedioPago>> = mediosDao.observarTodos()
    suspend fun obtenerMedioPago(id: Long): MedioPago? = mediosDao.obtener(id)
    suspend fun guardarMedioPago(m: MedioPago) { if (m.id == 0L) mediosDao.insertar(m) else mediosDao.actualizar(m) }
    suspend fun cambiarActivoMedio(id: Long, activo: Boolean) = mediosDao.cambiarActivo(id, activo)
    suspend fun eliminarMedioPago(id: Long) = mediosDao.eliminar(id)

    // ---------- Categorías ----------
    fun categorias(): Flow<List<Categoria>> = categoriasDao.observarTodas()

    /** id de la categoría -> cuántos productos tiene. */
    fun conteoCategorias(): Flow<Map<Long, Int>> =
        categoriasDao.observarConteos().map { lista -> lista.associate { it.categoriaId to it.total } }

    /** Cambia el nombre. Devuelve false si está vacío o si ya existe OTRA categoría con ese nombre. */
    suspend fun renombrarCategoria(id: Long, nombre: String): Boolean {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) return false
        val existente = categoriasDao.idPorNombre(limpio)
        if (existente != null && existente != id) return false
        categoriasDao.renombrar(id, limpio)
        return true
    }

    /** Borra la categoría; sus productos se quedan, pero sin categoría. */
    suspend fun eliminarCategoria(id: Long) {
        db.withTransaction {
            productos.quitarCategoria(id)
            categoriasDao.eliminar(id)
        }
    }

    /** Crea la categoría; si ya existe una con ese nombre, devuelve la que ya estaba. */
    suspend fun crearCategoria(nombre: String): Long {
        val limpio = nombre.trim()
        return categoriasDao.idPorNombre(limpio) ?: categoriasDao.insertar(Categoria(nombre = limpio))
    }

    // ---------- Pagos ----------
    fun pagosDeCliente(clienteId: Long): Flow<List<Pago>> = pagos.observarDeCliente(clienteId)
    fun pagosActivos(): Flow<List<Pago>> = pagos.observarTodosActivos()

    suspend fun registrarPago(clienteId: Long, monto: Long, nota: String? = null): Long =
        pagos.insertar(Pago(clienteId = clienteId, monto = monto, nota = nota))

    suspend fun actualizarPago(p: Pago) = pagos.actualizar(p)
    suspend fun eliminarPago(id: Long) = pagos.marcarEliminado(id, ahora())
    suspend fun restaurarPago(id: Long) = pagos.restaurar(id)

    // ---------- Papelera (7 días) ----------
    fun papeleraClientes(): Flow<List<Cliente>> = clientes.observarPapelera()
    fun papeleraProductos(): Flow<List<Producto>> = productos.observarPapelera()
    fun papeleraPagos(): Flow<List<Pago>> = pagos.observarPapelera()

    /** Borra definitivamente lo que lleva más de 7 días en la papelera. Se llama al abrir la app. */
    suspend fun purgarPapelera() {
        val limite = ahora() - DIAS_PAPELERA * MS_DIA
        db.withTransaction {
            clientes.liberarProductosDeVencidos(limite)
            pagos.borrarVencidos(limite)
            productos.borrarVencidos(limite)
            clientes.borrarVencidos(limite)
        }
    }

    // ---------- Solo para pruebas (se borra más adelante) ----------
    suspend fun sembrarDatosDePrueba() {
        val cli = crearCliente("Cliente de prueba")
        val blusa = productos.insertar(Producto(nombre = "Blusa", precioCompra = 4000, porcentaje = 75, precioVenta = 7000))
        val falda = productos.insertar(Producto(nombre = "Falda", precioCompra = 2500, porcentaje = 80, precioVenta = 4500))
        productos.insertar(Producto(nombre = "Chaqueta", precioCompra = 6000, porcentaje = 50, precioVenta = 9000))
        venderProducto(blusa, cli, 7000)
        venderProducto(falda, cli, 4500)
        registrarPago(cli, 4000, "Abono de prueba")
    }

    suspend fun vaciarTodo() = withContext(Dispatchers.IO) { db.clearAllTables() }
}