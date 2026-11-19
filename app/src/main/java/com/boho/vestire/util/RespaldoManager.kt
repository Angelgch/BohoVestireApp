package com.boho.vestire.util

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.boho.vestire.data.BohoDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val MS_DIA = 86_400_000L

fun diasDesde(ms: Long): Int = ((System.currentTimeMillis() - ms) / MS_DIA).toInt()

/** 0 = nunca. Devuelve "nunca", "hoy", "ayer" o "hace N días". */
fun textoUltimoRespaldo(ms: Long): String =
    if (ms == 0L) "nunca" else when (val d = diasDesde(ms)) { 0 -> "hoy"; 1 -> "ayer"; else -> "hace $d días" }

/** Toca respaldo si nunca se hizo o ya pasaron 7 días. */
fun respaldoVencido(ms: Long): Boolean = ms == 0L || diasDesde(ms) >= 7

/** Cierra la app y la vuelve a abrir (necesario después de restaurar). */
fun reiniciarApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) }
    if (intent != null) context.startActivity(intent)
    Runtime.getRuntime().exit(0)
}

/**
 * El respaldo es un archivo .zip con:
 *   info.json   -> datos del respaldo
 *   boho.db     -> toda la base de datos (productos, clientes, pagos)
 *   fotos/      -> todas las fotos
 */
class RespaldoManager(
    private val context: Context,
    private val db: BohoDatabase,
    private val ajustes: Ajustes,
) {
    fun nombreSugerido(): String = "boho_respaldo_${LocalDate.now()}.zip"

    /** Crea el .zip en la carpeta temporal y devuelve el archivo. */
    suspend fun crearArchivo(): File = withContext(Dispatchers.IO) {
        // Pasa lo pendiente del "diario" de SQLite al archivo principal para que la copia quede completa
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }

        val carpeta = File(context.cacheDir, "respaldos").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val zip = File(carpeta, nombreSugerido())
        val version = db.openHelper.readableDatabase.version
        val info = """{"app":"BohoVestire","dbVersion":$version,"creado":${System.currentTimeMillis()}}"""

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zip))).use { out ->
            out.putNextEntry(ZipEntry("info.json")); out.write(info.toByteArray()); out.closeEntry()
            out.putNextEntry(ZipEntry("boho.db"))
            FileInputStream(context.getDatabasePath("boho.db")).use { it.copyTo(out) }
            out.closeEntry()
            File(context.filesDir, "fotos").listFiles()?.forEach { foto ->
                out.putNextEntry(ZipEntry("fotos/${foto.name}"))
                FileInputStream(foto).use { it.copyTo(out) }
                out.closeEntry()
            }
        }
        zip
    }

    /** Crea el respaldo y lo escribe en el lugar que ella eligió (Descargas, Drive, etc.). Devuelve un mensaje. */
    suspend fun guardarEn(destino: Uri): String = try {
        val zip = crearArchivo()
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(destino)?.use { out ->
                FileInputStream(zip).use { it.copyTo(out) }
            } ?: throw IllegalStateException("no se pudo escribir en ese lugar")
        }
        ajustes.marcarRespaldoHecho()
        "Respaldo guardado correctamente."
    } catch (e: Exception) {
        "No se pudo guardar el respaldo: ${e.message}"
    }

    /**
     * Reemplaza TODO lo que hay en la app por el contenido del respaldo.
     * Devuelve null si salió bien (después hay que reiniciar la app) o un mensaje de error.
     */
    suspend fun restaurar(origen: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val temp = File(context.cacheDir, "restaurar").apply { deleteRecursively(); mkdirs() }
            var tieneBd = false

            val abierto = context.contentResolver.openInputStream(origen)?.use { input ->
                ZipInputStream(BufferedInputStream(input)).use { zin ->
                    var entrada = zin.nextEntry
                    while (entrada != null) {
                        val nombre = entrada.name
                        val destino: File? = when {
                            nombre == "boho.db" -> { tieneBd = true; File(temp, "boho.db") }
                            nombre.startsWith("fotos/") && !entrada.isDirectory ->
                                File(File(temp, "fotos").apply { mkdirs() }, File(nombre).name) // .name evita rutas raras
                            else -> null
                        }
                        if (destino != null) FileOutputStream(destino).use { zin.copyTo(it) }
                        zin.closeEntry()
                        entrada = zin.nextEntry
                    }
                }
                true
            } ?: false

            if (!abierto) return@withContext "No se pudo abrir el archivo."
            if (!tieneBd) return@withContext "Ese archivo no es un respaldo de Boho Vestire."

            val versionRespaldo = SQLiteDatabase
                .openDatabase(File(temp, "boho.db").path, null, SQLiteDatabase.OPEN_READONLY)
                .use { it.version }
            val versionActual = db.openHelper.readableDatabase.version
            // Un respaldo viejo SÍ se puede restaurar: al reiniciar, la app lo actualiza sola.
            if (versionRespaldo > versionActual) {
                return@withContext "Este respaldo viene de una versión más nueva de la app. Actualiza la app e inténtalo de nuevo."
            }

            db.close()
            val archivoBd = context.getDatabasePath("boho.db")
            val previo = File(context.cacheDir, "boho_previo.db")
            archivoBd.copyTo(previo, overwrite = true) // por si algo falla a la mitad
            try {
                File(archivoBd.path + "-wal").delete()
                File(archivoBd.path + "-shm").delete()
                File(temp, "boho.db").copyTo(archivoBd, overwrite = true)
                val fotos = File(context.filesDir, "fotos")
                fotos.deleteRecursively(); fotos.mkdirs()
                File(temp, "fotos").listFiles()?.forEach { it.copyTo(File(fotos, it.name), overwrite = true) }
            } catch (e: Exception) {
                previo.copyTo(archivoBd, overwrite = true)
                return@withContext "No se pudo restaurar: ${e.message}"
            }
            temp.deleteRecursively()
            null
        } catch (e: Exception) {
            "No se pudo restaurar: ${e.message}"
        }
    }
}