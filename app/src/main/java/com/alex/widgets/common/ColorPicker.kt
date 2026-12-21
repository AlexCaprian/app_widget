package com.alex.widgets.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Color as AndroidColor

private val HUES = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
)

/**
 * Mostra a cor atual e o código. O seletor só abre ao tocar em "Mudar", numa janela,
 * e a cor só muda ao tocar em "Usar esta cor" — assim rolar a tela não muda nada sem querer.
 */
@Composable
fun ColorPicker(color: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(color))
                .border(1.dp, Color.Gray, CircleShape),
        )
        Text(toHex(color), fontFamily = FontFamily.Monospace, fontSize = 16.sp, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { open = true }) { Text("Mudar") }
    }

    if (open) {
        var draft by remember { mutableIntStateOf(color) }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Escolher cor") },
            text = { ColorPickerContent(draft) { draft = it } },
            confirmButton = {
                TextButton(onClick = {
                    onChange(draft)
                    open = false
                }) { Text("Usar esta cor") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancelar") } },
        )
    }
}

/**
 * Seletor de cor livre: arraste o dedo na área de cores para escolher o tom,
 * e use a barra de baixo para deixar mais escuro ou mais claro.
 */
@Composable
private fun ColorPickerContent(color: Int, onChange: (Int) -> Unit) {
    val start = remember { FloatArray(3).also { AndroidColor.colorToHSV(color, it) } }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var brightness by remember { mutableFloatStateOf(start[2]) }
    val emit by rememberUpdatedState(onChange)
    var hexText by remember { mutableStateOf(toHex(color)) }

    fun send() {
        val c = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))
        hexText = toHex(c)
        emit(c)
    }
    val pureColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 1f)))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Área de cores: tom na horizontal, intensidade na vertical (embaixo fica branco).
            Box(
                Modifier
                    .weight(1f)
                    .height(150.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        fun pick(o: Offset) {
                            hue = (o.x / size.width).coerceIn(0f, 1f) * 360f
                            saturation = 1f - (o.y / size.height).coerceIn(0f, 1f)
                            send()
                        }
                        detectTapGestures { pick(it) }
                    }
                    .pointerInput(Unit) {
                        fun pick(o: Offset) {
                            hue = (o.x / size.width).coerceIn(0f, 1f) * 360f
                            saturation = 1f - (o.y / size.height).coerceIn(0f, 1f)
                            send()
                        }
                        detectDragGestures(onDragStart = { pick(it) }) { change, _ -> pick(change.position) }
                    }
                    .drawBehind {
                        drawRect(Brush.horizontalGradient(HUES))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White)))
                        drawMarker(Offset(hue / 360f * size.width, (1f - saturation) * size.height))
                    },
            )
            // Cor escolhida.
            Box(
                Modifier
                    .size(width = 48.dp, height = 150.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))))
                    .border(1.dp, Color.Gray, RoundedCornerShape(12.dp)),
            )
        }

        // Barra de claro/escuro.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Escuro", style = MaterialTheme.typography.bodySmall)
            Box(
                Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectTapGestures {
                            brightness = (it.x / size.width).coerceIn(0f, 1f)
                            send()
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(onDragStart = {
                            brightness = (it.x / size.width).coerceIn(0f, 1f)
                            send()
                        }) { change, _ ->
                            brightness = (change.position.x / size.width).coerceIn(0f, 1f)
                            send()
                        }
                    }
                    .drawBehind {
                        drawRect(Brush.horizontalGradient(listOf(Color.Black, pureColor)))
                        drawMarker(Offset(brightness * size.width, size.height / 2))
                    }
                    .fillMaxHeight(),
            )
            Text("Claro", style = MaterialTheme.typography.bodySmall)
        }

        // Código da cor: mostra o atual e aceita digitar um (ex.: #FF5722).
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Código", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            OutlinedTextField(
                value = hexText,
                onValueChange = { typed ->
                    val clean = "#" + typed.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                    hexText = clean
                    if (clean.length == 7) {
                        val c = AndroidColor.parseColor(clean)
                        val hsv = FloatArray(3).also { AndroidColor.colorToHSV(c, it) }
                        hue = hsv[0]
                        saturation = hsv[1]
                        brightness = hsv[2]
                        emit(c)
                    }
                },
                singleLine = true,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 16.sp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                modifier = Modifier.width(140.dp),
            )
        }
    }
}

private fun toHex(color: Int) = String.format("#%06X", color and 0xFFFFFF)

private fun DrawScope.drawMarker(center: Offset) {
    drawCircle(Color.Black.copy(alpha = 0.5f), radius = 11.dp.toPx(), center = center, style = Stroke(4.dp.toPx()))
    drawCircle(Color.White, radius = 11.dp.toPx(), center = center, style = Stroke(2.5.dp.toPx()))
}
