package com.boho.vestire.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Cliente::class, Producto::class, Pago::class],
    version = 1,
    exportSchema = true,
)
abstract class BohoDatabase : RoomDatabase() {
    abstract fun clienteDao(): ClienteDao
    abstract fun productoDao(): ProductoDao
    abstract fun pagoDao(): PagoDao

    companion object {
        fun crear(context: Context): BohoDatabase =
            Room.databaseBuilder(context.applicationContext, BohoDatabase::class.java, "boho.db").build()
    }
}
