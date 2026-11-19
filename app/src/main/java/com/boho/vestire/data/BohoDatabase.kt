package com.boho.vestire.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Cliente::class, Producto::class, Pago::class],
    version = 2,
    exportSchema = true,
)
abstract class BohoDatabase : RoomDatabase() {
    abstract fun clienteDao(): ClienteDao
    abstract fun productoDao(): ProductoDao
    abstract fun pagoDao(): PagoDao

    companion object {
        /** Versión 1 -> 2: los productos ahora pueden tener hasta 3 fotos. No se pierde ningún dato. */
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE producto ADD COLUMN foto2 TEXT")
                db.execSQL("ALTER TABLE producto ADD COLUMN foto3 TEXT")
            }
        }

        fun crear(context: Context): BohoDatabase =
            Room.databaseBuilder(context.applicationContext, BohoDatabase::class.java, "boho.db")
                .addMigrations(MIGRACION_1_2)
                .build()
    }
}