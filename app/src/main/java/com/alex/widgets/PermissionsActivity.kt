package com.alex.widgets

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.alex.widgets.ui.GradientButton as Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.alex.widgets.ui.WidgetsTheme

/**
 * Permissões e ajustes do sistema que afetam os widgets.
 * O app não tem permissões "perigosas" (que o Android pergunta): internet e alarmes são liberados na
 * instalação, e as fotos vêm do seletor do Android. O que pode atrapalhar são restrições de bateria e de
 * dados em segundo plano — aqui a pessoa vê o estado e abre a tela certa do sistema.
 */
class PermissionsActivity : ComponentActivity() {
    /** Muda a cada volta para esta tela, para reler o estado depois que a pessoa mexe nas configurações. */
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(AndroidColor.TRANSPARENT), SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        setContent {
            WidgetsTheme {
                Surface(Modifier.fillMaxSize()) { PermissionsScreen(resumeTick) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

private fun appUri(context: Context) = Uri.fromParts("package", context.packageName, null)

private fun open(context: Context, intent: Intent) {
    runCatching { context.startActivity(intent) }.onFailure {
        // Alguns celulares não têm a tela específica: cai nas configurações do app.
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri(context)))
    }
}

@Composable
private fun PermissionsScreen(@Suppress("UNUSED_PARAMETER") tick: Int) {
    val context = LocalContext.current
    val backgroundDataBlocked = context.getSystemService(ConnectivityManager::class.java).restrictBackgroundStatus ==
        ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
    val batteryFree = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Permissões", style = MaterialTheme.typography.headlineMedium)
        Text(
            "O app não precisa pedir nenhuma permissão: o Android libera internet e alarmes na instalação, " +
                "e as fotos são escolhidas pelo seletor do próprio Android. " +
                "O que pode atrapalhar o Clima e o Evangelho de atualizarem são as restrições abaixo.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Item("Internet", "Liberada", ok = true)
        Item("Fotos da galeria", "Pelo seletor do Android, sem permissão", ok = true)
        Item(
            "Dados em segundo plano",
            if (backgroundDataBlocked) "Bloqueados: Clima e Evangelho não atualizam sozinhos" else "Liberados",
            ok = !backgroundDataBlocked,
            button = if (backgroundDataBlocked) "Liberar" else null,
        ) {
            open(context, Intent(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS, appUri(context)))
        }
        Item(
            "Bateria",
            if (batteryFree) "Sem restrição" else "Otimizada: as atualizações podem atrasar. Em Bateria, escolha \"Sem restrições\".",
            ok = batteryFree,
            button = if (batteryFree) null else "Ajustar",
        ) {
            open(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri(context)))
        }

        Button(
            onClick = { open(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri(context))) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Abrir as configurações do app") }
    }
}

@Composable
private fun Item(title: String, status: String, ok: Boolean, button: String? = null, onClick: () -> Unit = {}) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                (if (ok) "✓ " else "⚠ ") + status,
                color = if (ok) Color(0xFF2E7D32) else Color(0xFFD84315),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (button != null) OutlinedButton(onClick = onClick) { Text(button) }
        }
    }
}
