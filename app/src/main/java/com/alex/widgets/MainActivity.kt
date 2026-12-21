package com.alex.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.alex.widgets.ui.GradientButton as Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.alex.widgets.analog.AnalogClockWidgetReceiver
import com.alex.widgets.calendar.CalendarWidgetReceiver
import com.alex.widgets.event.EventWidgetReceiver
import com.alex.widgets.gospel.GospelWidgetReceiver
import com.alex.widgets.clock.DigitalClockWidgetReceiver
import com.alex.widgets.ui.WidgetsTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.alex.widgets.ui.AppColors
import com.alex.widgets.ui.GradientIconButton
import com.alex.widgets.weather.WeatherWidgetReceiver

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(AndroidColor.TRANSPARENT), SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        setContent {
            WidgetsTheme {
                Surface(Modifier.fillMaxSize()) { HomeScreen() }
            }
        }
    }
}

private class WidgetInfo(@DrawableRes val icon: Int, val name: String, val description: String, val receiver: Class<*>)

private val widgets = listOf(
    WidgetInfo(R.drawable.ic_app_clock_digital, "Relógio digital", "Hora em números, com foto de fundo da galeria.", DigitalClockWidgetReceiver::class.java),
    WidgetInfo(R.drawable.ic_app_clock_analog, "Relógio analógico", "Ponteiros de verdade. Escolha o mostrador, as cores e o ponteiro dos segundos.", AnalogClockWidgetReceiver::class.java),
    WidgetInfo(R.drawable.ic_app_calendar, "Calendário", "O mês atual, com hoje em destaque. Tocar abre a Agenda.", CalendarWidgetReceiver::class.java),
    WidgetInfo(R.drawable.ic_app_event, "Marcar um dia", "Quantos dias faltam para uma data. No dia: \"É hoje!\".", EventWidgetReceiver::class.java),
    WidgetInfo(R.drawable.ic_app_gospel, "Evangelho do dia", "O Evangelho de hoje da Canção Nova. Tocar abre o texto completo.", GospelWidgetReceiver::class.java),
    WidgetInfo(R.drawable.ic_app_weather, "Clima", "Temperatura da cidade que você escolher. Atualiza a cada 30 minutos.", WeatherWidgetReceiver::class.java),
)

@Composable
private fun HomeScreen() {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        // Faixa diagonal azul ao fundo, como na referência.
        Canvas(Modifier.fillMaxSize()) {
            val band = Path().apply {
                moveTo(size.width, size.height * 0.12f)
                lineTo(size.width, size.height * 0.62f)
                lineTo(size.width * 0.05f, size.height * 0.95f)
                lineTo(size.width * 0.35f, size.height * 0.55f)
                close()
            }
            drawPath(band, Brush.linearGradient(listOf(AppColors.BlueLight.copy(alpha = 0.55f), AppColors.BlueDeep.copy(alpha = 0.55f))))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Meus Widgets", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                GradientIconButton(R.drawable.ic_app_settings, "Permissões e configurações", onClick = { context.startActivity(Intent(context, PermissionsActivity::class.java)) })
            }
            widgets.forEach { WidgetCard(it) }
            Text(
                "Segure o widget na tela inicial para mudar os ajustes ou arrastar as bordas e mudar o tamanho. " +
                    "No botão azul do topo ficam as permissões e configurações.",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSoft,
            )
        }
    }
}

@Composable
private fun WidgetCard(info: WidgetInfo) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(12.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(AppColors.SurfaceHigh.copy(alpha = 0.96f), AppColors.Surface.copy(alpha = 0.96f))))
            .border(1.dp, Color.White.copy(alpha = 0.06f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Background),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(info.icon), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(32.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(info.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(info.description, style = MaterialTheme.typography.bodySmall, color = AppColors.TextSoft)
            }
        }
        Button(
            onClick = {
                val manager = AppWidgetManager.getInstance(context)
                if (manager.isRequestPinAppWidgetSupported) {
                    manager.requestPinAppWidget(ComponentName(context, info.receiver), null, null)
                } else {
                    Toast.makeText(
                        context,
                        "Segure numa parte vazia da tela inicial, toque em Widgets e procure Meus Widgets.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            },
            modifier = Modifier.align(Alignment.End),
        ) { Text("Colocar na tela") }
    }
}
