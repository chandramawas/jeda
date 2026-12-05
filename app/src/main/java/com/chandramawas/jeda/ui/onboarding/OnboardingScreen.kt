package com.chandramawas.jeda.ui.onboarding

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chandramawas.jeda.service.JedaAccessibilityService
import com.chandramawas.jeda.ui.theme.JedaCard
import com.chandramawas.jeda.ui.theme.JedaPrimaryButton
import com.chandramawas.jeda.ui.theme.JedaSecondaryButton
import com.chandramawas.jeda.ui.theme.JedaSpacing
import java.util.Locale

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var accessibilityGranted by remember { mutableStateOf(isAccessibilityEnabled(context)) }
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var batteryIgnored by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    var notificationGranted by remember { mutableStateOf(isNotificationPermissionGranted(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationGranted = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityGranted = isAccessibilityEnabled(context)
                overlayGranted = Settings.canDrawOverlays(context)
                batteryIgnored = isIgnoringBatteryOptimizations(context)
                notificationGranted = isNotificationPermissionGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(JedaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(JedaSpacing.md),
    ) {
        Text(
            text = "Selamat Datang di Jeda",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Jeda menemani kamu mengenali kebiasaan scroll berlebih secara privat, tanpa pernah membaca isi pesan, komentar, atau tampilan layar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        PermissionStepCard(
            stepTitle = "1. Izin Aksesibilitas",
            description = "Membantu Jeda mengenali kapan kamu membuka aplikasi pilihan dan mulai menggulir terlalu cepat.",
            granted = accessibilityGranted,
            actionLabel = "Aktifkan Aksesibilitas",
            onAction = {
                launchSettingsWithFallback(
                    context = context,
                    primaryIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                )
            },
        )

        PermissionStepCard(
            stepTitle = "2. Izin Tampil di Atas Aplikasi",
            description = "Diperlukan untuk menampilkan peredupan lembut dan pengingat jeda napas saat kamu butuh istirahat.",
            granted = overlayGranted,
            actionLabel = "Izinkan Tampilan Jeda",
            onAction = {
                launchSettingsWithFallback(
                    context = context,
                    primaryIntent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            },
        )

        PermissionStepCard(
            stepTitle = "3. Jaga Jeda Tetap Berjalan",
            description = "Izinkan Jeda berjalan di latar belakang agar pengingat tidak terhenti otomatis oleh sistem ${Build.MANUFACTURER}.",
            granted = batteryIgnored,
            actionLabel = "Atur Baterai",
            onAction = {
                launchSettingsWithFallback(
                    context = context,
                    primaryIntent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            },
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionStepCard(
                stepTitle = "4. Notifikasi Pendamping (Opsional)",
                description = "Membantu Jeda menampilkan penanda tenang di bilah notifikasi agar layanan tetap stabil saat kamu beraktivitas.",
                granted = notificationGranted,
                actionLabel = "Izinkan Notifikasi",
                onAction = {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            )
        }

        OemGuidanceCard(manufacturer = Build.MANUFACTURER.orEmpty())

        Spacer(modifier = Modifier.height(JedaSpacing.sm))

        JedaPrimaryButton(
            text = "Mulai Gunakan Jeda",
            onClick = onFinished,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun OemGuidanceCard(manufacturer: String) {
    val guide = remember(manufacturer) { buildOemGuidance(manufacturer) }
    JedaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(JedaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
        ) {
            Text(
                text = "Panduan Khusus Perangkat (${guide.deviceName})",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = guide.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs)) {
                guide.steps.forEach { step ->
                    Text(
                        text = "• $step",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

private data class OemGuidance(
    val deviceName: String,
    val summary: String,
    val steps: List<String>,
)

private fun buildOemGuidance(manufacturer: String): OemGuidance {
    val displayBrand = manufacturer.trim().ifBlank { "Android" }
    val normalized = displayBrand.lowercase(Locale.ROOT)
    return when {
        normalized.contains("xiaomi") ||
            normalized.contains("redmi") ||
            normalized.contains("poco") -> OemGuidance(
            deviceName = displayBrand,
            summary = "Perangkat Xiaomi/HyperOS/MIUI sering menutup layanan latar belakang jika belum diberi izin mulai otomatis.",
            steps = listOf(
                "Buka Pengaturan > Aplikasi > Kelola Aplikasi > Jeda.",
                "Aktifkan Mulai Otomatis (Autostart).",
                "Pada Penghemat Baterai, pilih Tidak ada pembatasan.",
                "Kunci kartu Jeda di layar aplikasi terbaru (Recent Apps) agar tetap siaga.",
            ),
        )

        normalized.contains("oppo") ||
            normalized.contains("realme") ||
            normalized.contains("oneplus") -> OemGuidance(
            deviceName = displayBrand,
            summary = "Sistem ColorOS/Realme UI/OxygenOS perlu izin aktivitas latar belakang agar pengingat jeda tetap responsif.",
            steps = listOf(
                "Buka Pengaturan > Aplikasi > Manajemen Aplikasi > Jeda.",
                "Di menu Penggunaan Baterai, aktifkan Izinkan aktivitas latar belakang dan Mulai otomatis.",
                "Buka layar aplikasi terbaru (Recent Apps), lalu kunci Jeda agar tidak ditutup sistem.",
            ),
        )

        normalized.contains("vivo") ||
            normalized.contains("iqoo") -> OemGuidance(
            deviceName = displayBrand,
            summary = "Perangkat Vivo/iQOO membatasi aplikasi latar belakang secara bawaan untuk menghemat daya.",
            steps = listOf(
                "Buka Pengaturan > Baterai > Konsumsi Daya Latar Belakang, lalu pilih Jeda > Penggunaan latar belakang tinggi.",
                "Buka iManager > Pengelola Aplikasi > Mulai Otomatis, lalu aktifkan Jeda.",
            ),
        )

        normalized.contains("samsung") -> OemGuidance(
            deviceName = displayBrand,
            summary = "Perangkat Samsung One UI dapat menidurkan aplikasi yang jarang dibuka.",
            steps = listOf(
                "Buka Pengaturan > Aplikasi > Jeda > Baterai, lalu pilih Tidak dibatasi.",
                "Di Perawatan Perangkat > Baterai > Batas Penggunaan Latar Belakang, pastikan Jeda tidak masuk daftar aplikasi tidur.",
            ),
        )

        else -> OemGuidance(
            deviceName = displayBrand,
            summary = "Beberapa langkah singkat ini membantu Jeda tetap aktif menemanimu tanpa terhenti di tengah sesi.",
            steps = listOf(
                "Pastikan pengaturan baterai untuk Jeda berada pada mode Tidak dibatasi.",
                "Jika ponselmu memiliki fitur penghemat daya atau pengelola mulai otomatis bawaan, izinkan Jeda tetap berjalan di latar belakang.",
            ),
        )
    }
}

@Composable
private fun PermissionStepCard(
    stepTitle: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    JedaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(JedaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Icon(
                    imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = stepTitle, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!granted) {
                JedaSecondaryButton(
                    text = actionLabel,
                    onClick = onAction,
                )
            }
        }
    }
}

private fun launchSettingsWithFallback(context: Context, primaryIntent: Intent) {
    runCatching {
        context.startActivity(primaryIntent)
    }.onFailure {
        runCatching {
            val fallbackIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            )
            context.startActivity(fallbackIntent)
        }
    }
}

private fun isNotificationPermissionGranted(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

fun isAccessibilityEnabled(context: Context): Boolean {
    val expectedComponent = ComponentName(context, JedaAccessibilityService::class.java)
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ).orEmpty()
    if (enabledServices.isBlank()) return false
    return enabledServices
        .split(':')
        .asSequence()
        .mapNotNull { entry -> ComponentName.unflattenFromString(entry.trim()) }
        .any { it == expectedComponent }
}

fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}
