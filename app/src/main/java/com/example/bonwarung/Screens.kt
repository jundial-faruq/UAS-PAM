package com.example.bonwarung

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun Isian(nilai: String, label: String, ubah: (String) -> Unit) {
    OutlinedTextField(nilai, ubah, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        visualTransformation = if (label.startsWith("Kata sandi")) PasswordVisualTransformation() else VisualTransformation.None)
}

@Composable
fun Status(vm: DasarViewModel) {
    if (vm.memuat) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (vm.pesan.isNotEmpty()) Text(vm.pesan, color = MaterialTheme.colorScheme.error)
}

@Composable
fun LayarMasuk(modifier: Modifier, berhasil: () -> Unit, vm: MasukViewModel = viewModel()) {
    var username by rememberSaveable { mutableStateOf("") }
    var sandi by rememberSaveable { mutableStateOf("") }
    Column(modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("BonWarung", style = MaterialTheme.typography.headlineMedium)
        Isian(username, "Username") { username = it }
        OutlinedTextField(
            sandi, { sandi = it }, Modifier.fillMaxWidth(), label = { Text("Kata sandi") },
            singleLine = true, visualTransformation = PasswordVisualTransformation()
        )
        Status(vm)
        Button({ vm.masuk(username, sandi, berhasil) }, Modifier.fillMaxWidth(), enabled = !vm.memuat) {
            Text("Masuk")
        }
    }
}

@Composable
fun LayarPelanggan(modifier: Modifier, buka: (Int) -> Unit, vm: PelangganViewModel = viewModel()) {
    var cari by rememberSaveable { mutableStateOf("") }
    var nama by rememberSaveable { mutableStateOf("") }
    var telepon by rememberSaveable { mutableStateOf("") }
    var tambah by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.muat() }
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Pelanggan", style = MaterialTheme.typography.headlineSmall)
        Isian(cari, "Cari nama atau telepon") { cari = it; vm.muat(it) }
        if (Api.peran == "pemilik") {
            Button({ tambah = !tambah }) { Text(if (tambah) "Batal" else "Tambah") }
        }
        if (tambah) {
            Isian(nama, "Nama") { nama = it }
            Isian(telepon, "Nomor telepon") { telepon = it }
            Button({
                vm.tambah(nama, telepon) { nama = ""; telepon = ""; cari = ""; tambah = false }
            }, enabled = !vm.memuat) { Text("Simpan") }
        }
        Status(vm)
        LazyColumn {
            items(vm.daftar, key = { it.id }) {
                ListItem(headlineContent = { Text(it.nama) }, supportingContent = { Text(it.telepon) },
                    modifier = Modifier.clickable { buka(it.id) })
                HorizontalDivider()
            }
        }
    }
}
