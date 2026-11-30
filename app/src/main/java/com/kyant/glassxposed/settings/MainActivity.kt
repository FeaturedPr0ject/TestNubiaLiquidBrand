package com.kyant.glassxposed.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SettingsScreen()
                }
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(SettingsRepository.load(context)) }

    fun update(block: (SettingsRepository.Settings) -> SettingsRepository.Settings) {
        settings = block(settings)
        SettingsRepository.save(context, settings)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Liquid Glass · P606F17", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Build dành cho nubia P606F17 / MyOS 14 / API 34. Chỉ hook System UI. " +
                "Mọi hiệu ứng mặc định tắt để tránh crash, mờ chữ và tăng tải GPU. " +
                "Bật từng mục sau khi kiểm tra hook trong LSPosed log.",
            style = MaterialTheme.typography.bodySmall
        )

        HorizontalDivider()
        Text("SystemUI targets", style = MaterialTheme.typography.titleMedium)
        ToggleRow("Status bar", settings.enabledStatusBar) { v -> update { it.copy(enabledStatusBar = v) } }
        ToggleRow("Notification shade · experimental", settings.enabledShade) { v -> update { it.copy(enabledShade = v) } }
        ToggleRow("Quick settings panel · experimental", settings.enabledQsPanel) { v -> update { it.copy(enabledQsPanel = v) } }
        ToggleRow("Navigation bar", settings.enabledNavBar) { v -> update { it.copy(enabledNavBar = v) } }
        ToggleRow("Lock screen", settings.enabledLockscreen) { v -> update { it.copy(enabledLockscreen = v) } }
        ToggleRow("Volume dialog", settings.enabledVolumeDialog) { v -> update { it.copy(enabledVolumeDialog = v) } }

        HorizontalDivider()
        Text("Liquid Glass", style = MaterialTheme.typography.titleMedium)
        SliderRow("Blur radius", settings.blurRadius, 0f, 32f) { v -> update { it.copy(blurRadius = v) } }
        SliderRow("Refraction height", settings.refractionHeight, 1f, 48f) { v -> update { it.copy(refractionHeight = v) } }
        SliderRow("Refraction amount", settings.refractionAmount, 0f, 24f) { v -> update { it.copy(refractionAmount = v) } }
        SliderRow("Depth effect", settings.depthEffect, 0f, 1f) { v -> update { it.copy(depthEffect = v) } }
        ToggleRow("Chromatic aberration", settings.useDispersion) { v -> update { it.copy(useDispersion = v) } }
        if (settings.useDispersion) {
            SliderRow("Chromatic aberration amount", settings.chromaticAberration, 0f, 8f) { v ->
                update { it.copy(chromaticAberration = v) }
            }
        }

        HorizontalDivider()
        Text("Grain + tint", style = MaterialTheme.typography.titleMedium)
        ToggleRow("Enable grain + tint", settings.useNoiseTint) { v -> update { it.copy(useNoiseTint = v) } }
        if (settings.useNoiseTint) {
            SliderRow("Grain amount", settings.noiseAlpha, 0f, 0.12f) { v -> update { it.copy(noiseAlpha = v) } }
            SliderRow("Tint opacity", settings.tintAlpha, 0f, 96f) { v -> update { it.copy(tintAlpha = v) } }
        }

        HorizontalDivider()
        Text(
            "Scope trong LSPosed: chỉ chọn System UI (com.android.systemui). " +
                "Sau khi đổi scope hoặc cập nhật APK, restart System UI hoặc reboot. " +
                "Khi tắt hiệu ứng, RenderEffect được clear ở lần layout tiếp theo.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderRow(label: String, value: Float, min: Float, max: Float, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("$label: ${"%.2f".format(value)}")
        Slider(value = value, onValueChange = onChange, valueRange = min..max)
    }
}
