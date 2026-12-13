package com.bryanbaquero.inventarioroom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

class MainActivity : ComponentActivity() {
    private val vm: InventarioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                val nav = rememberNavController()
                val avisos = remember { SnackbarHostState() }
                LaunchedEffect(Unit) { vm.mensajes.collect { avisos.showSnackbar(it) } }
                NavHost(nav, startDestination = "inventario") {
                    composable("inventario") {
                        PantallaInventario(vm, avisos, { nav.navigate("donacion") }, { nav.navigate("detalle/$it") }, { nav.navigate("catalogos") })
                    }
                    composable("donacion") { PantallaDonacion(vm, avisos) { nav.popBackStack("inventario", false) } }
                    composable("catalogos") { PantallaCatalogos(vm, avisos) { nav.popBackStack() } }
                    composable("detalle/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                        val id = it.arguments?.getLong("id") ?: 0
                        PantallaDetalle(vm, avisos, id, { nav.navigate("editar/$id") }) { nav.popBackStack("inventario", false) }
                    }
                    composable("editar/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                        PantallaEditar(vm, avisos, it.arguments?.getLong("id") ?: 0) { nav.popBackStack() }
                    }
                }
            }
        }
    }
}
