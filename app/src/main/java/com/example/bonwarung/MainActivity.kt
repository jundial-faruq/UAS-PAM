package com.example.bonwarung

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.bonwarung.ui.theme.BonWarungTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BonWarungTheme {
                val nav = rememberNavController()
                val rute = nav.currentBackStackEntryAsState().value?.destination?.route
                Scaffold(Modifier.fillMaxSize(), bottomBar = {
                    if (rute == "pelanggan" || rute == "kasbon" || rute == "pembayaran" || rute == "staf") NavigationBar {
                        listOf("pelanggan" to "Pelanggan", "kasbon" to "Kasbon", "pembayaran" to "Pembayaran", "staf" to "Staf")
                            .filter { it.first != "staf" || Api.peran == "pemilik" }.forEach { (tujuan, label) ->
                            NavigationBarItem(rute == tujuan, {
                                nav.navigate(tujuan) { popUpTo("pelanggan"); launchSingleTop = true }
                            }, icon = {}, label = { Text(label) })
                        }
                    }
                }) { inner ->
                    val isi = Modifier.fillMaxSize().padding(inner)
                    NavHost(nav, startDestination = "masuk") {
                        composable("masuk") {
                            LayarMasuk(isi, {
                                nav.navigate("pelanggan") { popUpTo("masuk") { inclusive = true } }
                            })
                        }
                        composable("pelanggan") { LayarPelanggan(isi, { nav.navigate("pelanggan/$it") }) }
                        composable("pelanggan/{id}") {
                            LayarDetailPelanggan(isi, it.arguments?.getString("id")!!.toInt(), { nav.popBackStack() }, { k -> nav.navigate("detail/$k") })
                        }
                        composable("staf") { LayarStaf(isi) }
                        composable("pembayaran") { LayarPembayaran(isi, { nav.navigate("detail/$it") }) }
                        composable("kasbon") { LayarKasbon(isi, { nav.navigate("detail/$it") }) }
                        composable("detail/{id}") { LayarDetailKasbon(isi, it.arguments?.getString("id")!!.toInt(), { nav.popBackStack() }) }
                    }
                }
            }
        }
    }
}
