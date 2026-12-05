package com.chandramawas.jeda.ui.research

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chandramawas.jeda.data.local.preferences.JedaPreferences
import com.chandramawas.jeda.data.local.preferences.JedaSettingsState
import com.chandramawas.jeda.data.remote.SupabaseClientProvider
import com.chandramawas.jeda.data.repository.TelemetryRepository
import com.chandramawas.jeda.data.worker.TelemetrySyncWorker
import com.chandramawas.jeda.domain.fuzzy.CircadianSet
import com.chandramawas.jeda.domain.fuzzy.DurationSet
import com.chandramawas.jeda.domain.fuzzy.MamdaniFuzzyEngine
import com.chandramawas.jeda.domain.fuzzy.MembershipFunctions
import com.chandramawas.jeda.domain.fuzzy.ShortDwellSet
import com.chandramawas.jeda.domain.fuzzy.SwipeFreqSet
import com.chandramawas.jeda.domain.model.FrictionLevel
import com.chandramawas.jeda.domain.model.FuzzyResult
import com.chandramawas.jeda.domain.model.SensitivityPreset
import com.chandramawas.jeda.service.overlay.FrictionOverlayManager
import com.chandramawas.jeda.ui.theme.JedaBadgeTone
import com.chandramawas.jeda.ui.theme.JedaCard
import com.chandramawas.jeda.ui.theme.JedaPrimaryButton
import com.chandramawas.jeda.ui.theme.JedaSecondaryButton
import com.chandramawas.jeda.ui.theme.JedaSpacing
import com.chandramawas.jeda.ui.theme.JedaStatusBadge
import com.chandramawas.jeda.ui.theme.LocalJedaColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ResearchDemoViewModel @Inject constructor(
    private val preferences: JedaPreferences,
    private val telemetryRepository: TelemetryRepository,
    private val fuzzyEngine: MamdaniFuzzyEngine,
    private val overlayManager: FrictionOverlayManager,
    private val supabaseProvider: SupabaseClientProvider,
) : ViewModel() {

    val settings: StateFlow<JedaSettingsState> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = JedaSettingsState(),
    )

    val pendingSyncCount: StateFlow<Int> = telemetryRepository.observePendingSyncCount().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = 0,
    )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncFeedback = MutableStateFlow<String?>(null)
    val syncFeedback: StateFlow<String?> = _syncFeedback.asStateFlow()

    val isSupabaseConfigured: Boolean
        get() = supabaseProvider.isConfigured

    fun canDrawOverlays(): Boolean = overlayManager.canDrawOverlays()

    fun hasActiveOverlay(): Boolean = overlayManager.hasActiveOverlay()

    fun setBaselineMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBaselineMode(enabled)
            telemetryRepository.syncProfileFromPreferences()
        }
    }

    fun setDemoTimeScale(multiplier: Double) {
        viewModelScope.launch { preferences.setDemoTimeScale(multiplier) }
    }

    fun saveDoomscrollingScaleScore(score: Int?) {
        viewModelScope.launch {
            preferences.setDoomscrollingScaleScore(score)
            telemetryRepository.syncProfileFromPreferences()
        }
    }

    fun setResearchSyncOptIn(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferences.setResearchSyncOptIn(enabled)
            telemetryRepository.syncProfileFromPreferences()
            if (enabled) {
                TelemetrySyncWorker.schedulePeriodicSync(context)
            } else {
                TelemetrySyncWorker.cancelPeriodicSync(context)
            }
        }
    }

    fun syncNow(context: Context) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncFeedback.value = "Menyinkronkan data ke Supabase..."
            val result = telemetryRepository.syncPendingData()
            result.onSuccess { count ->
                _syncFeedback.value = if (count > 0) {
                    "Berhasil mengunggah $count log ke Supabase."
                } else {
                    "Semua data sudah tersinkronisasi."
                }
            }.onFailure { err ->
                if (supabaseProvider.isConfigured) {
                    TelemetrySyncWorker.triggerImmediateSync(context)
                }
                _syncFeedback.value = "Gagal sinkronisasi: ${err.message ?: "kesalahan tidak diketahui"}"
            }
            _isSyncing.value = false
        }
    }

    fun simulate(
        fs: Double,
        rd: Double,
        ts: Double,
        hourOfDay: Int,
        preset: SensitivityPreset,
    ): FuzzyResult {
        val ch = MembershipFunctions.circadianScoreForHour(hourOfDay)
        return fuzzyEngine.evaluate(fs = fs, rd = rd, ts = ts, ch = ch, preset = preset)
    }

    fun previewOverlay(
        result: FuzzyResult,
        preset: SensitivityPreset,
        enableGrayscaleAdb: Boolean,
    ): Boolean {
        if (!overlayManager.canDrawOverlays()) return false
        overlayManager.previewLevel(
            level = result.frictionLevel,
            doomscrollIndex = result.doomscrollIndex,
            preset = preset,
            enableGrayscaleAdb = enableGrayscaleAdb,
        )
        return true
    }

    fun clearOverlayPreview() {
        overlayManager.clearAllOverlays()
    }
}

@Composable
fun ResearchDemoScreen(
    onBack: () -> Unit,
    viewModel: ResearchDemoViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncFeedback by viewModel.syncFeedback.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val jedaColors = LocalJedaColors.current

    var showConsentDialog by remember { mutableStateOf(false) }

    var scoreInput by remember { mutableStateOf(settings.doomscrollingScaleScore?.toString().orEmpty()) }
    var scoreFeedback by remember { mutableStateOf<String?>(null) }
    var scoreIsError by remember { mutableStateOf(false) }

    LaunchedEffect(settings.doomscrollingScaleScore) {
        scoreInput = settings.doomscrollingScaleScore?.toString().orEmpty()
    }

    var canDrawOverlays by remember { mutableStateOf(viewModel.canDrawOverlays()) }
    var hasActiveOverlay by remember { mutableStateOf(viewModel.hasActiveOverlay()) }
    var overlayFeedback by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = viewModel.canDrawOverlays()
                hasActiveOverlay = viewModel.hasActiveOverlay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Default to Bab III manual walkthrough values: Fs=13, Rd=80%, Ts=22m, 23:00 (Ch=9.0) -> D=82.17
    var simFs by remember { mutableDoubleStateOf(13.0) }
    var simRd by remember { mutableDoubleStateOf(80.0) }
    var simTs by remember { mutableDoubleStateOf(22.0) }
    var simHour by remember { mutableIntStateOf(23) }

    val simResult = remember(simFs, simRd, simTs, simHour, settings.sensitivityPreset) {
        viewModel.simulate(simFs, simRd, simTs, simHour, settings.sensitivityPreset)
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            title = { Text("Informed Consent — Opt-In Riset") },
            text = {
                Text(
                    "Sinkronisasi cloud hanya mengunggah metrik numerik anonim (Fs, Rd, Ts, Ch, Doomscroll Index, aksi intervensi) dengan device_uuid acak tanpa PII dan tanpa isi layar. Jadwal otomatis berjalan setiap 30 menit saat jaringan aktif dan baterai tidak rendah."
                )
            },
            confirmButton = {
                JedaPrimaryButton(
                    text = "Setuju & Aktifkan",
                    onClick = {
                        showConsentDialog = false
                        viewModel.setResearchSyncOptIn(context, true)
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showConsentDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(JedaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(JedaSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = "Menu Riset & Demo", style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = onBack) { Text("Tutup") }
        }

        JedaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Text(text = "Mode Eksperimen & Sinkronisasi", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Device UUID: ${settings.deviceUuid.ifBlank { "Menyiapkan..." }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mode Baseline (Silent Logging)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Merekam telemetri tanpa overlay (Hari 1–3)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.isBaselineMode,
                        onCheckedChange = { viewModel.setBaselineMode(it) },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs),
                    ) {
                        Text("Opt-In Cloud Sync (Supabase)", style = MaterialTheme.typography.bodyMedium)
                        JedaStatusBadge(
                            text = if (pendingSyncCount == 0) "Tersinkronisasi" else "$pendingSyncCount log tertunda",
                            tone = if (pendingSyncCount == 0) JedaBadgeTone.LOW else JedaBadgeTone.MEDIUM,
                        )
                    }
                    Switch(
                        checked = settings.isResearchSyncOptIn,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                showConsentDialog = true
                            } else {
                                viewModel.setResearchSyncOptIn(context, false)
                            }
                        },
                    )
                }

                Text(
                    text = if (viewModel.isSupabaseConfigured) {
                        "Supabase: Terkonfigurasi"
                    } else {
                        "Supabase: Belum dikonfigurasi di local.properties"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (viewModel.isSupabaseConfigured) {
                        jedaColors.frictionLow
                    } else {
                        jedaColors.frictionMedium
                    },
                )

                if (settings.isResearchSyncOptIn) {
                    JedaSecondaryButton(
                        text = if (isSyncing) "Menyinkronkan..." else "Sync Now",
                        onClick = { viewModel.syncNow(context) },
                        enabled = !isSyncing,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                syncFeedback?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(text = "Time-Scale Accelerator (Demo Sidang)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(JedaSpacing.sm)) {
                    FilterChip(
                        selected = settings.demoTimeScale <= 1.0,
                        onClick = { viewModel.setDemoTimeScale(1.0) },
                        label = { Text("1× Normal") },
                    )
                    FilterChip(
                        selected = settings.demoTimeScale >= 10.0,
                        onClick = { viewModel.setDemoTimeScale(10.0) },
                        label = { Text("10× Demo") },
                    )
                }
            }
        }

        JedaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Text(
                    text = "Pre-Test Doomscrolling Scale (Opsional)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Skor tersimpan: ${settings.doomscrollingScaleScore?.toString() ?: "Belum diisi"} (rentang 15–105)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = scoreInput,
                    onValueChange = { input ->
                        scoreInput = input.filter { it.isDigit() }
                        scoreFeedback = null
                    },
                    label = { Text("Skor Doomscrolling Scale (15–105)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = scoreIsError,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
                ) {
                    JedaPrimaryButton(
                        text = "Simpan",
                        onClick = {
                            val parsed = scoreInput.trim().toIntOrNull()
                            if (parsed == null || parsed !in 15..105) {
                                scoreIsError = true
                                scoreFeedback = "Masukkan angka valid antara 15 sampai 105."
                            } else {
                                scoreIsError = false
                                viewModel.saveDoomscrollingScaleScore(parsed)
                                scoreFeedback = "Skor $parsed tersimpan ke profil."
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    JedaSecondaryButton(
                        text = "Reset",
                        onClick = {
                            scoreInput = ""
                            scoreIsError = false
                            viewModel.saveDoomscrollingScaleScore(null)
                            scoreFeedback = "Skor pre-test direset."
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                scoreFeedback?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (scoreIsError) jedaColors.frictionHigh else jedaColors.frictionLow,
                    )
                }
            }
        }

        JedaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Text(text = "Mamdani Live Simulator", style = MaterialTheme.typography.titleMedium)

                Text(String.format(Locale.US, "Frekuensi Swipe (Fs): %.0f swipe/menit", simFs))
                Slider(
                    value = simFs.toFloat(),
                    onValueChange = { simFs = it.toDouble() },
                    valueRange = 0f..30f,
                )

                Text(String.format(Locale.US, "Short Dwell Ratio (Rd): %.0f%%", simRd))
                Slider(
                    value = simRd.toFloat(),
                    onValueChange = { simRd = it.toDouble() },
                    valueRange = 0f..100f,
                )

                Text(String.format(Locale.US, "Durasi Sesi (Ts): %.0f menit", simTs))
                Slider(
                    value = simTs.toFloat(),
                    onValueChange = { simTs = it.toDouble() },
                    valueRange = 0f..60f,
                )

                Text(
                    String.format(
                        Locale.US,
                        "Jam Lokal: %02d:00 (Ch = %.1f)",
                        simHour,
                        MembershipFunctions.circadianScoreForHour(simHour),
                    )
                )
                Slider(
                    value = simHour.toFloat(),
                    onValueChange = { simHour = it.toInt() },
                    valueRange = 0f..23f,
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs),
                ) {
                    Text(
                        text = String.format(Locale.US, "Doomscroll Index (D): %.2f", simResult.doomscrollIndex),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val levelTone = when (simResult.frictionLevel) {
                        FrictionLevel.NONE, FrictionLevel.MILD_TINT -> JedaBadgeTone.LOW
                        FrictionLevel.NUDGE_PILL -> JedaBadgeTone.MEDIUM
                        FrictionLevel.MINDFUL_PAUSE -> JedaBadgeTone.HIGH
                    }
                    JedaStatusBadge(
                        text = simResult.frictionLevel.label,
                        tone = levelTone,
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Column(
                        modifier = Modifier.padding(JedaSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs),
                    ) {
                        val fsMu = simResult.fuzzifiedInputs.swipeFreq
                        val rdMu = simResult.fuzzifiedInputs.shortDwell
                        val tsMu = simResult.fuzzifiedInputs.duration
                        val chMu = simResult.fuzzifiedInputs.circadian

                        Text(
                            text = "Fuzzifikasi (μ)",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Fs: Rendah=%.2f | Sedang=%.2f | Tinggi=%.2f",
                                fsMu[SwipeFreqSet.LOW] ?: 0.0,
                                fsMu[SwipeFreqSet.MEDIUM] ?: 0.0,
                                fsMu[SwipeFreqSet.HIGH] ?: 0.0,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Rd: Rendah=%.2f | Sedang=%.2f | Tinggi=%.2f",
                                rdMu[ShortDwellSet.LOW] ?: 0.0,
                                rdMu[ShortDwellSet.MEDIUM] ?: 0.0,
                                rdMu[ShortDwellSet.HIGH] ?: 0.0,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Ts: Singkat=%.2f | Sedang=%.2f | Lama=%.2f",
                                tsMu[DurationSet.SHORT] ?: 0.0,
                                tsMu[DurationSet.MEDIUM] ?: 0.0,
                                tsMu[DurationSet.LONG] ?: 0.0,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Ch: Normal=%.2f | Larut Malam=%.2f",
                                chMu[CircadianSet.NORMAL] ?: 0.0,
                                chMu[CircadianSet.LATE_NIGHT] ?: 0.0,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Centroid: Σ(z·μ) = %.4f / Σμ = %.4f",
                                simResult.centroidNumerator,
                                simResult.centroidDenominator,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Text(
                    text = "Aturan aktif (${simResult.firedRules.size}): " +
                        simResult.firedRules.joinToString(", ") {
                            "${it.rule.id}(α=${String.format(Locale.US, "%.2f", it.alpha)}→${it.rule.output.labelId})"
                        },
                    style = MaterialTheme.typography.bodySmall,
                )

                if (!canDrawOverlays) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = jedaColors.frictionMediumBg,
                    ) {
                        Text(
                            text = "Izin Tampil di Atas Aplikasi (SYSTEM_ALERT_WINDOW) belum aktif. Aktifkan izin melalui Pengaturan → Periksa Status Izin untuk menggunakan Preview Overlay.",
                            style = MaterialTheme.typography.bodySmall,
                            color = jedaColors.frictionMedium,
                            modifier = Modifier.padding(JedaSpacing.sm),
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
                ) {
                    JedaPrimaryButton(
                        text = "Preview Overlay",
                        onClick = {
                            canDrawOverlays = viewModel.canDrawOverlays()
                            if (!canDrawOverlays) {
                                overlayFeedback = "Izin overlay belum aktif — aktifkan terlebih dahulu."
                            } else {
                                viewModel.previewOverlay(
                                    result = simResult,
                                    preset = settings.sensitivityPreset,
                                    enableGrayscaleAdb = settings.isGrayscaleAdbEnabled,
                                )
                                hasActiveOverlay = simResult.frictionLevel != FrictionLevel.NONE
                                overlayFeedback = if (simResult.frictionLevel == FrictionLevel.NONE) {
                                    "Level Normal (tidak ada overlay untuk ditampilkan)."
                                } else {
                                    "Preview ${simResult.frictionLevel.label} ditampilkan."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    JedaSecondaryButton(
                        text = "Hapus Overlay",
                        onClick = {
                            viewModel.clearOverlayPreview()
                            hasActiveOverlay = false
                            overlayFeedback = "Overlay preview dihapus."
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                overlayFeedback?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (hasActiveOverlay) {
                    JedaStatusBadge(
                        text = "Overlay Preview Aktif",
                        tone = JedaBadgeTone.MEDIUM,
                    )
                }
            }
        }
    }
}
