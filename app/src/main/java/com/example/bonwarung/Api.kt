package com.example.bonwarung

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Api {
    // 10.0.2.2 = laptop dilihat dari emulator. Untuk HP asli, ganti dengan IP laptop.
    private const val BASE = "http://localhost:3000"
    var token: String? = null
    var peran: String = ""

    suspend fun request(method: String, path: String, body: JSONObject? = null): String =
        withContext(Dispatchers.IO) {
            val c = URL(BASE + path).openConnection() as HttpURLConnection
            try {
                c.requestMethod = method
                c.connectTimeout = 5000
                c.readTimeout = 5000
                token?.let { c.setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    c.doOutput = true
                    c.setRequestProperty("Content-Type", "application/json")
                    c.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                val ok = c.responseCode < 400
                val teks = (if (ok) c.inputStream else c.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (!ok) throw IOException(
                    runCatching { JSONObject(teks).getString("pesan") }.getOrDefault("Terjadi kesalahan")
                )
                teks
            } finally {
                c.disconnect()
            }
        }
}
