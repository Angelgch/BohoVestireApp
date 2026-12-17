package com.boho.vestire.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

internal const val SELECT_CLIENTE_CON_SALDO = """
    SELECT c.*,
      COALESCE((SELECT SUM(p.precioVendido * p.cantidad) FROM producto p
                WHERE p.clienteId = c.id AND p.eliminadoEn IS NULL), 0) AS totalVendido,
      COALESCE((SELECT SUM(g.monto) FROM pago g
                WHERE g.clienteId = c.id AND g.eliminadoEn IS NULL), 0) AS totalPagado
    FROM cliente c
"""

@Dao
interface ClienteDao {
    @Insert suspend fun insertar(c: Cliente): Long
    @Update suspend fun actualizar(c: Cliente)

    @Query("SELECT * FROM cliente WHERE id = :id")
    suspend fun obtener(id: Long): Cliente?

    @Query(SELECT_CLIENTE_CON_SALDO + " WHERE c.eliminadoEn IS NULL ORDER BY c.nombre COLLATE NOCASE")
    fun observarConSaldo(): Flow<List<ClienteConSaldo>>

    @Query(SELECT_CLIENTE_CON_SALDO + " WHERE c.id = :id AND c.eliminadoEn IS NULL")
    fun observarConSaldo(id: Long): Flow<ClienteConSaldo?>

    @Query("SELECT * FROM cliente WHERE eliminadoEn IS NOT NULL ORDER BY eliminadoEn DESC")
    fun observarPapelera(): Flow<List<Cliente>>

    @Query("UPDATE cliente SET eliminadoEn = :ts WHERE id = :id")
    suspend fun marcarEliminado(id: Long, ts: Long)

    @Query("UPDATE cliente SET eliminadoEn = NULL WHERE id = :id")
    suspend fun restaurar(id: Long)

    // Papelera vencida: antes de borrar un cliente definitivamente, sus productos vuelven al stock limpios.
    @Query(
        "UPDATE producto SET precioVendido = NULL, fechaVenta = NULL WHERE clienteId IN " +
                "(SELECT id FROM cliente WHERE eliminadoEn IS NOT NULL AND eliminadoEn < :limite)"
    )
    suspend fun liberarProductosDeVencidos(limite: Long)

    @Query("DELETE FROM cliente WHERE eliminadoEn IS NOT NULL AND eliminadoEn < :limite")
    suspend fun borrarVencidos(limite: Long)
}

@Dao
interface ProductoDao {
    @Insert suspend fun insertar(p: Producto): Long
    @Update suspend fun actualizar(p: Producto)

    @Query("SELECT * FROM producto WHERE id = :id")
    suspend fun obtener(id: Long): Producto?

    @Query("SELECT * FROM producto WHERE clienteId IS NULL AND eliminadoEn IS NULL ORDER BY creadoEn DESC")
    fun observarEnStock(): Flow<List<Producto>>

    @Query(
        "SELECT * FROM producto WHERE clienteId IS NOT NULL AND eliminadoEn IS NULL " +
                "AND clienteId IN (SELECT id FROM cliente WHERE eliminadoEn IS NULL) ORDER BY fechaVenta DESC"
    )
    fun observarVendidos(): Flow<List<Producto>>

    // Del más antiguo al más nuevo: así los pagos cubren primero lo más viejo.
    @Query("SELECT * FROM producto WHERE clienteId = :clienteId AND eliminadoEn IS NULL ORDER BY fechaVenta ASC, id ASC")
    fun observarDeCliente(clienteId: Long): Flow<List<Producto>>

    // Para estadísticas: todos los productos vigentes (no borrados, y sin cliente borrado)
    @Query(
        "SELECT * FROM producto WHERE eliminadoEn IS NULL AND " +
                "(clienteId IS NULL OR clienteId IN (SELECT id FROM cliente WHERE eliminadoEn IS NULL))"
    )
    fun observarTodosActivos(): Flow<List<Producto>>

    @Query("SELECT * FROM producto WHERE eliminadoEn IS NOT NULL ORDER BY eliminadoEn DESC")
    fun observarPapelera(): Flow<List<Producto>>

    @Query("UPDATE producto SET clienteId = :clienteId, precioVendido = :precio, fechaVenta = :fecha WHERE id = :id")
    suspend fun vender(id: Long, clienteId: Long, precio: Long, fecha: Long)

    @Query("UPDATE producto SET clienteId = NULL, precioVendido = NULL, fechaVenta = NULL WHERE id = :id")
    suspend fun devolverAStock(id: Long)

    @Query("UPDATE producto SET eliminadoEn = :ts WHERE id = :id")
    suspend fun marcarEliminado(id: Long, ts: Long)

    @Query("UPDATE producto SET eliminadoEn = NULL WHERE id = :id")
    suspend fun restaurar(id: Long)

    @Query("DELETE FROM producto WHERE eliminadoEn IS NOT NULL AND eliminadoEn < :limite")
    suspend fun borrarVencidos(limite: Long)

    @Query("DELETE FROM producto WHERE id = :id")
    suspend fun borrar(id: Long)

    // Al borrar una categoría, sus productos quedan "sin categoría" (los productos NO se borran)
    @Query("UPDATE producto SET categoriaId = NULL WHERE categoriaId = :categoriaId")
    suspend fun quitarCategoria(categoriaId: Long)

    // Cuántos productos usan esta foto (las ventas parciales comparten las fotos del producto original)
    @Query("SELECT COUNT(*) FROM producto WHERE fotoPath = :nombre OR foto2 = :nombre OR foto3 = :nombre")
    suspend fun contarUsosFoto(nombre: String): Int
}

@Dao
interface PagoDao {
    @Insert suspend fun insertar(p: Pago): Long
    @Update suspend fun actualizar(p: Pago)

    @Query("SELECT * FROM pago WHERE clienteId = :clienteId AND eliminadoEn IS NULL ORDER BY fecha DESC")
    fun observarDeCliente(clienteId: Long): Flow<List<Pago>>

    // Para estadísticas: todos los pagos vigentes de clientes vigentes
    @Query(
        "SELECT * FROM pago WHERE eliminadoEn IS NULL AND " +
                "clienteId IN (SELECT id FROM cliente WHERE eliminadoEn IS NULL) ORDER BY fecha DESC"
    )
    fun observarTodosActivos(): Flow<List<Pago>>

    @Query("SELECT * FROM pago WHERE eliminadoEn IS NOT NULL ORDER BY eliminadoEn DESC")
    fun observarPapelera(): Flow<List<Pago>>

    @Query("UPDATE pago SET eliminadoEn = :ts WHERE id = :id")
    suspend fun marcarEliminado(id: Long, ts: Long)

    @Query("UPDATE pago SET eliminadoEn = NULL WHERE id = :id")
    suspend fun restaurar(id: Long)

    // Cuando se borra un cliente, sus pagos viajan con él a la papelera (mismo "ts") y vuelven juntos.
    @Query("UPDATE pago SET eliminadoEn = :ts WHERE clienteId = :clienteId AND eliminadoEn IS NULL")
    suspend fun marcarEliminadosDeCliente(clienteId: Long, ts: Long)

    @Query("UPDATE pago SET eliminadoEn = NULL WHERE clienteId = :clienteId AND eliminadoEn = :ts")
    suspend fun restaurarDeCliente(clienteId: Long, ts: Long)

    @Query("DELETE FROM pago WHERE eliminadoEn IS NOT NULL AND eliminadoEn < :limite")
    suspend fun borrarVencidos(limite: Long)
}

@Dao
interface CategoriaDao {
    @Insert suspend fun insertar(c: Categoria): Long

    @Query("SELECT * FROM categoria ORDER BY nombre COLLATE NOCASE")
    fun observarTodas(): Flow<List<Categoria>>

    @Query("SELECT id FROM categoria WHERE nombre = :nombre COLLATE NOCASE LIMIT 1")
    suspend fun idPorNombre(nombre: String): Long?

    @Query("UPDATE categoria SET nombre = :nombre WHERE id = :id")
    suspend fun renombrar(id: Long, nombre: String)

    @Query("DELETE FROM categoria WHERE id = :id")
    suspend fun eliminar(id: Long)

    // Cuántos productos tiene cada categoría (para mostrarlo al gestionarlas)
    @Query("SELECT categoriaId AS categoriaId, COUNT(*) AS total FROM producto WHERE categoriaId IS NOT NULL AND eliminadoEn IS NULL GROUP BY categoriaId")
    fun observarConteos(): Flow<List<ConteoCategoria>>
}

data class ConteoCategoria(val categoriaId: Long, val total: Int)

@Dao
interface MedioPagoDao {
    @Insert suspend fun insertar(m: MedioPago): Long
    @Update suspend fun actualizar(m: MedioPago)

    @Query("SELECT * FROM medio_pago ORDER BY activo DESC, creadoEn ASC")
    fun observarTodos(): Flow<List<MedioPago>>

    @Query("SELECT * FROM medio_pago WHERE id = :id")
    suspend fun obtener(id: Long): MedioPago?

    @Query("UPDATE medio_pago SET activo = :activo WHERE id = :id")
    suspend fun cambiarActivo(id: Long, activo: Boolean)

    @Query("DELETE FROM medio_pago WHERE id = :id")
    suspend fun eliminar(id: Long)
}