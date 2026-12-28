package com.northfield.resinscale.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.northfield.resinscale.domain.model.MixRatioType
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.PigmentCostItem
import com.northfield.resinscale.domain.model.ResinSystem
import com.northfield.resinscale.domain.model.SavedMoldPreset
import com.northfield.resinscale.domain.model.SavedPourRecord

@Entity(tableName = "resin_pours")
data class ResinPourEntity(
    @PrimaryKey val id: String,
    val title: String,
    val geometry: String,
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
    val notes: String,
) {
    fun toDomain(): SavedPourRecord = SavedPourRecord(
        id = id,
        title = title,
        geometry = runCatching { MoldGeometry.valueOf(geometry) }.getOrDefault(MoldGeometry.RIVER_CHANNEL),
        resinSystemId = resinSystemId,
        resinSystemName = resinSystemName,
        totalVolumeCm3 = totalVolumeCm3,
        totalGrams = totalGrams,
        partAGrams = partAGrams,
        partBGrams = partBGrams,
        layerCount = layerCount,
        depthMm = depthMm,
        wasteMarginPct = wasteMarginPct,
        totalCostUsd = totalCostUsd,
        createdAtEpochMs = createdAtEpochMs,
        notes = notes,
    )

    companion object {
        fun fromDomain(record: SavedPourRecord): ResinPourEntity = ResinPourEntity(
            id = record.id,
            title = record.title,
            geometry = record.geometry.name,
            resinSystemId = record.resinSystemId,
            resinSystemName = record.resinSystemName,
            totalVolumeCm3 = record.totalVolumeCm3,
            totalGrams = record.totalGrams,
            partAGrams = record.partAGrams,
            partBGrams = record.partBGrams,
            layerCount = record.layerCount,
            depthMm = record.depthMm,
            wasteMarginPct = record.wasteMarginPct,
            totalCostUsd = record.totalCostUsd,
            createdAtEpochMs = record.createdAtEpochMs,
            notes = record.notes,
        )
    }
}

@Entity(tableName = "resin_systems")
data class ResinSystemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brand: String,
    val ratioType: String,
    val partASpecificGravity: Double,
    val partBSpecificGravity: Double,
    val maxPourDepthMm: Double,
    val basePotLifeMinutes: Int,
    val cureIntervalHours: Int,
    val costPerKgUsd: Double,
    val isCustom: Boolean,
) {
    fun toDomain(): ResinSystem = ResinSystem(
        id = id,
        name = name,
        brand = brand,
        ratioType = runCatching { MixRatioType.valueOf(ratioType) }.getOrDefault(MixRatioType.TWO_TO_ONE_VOL),
        partASpecificGravity = partASpecificGravity,
        partBSpecificGravity = partBSpecificGravity,
        maxPourDepthMm = maxPourDepthMm,
        basePotLifeMinutes = basePotLifeMinutes,
        cureIntervalHours = cureIntervalHours,
        costPerKgUsd = costPerKgUsd,
        isCustom = isCustom,
    )

    companion object {
        fun fromDomain(system: ResinSystem): ResinSystemEntity = ResinSystemEntity(
            id = system.id,
            name = system.name,
            brand = system.brand,
            ratioType = system.ratioType.name,
            partASpecificGravity = system.partASpecificGravity,
            partBSpecificGravity = system.partBSpecificGravity,
            maxPourDepthMm = system.maxPourDepthMm,
            basePotLifeMinutes = system.basePotLifeMinutes,
            cureIntervalHours = system.cureIntervalHours,
            costPerKgUsd = system.costPerKgUsd,
            isCustom = system.isCustom,
        )
    }
}

@Entity(tableName = "mold_presets")
data class MoldPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val geometry: String,
    val lengthMm: Double,
    val widthStartMm: Double,
    val widthEndMm: Double,
    val depthMm: Double,
    val diameterMm: Double,
    val polygonAreaCm2: Double,
    val woodDisplacementPct: Double,
) {
    fun toDomain(): SavedMoldPreset = SavedMoldPreset(
        id = id,
        name = name,
        geometry = runCatching { MoldGeometry.valueOf(geometry) }.getOrDefault(MoldGeometry.RIVER_CHANNEL),
        lengthMm = lengthMm,
        widthStartMm = widthStartMm,
        widthEndMm = widthEndMm,
        depthMm = depthMm,
        diameterMm = diameterMm,
        polygonAreaCm2 = polygonAreaCm2,
        woodDisplacementPct = woodDisplacementPct,
    )

    companion object {
        fun fromDomain(preset: SavedMoldPreset): MoldPresetEntity = MoldPresetEntity(
            id = preset.id,
            name = preset.name,
            geometry = preset.geometry.name,
            lengthMm = preset.lengthMm,
            widthStartMm = preset.widthStartMm,
            widthEndMm = preset.widthEndMm,
            depthMm = preset.depthMm,
            diameterMm = preset.diameterMm,
            polygonAreaCm2 = preset.polygonAreaCm2,
            woodDisplacementPct = preset.woodDisplacementPct,
        )
    }
}

@Entity(tableName = "pigment_items")
data class PigmentItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    val unitPriceUsd: Double,
    val dosePerLiter: Double,
) {
    fun toDomain(): PigmentCostItem = PigmentCostItem(
        id = id,
        name = name,
        kind = kind,
        unitPriceUsd = unitPriceUsd,
        dosePerLiter = dosePerLiter,
    )

    companion object {
        fun fromDomain(item: PigmentCostItem): PigmentItemEntity = PigmentItemEntity(
            id = item.id,
            name = item.name,
            kind = item.kind,
            unitPriceUsd = item.unitPriceUsd,
            dosePerLiter = item.dosePerLiter,
        )
    }
}
