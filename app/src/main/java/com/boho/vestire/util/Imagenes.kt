package com.boho.vestire.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Las fotos se guardan comprimidas (lado máx. 1024 px, JPEG 80%, ~150-250 KB) dentro de la app.
 * En la base de datos se guarda SOLO EL NOMBRE del archivo ("prod_123.jpg"), no la ruta completa.
 * Así el respaldo se puede restaurar en otro celular.
 */
object Imagenes {
    private const val LADO_MAX = 1024

    fun archivo(context: Context, nombre: String): File =
        File(File(context.filesDir, "fotos"), nombre)

    fun borrar(context: Context, nombre: String?) {
        if (nombre != null) archivo(context, nombre).delete()
    }

    /** Uri temporal donde la cámara deja la foto. */
    fun nuevaUriCamara(context: Context): Uri {
        val dir = File(context.cacheDir, "camara").apply { mkdirs() }
        val temp = File.createTempFile("foto_", ".jpg", dir)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", temp)
    }

    /** Lee la foto, la endereza, la reduce y la guarda. Devuelve el nombre del archivo o null si falló. */
    suspend fun guardarFoto(context: Context, uri: Uri, prefijo: String = "prod"): String? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver

                // 1) medir la foto sin cargarla entera
                val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, medidas) }
                var muestreo = 1
                while (max(medidas.outWidth, medidas.outHeight) / muestreo > LADO_MAX * 2) muestreo *= 2

                // 2) cargarla ya reducida
                val opciones = BitmapFactory.Options().apply { inSampleSize = muestreo }
                val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
                    ?: return@withContext null

                // 3) enderezar (las fotos de cámara vienen "acostadas") y reducir
                val orientacion = resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
                val matriz = Matrix()
                when (orientacion) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> matriz.postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> matriz.postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> matriz.postRotate(270f)
                }
                val escala = LADO_MAX.toFloat() / max(bitmap.width, bitmap.height)
                if (escala < 1f) matriz.postScale(escala, escala)
                val final = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)

                // 4) guardar comprimida
                val dir = File(context.filesDir, "fotos").apply { mkdirs() }
                val nombre = "${prefijo}_${System.currentTimeMillis()}.jpg"
                FileOutputStream(File(dir, nombre)).use { final.compress(Bitmap.CompressFormat.JPEG, 80, it) }
                nombre
            } catch (e: Exception) {
                null
            }
        }
}