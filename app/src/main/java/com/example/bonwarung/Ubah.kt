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

fun JSONObject.teks(k: String) = if (isNull(k)) "" else getString(k)

class UbahViewModel : DasarViewModel() {
    var data by mutableStateOf<JSONObject?>(null)
        private set
    var daftar by mutableStateOf(listOf<JSONObject>())
        private set

    fun muat(path: String) = jalankan { data = JSONObject(Api.request("GET", path)) }
    fun cariBayar(nama: String, tanggal: String) = jalankan {
        var path = "/pembayaran?q=" + URLEncoder.encode(nama, "UTF-8")
        keServer(tanggal)?.let { path += "&tanggal=$it" }
        val a = JSONArray(Api.request("GET", path))
        daftar = List(a.length()) { a.getJSONObject(it) }
    }
    fun kirim(method: String, path: String, body: JSONObject?, selesai: () -> Unit) = jalankan {
        Api.request(method, path, body)
        selesai()
    }
}

@Composable
fun FormDialog(
    judul: String, isian: List<Pair<String, String>>, vm: DasarViewModel,
    tutup: () -> Unit, simpan: (List<String>) -> Unit
) {
    val nilai = remember { mutableStateListOf(*isian.map { it.second }.toTypedArray()) }
    AlertDialog(
        onDismissRequest = tutup,
        title = { Text(judul) },
        text = {
            Column {
                isian.forEachIndexed { i, f -> Isian(nilai[i], f.first) { nilai[i] = it } }
                Status(vm)
            }
        },
        confirmButton = { TextButton({ simpan(nilai.toList()) }, enabled = !vm.memuat) { Text("Simpan") } },
        dismissButton = { TextButton(tutup) { Text("Batal") } }
    )
}

@Composable
fun KonfirmasiHapus(vm: DasarViewModel, tutup: () -> Unit, hapus: () -> Unit) {
    AlertDialog(
        onDismissRequest = tutup,
        title = { Text("Hapus data ini?") },
        text = { Column { Status(vm) } },
        confirmButton = { TextButton(hapus, enabled = !vm.memuat) { Text("Hapus") } },
        dismissButton = { TextButton(tutup) { Text("Batal") } }
    )
}

@Composable
fun TombolAksi(ubah: () -> Unit, hapus: () -> Unit) {
    if (Api.peran == "pemilik") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(ubah) { Text("Ubah") }
        OutlinedButton(hapus) { Text("Hapus") }
    }
}

@Composable
fun LayarDetailPelanggan(modifier: Modifier, id: Int, kembali: () -> Unit, buka: (Int) -> Unit, vm: UbahViewModel = viewModel()) {
    var aksi by remember { mutableStateOf("") }
    val path = "/pelanggan/$id"
    val tutup = { aksi = ""; vm.pesan = "" }
    LaunchedEffect(id) { vm.muat(path) }
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(kembali) { Text("< Kembali") }
        Status(vm)
        val p = vm.data ?: return@Column
        Text(p.getString("nama"), style = MaterialTheme.typography.headlineSmall)
        Text("Telepon: ${p.teks("no_telepon")}\nAlamat: ${p.teks("alamat")}\nKeterangan: ${p.teks("keterangan")}")
        Text("Total piutang: ${rupiah(p.getLong("total_piutang"))}")
        TombolAksi({ aksi = "ubah" }, { aksi = "hapus" })
        val kasbon = p.getJSONArray("kasbon")
        LazyColumn {
            items(List(kasbon.length()) { kasbon.getJSONObject(it) }) { k ->
                ListItem(
                    headlineContent = { Text(rupiah(k.getLong("jumlah_kasbon"))) },
                    supportingContent = { Text("${k.getString("status")}, sisa ${rupiah(k.getLong("sisa"))}") },
                    modifier = Modifier.clickable { buka(k.getInt("id_kasbon")) }
                )
            }
        }
        if (aksi == "ubah") FormDialog(
            "Ubah pelanggan",
            listOf("Nama" to p.getString("nama"), "Nomor telepon" to p.teks("no_telepon"),
                "Alamat" to p.teks("alamat"), "Keterangan" to p.teks("keterangan")),
            vm, tutup
        ) { v ->
            val body = JSONObject().put("nama", v[0]).put("no_telepon", v[1]).put("alamat", v[2]).put("keterangan", v[3])
            vm.kirim("PUT", path, body) { tutup(); vm.muat(path) }
        }
        if (aksi == "hapus") KonfirmasiHapus(vm, tutup) { vm.kirim("DELETE", path, null) { kembali() } }
    }
}

@Composable
fun AksiKasbon(k: JSONObject, berubah: () -> Unit, terhapus: () -> Unit, vm: UbahViewModel = viewModel()) {
    var aksi by remember { mutableStateOf("") }
    val path = "/kasbon/${k.getInt("id_kasbon")}"
    val tutup = { aksi = ""; vm.pesan = "" }
    TombolAksi({ aksi = "ubah" }, { aksi = "hapus" })
    if (aksi == "ubah") FormDialog(
        "Ubah kasbon",
        listOf("Jumlah (Rp)" to k.getLong("jumlah_kasbon").toString(),
            "Tanggal kasbon (DD-MM-YYYY)" to keLayar(k.getString("tanggal_kasbon")),
            "Jatuh tempo (DD-MM-YYYY)" to keLayar(k.getString("tanggal_jatuh_tempo")),
            "Keterangan" to k.teks("keterangan")),
        vm, tutup
    ) { v ->
        val tgl = keServer(v[1])
        val tempo = keServer(v[2])
        if (tgl == null || tempo == null) vm.pesan = "Tanggal harus DD-MM-YYYY"
        else {
            val body = JSONObject().put("id_pelanggan", k.getInt("id_pelanggan"))
                .put("jumlah_kasbon", v[0].toLongOrNull() ?: 0).put("tanggal_kasbon", tgl)
                .put("tanggal_jatuh_tempo", tempo).put("keterangan", v[3])
            vm.kirim("PUT", path, body) { tutup(); berubah() }
        }
    }
    if (aksi == "hapus") KonfirmasiHapus(vm, tutup) { vm.kirim("DELETE", path, null) { terhapus() } }
}

@Composable
fun BarisBayar(b: JSONObject, berubah: () -> Unit, vm: UbahViewModel = viewModel(key = "bayar${b.getInt("id_pembayaran")}")) {
    var aksi by remember { mutableStateOf("") }
    val path = "/pembayaran/${b.getInt("id_pembayaran")}"
    val tutup = { aksi = ""; vm.pesan = "" }
    Column {
        Text("${rupiah(b.getLong("jumlah_pembayaran"))} pada ${keLayar(b.getString("tanggal_pembayaran"))}")
        TombolAksi({ aksi = "ubah" }, { aksi = "hapus" })
        HorizontalDivider()
    }
    if (aksi == "ubah") FormDialog(
        "Ubah pembayaran", listOf("Jumlah (Rp)" to b.getLong("jumlah_pembayaran").toString()), vm, tutup
    ) { v ->
        val body = JSONObject().put("jumlah_pembayaran", v[0].toLongOrNull() ?: 0)
            .put("tanggal_pembayaran", b.getString("tanggal_pembayaran")).put("keterangan", b.teks("keterangan"))
        vm.kirim("PUT", path, body) { tutup(); berubah() }
    }
    if (aksi == "hapus") KonfirmasiHapus(vm, tutup) { vm.kirim("DELETE", path, null) { tutup(); berubah() } }
}

@Composable
fun LayarPembayaran(modifier: Modifier, buka: (Int) -> Unit, vm: UbahViewModel = viewModel()) {
    var cari by rememberSaveable { mutableStateOf("") }
    var tanggal by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.cariBayar(cari, tanggal) }
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Pembayaran", style = MaterialTheme.typography.headlineSmall)
        Isian(cari, "Cari nama pelanggan") { cari = it; vm.cariBayar(it, tanggal) }
        Isian(tanggal, "Tanggal (DD-MM-YYYY)") { tanggal = it; vm.cariBayar(cari, it) }
        Text("Untuk menambah pembayaran, buka menu Kasbon.")
        Status(vm)
        LazyColumn {
            items(vm.daftar) { b ->
                ListItem(
                    headlineContent = { Text("${b.getString("nama_pelanggan")}: ${rupiah(b.getLong("jumlah_pembayaran"))}") },
                    supportingContent = { Text("${keLayar(b.getString("tanggal_pembayaran"))}, dicatat ${b.getString("pencatat")}") },
                    modifier = Modifier.clickable { buka(b.getInt("id_kasbon")) }
                )
            }
        }
    }
}
