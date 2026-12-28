package com.northfield.resinscale

import com.northfield.resinscale.domain.engine.ResinCalculatorEngine
import com.northfield.resinscale.domain.engine.ResinCatalog
import com.northfield.resinscale.domain.export.PourExporter
import com.northfield.resinscale.domain.model.AppTier
import com.northfield.resinscale.domain.model.EntitlementState
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.PourCalculationInput
import com.northfield.resinscale.domain.model.SavedPourRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PourExporterAndEntitlementTest {
    @Test
    fun csvCellSanitization_neutralizesFormulaInjectionPrefixes() {
        assertEquals("'=cmd|' /C calc'!A0", PourExporter.sanitizeCsvCell("=cmd|' /C calc'!A0"))
        assertEquals("'+SUM(A1:A2)", PourExporter.sanitizeCsvCell("+SUM(A1:A2)"))
        assertEquals("'-1+1", PourExporter.sanitizeCsvCell("-1+1"))
        assertEquals("'@IMPORTXML()", PourExporter.sanitizeCsvCell("@IMPORTXML()"))
        assertEquals("\"Walnut, River\"", PourExporter.sanitizeCsvCell("Walnut, River"))
    }

    @Test
    fun csvBuild_escapesMaliciousProjectTitle() {
        val input = PourCalculationInput(
            projectTitle = "=EVIL()",
            resinSystem = ResinCatalog.builtInSystems[1],
        )
        val result = ResinCalculatorEngine.calculate(input)
        val csv = PourExporter.buildCsvContent(input, result)
        assertTrue(csv.contains("'=EVIL()"))
    }

    @Test
    fun backupJson_roundTripsAndRejectsOversizedPayloads() {
        val sample = listOf(
            SavedPourRecord(
                id = "p1",
                title = "Oak Slab",
                geometry = MoldGeometry.RIVER_CHANNEL,
                resinSystemId = "sys_deep_pour_2_1",
                resinSystemName = "Deep Pour River 2:1",
                totalVolumeCm3 = 1200.0,
                totalGrams = 1296.0,
                partAGrams = 912.0,
                partBGrams = 384.0,
                layerCount = 2,
                depthMm = 38.1,
                wasteMarginPct = 8.0,
                totalCostUsd = 42.50,
                createdAtEpochMs = 1700000000000L,
            ),
        )
        val jsonStr = PourExporter.exportVaultJson(sample)
        val decoded = PourExporter.parseVaultJson(jsonStr.toByteArray(Charsets.UTF_8))
        assertTrue(decoded.isSuccess)
        assertEquals(1, decoded.getOrThrow().size)
        assertEquals("Oak Slab", decoded.getOrThrow()[0].title)

        val oversized = ByteArray(2 * 1024 * 1024 + 64) { 'a'.code.toByte() }
        assertTrue(PourExporter.parseVaultJson(oversized).isFailure)
    }

    @Test
    fun entitlementState_resolvesFreeAndProTiersCorrectly() {
        val freeState = EntitlementState()
        assertFalse(freeState.isPro)
        assertEquals(AppTier.FREE, freeState.effectiveTier)

        val previewPro = EntitlementState(previewProActive = true)
        assertTrue(previewPro.isPro)
        assertEquals(AppTier.PRO, previewPro.effectiveTier)

        val playPro = EntitlementState(playProActive = true, activeProductId = "resinscale_pro_yearly")
        assertTrue(playPro.isPro)
        assertEquals(AppTier.PRO, playPro.effectiveTier)
    }
}
