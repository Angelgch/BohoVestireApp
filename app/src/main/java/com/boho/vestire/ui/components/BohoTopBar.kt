package com.boho.vestire.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.boho.vestire.R
import com.boho.vestire.ui.theme.Boho

@Composable
fun BohoTopBar(onMenu: () -> Unit, onProfile: () -> Unit, modifier: Modifier = Modifier) {
    val c = Boho.colors
    Row(
        modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedIconButton(
                onClick = onMenu,
                modifier = Modifier.size(44.dp).semantics { contentDescription = "Abrir menú" },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.ink),
            ) {
                Canvas(Modifier.size(20.dp)) {
                    val grosor = 1.6.dp.toPx()
                    listOf(0.25f, 0.5f, 0.75f).forEach { y ->
                        drawLine(c.ink, Offset(0f, size.height * y), Offset(size.width, size.height * y), strokeWidth = grosor, cap = StrokeCap.Round)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Text("BOHO.vestire", style = MaterialTheme.typography.labelSmall, color = c.mute)
        }
        Row(
            Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onProfile),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painterResource(R.drawable.logo_boho),
                contentDescription = "Logo Boho Vestire",
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(8.dp))
            Text("geraldine", style = MaterialTheme.typography.bodyMedium, color = c.ink)
        }
    }
}