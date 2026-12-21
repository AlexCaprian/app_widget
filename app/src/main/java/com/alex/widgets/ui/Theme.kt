package com.alex.widgets.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Paleta do app: azul-marinho escuro com destaques em degradê azul (estilo "neumórfico" escuro). */
object AppColors {
    val Background = Color(0xFF242C3B)
    val Surface = Color(0xFF2B3446)
    val SurfaceHigh = Color(0xFF323C51)
    val Outline = Color(0xFF3E4A63)
    val Text = Color(0xFFFFFFFF)
    val TextSoft = Color(0xFFB8C0D2)
    val BlueLight = Color(0xFF34C8E8)
    val BlueDeep = Color(0xFF4E4AF2)
    val Accent = Color(0xFF3D9CF0)

    /** O degradê azul dos botões e destaques. */
    val Gradient = Brush.linearGradient(listOf(BlueLight, BlueDeep))
}

private val colors = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = Color.White,
    primaryContainer = AppColors.BlueDeep,
    onPrimaryContainer = Color.White,
    secondary = AppColors.BlueLight,
    background = AppColors.Background,
    onBackground = AppColors.Text,
    surface = AppColors.Background,
    onSurface = AppColors.Text,
    surfaceVariant = AppColors.SurfaceHigh,
    onSurfaceVariant = AppColors.TextSoft,
    surfaceContainerLowest = AppColors.Background,
    surfaceContainerLow = AppColors.Surface,
    surfaceContainer = AppColors.Surface,
    surfaceContainerHigh = AppColors.Surface,
    surfaceContainerHighest = AppColors.Surface,
    outline = AppColors.Outline,
    outlineVariant = AppColors.Outline,
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** O app usa sempre o visual escuro azul, como na referência. */
@Composable
fun WidgetsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, shapes = shapes, content = content)
}

/** Botão principal com degradê azul e sombra suave. Mesmos parâmetros básicos do Button do Material. */
@Composable
fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .shadow(if (enabled) 10.dp else 0.dp, shape, ambientColor = AppColors.BlueDeep, spotColor = AppColors.BlueDeep)
            .clip(shape)
            .background(AppColors.Gradient)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, color = Color.White)) {
                Row(
                    Modifier.padding(PaddingValues(horizontal = 22.dp, vertical = 12.dp)),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/** Quadradinho azul em degradê com um símbolo, como os botões da referência. */
@Composable
fun GradientIconButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .shadow(10.dp, shape, ambientColor = AppColors.BlueDeep, spotColor = AppColors.BlueDeep)
            .clip(shape)
            .background(AppColors.Gradient)
            .clickable(onClick = onClick)
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(painterResource(icon), contentDescription = description, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}
