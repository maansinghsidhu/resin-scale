package com.northfield.resinscale.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.northfield.resinscale.domain.engine.ResinCatalog
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.PigmentCostItem
import com.northfield.resinscale.domain.model.SavedMoldPreset

@Database(
    entities = [
        ResinPourEntity::class,
        ResinSystemEntity::class,
        MoldPresetEntity::class,
        PigmentItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ResinDatabase : RoomDatabase() {
    abstract fun pourDao(): ResinPourDao
    abstract fun systemDao(): ResinSystemDao
    abstract fun moldDao(): MoldPresetDao
    abstract fun pigmentDao(): PigmentItemDao

    suspend fun ensureSeedData() {
        if (systemDao().getAll().isEmpty()) {
            systemDao().upsertAll(ResinCatalog.builtInSystems.map(ResinSystemEntity::fromDomain))
        }
        if (moldDao().getAll().isEmpty()) {
            val starterMolds = listOf(
                SavedMoldPreset(
                    id = "mold_river_dining",
                    name = "60×36 Walnut River Dining",
                    geometry = MoldGeometry.RIVER_CHANNEL,
                    lengthMm = 1524.0,
                    widthStartMm = 203.2,
                    widthEndMm = 254.0,
                    depthMm = 44.45,
                    diameterMm = 304.8,
                    polygonAreaCm2 = 900.0,
                    woodDisplacementPct = 15.0,
                ),
                SavedMoldPreset(
                    id = "mold_charcuterie",
                    name = "20×10 Charcuterie Tray",
                    geometry = MoldGeometry.RECTANGULAR_SLAB,
                    lengthMm = 508.0,
                    widthStartMm = 254.0,
                    widthEndMm = 254.0,
                    depthMm = 19.05,
                    diameterMm = 200.0,
                    polygonAreaCm2 = 500.0,
                    woodDisplacementPct = 35.0,
                ),
                SavedMoldPreset(
                    id = "mold_coaster_cylinder",
                    name = "4\" Round Coaster Set (×4)",
                    geometry = MoldGeometry.CYLINDER,
                    lengthMm = 101.6,
                    widthStartMm = 101.6,
                    widthEndMm = 101.6,
                    depthMm = 38.1,
                    diameterMm = 101.6,
                    polygonAreaCm2 = 81.0,
                    woodDisplacementPct = 0.0,
                ),
            )
            moldDao().upsertAll(starterMolds.map(MoldPresetEntity::fromDomain))

            val starterPigments = listOf(
                PigmentCostItem("pig_obsidian", "Obsidian Black Mica", "Mica", 16.0, 12.0),
                PigmentCostItem("pig_amber_gold", "Molten Amber Pearl", "Mica", 19.5, 10.0),
                PigmentCostItem("pig_deep_teal", "Pacific Translucent Tint", "Alcohol", 14.0, 20.0),
            )
            pigmentDao().upsertAll(starterPigments.map(PigmentItemEntity::fromDomain))
        }
    }

    companion object {
        @Volatile
        private var instance: ResinDatabase? = null

        fun getInstance(context: Context): ResinDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ResinDatabase::class.java,
                    "resin_scale.db",
                ).build().also { instance = it }
            }
        }
    }
}
