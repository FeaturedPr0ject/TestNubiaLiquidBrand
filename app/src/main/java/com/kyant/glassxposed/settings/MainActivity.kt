package com.kyant.glassxposed.settings

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

private data class InstalledApp(val label: String, val packageName: String)

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(SettingsRepository.load(context)) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    fun update(block: (SettingsRepository.Settings) -> SettingsRepository.Settings) {
        settings = block(settings)
        SettingsRepository.save(context, settings)
    }

    val selectedPackages = settings.otherAppsPackages.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val installedApps = remember {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        context.packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
                if (packageName == context.packageName) return@mapNotNull null
                InstalledApp(info.loadLabel(context.packageManager).toString(), packageName)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Liquid Glass", style = MaterialTheme.typography.headlineLarge)
        Text("P606F17 · MyOS 14", style = MaterialTheme.typography.titleMedium)
        Text(
            "Hiệu ứng kính lỏng cho nubia. Mặc định tắt để hạn chế lỗi giao diện và tải GPU. " +
                "Bật từng mục sau khi kiểm tra module trong LSPosed.",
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
        Text("Liquid Glass tuning", style = MaterialTheme.typography.titleMedium)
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
        Text("Ưu tiên ứng dụng", style = MaterialTheme.typography.titleMedium)
        Text(
            "Chọn ứng dụng để áp dụng blur toàn cửa sổ. Đây là hiệu ứng blur toàn app, có thể làm mờ cả chữ và icon; không phải glass riêng từng thành phần.",
            style = MaterialTheme.typography.bodySmall
        )
        Text("Đã chọn: ${selectedPackages.size} ứng dụng", style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { showAppPicker = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Chọn ứng dụng")
        }
        SliderRow("App blur radius", settings.otherAppsBlurRadius, 0f, 32f) { v ->
            update { it.copy(otherAppsBlurRadius = v) }
        }

        HorizontalDivider()
        Button(onClick = { showRestoreDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Khôi phục mặc định")
        }
        Text(
            "LSPosed Scope: chọn System UI (com.android.systemui). Với ứng dụng ở mục Ưu tiên ứng dụng, hãy thêm từng app đó vào Scope LSPosed. Sau khi đổi Scope hoặc cập nhật APK, khởi động lại ứng dụng/System UI.",
            style = MaterialTheme.typography.bodySmall
        )
    }

    if (showAppPicker) {
        var draftSelection by remember(showAppPicker) { mutableStateOf(selectedPackages.toSet()) }
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            title = { Text("Chọn ứng dụng ưu tiên") },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(installedApps, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(app.label, style = MaterialTheme.typography.bodyLarge)
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                            }
                            Checkbox(
                                checked = app.packageName in draftSelection,
                                onCheckedChange = { checked ->
                                    draftSelection = if (checked) draftSelection + app.packageName
                                    else draftSelection - app.packageName
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    update { it.copy(otherAppsPackages = draftSelection.sorted().joinToString(",")) }
                    showAppPicker = false
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showAppPicker = false }) { Text("Hủy") }
            }
        )
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Khôi phục cài đặt?") },
            text = { Text("Tất cả hiệu ứng sẽ tắt, thông số trở về mặc định và danh sách ứng dụng ưu tiên sẽ được xóa.") },
            confirmButton = {
                TextButton(onClick = {
                    settings = SettingsRepository.Settings()
                    SettingsRepository.save(context, settings)
                    showRestoreDialog = false
                }) { Text("Khôi phục") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Hủy") }
            }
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
