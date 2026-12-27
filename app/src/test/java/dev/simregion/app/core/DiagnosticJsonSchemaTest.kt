package dev.simregion.app.core

import dev.simregion.app.core.model.CheckState
import dev.simregion.app.core.model.DiagnosticCheck
import dev.simregion.app.core.model.DiagnosticReport
import dev.simregion.app.core.model.ProbeResult
import dev.simregion.app.core.model.SimSlotSnapshot
import dev.simregion.app.ui.components.PixelFont5x7
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticJsonSchemaTest {
    @Test
    fun diagnosticReportSerializesStableMachineReadableJson() {
        val sim = SimSlotSnapshot(
            slotNumber = 1,
            subId = 2,
            carrierName = "TestCarrier",
            simCountryIso = "JP",
            networkCountryIso = "CN",
            operatorNumeric = "46000",
            mcc = "460",
            mnc = "00",
            inferredPhysicalIso = "CN",
            hasRestoreSnapshot = true,
            restoreTargetIso = "CN",
            isDefaultData = true,
            isReady = true
        )
        val report = DiagnosticReport(
            packageName = "dev.simregion.app",
            versionName = "1.0.0",
            versionCode = 100,
            deviceModel = "Pixel Test",
            androidRelease = "17",
            apiLevel = 37,
            phonePermissionGranted = true,
            shizukuInstalled = true,
            shizukuRunning = true,
            shizukuPermissionGranted = true,
            shizukuUid = 2000,
            sims = listOf(sim),
            checks = listOf(
                DiagnosticCheck("D_01", "电话状态权限", "ok", "GRANTED", CheckState.PASS)
            ),
            probeResult = ProbeResult(true, 10240, "overrideConfig(int,PersistableBundle,boolean)", 37, "ok"),
            generatedAtEpochMs = 1700000000000L
        )

        val json = report.toJson()
        assertEquals("simregion.diag.v1", json.getString("schemaVersion"))
        assertEquals("dev.simregion.app", json.getJSONObject("app").getString("packageName"))
        assertTrue(json.getJSONObject("permissions").getBoolean("readyForWrite"))
        assertEquals(1, json.getJSONObject("summary").getInt("activeSimCount"))
        assertEquals(1, json.getJSONObject("summary").getInt("overriddenCount"))
        assertEquals("JP", json.getJSONArray("sims").getJSONObject(0).getString("simCountryIso"))
        assertTrue(sim.isOverridden)
    }

    @Test
    fun pixelFontComputesExactBoundedColumns() {
        assertEquals(11, PixelFont5x7.totalColumns("JP"))
        assertEquals(23, PixelFont5x7.totalColumns("PASS"))
        assertFalse(PixelFont5x7.glyph('J').isEmpty())
    }
}
