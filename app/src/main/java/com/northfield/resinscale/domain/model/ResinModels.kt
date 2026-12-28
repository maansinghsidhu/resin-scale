package com.northfield.resinscale.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class UnitSystem {
    IMPERIAL,
    METRIC,
}

@Serializable
enum class MoldGeometry {
    RIVER_CHANNEL,
    RECTANGULAR_SLAB,
    CYLINDER,
    SPHERE,
    CUSTOM_POLYGON,
}

@Serializable
enum class MixRatioType(
    val displayRatio: String,
    val partAWeightOrVol: Double,
    val partBWeightOrVol: Double,
    val isByWeight: Boolean,
) {
    ONE_TO_ONE_VOL("1:1 Vol", 1.0, 1.0, false),
    TWO_TO_ONE_VOL("2:1 Vol", 2.0, 1.0, false),
    THREE_TO_ONE_VOL("3:1 Vol", 3.0, 1.0, false),
    HUNDRED_TO_FORTY_FIVE_WT("100:45 Wt", 100.0, 45.0, true),
}

@Serializable
enum class ExothermRiskLevel {
    SAFE,
    CAUTION,
    DANGER,
}

@Serializable
data class ResinSystem(
    val id: String,
    val name: String,
    val brand: String,
    val ratioType: MixRatioType,
    val partASpecificGravity: Double,
    val partBSpecificGravity: Double,
    val maxPourDepthMm: Double,
    val basePotLifeMinutes: Int,
    val cureIntervalHours: Int,
    val costPerKgUsd: Double,
    val isCustom: Boolean = false,
)

@Serializable
data class PourLayer(
    val layerNumber: Int,
    val thicknessMm: Double,
    val volumeCm3: Double,
    val partAGrams: Double,
    val partBGrams: Double,
    val cureWaitHours: Int,
)

@Serializable
data class PourCalculationInput(
    val projectTitle: String = "Walnut River Dining Pour",
    val geometry: MoldGeometry = MoldGeometry.RIVER_CHANNEL,
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val resinSystem: ResinSystem,
    // Stored in canonical metric (mm / cm^2) internally or converted from user units cleanly
    val lengthMm: Double = 1219.2, // 48 in
    val widthStartMm: Double = 177.8, // 7 in
    val widthEndMm: Double = 228.6, // 9 in
    val depthMm: Double = 38.1, // 1.5 in
    val diameterMm: Double = 304.8, // 12 in
    val polygonAreaCm2: Double = 900.0,
    val woodDisplacementPct: Double = 15.0,
    val wasteMarginPct: Double = 8.0,
    val shopTempCelsius: Double = 22.2, // 72 F
    val requestedLayers: Int = 1,
    val micaGramsPerLiter: Double = 12.0,
    val alcoholDropsPerLiter: Double = 24.0,
    val pigmentFixedCostUsd: Double = 14.0,
)

@Serializable
data class PourCalculationResult(
    val netVolumeCm3: Double,
    val grossVolumeCm3: Double,
    val totalFluidOunces: Double,
    val totalCubicInches: Double,
    val totalGrams: Double,
    val partAGrams: Double,
    val partBGrams: Double,
    val partAFluidOunces: Double,
    val partBFluidOunces: Double,
    val passDepthMm: Double,
    val effectiveMaxDepthMm: Double,
    val exothermRisk: ExothermRiskLevel,
    val recommendedLayers: Int,
    val layers: List<PourLayer>,
    val tempAdjustedPotLifeMinutes: Int,
    val micaGramsTotal: Double,
    val alcoholInkDropsTotal: Int,
    val resinCostUsd: Double,
    val totalBatchCostUsd: Double,
    val costPerLayerUsd: Double,
)

@Serializable
data class SlabPhotoEstimate(
    val voidAreaPercent: Double,
    val estimatedLengthInches: Double,
    val estimatedStartWidthInches: Double,
    val estimatedEndWidthInches: Double,
    val estimatedDepthInches: Double,
    val recommendedLayers: Int,
    val confidencePercent: Int,
    val summaryNote: String,
    val isOfflinePreview: Boolean,
)

@Serializable
data class SavedPourRecord(
    val id: String,
    val title: String,
    val geometry: MoldGeometry,
    val resinSystemId: String,
    val resinSystemName: String,
    val totalVolumeCm3: Double,
    val totalGrams: Double,
    val partAGrams: Double,
    val partBGrams: Double,
    val layerCount: Int,
    val depthMm: Double,
    val wasteMarginPct: Double,
    val totalCostUsd: Double,
    val createdAtEpochMs: Long,
    val notes: String = "",
)

@Serializable
data class SavedMoldPreset(
    val id: String,
    val name: String,
    val geometry: MoldGeometry,
    val lengthMm: Double,
    val widthStartMm: Double,
    val widthEndMm: Double,
    val depthMm: Double,
    val diameterMm: Double,
    val polygonAreaCm2: Double,
    val woodDisplacementPct: Double,
)

@Serializable
data class PigmentCostItem(
    val id: String,
    val name: String,
    val kind: String,
    val unitPriceUsd: Double,
    val dosePerLiter: Double,
)

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class ProPlanTier(val productId: String, val fallbackPrice: String) {
    MONTHLY("resinscale_pro_monthly", "$3.99 / mo"),
    YEARLY("resinscale_pro_yearly", "$24.99 / yr"),
    LIFETIME("resinscale_pro_lifetime", "$49.99"),
}

enum class AppTier {
    FREE,
    PRO,
}

data class EntitlementState(
    val playProActive: Boolean = false,
    val previewProActive: Boolean = false,
    val activeProductId: String? = null,
    val isPendingPurchase: Boolean = false,
    val statusMessage: String? = null,
    val availablePrices: Map<String, String> = emptyMap(),
) {
    val effectiveTier: AppTier
        get() = if (playProActive || previewProActive) AppTier.PRO else AppTier.FREE

    val isPro: Boolean
        get() = effectiveTier == AppTier.PRO
}

data class TimerState(
    val isRunning: Boolean = false,
    val batchName: String = "",
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val targetEpochMs: Long = 0L,
    val isGelWarning: Boolean = false,
    val isCompleted: Boolean = false,
)

data class SyncState(
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedLabel: String? = null,
    val statusMessage: String? = null,
    val isCloudConfigured: Boolean = false,
)
