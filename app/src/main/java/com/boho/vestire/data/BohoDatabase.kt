package com.boho.vestire.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Cliente::class, Producto::class, Pago::class, Categoria::class],
    version = 3,
    exportSchema = true,
)
abstract class BohoDatabase : RoomDatabase() {
    abstract fun clienteDao(): ClienteDao
    abstract fun productoDao(): ProductoDao
    abstract fun pagoDao(): PagoDao
    abstract fun categoriaDao(): CategoriaDao

    companion object {
        /** Versión 1 -> 2: los productos ahora pueden tener hasta 3 fotos. No se pierde ningún dato. */
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE producto ADD COLUMN foto2 TEXT")
                db.execSQL("ALTER TABLE producto ADD COLUMN foto3 TEXT")
            }
        }

        /** Categorías que ya vienen listas; ella puede crear más desde el formulario del producto. */
        private val CATEGORIAS_BASE = listOf("Ropa", "Accesorios", "Calzado", "Bolsos", "Joyas", "Otros")

        private fun insertarCategoriasBase(db: SupportSQLiteDatabase) {
            CATEGORIAS_BASE.forEach { db.execSQL("INSERT INTO categoria (nombre) VALUES ('$it')") }
        }

        /** Versión 2 -> 3: aparecen las categorías y cada producto puede tener una. No se pierde ningún dato. */
        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `categoria` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nombre` TEXT NOT NULL)")
                db.execSQL("ALTER TABLE producto ADD COLUMN categoriaId INTEGER")
                insertarCategoriasBase(db)
            }
        }

        fun crear(context: Context): BohoDatabase =
            Room.databaseBuilder(context.applicationContext, BohoDatabase::class.java, "boho.db")
                .addMigrations(MIGRACION_1_2, MIGRACION_2_3)
                .addCallback(object : RoomDatabase.Callback() {
                    // Instalación nueva: se crean las categorías base
                    override fun onCreate(db: SupportSQLiteDatabase) { insertarCategoriasBase(db) }
                })
                .build()
    }
}