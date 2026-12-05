package com.chandramawas.jeda.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chandramawas.jeda.data.local.entity.TargetAppEntity
import com.chandramawas.jeda.data.local.entity.TelemetryLogEntity
import com.chandramawas.jeda.data.local.preferences.JedaPreferences
import com.chandramawas.jeda.data.local.preferences.JedaSettingsState
import com.chandramawas.jeda.data.repository.TelemetryRepository
import com.chandramawas.jeda.domain.model.UserAction
import com.chandramawas.jeda.domain.session.CrossAppSessionTracker
import com.chandramawas.jeda.ui.onboarding.isAccessibilityEnabled
import com.chandramawas.jeda.ui.theme.JedaBadgeTone
import com.chandramawas.jeda.ui.theme.JedaCard
import com.chandramawas.jeda.ui.theme.JedaDimensions
import com.chandramawas.jeda.ui.theme.JedaSpacing
import com.chandramawas.jeda.ui.theme.JedaStatusBadge
import com.chandramawas.jeda.ui.theme.LocalJedaColors
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.continuous
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.compose.common.shape.rounded
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.core.common.data.ExtraStore
import com.patrykandpatrick.vico.core.common.shape.CorneredShape
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

private val TrendLabelsKey = ExtraStore.Key<List<String>>()
private val AppLabelsKey = ExtraStore.Key<List<String>>()

data class TrendPoint(
    val label: String,
    val avgIntensity: Double,
)

data class AppDistributionItem(
    val packageName: String,
    val label: String,
    val activeMinutes: Double,
    val logCount: Int,
)

data class HourHeatmapCell(
    val hour: Int,
    val avgIntensity: Double?,
    val logCount: Int,
)

data class RecentActivityItem(
    val log: TelemetryLogEntity,
    val appLabel: String,
)

data class DashboardUiState(
    val settings: JedaSettingsState = JedaSettingsState(),
    val avgScrollIntensity: Double = 0.0,
    val totalDailyDurationMin: Double = 0.0,
    val totalSessions: Int = 0,
    val compliancePct: Double = 0.0,
    val trendPoints: List<TrendPoint> = emptyList(),
    val isDailyTrend: Boolean = true,
    val appDistribution: List<AppDistributionItem> = emptyList(),
    val hourlyHeatmap: List<HourHeatmapCell> = (0..23).map { HourHeatmapCell(it, null, 0) },
    val recentActivities: List<RecentActivityItem> = emptyList(),
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    telemetryRepository: TelemetryRepository,
    preferences: JedaPreferences,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        preferences.settingsFlow,
        telemetryRepository.observeSessions(),
        telemetryRepository.observeRecentLogs(500),
        telemetryRepository.observeInterventions(),
        telemetryRepository.observeTargetApps(),
    ) { settings, sessions, logs, interventions, targetApps ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayStartMs = today.atStartOfDay(zone).toInstant().toEpochMilli()

        val appLabelMap = buildMap {
            TargetAppEntity.DEFAULT_APPS.forEach { put(it.packageName, it.appLabel) }
            targetApps.forEach { put(it.packageName, it.appLabel) }
        }
        val monitoredPackages = targetApps.filter { it.isMonitored }.map { it.packageName }.toSet()

        val todaySessions = sessions.filter { it.startedAt >= todayStartMs }
        val totalDailyDurationMin = todaySessions.sumOf { it.totalDurationMin.toDouble() }

        val todayLogs = logs.filter { it.recordedAt >= todayStartMs }
        val intensitySource = if (todayLogs.isNotEmpty()) todayLogs else logs
        val avgScrollIntensity = intensitySource
            .map { it.doomscrollIndex.toDouble() }
            .takeIf { it.isNotEmpty() }
            ?.average() ?: 0.0

        val level3Events = interventions.filter { it.frictionLevel == 3 }
        val exitedHomeCount = level3Events.count { it.userAction == UserAction.EXITED_HOME.name }
        val compliancePct = if (level3Events.isNotEmpty()) {
            (exitedHomeCount.toDouble() / level3Events.size) * 100.0
        } else {
            0.0
        }

        val dateFormatter = DateTimeFormatter.ofPattern("dd/MM")
        val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        val dailyGroups = logs
            .groupBy { Instant.ofEpochMilli(it.recordedAt).atZone(zone).toLocalDate() }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(7)

        val (trendPoints, isDailyTrend) = if (dailyGroups.size >= 2) {
            dailyGroups.map { (date, dayLogs) ->
                TrendPoint(
                    label = date.format(dateFormatter),
                    avgIntensity = dayLogs.map { it.doomscrollIndex.toDouble() }.average(),
                )
            } to true
        } else if (logs.size >= 2) {
            logs.take(10).reversed().map { log ->
                val localTime = Instant.ofEpochMilli(log.recordedAt).atZone(zone).toLocalTime()
                TrendPoint(
                    label = localTime.format(timeFormatter),
                    avgIntensity = log.doomscrollIndex.toDouble(),
                )
            } to false
        } else {
            emptyList<TrendPoint>() to true
        }

        val minutesPerLog = CrossAppSessionTracker.EVALUATION_INTERVAL_MS / 60_000.0
        val appSourceLogs = if (monitoredPackages.isNotEmpty()) {
            logs.filter { it.packageName in monitoredPackages }
        } else {
            logs
        }
        val appDistribution = appSourceLogs
            .groupBy { it.packageName }
            .map { (pkg, pkgLogs) ->
                AppDistributionItem(
                    packageName = pkg,
                    label = resolveAppLabel(pkg, appLabelMap),
                    activeMinutes = pkgLogs.size * minutesPerLog,
                    logCount = pkgLogs.size,
                )
            }
            .sortedByDescending { it.logCount }
            .take(6)

        val logsByHour = logs.groupBy {
            Instant.ofEpochMilli(it.recordedAt).atZone(zone).hour
        }
        val hourlyHeatmap = (0..23).map { hour ->
            val hourLogs = logsByHour[hour].orEmpty()
            HourHeatmapCell(
                hour = hour,
                avgIntensity = hourLogs.takeIf { it.isNotEmpty() }
                    ?.map { it.doomscrollIndex.toDouble() }
                    ?.average(),
                logCount = hourLogs.size,
            )
        }

        val recentActivities = logs.take(5).map { log ->
            RecentActivityItem(
                log = log,
                appLabel = resolveAppLabel(log.packageName, appLabelMap),
            )
        }

        DashboardUiState(
            settings = settings,
            avgScrollIntensity = avgScrollIntensity,
            totalDailyDurationMin = totalDailyDurationMin,
            totalSessions = sessions.size,
            compliancePct = compliancePct,
            trendPoints = trendPoints,
            isDailyTrend = isDailyTrend,
            appDistribution = appDistribution,
            hourlyHeatmap = hourlyHeatmap,
            recentActivities = recentActivities,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(),
    )
}

private fun resolveAppLabel(packageName: String, appLabelMap: Map<String, String>): String {
    return appLabelMap[packageName]
        ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
}

private fun formatDurationMinutes(minutes: Double): String {
    if (minutes <= 0.0) return "0 mnt"
    if (minutes >= 60.0) {
        val totalMinutes = minutes.roundToInt()
        val hours = totalMinutes / 60
        val remMinutes = totalMinutes % 60
        return if (remMinutes > 0) "${hours}j ${remMinutes}m" else "${hours}j"
    }
    return String.format(Locale.US, "%.1f mnt", minutes)
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var serviceActive by remember { mutableStateOf(isAccessibilityEnabled(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                serviceActive = isAccessibilityEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val vicoTheme = rememberM3VicoTheme(
        columnCartesianLayerColors = listOf(MaterialTheme.colorScheme.primary),
        lineCartesianLayerColors = listOf(MaterialTheme.colorScheme.primary),
        lineColor = MaterialTheme.colorScheme.outlineVariant,
        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(JedaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(JedaSpacing.md),
    ) {
        Text(
            text = "Jeda",
            style = MaterialTheme.typography.headlineMedium,
        )

        JedaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (serviceActive) "Jeda Sedang Menemani" else "Jeda Belum Aktif",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    JedaStatusBadge(
                        text = if (serviceActive) "Aktif" else "Perlu Izin",
                        tone = if (serviceActive) JedaBadgeTone.LOW else JedaBadgeTone.MEDIUM,
                    )
                }
                Text(
                    text = buildString {
                        append("Sensitivitas: ${state.settings.sensitivityPreset.displayName}")
                        if (state.settings.isBaselineMode) append(" • Mode Pengamatan Tenang")
                        if (state.settings.demoTimeScale > 1.0) append(" • Simulasi ${state.settings.demoTimeScale.toInt()}×")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
        ) {
            MetricCard(
                title = "Intensitas Scroll",
                value = String.format(Locale.US, "%.1f", state.avgScrollIntensity),
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                title = "Durasi Hari Ini",
                value = formatDurationMinutes(state.totalDailyDurationMin),
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
        ) {
            MetricCard(
                title = "Total Sesi",
                value = state.totalSessions.toString(),
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                title = "Jeda Berhasil",
                value = String.format(Locale.US, "%.0f%%", state.compliancePct),
                modifier = Modifier.weight(1f),
            )
        }

        ProvideVicoTheme(vicoTheme) {
            DailyTrendCard(
                trendPoints = state.trendPoints,
                isDailyTrend = state.isDailyTrend,
            )

            AppDistributionCard(
                items = state.appDistribution,
            )
        }

        HourlyHeatmapCard(
            cells = state.hourlyHeatmap,
        )

        JedaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(JedaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            ) {
                Text(
                    text = "Aktivitas Terbaru",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (state.recentActivities.isEmpty()) {
                    Text(
                        text = "Belum ada catatan sesi. Buka aplikasi yang kamu pilih setelah mengaktifkan Jeda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.recentActivities.forEach { activity ->
                        val log = activity.log
                        val (label, tone) = when (log.frictionLevel) {
                            3 -> "Jeda Penuh" to JedaBadgeTone.HIGH
                            2 -> "Jeda Ringan" to JedaBadgeTone.MEDIUM
                            1 -> "Redup Lembut" to JedaBadgeTone.LOW
                            else -> "Tenang" to JedaBadgeTone.LOW
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activity.appLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = String.format(Locale.US, "Durasi %.1f menit", log.sessionMinutes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            JedaStatusBadge(text = label, tone = tone)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTrendCard(
    trendPoints: List<TrendPoint>,
    isDailyTrend: Boolean,
) {
    val jedaColors = LocalJedaColors.current
    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(trendPoints) {
        if (trendPoints.size >= 2) {
            modelProducer.runTransaction {
                lineSeries { series(trendPoints.map { it.avgIntensity }) }
                extras { it[TrendLabelsKey] = trendPoints.map { it.label } }
            }
        }
    }

    JedaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(JedaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
        ) {
            Text(
                text = "Tren Harian",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = if (isDailyTrend) {
                    "Rata-rata intensitas scroll dari hari ke hari"
                } else {
                    "Perkembangan intensitas scroll pada sesi terbaru"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (trendPoints.size < 2) {
                Text(
                    text = "Belum cukup data untuk menampilkan grafik tren. Pola akan terlihat setelah kamu menjalani beberapa sesi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val primaryColor = MaterialTheme.colorScheme.primary
                val areaColor = jedaColors.frictionLowBg.copy(alpha = 0.65f)
                val axisLabelSize = MaterialTheme.typography.labelSmall.fontSize
                val line = LineCartesianLayer.rememberLine(
                    fill = remember(primaryColor) {
                        LineCartesianLayer.LineFill.single(fill(primaryColor))
                    },
                    stroke = LineCartesianLayer.LineStroke.continuous(
                        thickness = JedaDimensions.chartLineThickness,
                        cap = StrokeCap.Round,
                    ),
                    areaFill = remember(areaColor) {
                        LineCartesianLayer.AreaFill.single(fill(areaColor))
                    },
                    pointConnector = LineCartesianLayer.PointConnector.cubic(),
                )
                val chart = rememberCartesianChart(
                    rememberLineCartesianLayer(
                        lineProvider = LineCartesianLayer.LineProvider.series(line),
                        rangeProvider = remember {
                            CartesianLayerRangeProvider.fixed(minY = 0.0, maxY = 100.0)
                        },
                    ),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberAxisLabelComponent(textSize = axisLabelSize),
                        itemPlacer = remember { VerticalAxis.ItemPlacer.step({ 25.0 }) },
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        label = rememberAxisLabelComponent(textSize = axisLabelSize),
                        valueFormatter = remember {
                            CartesianValueFormatter { context, value, _ ->
                                val labels = context.model.extraStore.getOrNull(TrendLabelsKey).orEmpty()
                                labels.getOrNull(value.roundToInt()) ?: " "
                            }
                        },
                    ),
                )
                CartesianChartHost(
                    chart = chart,
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(JedaDimensions.chartHeight),
                )
            }
        }
    }
}

@Composable
private fun AppDistributionCard(
    items: List<AppDistributionItem>,
) {
    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(items) {
        if (items.isNotEmpty()) {
            modelProducer.runTransaction {
                columnSeries { series(items.map { it.activeMinutes }) }
                extras { it[AppLabelsKey] = items.map { it.label } }
            }
        }
    }

    JedaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(JedaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
        ) {
            Text(
                text = "Distribusi Aplikasi",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Perkiraan waktu aktif di tiap aplikasi pilihanmu",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (items.isEmpty()) {
                Text(
                    text = "Belum ada aktivitas aplikasi tercatat. Aplikasi yang kamu pantau akan muncul di sini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val primaryColor = MaterialTheme.colorScheme.primary
                val axisLabelSize = MaterialTheme.typography.labelSmall.fontSize
                val columnComponent = rememberLineComponent(
                    fill = fill(primaryColor),
                    thickness = JedaDimensions.chartColumnWidth,
                    shape = CorneredShape.rounded(
                        topLeft = JedaDimensions.chartColumnCornerRadius,
                        topRight = JedaDimensions.chartColumnCornerRadius,
                    ),
                )
                val chart = rememberCartesianChart(
                    rememberColumnCartesianLayer(
                        columnProvider = ColumnCartesianLayer.ColumnProvider.series(columnComponent),
                    ),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberAxisLabelComponent(textSize = axisLabelSize),
                        valueFormatter = remember {
                            CartesianValueFormatter { _, value, _ ->
                                String.format(Locale.US, "%.1f m", value)
                            }
                        },
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        label = rememberAxisLabelComponent(textSize = axisLabelSize),
                        valueFormatter = remember {
                            CartesianValueFormatter { context, value, _ ->
                                val labels = context.model.extraStore.getOrNull(AppLabelsKey).orEmpty()
                                labels.getOrNull(value.roundToInt()) ?: " "
                            }
                        },
                    ),
                )
                CartesianChartHost(
                    chart = chart,
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(JedaDimensions.chartHeight),
                )
                Column(verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs)) {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = formatDurationMinutes(item.activeMinutes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyHeatmapCard(
    cells: List<HourHeatmapCell>,
) {
    val jedaColors = LocalJedaColors.current
    val peakCell = remember(cells) {
        cells.filter { it.avgIntensity != null }
            .maxWithOrNull(compareBy<HourHeatmapCell> { it.avgIntensity ?: 0.0 }.thenBy { it.logCount })
    }

    JedaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(JedaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
        ) {
            Text(
                text = "Jam Paling Rawan (00–23)",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Menunjukkan waktu dalam sehari ketika intensitas scroll cenderung meningkat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs)) {
                cells.chunked(6).forEach { rowCells ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(JedaSpacing.xs),
                    ) {
                        rowCells.forEach { cell ->
                            val intensity = cell.avgIntensity
                            val (bg, fg) = when {
                                intensity == null -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                                intensity <= 35.0 -> jedaColors.frictionLowBg to jedaColors.frictionLow
                                intensity <= 65.0 -> jedaColors.frictionMediumBg to jedaColors.frictionMedium
                                else -> jedaColors.frictionHighBg to jedaColors.frictionHigh
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(JedaDimensions.heatmapCellHeight),
                                shape = MaterialTheme.shapes.small,
                                color = bg,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = String.format(Locale.US, "%02d", cell.hour),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = fg,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeatmapLegendItem(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    label = "Kosong",
                )
                HeatmapLegendItem(
                    color = jedaColors.frictionLowBg,
                    label = "Tenang",
                )
                HeatmapLegendItem(
                    color = jedaColors.frictionMediumBg,
                    label = "Sedang",
                )
                HeatmapLegendItem(
                    color = jedaColors.frictionHighBg,
                    label = "Rawan",
                )
            }

            Text(
                text = if (peakCell != null) {
                    String.format(
                        Locale.US,
                        "Waktu paling intens sejauh ini: pukul %02d:00–%02d:59.",
                        peakCell.hour,
                        peakCell.hour,
                    )
                } else {
                    "Belum ada catatan waktu aktif. Peta jam akan terisi otomatis saat Jeda menemanimu."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeatmapLegendItem(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(JedaSpacing.xs),
    ) {
        Surface(
            modifier = Modifier.size(JedaDimensions.heatmapLegendSize),
            shape = CircleShape,
            color = color,
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    JedaCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(JedaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(JedaSpacing.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}
