package com.example.bonwarung

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.bonwarung.ui.theme.BonWarungTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BonWarungTheme {
                val nav = rememberNavController()
                Scaffold(Modifier.fillMaxSize()) { inner ->
                    val isi = Modifier.fillMaxSize().padding(inner)
                    NavHost(nav, startDestination = "masuk") {
                        composable("masuk") {
                            LayarMasuk(isi, {
                                nav.navigate("pelanggan") { popUpTo("masuk") { inclusive = true } }
                            })
                        }
                        composable("pelanggan") { LayarPelanggan(isi) }
                    }
                }
            }
        }
    }
}
