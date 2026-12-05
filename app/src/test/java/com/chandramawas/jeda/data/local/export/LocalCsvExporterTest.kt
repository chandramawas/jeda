package com.chandramawas.jeda.data.local.export

import com.chandramawas.jeda.data.local.entity.TelemetryLogEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.StringWriter

class LocalCsvExporterTest {

    @Test
    fun `writeCsv emits expected header and formatted rows`() {
        val logs = listOf(
            TelemetryLogEntity(
                logId = "log-1",
                sessionId = "sess-1",
                packageName = "com.zhiliaoapp.musically",
                recordedAt = 1_700_000_000_000L,
                swipeFreqPerMin = 13,
                shortDwellPct = 80.0f,
                sessionMinutes = 22.5f,
                circadianScore = 9.0f,
                doomscrollIndex = 82.17f,
                frictionLevel = 2,
                isSynced = false,
            ),
            TelemetryLogEntity(
                logId = "log-2",
                sessionId = "sess-1",
                packageName = "com.instagram.android",
                recordedAt = 1_700_000_010_000L,
                swipeFreqPerMin = 5,
                shortDwellPct = 20.0f,
                sessionMinutes = 10.0f,
                circadianScore = 1.0f,
                doomscrollIndex = 24.5f,
                frictionLevel = 0,
                isSynced = true,
            ),
        )

        val writer = StringWriter()
        LocalCsvExporter.writeCsv(logs, writer)

        val expected = buildString {
            appendLine("log_id,session_id,package_name,recorded_at,swipe_freq_per_min,short_dwell_pct,session_minutes,circadian_score,doomscroll_index,friction_level")
            appendLine("log-1,sess-1,com.zhiliaoapp.musically,1700000000000,13,80.0,22.5,9.0,82.17,2")
            appendLine("log-2,sess-1,com.instagram.android,1700000010000,5,20.0,10.0,1.0,24.5,0")
        }
        assertEquals(expected, writer.toString())
    }

    @Test
    fun `escapeCsvField quotes and escapes commas quotes and newlines`() {
        assertEquals("plain-value", LocalCsvExporter.escapeCsvField("plain-value"))
        assertEquals("\"pkg,with,commas\"", LocalCsvExporter.escapeCsvField("pkg,with,commas"))
        assertEquals("\"say \"\"hello\"\"\"", LocalCsvExporter.escapeCsvField("say \"hello\""))
        assertEquals("\"line1\nline2\"", LocalCsvExporter.escapeCsvField("line1\nline2"))
        assertEquals("\"line1\r\nline2\"", LocalCsvExporter.escapeCsvField("line1\r\nline2"))
        assertEquals("\"a, \"\"b\"\"\nc\"", LocalCsvExporter.escapeCsvField("a, \"b\"\nc"))
        assertEquals("", LocalCsvExporter.escapeCsvField(null))
    }

    @Test
    fun `formatRow escapes special characters inside string columns`() {
        val log = TelemetryLogEntity(
            logId = "log,1",
            sessionId = "sess\"2\"",
            packageName = "com.example\napp\rtest",
            recordedAt = 42L,
            swipeFreqPerMin = 10,
            shortDwellPct = 50.0f,
            sessionMinutes = 5.0f,
            circadianScore = 3.0f,
            doomscrollIndex = 40.0f,
            frictionLevel = 1,
        )

        val row = LocalCsvExporter.formatRow(log)
        assertEquals(
            "\"log,1\",\"sess\"\"2\"\"\",\"com.example\napp\rtest\",42,10,50.0,5.0,3.0,40.0,1",
            row,
        )
    }
}
