package com.chandramawas.jeda.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chandramawas.jeda.BuildConfig
import com.chandramawas.jeda.data.local.preferences.JedaPreferences
import com.chandramawas.jeda.data.local.preferences.JedaSettingsState
import com.chandramawas.jeda.data.repository.TelemetryRepository
import com.chandramawas.jeda.domain.model.SensitivityPreset
import com.chandramawas.jeda.service.overlay.FrictionOverlayManager
import com.chandramawas.jeda.ui.theme.JedaBadgeTone
import com.chandramawas.jeda.ui.theme.JedaCard
import com.chandramawas.jeda.ui.theme.JedaSecondaryButton
import com.chandramawas.jeda.ui.theme.JedaSpacing
import com.chandramawas.jeda.ui.theme.JedaStatusBadge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

private const val ADB_GRAYSCALE_COMMAND =
    "adb shell pm grant com.chandramawas.jeda android.permission.WRITE_SECURE_SETTINGS"

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: JedaPreferences,
    private val telemetryRepository: TelemetryRepository,
    private val overlayManager: FrictionOverlayManager,
) : ViewModel() {

    val settings: StateFlow<JedaSettingsState> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = JedaSettingsState(),
    )

    val hasGrayscaleAdbPermission: Boolean
        get() = overlayManager.hasWriteSecureSettingsPermission()

    fun setPreset(preset: SensitivityPreset) {
        viewModelScope.launch {
            preferences.setSensitivityPreset(preset)
            telemetryRepository.syncProfileFromPreferences()
        }
    }

    fun setGrayscaleAdbEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setGrayscaleAdbEnabled(enabled) }
    }

    suspend fun exportCsv(): File = telemetryRepository.exportCsvToLocal()
}

@Composable
fun SettingsScreen(
    onOpenResearchMenu: () -> Unit,
    onOpenOnboarding: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var versionTapCount by remember { mutableIntStateOf(0) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var hasAdbPermission by remember { mutableStateOf(viewModel.hasGrayscaleAdbPermission) }
    var showAdbGuide by remember { mutableStateOf(!hasAdbPermission) }
    var adbCommandCopied by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAdbPermission = viewModel.hasGrayscaleAdbPermission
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
            text = "Pengaturan",
            style = MaterialTheme.typography.headlineMedium,
        )

        JedaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Text(text = "Sensitivitas Pengingat", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(JedaSpacing.sm)) {
                    SensitivityPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.sensitivityPreset == preset,
                            onClick = { viewModel.setPreset(preset) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            label = { Text(preset.displayName) },
                        )
                    }
                }
                Text(
                    text = "Atur seberapa cepat Jeda mengingatkanmu ketika pola scroll mulai intens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        JedaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = JedaSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs),
                    ) {
                        Text(text = "Mode Layar Abu-abu", style = MaterialTheme.typography.titleMedium)
                        JedaStatusBadge(
                            text = if (hasAdbPermission) "Izin Aktif" else "Belum Aktif",
                            tone = if (hasAdbPermission) JedaBadgeTone.LOW else JedaBadgeTone.MEDIUM,
                        )
                        Text(
                            text = if (hasAdbPermission) {
                                "Izin sistem sudah siap. Layar akan menjadi abu-abu saat pengingat jeda muncul."
                            } else {
                                "Opsional — tanpa izin tambahan ini, Jeda tetap meredupkan layar dengan lembut."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.isGrayscaleAdbEnabled,
                        onCheckedChange = { viewModel.setGrayscaleAdbEnabled(it) },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdbGuide = !showAdbGuide }
                        .padding(vertical = JedaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Cara mengaktifkan lewat komputer (ADB)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = if (showAdbGuide) {
                            Icons.Default.KeyboardArrowUp
                        } else {
                            Icons.Default.KeyboardArrowDown
                        },
                        contentDescription = if (showAdbGuide) "Tutup panduan" else "Buka panduan",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                AnimatedVisibility(visible = showAdbGuide) {
                    Column(verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm)) {
                        Text(
                            text = "Hubungkan ponsel ke komputer dengan USB Debugging aktif, lalu jalankan perintah ini:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = ADB_GRAYSCALE_COMMAND,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(JedaSpacing.sm),
                            )
                        }
                        JedaSecondaryButton(
                            text = if (adbCommandCopied) "Perintah Disalin" else "Salin Perintah",
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText("Perintah ADB Jeda", ADB_GRAYSCALE_COMMAND),
                                )
                                adbCommandCopied = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        JedaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Text(text = "Data & Izin", style = MaterialTheme.typography.titleMedium)
                JedaSecondaryButton(
                    text = "Simpan Catatan ke CSV",
                    onClick = {
                        scope.launch {
                            runCatching {
                                val file = viewModel.exportCsv()
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file,
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan Catatan Jeda"))
                                exportStatus = "Berhasil ekspor: ${file.name}"
                            }.onFailure { err ->
                                exportStatus = "Gagal mengekspor catatan: ${err.message}"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                exportStatus?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                JedaSecondaryButton(
                    text = "Periksa Status Izin",
                    onClick = onOpenOnboarding,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        JedaCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    versionTapCount++
                    if (versionTapCount >= 5) {
                        versionTapCount = 0
                        onOpenResearchMenu()
                    }
                },
        ) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs),
            ) {
                Text(text = "Tentang Jeda", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Versi ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
