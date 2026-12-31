package com.example.bonwarung

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

data class Pelanggan(val id: Int, val nama: String, val telepon: String)

abstract class DasarViewModel : ViewModel() {
    var memuat by mutableStateOf(false)
        private set
    var pesan by mutableStateOf("")

    protected fun jalankan(kerja: suspend () -> Unit) {
        viewModelScope.launch {
            memuat = true
            pesan = ""
            try {
                kerja()
            } catch (e: IOException) {
                pesan = if (e.javaClass == IOException::class.java) e.message.orEmpty()
                else "Tidak dapat terhubung ke server"
            }
            memuat = false
        }
    }
}

class MasukViewModel : DasarViewModel() {
    fun masuk(username: String, sandi: String, berhasil: () -> Unit) {
        if (username.isBlank() || sandi.isBlank()) {
            pesan = "Username dan kata sandi wajib diisi"
            return
        }
        jalankan {
            val body = JSONObject().put("username", username.trim()).put("password", sandi)
            val hasil = JSONObject(Api.request("POST", "/auth/login", body))
            Api.token = hasil.getString("token_akses")
            Api.peran = hasil.getString("peran")
            berhasil()
        }
    }
}

class PelangganViewModel : DasarViewModel() {
    var daftar by mutableStateOf(listOf<Pelanggan>())
        private set

    private suspend fun ambil(cari: String) {
        val data = JSONArray(Api.request("GET", "/pelanggan?q=" + URLEncoder.encode(cari, "UTF-8")))
        daftar = List(data.length()) {
            val o = data.getJSONObject(it)
            val telepon = if (o.isNull("no_telepon")) "" else o.getString("no_telepon")
            Pelanggan(o.getInt("id_pelanggan"), o.getString("nama"), telepon)
        }
    }

    fun muat(cari: String = "") = jalankan { ambil(cari) }

    fun tambah(nama: String, telepon: String, berhasil: () -> Unit) = jalankan {
        Api.request("POST", "/pelanggan", JSONObject().put("nama", nama).put("no_telepon", telepon))
        berhasil()
        ambil("")
    }
}
