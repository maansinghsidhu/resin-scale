package com.northfield.resinscale.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ResinPourDao {
    @Query("SELECT * FROM resin_pours ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<ResinPourEntity>>

    @Query("SELECT * FROM resin_pours ORDER BY createdAtEpochMs DESC")
    suspend fun getAll(): List<ResinPourEntity>

    @Upsert
    suspend fun upsert(entity: ResinPourEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ResinPourEntity>)

    @Query("DELETE FROM resin_pours WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ResinSystemDao {
    @Query("SELECT * FROM resin_systems ORDER BY isCustom ASC, name ASC")
    fun observeAll(): Flow<List<ResinSystemEntity>>

    @Query("SELECT * FROM resin_systems")
    suspend fun getAll(): List<ResinSystemEntity>

    @Upsert
    suspend fun upsert(entity: ResinSystemEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ResinSystemEntity>)

    @Query("DELETE FROM resin_systems WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomById(id: String)
}

@Dao
interface MoldPresetDao {
    @Query("SELECT * FROM mold_presets ORDER BY name ASC")
    fun observeAll(): Flow<List<MoldPresetEntity>>

    @Query("SELECT * FROM mold_presets")
    suspend fun getAll(): List<MoldPresetEntity>

    @Upsert
    suspend fun upsert(entity: MoldPresetEntity)

    @Upsert
    suspend fun upsertAll(entities: List<MoldPresetEntity>)

    @Query("DELETE FROM mold_presets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PigmentItemDao {
    @Query("SELECT * FROM pigment_items ORDER BY name ASC")
    fun observeAll(): Flow<List<PigmentItemEntity>>

    @Upsert
    suspend fun upsertAll(entities: List<PigmentItemEntity>)
}
