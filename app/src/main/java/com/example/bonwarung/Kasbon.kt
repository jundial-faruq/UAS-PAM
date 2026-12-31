package com.example.bonwarung

import androidx.compose.foundation.clickable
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
import java.text.NumberFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun rupiah(n: Long) = "Rp" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(n)
private fun format(pola: String) = SimpleDateFormat(pola, Locale.US).apply { isLenient = false }
fun keServer(t: String): String? = try {
    if (!Regex("\\d{2}-\\d{2}-\\d{4}").matches(t)) null
    else format("yyyy-MM-dd").format(format("dd-MM-yyyy").parse(t)!!)
} catch (e: ParseException) { null }
fun keLayar(t: String) = t.split("-").reversed().joinToString("-")
private fun mingguDepan() = format("dd-MM-yyyy")
    .format(Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 7) }.time)

private fun JSONArray.objek() = List(length()) { getJSONObject(it) }
private fun JSONObject.ringkas() =
    "Sisa ${rupiah(getLong("sisa"))} dari ${rupiah(getLong("jumlah_kasbon"))}\n" +
        "${getString("status")} • Jatuh tempo ${keLayar(getString("tanggal_jatuh_tempo"))}" +
        if (getInt("terlambat") == 1) " • TERLAMBAT" else ""

class KasbonViewModel : DasarViewModel() {
    var daftar by mutableStateOf(listOf<JSONObject>())
        private set
    var pelanggan by mutableStateOf(listOf<JSONObject>())
        private set
    var detail by mutableStateOf<JSONObject?>(null)
        private set

    var status by mutableStateOf("")
    var tanggal by mutableStateOf("")

    private suspend fun ambil(cari: String) {
        val q = URLEncoder.encode(cari, "UTF-8")
        var path = "/kasbon?q=$q"
        if (status.isNotEmpty()) path += "&status=" + URLEncoder.encode(status, "UTF-8")
        keServer(tanggal)?.let { path += "&tanggal=$it" }
        daftar = JSONArray(Api.request("GET", path)).objek()
    }

    fun muat(cari: String = "") = jalankan {
        pelanggan = JSONArray(Api.request("GET", "/pelanggan")).objek()
        ambil(cari)
    }

    fun tambah(idPelanggan: Int?, jumlah: String, tempo: String, berhasil: () -> Unit) {
        val nilai = jumlah.toLongOrNull()
        val tanggal = keServer(tempo)
        if (idPelanggan == null || nilai == null || nilai <= 0 || tanggal == null) {
            pesan = "Pilih pelanggan, isi jumlah, dan tanggal (DD-MM-YYYY)"
            return
        }
        jalankan {
            val body = JSONObject().put("id_pelanggan", idPelanggan)
                .put("jumlah_kasbon", nilai).put("tanggal_jatuh_tempo", tanggal)
            Api.request("POST", "/kasbon", body)
            berhasil()
            ambil("")
        }
    }

    fun muatDetail(id: Int) = jalankan { detail = JSONObject(Api.request("GET", "/kasbon/$id")) }

    fun bayar(id: Int, jumlah: String, berhasil: () -> Unit) {
        val nilai = jumlah.toLongOrNull()
        if (nilai == null || nilai <= 0) {
            pesan = "Jumlah harus lebih dari 0"
            return
        }
        jalankan {
            Api.request("POST", "/pembayaran", JSONObject().put("id_kasbon", id).put("jumlah_pembayaran", nilai))
            berhasil()
            detail = JSONObject(Api.request("GET", "/kasbon/$id"))
        }
    }
}

@Composable
fun LayarKasbon(modifier: Modifier, buka: (Int) -> Unit, vm: KasbonViewModel = viewModel()) {
    var cari by rememberSaveable { mutableStateOf("") }
    var tambah by rememberSaveable { mutableStateOf(false) }
    var idPelanggan by rememberSaveable { mutableStateOf<Int?>(null) }
    var namaPelanggan by rememberSaveable { mutableStateOf("Pilih pelanggan") }
    var jumlah by rememberSaveable { mutableStateOf("") }
    var tempo by rememberSaveable { mutableStateOf(mingguDepan()) }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.muat(cari) }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Kasbon", style = MaterialTheme.typography.headlineSmall)
        Isian(cari, "Cari nama pelanggan") { cari = it; vm.muat(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("", "Belum Lunas", "Cicilan", "Lunas").forEach { s ->
                FilterChip(vm.status == s, { vm.status = s; vm.muat(cari) }, label = { Text(s.ifEmpty { "Semua" }) })
            }
        }
        Isian(vm.tanggal, "Tanggal kasbon (DD-MM-YYYY)") { vm.tanggal = it; vm.muat(cari) }
        Button({ tambah = !tambah }) { Text(if (tambah) "Batal" else "Tambah") }
        if (tambah) {
            Box {
                OutlinedButton({ menu = true }) { Text(namaPelanggan) }
                DropdownMenu(menu, { menu = false }) {
                    vm.pelanggan.forEach { p ->
                        DropdownMenuItem({ Text(p.getString("nama")) }, {
                            idPelanggan = p.getInt("id_pelanggan")
                            namaPelanggan = p.getString("nama")
                            menu = false
                        })
                    }
                }
            }
            Isian(jumlah, "Jumlah (Rp)") { jumlah = it }
            Isian(tempo, "Jatuh tempo (DD-MM-YYYY)") { tempo = it }
            Button({
                vm.tambah(idPelanggan, jumlah, tempo) { jumlah = ""; cari = ""; tambah = false }
            }, enabled = !vm.memuat) { Text("Simpan") }
        }
        Status(vm)
        LazyColumn {
            items(vm.daftar) { k ->
                ListItem(
                    headlineContent = { Text(k.getString("nama_pelanggan")) },
                    supportingContent = { Text(k.ringkas()) },
                    modifier = Modifier.clickable { buka(k.getInt("id_kasbon")) }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun LayarDetailKasbon(modifier: Modifier, id: Int, kembali: () -> Unit, vm: KasbonViewModel = viewModel()) {
    var jumlah by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(id) { vm.muatDetail(id) }
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(kembali) { Text("< Kembali") }
        Text("Detail Kasbon", style = MaterialTheme.typography.headlineSmall)
        Status(vm)
        val k = vm.detail ?: return@Column
        Text(k.getString("nama_pelanggan"), style = MaterialTheme.typography.titleLarge)
        Text(k.ringkas())
        AksiKasbon(k, { vm.muatDetail(id) }, kembali)
        if (k.getLong("sisa") > 0) {
            Isian(jumlah, "Jumlah pembayaran (Rp)") { jumlah = it }
            Button({ vm.bayar(id, jumlah) { jumlah = "" } }, enabled = !vm.memuat) { Text("Catat pembayaran") }
        }
        Text("Riwayat pembayaran", style = MaterialTheme.typography.titleMedium)
        LazyColumn {
            items(k.getJSONArray("pembayaran").objek()) { b -> BarisBayar(b, { vm.muatDetail(id) }) }
        }
    }
}
