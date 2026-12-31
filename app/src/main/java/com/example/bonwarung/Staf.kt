package com.example.bonwarung

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

class StafViewModel : DasarViewModel() {
    var daftar by mutableStateOf(listOf<JSONObject>())
        private set
    private var cari = ""

    private suspend fun ambil() {
        val a = JSONArray(Api.request("GET", "/staf?q=" + URLEncoder.encode(cari, "UTF-8")))
        daftar = List(a.length()) { a.getJSONObject(it) }
    }
    fun muat(q: String) { cari = q; jalankan { ambil() } }
    fun kirim(method: String, path: String, body: JSONObject?, selesai: () -> Unit) = jalankan {
        Api.request(method, path, body)
        selesai()
        ambil()
    }
}

@Composable
fun LayarStaf(modifier: Modifier, vm: StafViewModel = viewModel()) {
    var cari by rememberSaveable { mutableStateOf("") }
    var form by remember { mutableStateOf(false) }
    var dipilih by remember { mutableStateOf<JSONObject?>(null) }
    var hapus by remember { mutableStateOf<JSONObject?>(null) }
    val tutup = { form = false; hapus = null; vm.pesan = "" }
    LaunchedEffect(Unit) { vm.muat(cari) }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Staf", style = MaterialTheme.typography.headlineSmall)
        Isian(cari, "Cari nama atau username") { cari = it; vm.muat(it) }
        Button({ dipilih = null; form = true }) { Text("Tambah") }
        Status(vm)
        LazyColumn {
            items(vm.daftar) { s ->
                ListItem(
                    headlineContent = { Text(s.getString("nama")) },
                    supportingContent = {
                        Text("${s.getString("nama_pengguna_email")}, ${s.teks("no_telepon")}\n${s.getString("status_akun")}")
                    },
                    trailingContent = {
                        Column {
                            TextButton({ dipilih = s; form = true }) { Text("Ubah") }
                            TextButton({ hapus = s }) { Text("Hapus") }
                        }
                    }
                )
                HorizontalDivider()
            }
        }
    }
    if (form) {
        val s = dipilih
        FormDialog(
            if (s == null) "Tambah staf" else "Ubah staf",
            listOf(
                "Nama" to (s?.getString("nama") ?: ""),
                "Username" to (s?.getString("nama_pengguna_email") ?: ""),
                (if (s == null) "Kata sandi" else "Kata sandi baru (opsional)") to "",
                "Nomor telepon" to (s?.teks("no_telepon") ?: ""),
                "Status (Aktif/Nonaktif)" to (s?.getString("status_akun") ?: "Aktif")
            ), vm, tutup
        ) { v ->
            val body = JSONObject().put("nama", v[0]).put("username", v[1]).put("password", v[2])
                .put("no_telepon", v[3]).put("status_akun", v[4])
            val path = if (s == null) "/staf" else "/staf/${s.getInt("id_pengguna")}"
            vm.kirim(if (s == null) "POST" else "PUT", path, body) { tutup() }
        }
    }
    hapus?.let { s ->
        KonfirmasiHapus(vm, tutup) { vm.kirim("DELETE", "/staf/${s.getInt("id_pengguna")}", null) { tutup() } }
    }
}
