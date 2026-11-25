package com.boho.vestire.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boho.vestire.R
import com.boho.vestire.ui.theme.AppStyle
import com.boho.vestire.ui.theme.Boho

@Composable
fun AppDrawerContent(
    currentRoute: String?,
    style: AppStyle,
    privado: Boolean,
    textoRespaldo: String,
    onNavigate: (Screen) -> Unit,
    onToggleStyle: () -> Unit,
    onTogglePrivado: () -> Unit,
    huellaDisponible: Boolean,
    huellaActiva: Boolean,
    onToggleHuella: () -> Unit,
    onLogout: () -> Unit,
) {
    val c = Boho.colors
    ModalDrawerSheet(drawerContainerColor = c.bg, modifier = Modifier.width(300.dp)) {
        Column(
            Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp), // separación entre opciones: ya no se pegan
        ) {
            Text("BOHO", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.Light, letterSpacing = 6.sp)
            Text("store", style = MaterialTheme.typography.labelSmall, color = c.mute)
            Spacer(Modifier.size(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painterResource(R.drawable.logo_boho), contentDescription = null,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text("Geraldine", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Text("Gin Admin · Administradora", style = MaterialTheme.typography.labelSmall, color = c.mute)
                }
            }
            Spacer(Modifier.size(16.dp))
            mainScreens.forEach { DrawerItem(it.title, it.route == currentRoute) { onNavigate(it) } }
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.line)
            extraScreens.forEach { DrawerItem(it.title, it.route == currentRoute) { onNavigate(it) } }
            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = c.line)
            Text(textoRespaldo, style = MaterialTheme.typography.labelSmall, color = c.mute, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            DrawerItem(if (privado) "Modo privado: activado" else "Modo privado: desactivado", privado, onTogglePrivado)
            if (huellaDisponible) {
                DrawerItem(if (huellaActiva) "Entrar con huella: activado" else "Entrar con huella: desactivado", huellaActiva, onToggleHuella)
            }
            DrawerItem("Estilo: ${style.label} (tocar para cambiar)", false, onToggleStyle)
            Spacer(Modifier.size(12.dp))
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
                Text("Cerrar sesión", color = c.ink)
            }
        }
    }
}

@Composable
private fun DrawerItem(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = Boho.colors
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) c.btn else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = if (selected) c.btnInk else c.ink)
    }
}