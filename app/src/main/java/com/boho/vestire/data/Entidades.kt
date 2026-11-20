package com.boho.vestire.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * REGLAS DE ESTE ARCHIVO
 * - Todo el dinero se guarda en CÉNTIMOS (Long). S/ 45.50 = 4550. Así nunca hay errores de decimales.
 * - Las fechas se guardan en milisegundos (Long).
 * - "eliminadoEn" != null significa que está en la PAPELERA (7 días) y no se muestra en las listas.
 */

@Entity(tableName = "cliente")
data class Cliente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val fotoPath: String? = null,
    val creadoEn: Long = System.currentTimeMillis(),
    val eliminadoEn: Long? = null,
)

@Entity(
    tableName = "producto",
    foreignKeys = [
        ForeignKey(
            entity = Cliente::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("clienteId")],
)
data class Producto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val fotoPath: String? = null,    // foto principal (la que se ve en las listas)
    val foto2: String? = null,       // fotos extra (máximo 3 en total)
    val foto3: String? = null,
    val categoriaId: Long? = null,   // categoría del producto (ropa, accesorios...)
    val precioCompra: Long,          // lo que pagó ella
    val porcentaje: Int,             // % usado para sugerir el precio
    val precioVenta: Long,           // precio al que quiere vender
    val clienteId: Long? = null,     // null = en stock; con valor = vendido a ese cliente
    val precioVendido: Long? = null, // precio final real de la venta
    val fechaVenta: Long? = null,
    val creadoEn: Long = System.currentTimeMillis(),
    val eliminadoEn: Long? = null,
)

@Entity(
    tableName = "pago",
    foreignKeys = [
        ForeignKey(
            entity = Cliente::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("clienteId")],
)
data class Pago(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clienteId: Long,
    val monto: Long,
    val fecha: Long = System.currentTimeMillis(),
    val nota: String? = null,
    val eliminadoEn: Long? = null,
)

@Entity(tableName = "categoria")
data class Categoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
)

/** Resultado de consulta: un cliente con sus totales ya calculados (el saldo NO se guarda). */
data class ClienteConSaldo(
    @Embedded val cliente: Cliente,
    val totalVendido: Long,
    val totalPagado: Long,
)

val ClienteConSaldo.saldo: Long get() = totalVendido - totalPagado
val Producto.enStock: Boolean get() = clienteId == null