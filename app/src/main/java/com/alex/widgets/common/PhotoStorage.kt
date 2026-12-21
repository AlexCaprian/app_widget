package com.alex.widgets.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Copia fotos da galeria para dentro do app, já reduzidas.
 * O widget recebe a imagem por um canal com limite de memória, por isso ela não pode ser grande.
 */
object PhotoStorage {
    private const val MAX_SIZE = 720

    private fun dir(context: Context) = File(context.filesDir, "photos").apply { mkdirs() }

    /** Salva a foto escolhida e devolve o caminho do arquivo, ou null se não deu para ler. */
    fun saveScaled(context: Context, uri: Uri, prefix: String): String? {
        val bitmap = runCatching { decode(context, uri) }.getOrNull() ?: return null
        val file = File(dir(context), "${prefix}_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        return file.absolutePath
    }

    /** Apaga as fotos antigas de um widget, menos a que está em uso. */
    fun cleanup(context: Context, prefix: String, keepPath: String? = null) {
        dir(context).listFiles()
            ?.filter { it.name.startsWith("${prefix}_") && it.absolutePath != keepPath }
            ?.forEach { it.delete() }
    }

    fun load(path: String?): Bitmap? = path?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder já corrige a rotação das fotos da câmera.
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val scale = MAX_SIZE.toFloat() / max(w, h)
                if (scale < 1f) decoder.setTargetSize((w * scale).roundToInt(), (h * scale).roundToInt())
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIZE) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val scale = MAX_SIZE.toFloat() / max(raw.width, raw.height)
        if (scale >= 1f) return raw
        val scaled = Bitmap.createScaledBitmap(raw, (raw.width * scale).roundToInt(), (raw.height * scale).roundToInt(), true)
        if (scaled != raw) raw.recycle()
        return scaled
    }
}
