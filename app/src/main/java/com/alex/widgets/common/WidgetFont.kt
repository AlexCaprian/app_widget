package com.alex.widgets.common

import android.graphics.Typeface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Fontes do próprio Android, usadas nos widgets de texto (calendário, clima, Evangelho, marcar um dia).
 * [systemFamily] é o nome que o widget (RemoteViews) entende; [family] e [weight] são para a prévia.
 */
enum class WidgetFont(val label: String, val systemFamily: String, val family: FontFamily, val weight: FontWeight) {
    PADRAO("Roboto", "sans-serif", FontFamily.SansSerif, FontWeight.Normal),
    FINA("Roboto Light", "sans-serif-light", FontFamily.SansSerif, FontWeight.Light),
    CONDENSADA("Roboto Condensed", "sans-serif-condensed", FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL)), FontWeight.Normal),
    SERIFADA("Noto Serif", "serif", FontFamily.Serif, FontWeight.Normal),
    MONO("Droid Sans Mono", "monospace", FontFamily.Monospace, FontWeight.Normal),
    CURSIVA("Dancing Script", "cursive", FontFamily.Cursive, FontWeight.Normal),
    MAQUINA("Cutive Mono", "serif-monospace", FontFamily(Typeface.create("serif-monospace", Typeface.NORMAL)), FontWeight.Normal);

    /** A fonte no formato do Glance (widget). */
    val glance: androidx.glance.text.FontFamily get() = androidx.glance.text.FontFamily(systemFamily)

    companion object {
        fun from(name: String?): WidgetFont = entries.firstOrNull { it.name == name } ?: PADRAO
    }
}

/** Botão que mostra a fonte escolhida; ao tocar, abre a lista com um exemplo em cada fonte. */
@Composable
fun FontDropdown(selected: WidgetFont, sample: String, onPick: (WidgetFont) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$sample  ${selected.label}", fontFamily = selected.family, fontWeight = selected.weight, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Text(if (expanded) "▲" else "▼")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            WidgetFont.entries.forEach { font ->
                DropdownMenuItem(
                    text = { Text("$sample  ${font.label}", fontFamily = font.family, fontWeight = font.weight, fontSize = 17.sp) },
                    onClick = {
                        onPick(font)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Aplica a fonte a todos os textos de dentro (usado nas prévias). */
@Composable
fun WithFont(font: WidgetFont, content: @Composable () -> Unit) {
    ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = font.family, fontWeight = font.weight), content)
}
