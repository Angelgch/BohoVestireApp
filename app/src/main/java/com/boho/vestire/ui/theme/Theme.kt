package com.boho.vestire.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppStyle(val label: String) {
    LOGO("Logo"),
    CALIDO("Cálido"),
    // OSCURO("Oscuro")  ← se agrega después
}

val LocalBohoColors = staticCompositionLocalOf { LogoColors }

/** Uso en cualquier pantalla: Boho.colors.bg, Boho.colors.ink, etc. */
object Boho {
    val colors: BohoColors
        @Composable @ReadOnlyComposable get() = LocalBohoColors.current
}

@Composable
fun BohoTheme(style: AppStyle = AppStyle.LOGO, content: @Composable () -> Unit) {
    val c = when (style) {
        AppStyle.LOGO -> LogoColors
        AppStyle.CALIDO -> CalidoColors
    }
    val scheme = lightColorScheme(
        background = c.bg, surface = c.bg, onBackground = c.ink, onSurface = c.ink,
        primary = c.btn, onPrimary = c.btnInk, outline = c.line,
    )
    CompositionLocalProvider(LocalBohoColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = BohoTypography, content = content)
    }
}