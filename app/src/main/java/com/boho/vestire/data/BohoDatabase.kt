package com.boho.vestire.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Cliente::class, Producto::class, Pago::class, Categoria::class, MedioPago::class],
    version = 5,
    exportSchema = true,
)
abstract class BohoDatabase : RoomDatabase() {
    abstract fun clienteDao(): ClienteDao
    abstract fun productoDao(): ProductoDao
    abstract fun pagoDao(): PagoDao
    abstract fun categoriaDao(): CategoriaDao
    abstract fun medioPagoDao(): MedioPagoDao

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

        /** Versión 3 -> 4: aparece la tabla de medios de pago. No se pierde ningún dato. */
        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `medio_pago` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`tipo` TEXT NOT NULL, `nombre` TEXT NOT NULL, `titular` TEXT NOT NULL, `numero` TEXT NOT NULL, " +
                            "`cci` TEXT, `qrPath` TEXT, `activo` INTEGER NOT NULL, `creadoEn` INTEGER NOT NULL)"
                )
            }
        }

        /** Versión 4 -> 5: los productos tienen cantidad (todos los que ya existían quedan en 1). */
        private val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE producto ADD COLUMN cantidad INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE producto ADD COLUMN origenId INTEGER")
            }
        }

        fun crear(context: Context): BohoDatabase =
            Room.databaseBuilder(context.applicationContext, BohoDatabase::class.java, "boho.db")
                .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)
                .addCallback(object : RoomDatabase.Callback() {
                    // Instalación nueva: se crean las categorías base
                    override fun onCreate(db: SupportSQLiteDatabase) { insertarCategoriasBase(db) }
                })
                .build()
    }
}