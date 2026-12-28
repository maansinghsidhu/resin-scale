package com.northfield.resinscale

import com.northfield.resinscale.domain.engine.ResinCalculatorEngine
import com.northfield.resinscale.domain.engine.ResinCatalog
import com.northfield.resinscale.domain.model.ExothermRiskLevel
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.PourCalculationInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class ResinCalculatorEngineTest {
    private val deepPour2to1 = ResinCatalog.builtInSystems.first { it.id == "sys_deep_pour_2_1" }
    private val tabletop1to1 = ResinCatalog.builtInSystems.first { it.id == "sys_tabletop_1_1" }
    private val industrial100to45 = ResinCatalog.builtInSystems.first { it.id == "sys_high_build_100_45" }

    @Test
    fun rectangularSlab_computesExactVolumeAnd2to1Weights() {
        val input = PourCalculationInput(
            geometry = MoldGeometry.RECTANGULAR_SLAB,
            resinSystem = deepPour2to1,
            lengthMm = 1000.0, // 100 cm
            widthStartMm = 200.0, // 20 cm
            depthMm = 20.0, // 2 cm -> 4000 cm3
            woodDisplacementPct = 0.0,
            wasteMarginPct = 0.0,
        )
        val result = ResinCalculatorEngine.calculate(input)

        assertEquals(4000.0, result.netVolumeCm3, 0.01)
        assertEquals(4000.0, result.grossVolumeCm3, 0.01)
        // 2:1 by volume -> 2666.67 cm3 A (sg 1.14), 1333.33 cm3 B (sg 0.96)
        assertEquals((4000.0 * 2.0 / 3.0) * 1.14, result.partAGrams, 0.5)
        assertEquals((4000.0 * 1.0 / 3.0) * 0.96, result.partBGrams, 0.5)
        assertEquals(ExothermRiskLevel.SAFE, result.exothermRisk)
    }

    @Test
    fun riverChannel_appliesTaperedWidthWoodDisplacementAndWaste() {
        val input = PourCalculationInput(
            geometry = MoldGeometry.RIVER_CHANNEL,
            resinSystem = deepPour2to1,
            lengthMm = 1000.0, // 100 cm
            widthStartMm = 100.0, // 10 cm
            widthEndMm = 300.0, // 30 cm -> avg 20 cm
            depthMm = 30.0, // 3 cm -> raw 6000 cm3
            woodDisplacementPct = 25.0, // net 4500 cm3
            wasteMarginPct = 10.0, // gross 4950 cm3
        )
        val result = ResinCalculatorEngine.calculate(input)

        assertEquals(4500.0, result.netVolumeCm3, 0.01)
        assertEquals(4950.0, result.grossVolumeCm3, 0.01)
    }

    @Test
    fun weightRatio100to45_preservesExactStoichiometricMassRatio() {
        val input = PourCalculationInput(
            geometry = MoldGeometry.RECTANGULAR_SLAB,
            resinSystem = industrial100to45,
            lengthMm = 500.0,
            widthStartMm = 200.0,
            depthMm = 20.0,
            woodDisplacementPct = 0.0,
            wasteMarginPct = 0.0,
        )
        val result = ResinCalculatorEngine.calculate(input)

        val actualRatio = result.partBGrams / result.partAGrams
        assertEquals(0.45, actualRatio, 0.001)
        // Verify conserved total volume from part masses & specific gravities
        val reconstructedVol =
            (result.partAGrams / industrial100to45.partASpecificGravity) +
                (result.partBGrams / industrial100to45.partBSpecificGravity)
        assertEquals(result.grossVolumeCm3, reconstructedVol, 0.1)
    }

    @Test
    fun cylinderAndSphereAndPolygon_computeCorrectVolumes() {
        val cyl = ResinCalculatorEngine.calculate(
            PourCalculationInput(
                geometry = MoldGeometry.CYLINDER,
                resinSystem = tabletop1to1,
                diameterMm = 100.0, // r = 5 cm
                depthMm = 10.0, // h = 1 cm
                woodDisplacementPct = 0.0,
                wasteMarginPct = 0.0,
            ),
        )
        assertEquals(PI * 25.0 * 1.0, cyl.netVolumeCm3, 0.05)

        val sphere = ResinCalculatorEngine.calculate(
            PourCalculationInput(
                geometry = MoldGeometry.SPHERE,
                resinSystem = deepPour2to1,
                diameterMm = 100.0, // r = 5 cm
                woodDisplacementPct = 0.0,
                wasteMarginPct = 0.0,
            ),
        )
        assertEquals((4.0 / 3.0) * PI * 125.0, sphere.netVolumeCm3, 0.1)

        val poly = ResinCalculatorEngine.calculate(
            PourCalculationInput(
                geometry = MoldGeometry.CUSTOM_POLYGON,
                resinSystem = tabletop1to1,
                polygonAreaCm2 = 300.0,
                depthMm = 10.0,
                woodDisplacementPct = 0.0,
                wasteMarginPct = 0.0,
            ),
        )
        assertEquals(300.0, poly.netVolumeCm3, 0.01)
    }

    @Test
    fun exothermSafety_flagsDangerAndRecommendsMultiLayerSplit() {
        // Tabletop 1:1 max depth = 12.7 mm. Attempting 30 mm single pass must trigger DANGER and recommend 3 layers.
        val singlePass = ResinCalculatorEngine.calculate(
            PourCalculationInput(
                geometry = MoldGeometry.RECTANGULAR_SLAB,
                resinSystem = tabletop1to1,
                depthMm = 30.0,
                requestedLayers = 1,
            ),
        )
        assertEquals(ExothermRiskLevel.DANGER, singlePass.exothermRisk)
        assertTrue(singlePass.recommendedLayers >= 3)

        val splitPass = ResinCalculatorEngine.calculate(
            PourCalculationInput(
                geometry = MoldGeometry.RECTANGULAR_SLAB,
                resinSystem = tabletop1to1,
                depthMm = 30.0,
                requestedLayers = singlePass.recommendedLayers,
            ),
        )
        assertEquals(ExothermRiskLevel.SAFE, splitPass.exothermRisk)
    }

    @Test
    fun hotShopTemp_shortensPotLifeAndZeroDimensionsRemainNonNegative() {
        val cool = ResinCalculatorEngine.calculate(
            PourCalculationInput(resinSystem = deepPour2to1, shopTempCelsius = 20.0),
        )
        val hot = ResinCalculatorEngine.calculate(
            PourCalculationInput(resinSystem = deepPour2to1, shopTempCelsius = 33.0),
        )
        assertTrue(hot.tempAdjustedPotLifeMinutes < cool.tempAdjustedPotLifeMinutes)

        val zeroed = ResinCalculatorEngine.calculate(
            PourCalculationInput(
                resinSystem = deepPour2to1,
                lengthMm = -10.0,
                widthStartMm = 0.0,
                widthEndMm = 0.0,
                depthMm = 0.0,
            ),
        )
        assertEquals(0.0, zeroed.grossVolumeCm3, 0.0)
        assertEquals(0.0, zeroed.totalGrams, 0.0)
    }
}
