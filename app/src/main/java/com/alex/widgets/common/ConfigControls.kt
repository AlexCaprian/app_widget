package com.alex.widgets.common

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.alex.widgets.ui.GradientButton as Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun Section(title: String, value: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LabelWithValue(title, value, MaterialTheme.typography.titleMedium)
        content()
    }
}

/** Nome do ajuste com o valor atual ao lado (ex.: "Arredondamento dos cantos   20"). */
@Composable
fun LabelWithValue(title: String, value: String?, style: TextStyle) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = style, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(value, style = style, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Quanto arredondar os cantos do widget (0 = quadrado). */
@Composable
fun CornerRadiusSection(radius: Float, onChange: (Float) -> Unit) {
    Section("Arredondamento dos cantos", radius.roundToInt().toString()) {
        Slider(value = radius, onValueChange = onChange, valueRange = 0f..MAX_CORNER_RADIUS)
    }
}

const val MAX_CORNER_RADIUS = 40f
const val DEFAULT_CORNER_RADIUS = 20f

/**
 * Escolher, trocar ou remover a foto de fundo, e quanto escurecê-la.
 * [onLoading] avisa enquanto a foto está sendo copiada, para travar o botão Salvar.
 */
@Composable
fun PhotoBackgroundSection(
    photoPath: String?,
    dim: Float,
    photoPrefix: String,
    loading: Boolean,
    onLoading: (Boolean) -> Unit,
    onPhotoChange: (String?) -> Unit,
    onDimChange: (Float) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        onLoading(true)
        scope.launch {
            val path = withContext(Dispatchers.IO) { PhotoStorage.saveScaled(context, uri, photoPrefix) }
            onLoading(false)
            if (path == null) {
                Toast.makeText(context, "Não consegui abrir essa foto.", Toast.LENGTH_SHORT).show()
            } else {
                onPhotoChange(path)
            }
        }
    }

    Section("Foto de fundo") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !loading,
            ) { Text(if (photoPath == null) "Escolher foto" else "Trocar foto") }
            if (photoPath != null) {
                OutlinedButton(onClick = { onPhotoChange(null) }) { Text("Remover") }
            }
            if (loading) CircularProgressIndicator(Modifier.size(24.dp))
        }
        if (photoPath != null) {
            LabelWithValue("Escurecer a foto", "${(dim * 100).roundToInt()}%", MaterialTheme.typography.bodyMedium)
            Slider(value = dim, onValueChange = onDimChange, valueRange = 0f..0.7f)
        }
    }
}
