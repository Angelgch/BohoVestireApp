package com.boho.vestire.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.boho.vestire.ui.theme.Boho

@Composable
fun BohoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    prefijo: String? = null,
    sufijo: String? = null,
    singleLine: Boolean = true,
    ocultar: Boolean = false,                 // true = puntitos (contraseñas)
    accion: ImeAction = ImeAction.Default,    // botón del teclado: Siguiente, Listo...
    alTerminar: (() -> Unit)? = null,         // qué hacer al tocar "Listo"
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Boho.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        prefix = prefijo?.let { { Text(it) } },
        suffix = sufijo?.let { { Text(it) } },
        singleLine = singleLine,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = accion),
        keyboardActions = KeyboardActions(onDone = { alTerminar?.invoke() }),
        visualTransformation = if (ocultar) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = trailing,
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.ink, unfocusedBorderColor = c.line,
            focusedLabelColor = c.ink, unfocusedLabelColor = c.mute,
            focusedTextColor = c.ink, unfocusedTextColor = c.ink,
            focusedPrefixColor = c.mute, unfocusedPrefixColor = c.mute,
            focusedSuffixColor = c.mute, unfocusedSuffixColor = c.mute,
            cursorColor = c.ink,
            focusedContainerColor = c.card, unfocusedContainerColor = c.card,
        ),
    )
}

@Composable
fun BohoButton(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, relleno: Boolean = true) {
    val c = Boho.colors
    val forma = RoundedCornerShape(12.dp)
    if (relleno) {
        Button(
            onClick = onClick, modifier = modifier.heightIn(min = 44.dp), shape = forma,
            colors = ButtonDefaults.buttonColors(containerColor = c.btn, contentColor = c.btnInk),
        ) { Text(texto, style = MaterialTheme.typography.bodyMedium) }
    } else {
        OutlinedButton(
            onClick = onClick, modifier = modifier.heightIn(min = 44.dp), shape = forma,
            border = BorderStroke(1.dp, c.ink),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.ink),
        ) { Text(texto, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
fun BohoChip(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    val c = Boho.colors
    val forma = RoundedCornerShape(99.dp)
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .clip(forma)
            .background(if (seleccionado) c.btn else c.card, forma)
            .border(1.dp, if (seleccionado) c.btn else c.line, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = if (seleccionado) c.btnInk else c.ink)
    }
}