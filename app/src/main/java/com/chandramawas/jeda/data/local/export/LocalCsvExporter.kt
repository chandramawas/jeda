package com.chandramawas.jeda.data.local.export

import android.content.Context
import com.chandramawas.jeda.data.local.entity.TelemetryLogEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.Writer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalCsvExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun exportTelemetryLogs(logs: List<TelemetryLogEntity>): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(exportDir, "jeda_telemetry_$timestamp.csv")

        outFile.bufferedWriter().use { writer ->
            writeCsv(logs, writer)
        }
        return outFile
    }

    companion object {
        const val CSV_HEADER =
            "log_id,session_id,package_name,recorded_at,swipe_freq_per_min," +
                "short_dwell_pct,session_minutes,circadian_score,doomscroll_index,friction_level"

        fun escapeCsvField(value: Any?): String {
            val text = value?.toString().orEmpty()
            val needsQuoting = text.indexOfAny(charArrayOf(',', '"', '\n', '\r')) >= 0
            if (!needsQuoting) return text
            return buildString(text.length + 4) {
                append('"')
                for (ch in text) {
                    if (ch == '"') append("\"\"") else append(ch)
                }
                append('"')
            }
        }

        fun formatRow(log: TelemetryLogEntity): String = listOf(
            log.logId,
            log.sessionId,
            log.packageName,
            log.recordedAt,
            log.swipeFreqPerMin,
            log.shortDwellPct,
            log.sessionMinutes,
            log.circadianScore,
            log.doomscrollIndex,
            log.frictionLevel,
        ).joinToString(",") { escapeCsvField(it) }

        fun writeCsv(logs: List<TelemetryLogEntity>, writer: Writer) {
            writer.appendLine(CSV_HEADER)
            for (log in logs) {
                writer.appendLine(formatRow(log))
            }
        }
    }
}
