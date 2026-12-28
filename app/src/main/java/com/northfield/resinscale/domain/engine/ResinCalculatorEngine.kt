package com.northfield.resinscale.domain.engine

import com.northfield.resinscale.domain.model.ExothermRiskLevel
import com.northfield.resinscale.domain.model.MixRatioType
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.PourCalculationInput
import com.northfield.resinscale.domain.model.PourCalculationResult
import com.northfield.resinscale.domain.model.PourLayer
import com.northfield.resinscale.domain.model.ResinSystem
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt

object ResinCatalog {
    val builtInSystems: List<ResinSystem> = listOf(
        ResinSystem(
            id = "sys_tabletop_1_1",
            name = "Tabletop Clear 1:1",
            brand = "Artisan Studio",
            ratioType = MixRatioType.ONE_TO_ONE_VOL,
            partASpecificGravity = 1.15,
            partBSpecificGravity = 0.98,
            maxPourDepthMm = 12.7,
            basePotLifeMinutes = 35,
            cureIntervalHours = 8,
            costPerKgUsd = 26.50,
        ),
        ResinSystem(
            id = "sys_deep_pour_2_1",
            name = "Deep Pour River 2:1",
            brand = "CrystalRiver Pro",
            ratioType = MixRatioType.TWO_TO_ONE_VOL,
            partASpecificGravity = 1.14,
            partBSpecificGravity = 0.96,
            maxPourDepthMm = 50.8,
            basePotLifeMinutes = 90,
            cureIntervalHours = 24,
            costPerKgUsd = 31.00,
        ),
        ResinSystem(
            id = "sys_casting_3_1",
            name = "Deep Cast 3:1",
            brand = "AmberCast",
            ratioType = MixRatioType.THREE_TO_ONE_VOL,
            partASpecificGravity = 1.13,
            partBSpecificGravity = 0.95,
            maxPourDepthMm = 76.2,
            basePotLifeMinutes = 120,
            cureIntervalHours = 36,
            costPerKgUsd = 34.50,
        ),
        ResinSystem(
            id = "sys_high_build_100_45",
            name = "Industrial 100:45 Wt",
            brand = "ShopCoat Lab",
            ratioType = MixRatioType.HUNDRED_TO_FORTY_FIVE_WT,
            partASpecificGravity = 1.16,
            partBSpecificGravity = 0.99,
            maxPourDepthMm = 25.4,
            basePotLifeMinutes = 45,
            cureIntervalHours = 12,
            costPerKgUsd = 29.00,
        ),
    )
}

object ResinCalculatorEngine {
    const val MM_PER_INCH = 25.4
    const val CM3_PER_FL_OZ = 29.5735295625
    const val CM3_PER_CUBIC_INCH = 16.387064

    fun inchesToMm(inches: Double): Double = inches.coerceAtLeast(0.0) * MM_PER_INCH

    fun mmToInches(mm: Double): Double = mm.coerceAtLeast(0.0) / MM_PER_INCH

    fun fahrenheitToCelsius(tempF: Double): Double = (tempF - 32.0) * (5.0 / 9.0)

    fun celsiusToFahrenheit(tempC: Double): Double = (tempC * (9.0 / 5.0)) + 32.0

    fun calculate(input: PourCalculationInput): PourCalculationResult {
        val rawVolumeCm3 = computeRawVolumeCm3(input)
        val displacementFactor = 1.0 - (input.woodDisplacementPct.coerceIn(0.0, 95.0) / 100.0)
        val netVolumeCm3 = (rawVolumeCm3 * displacementFactor).coerceAtLeast(0.0)
        val wasteFactor = 1.0 + (input.wasteMarginPct.coerceIn(0.0, 50.0) / 100.0)
        val grossVolumeCm3 = netVolumeCm3 * wasteFactor

        val stoichiometry = computeStoichiometry(grossVolumeCm3, input.resinSystem)
        val safeLayersCount = input.requestedLayers.coerceIn(1, 20)
        val targetDepthMm = if (input.geometry == MoldGeometry.SPHERE) {
            input.diameterMm.coerceAtLeast(0.0)
        } else {
            input.depthMm.coerceAtLeast(0.0)
        }
        val passDepthMm = targetDepthMm / safeLayersCount

        val heatExcessC = (input.shopTempCelsius - 24.0).coerceAtLeast(0.0)
        val depthDerateFactor = (1.0 - (heatExcessC * 0.015)).coerceIn(0.70, 1.0)
        val effectiveMaxDepthMm = (input.resinSystem.maxPourDepthMm * depthDerateFactor).coerceAtLeast(2.0)

        val exothermRisk = when {
            passDepthMm > effectiveMaxDepthMm -> ExothermRiskLevel.DANGER
            passDepthMm >= effectiveMaxDepthMm * 0.85 -> ExothermRiskLevel.CAUTION
            else -> ExothermRiskLevel.SAFE
        }
        val recommendedLayers = if (targetDepthMm <= 0.0) {
            1
        } else {
            ceil(targetDepthMm / effectiveMaxDepthMm).toInt().coerceIn(1, 20)
        }

        val layers = (1..safeLayersCount).map { idx ->
            PourLayer(
                layerNumber = idx,
                thicknessMm = passDepthMm,
                volumeCm3 = grossVolumeCm3 / safeLayersCount,
                partAGrams = stoichiometry.partAGrams / safeLayersCount,
                partBGrams = stoichiometry.partBGrams / safeLayersCount,
                cureWaitHours = if (idx < safeLayersCount) input.resinSystem.cureIntervalHours else 0,
            )
        }

        val deltaC = input.shopTempCelsius - 22.2
        val tempMultiplier = 0.5.pow(deltaC / 10.0).coerceIn(0.30, 2.2)
        val adjustedPotLife = (input.resinSystem.basePotLifeMinutes * tempMultiplier)
            .roundToInt()
            .coerceAtLeast(5)

        val totalLiters = grossVolumeCm3 / 1000.0
        val micaGramsTotal = totalLiters * input.micaGramsPerLiter.coerceAtLeast(0.0)
        val alcoholDropsTotal = (totalLiters * input.alcoholDropsPerLiter.coerceAtLeast(0.0)).roundToInt()

        val totalGrams = stoichiometry.partAGrams + stoichiometry.partBGrams
        val resinCostUsd = (totalGrams / 1000.0) * input.resinSystem.costPerKgUsd.coerceAtLeast(0.0)
        val pigmentCost = if (grossVolumeCm3 > 0.0) input.pigmentFixedCostUsd.coerceAtLeast(0.0) else 0.0
        val totalBatchCostUsd = resinCostUsd + pigmentCost

        return PourCalculationResult(
            netVolumeCm3 = netVolumeCm3,
            grossVolumeCm3 = grossVolumeCm3,
            totalFluidOunces = grossVolumeCm3 / CM3_PER_FL_OZ,
            totalCubicInches = grossVolumeCm3 / CM3_PER_CUBIC_INCH,
            totalGrams = totalGrams,
            partAGrams = stoichiometry.partAGrams,
            partBGrams = stoichiometry.partBGrams,
            partAFluidOunces = stoichiometry.partAVolCm3 / CM3_PER_FL_OZ,
            partBFluidOunces = stoichiometry.partBVolCm3 / CM3_PER_FL_OZ,
            passDepthMm = passDepthMm,
            effectiveMaxDepthMm = effectiveMaxDepthMm,
            exothermRisk = exothermRisk,
            recommendedLayers = recommendedLayers,
            layers = layers,
            tempAdjustedPotLifeMinutes = adjustedPotLife,
            micaGramsTotal = micaGramsTotal,
            alcoholInkDropsTotal = alcoholDropsTotal,
            resinCostUsd = resinCostUsd,
            totalBatchCostUsd = totalBatchCostUsd,
            costPerLayerUsd = totalBatchCostUsd / safeLayersCount,
        )
    }

    private fun computeRawVolumeCm3(input: PourCalculationInput): Double {
        val lengthCm = input.lengthMm.coerceAtLeast(0.0) / 10.0
        val widthStartCm = input.widthStartMm.coerceAtLeast(0.0) / 10.0
        val widthEndCm = input.widthEndMm.coerceAtLeast(0.0) / 10.0
        val depthCm = input.depthMm.coerceAtLeast(0.0) / 10.0
        val radiusCm = (input.diameterMm.coerceAtLeast(0.0) / 10.0) * 0.5
        val polygonCm2 = input.polygonAreaCm2.coerceAtLeast(0.0)

        return when (input.geometry) {
            MoldGeometry.RECTANGULAR_SLAB -> lengthCm * widthStartCm * depthCm
            MoldGeometry.RIVER_CHANNEL -> lengthCm * ((widthStartCm + widthEndCm) * 0.5) * depthCm
            MoldGeometry.CYLINDER -> PI * radiusCm * radiusCm * depthCm
            MoldGeometry.SPHERE -> (4.0 / 3.0) * PI * radiusCm * radiusCm * radiusCm
            MoldGeometry.CUSTOM_POLYGON -> polygonCm2 * depthCm
        }
    }

    private fun computeStoichiometry(grossVolumeCm3: Double, system: ResinSystem): StoichiometryBreakdown {
        val sgA = system.partASpecificGravity.coerceIn(0.7, 2.0)
        val sgB = system.partBSpecificGravity.coerceIn(0.7, 2.0)

        return if (system.ratioType.isByWeight) {
            val weightRatioBOverA =
                (system.ratioType.partBWeightOrVol / system.ratioType.partAWeightOrVol).coerceAtLeast(0.01)
            val denom = (1.0 / sgA) + (weightRatioBOverA / sgB)
            val partAGrams = if (denom > 0.0) grossVolumeCm3 / denom else 0.0
            val partBGrams = partAGrams * weightRatioBOverA
            StoichiometryBreakdown(
                partAVolCm3 = partAGrams / sgA,
                partBVolCm3 = partBGrams / sgB,
                partAGrams = partAGrams,
                partBGrams = partBGrams,
            )
        } else {
            val totalRatioParts = (system.ratioType.partAWeightOrVol + system.ratioType.partBWeightOrVol)
                .coerceAtLeast(0.01)
            val partAVolCm3 = grossVolumeCm3 * (system.ratioType.partAWeightOrVol / totalRatioParts)
            val partBVolCm3 = grossVolumeCm3 * (system.ratioType.partBWeightOrVol / totalRatioParts)
            StoichiometryBreakdown(
                partAVolCm3 = partAVolCm3,
                partBVolCm3 = partBVolCm3,
                partAGrams = partAVolCm3 * sgA,
                partBGrams = partBVolCm3 * sgB,
            )
        }
    }

    private data class StoichiometryBreakdown(
        val partAVolCm3: Double,
        val partBVolCm3: Double,
        val partAGrams: Double,
        val partBGrams: Double,
    )
}
