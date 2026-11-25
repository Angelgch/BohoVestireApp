package com.boho.vestire.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.boho.vestire.ui.charts.GraficosScreen
import com.boho.vestire.ui.clients.ClienteDetalleScreen
import com.boho.vestire.ui.clients.ClienteFormScreen
import com.boho.vestire.ui.clients.ClientesScreen
import com.boho.vestire.ui.dashboard.DashboardScreen
import com.boho.vestire.ui.export.ExportarScreen
import com.boho.vestire.ui.login.CambiarContrasenaScreen
import com.boho.vestire.ui.payments.MedioPagoFormScreen
import com.boho.vestire.ui.payments.MediosPagoScreen
import com.boho.vestire.ui.products.ProductoFormScreen
import com.boho.vestire.ui.products.ProductosScreen
import com.boho.vestire.ui.trash.PapeleraScreen

sealed class Screen(val route: String, val title: String) {
    data object Inicio : Screen("inicio", "Inicio")
    data object Productos : Screen("productos", "Productos")
    data object Clientes : Screen("clientes", "Clientes")
    data object Graficos : Screen("graficos", "Gráficos")
    data object Exportar : Screen("exportar", "Exportar y respaldo")
    data object Papelera : Screen("papelera", "Papelera (7 días)")
    data object Contrasena : Screen("contrasena", "Cambiar contraseña")
    data object MediosPago : Screen("medios_pago", "Medios de pago")
}

val mainScreens = listOf(Screen.Inicio, Screen.Productos, Screen.Clientes, Screen.Graficos)
val extraScreens = listOf(Screen.MediosPago, Screen.Exportar, Screen.Papelera, Screen.Contrasena)

private const val PRODUCTO_NUEVO = "producto_form"
private const val PRODUCTO_EDITAR = "producto_form/{id}"
private const val CLIENTE_NUEVO = "cliente_form"
private const val CLIENTE_EDITAR = "cliente_form/{id}"
private const val CLIENTE_DETALLE = "cliente/{id}"
private const val MEDIO_NUEVO = "medio_pago_form"
private const val MEDIO_EDITAR = "medio_pago_form/{id}"

private val argId = listOf(navArgument("id") { type = NavType.LongType })

@Composable
fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController, startDestination = Screen.Inicio.route, modifier = modifier) {
        // ----- Inicio (paso 5) -----
        composable(Screen.Inicio.route) {
            DashboardScreen(
                onNuevoProducto = { navController.navigate(PRODUCTO_NUEVO) },
                onNuevoCliente = { navController.navigate(CLIENTE_NUEVO) },
                onAbrirCliente = { id -> navController.navigate("cliente/$id") },
                onIrARespaldo = { navController.navigate(Screen.Exportar.route) },
                onIrAContrasena = { navController.navigate(Screen.Contrasena.route) },
            )
        }

        // ----- Productos (paso 3) -----
        composable(Screen.Productos.route) {
            ProductosScreen(
                onNuevo = { navController.navigate(PRODUCTO_NUEVO) },
                onEditar = { id -> navController.navigate("producto_form/$id") },
            )
        }
        composable(PRODUCTO_NUEVO) {
            ProductoFormScreen(productoId = null, onTerminar = { navController.popBackStack() })
        }
        composable(PRODUCTO_EDITAR, arguments = argId) { entry ->
            ProductoFormScreen(productoId = entry.arguments?.getLong("id"), onTerminar = { navController.popBackStack() })
        }

        // ----- Clientes y pagos (paso 4) -----
        composable(Screen.Clientes.route) {
            ClientesScreen(
                onNuevo = { navController.navigate(CLIENTE_NUEVO) },
                onAbrir = { id -> navController.navigate("cliente/$id") },
            )
        }
        composable(CLIENTE_NUEVO) {
            ClienteFormScreen(
                clienteId = null,
                onTerminar = { navController.popBackStack() },
                onEliminado = { navController.popBackStack(Screen.Clientes.route, false) },
            )
        }
        composable(CLIENTE_EDITAR, arguments = argId) { entry ->
            ClienteFormScreen(
                clienteId = entry.arguments?.getLong("id"),
                onTerminar = { navController.popBackStack() },
                onEliminado = { navController.popBackStack(Screen.Clientes.route, false) },
            )
        }
        composable(CLIENTE_DETALLE, arguments = argId) { entry ->
            val id = entry.arguments?.getLong("id") ?: return@composable
            ClienteDetalleScreen(
                clienteId = id,
                onVolver = { navController.popBackStack() },
                onEditar = { navController.navigate("cliente_form/$id") },
            )
        }

        // ----- Gráficos y papelera (paso 5) -----
        composable(Screen.Graficos.route) { GraficosScreen() }
        composable(Screen.Papelera.route) { PapeleraScreen() }

        // ----- Exportar y respaldo (paso 6) -----
        composable(Screen.Exportar.route) { ExportarScreen() }

        // ----- Medios de pago -----
        composable(Screen.MediosPago.route) {
            MediosPagoScreen(
                onNuevo = { navController.navigate(MEDIO_NUEVO) },
                onEditar = { id -> navController.navigate("medio_pago_form/$id") },
            )
        }
        composable(MEDIO_NUEVO) { MedioPagoFormScreen(medioId = null, onTerminar = { navController.popBackStack() }) }
        composable(MEDIO_EDITAR, arguments = argId) { entry ->
            MedioPagoFormScreen(medioId = entry.arguments?.getLong("id"), onTerminar = { navController.popBackStack() })
        }

        // ----- Seguridad (paso 9) -----
        composable(Screen.Contrasena.route) { CambiarContrasenaScreen() }
    }
}