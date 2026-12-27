package com.ivanligo.ai.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.ivanligo.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class AiResult(val alternatives: List<String>)

class AiRepository(
    private val historyDao: HistoryDao,
    private val contentResolver: ContentResolver,
) {
    fun history() = historyDao.observeRecent()

    suspend fun generate(mode: String, message: String, imageUri: Uri? = null): AiResult = withContext(Dispatchers.IO) {
        val connection = (URL(BuildConfig.API_BASE_URL.trimEnd('/') + "/api/generate")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        try {
            val body = JSONObject().put("mode", mode).put("message", message)
            imageUri?.let { body.put("image", encodeImage(it)) }
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body.toString()) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: throw IOException("El servidor devolvio una respuesta vacia.")
            val json = JSONObject(response)
            if (status !in 200..299) {
                throw IOException(json.optString("error", "No se pudo conectar con IVANLIGO AI."))
            }
            val alternatives = json.optJSONArray("alternatives").toStringList()
            if (alternatives.isEmpty()) throw IOException("La IA no devolvio alternativas.")
            AiResult(alternatives)
        } finally {
            connection.disconnect()
        }
    }

    private fun encodeImage(uri: Uri): JSONObject {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = contentResolver.openInputStream(uri)
            ?: throw IOException("No se pudo leer la imagen seleccionada.")
        boundsStream.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("El archivo seleccionado no es una imagen valida.")
        }

        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 1920) {
            sampleSize *= 2
        }
        val bitmap = contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply { inSampleSize = sampleSize },
            )
        } ?: throw IOException("No se pudo procesar la imagen seleccionada.")

        val bytes = try {
            ByteArrayOutputStream().use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)) {
                    throw IOException("No se pudo comprimir la imagen.")
                }
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
        if (bytes.size > 2_500_000) {
            throw IOException("La imagen sigue siendo demasiado pesada. Elige otra imagen mas pequena.")
        }
        return JSONObject()
            .put("mimeType", "image/jpeg")
            .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
    }

    suspend fun saveHistory(mode: String, input: String, result: AiResult) {
        val array = JSONArray()
        result.alternatives.forEach(array::put)
        historyDao.insert(HistoryEntry(mode = mode, input = input, alternativesJson = array.toString()))
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index -> optString(index).takeIf(String::isNotBlank) }
    }
}
