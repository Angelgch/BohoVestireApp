package com.boho.vestire

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.boho.vestire.navigation.AppDrawerContent
import com.boho.vestire.navigation.AppNavHost
import com.boho.vestire.navigation.Screen
import com.boho.vestire.seguridad.Huella
import com.boho.vestire.ui.components.BohoTopBar
import com.boho.vestire.ui.login.LoginScreen
import com.boho.vestire.ui.products.VistaPreviaGlobal
import com.boho.vestire.ui.products.VistaPreviaProducto
import com.boho.vestire.ui.theme.AppStyle
import com.boho.vestire.ui.theme.Boho
import com.boho.vestire.ui.theme.BohoTheme
import com.boho.vestire.util.Privacidad
import com.boho.vestire.util.textoUltimoRespaldo
import kotlinx.coroutines.launch

@Composable
fun BohoApp() {
    val app = LocalContext.current.applicationContext as BohoApplication
    val nombreEstilo by app.ajustes.estilo.collectAsState()
    val estilo = AppStyle.entries.firstOrNull { it.name == nombreEstilo } ?: AppStyle.LOGO

    BohoTheme(estilo) {
        // Sin sesión se ve solo el login; al entrar, la app normal. Al cerrar sesión o bloquearse, vuelve el login.
        if (app.sesion.autenticada) ContenidoPrincipal(app, estilo) else LoginScreen()
    }
}

@Composable
private fun ContenidoPrincipal(app: BohoApplication, estilo: AppStyle) {
    val ultimoRespaldo by app.ajustes.ultimoRespaldo.collectAsState()
    val context = LocalContext.current
    val huellaActiva by app.ajustes.huella.collectAsState()
    val huellaDisponible = remember { Huella.disponible(context) }
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    Box(Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                AppDrawerContent(
                    currentRoute = currentRoute,
                    style = estilo,
                    privado = Privacidad.activo,
                    textoRespaldo = "Último respaldo: ${textoUltimoRespaldo(ultimoRespaldo)}",
                    onNavigate = { screen ->
                        scope.launch { drawerState.close() }
                        navController.navigate(screen.route) {
                            popUpTo(Screen.Inicio.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onToggleStyle = {
                        app.ajustes.setEstilo(if (estilo == AppStyle.LOGO) AppStyle.CALIDO.name else AppStyle.LOGO.name)
                    },
                    onTogglePrivado = { app.ajustes.setModoPrivado(!Privacidad.activo) },
                    huellaDisponible = huellaDisponible,
                    huellaActiva = huellaActiva,
                    onToggleHuella = {
                        if (huellaActiva) {
                            app.ajustes.setHuella(false)
                        } else {
                            // se confirma con la huella antes de activarla
                            Huella.pedir(
                                context, "Activar huella", "Confirma con tu huella", "Cancelar",
                                alExito = { app.ajustes.setHuella(true) },
                                alFallar = { },
                            )
                        }
                    },
                    onLogout = { app.sesion.cerrar() },
                )
            },
        ) {
            Scaffold(
                containerColor = Boho.colors.bg,
                topBar = {
                    BohoTopBar(
                        onMenu = { scope.launch { drawerState.open() } },
                        onProfile = { /* luego: perfil */ },
                    )
                },
            ) { padding ->
                AppNavHost(navController, Modifier.padding(padding))
            }
        }

        // Vista previa de producto: encima de todo, incluida la barra de arriba
        VistaPreviaGlobal.producto?.let { VistaPreviaProducto(it) }
    }
}