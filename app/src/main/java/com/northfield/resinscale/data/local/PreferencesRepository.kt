package com.northfield.resinscale.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.northfield.resinscale.domain.model.ThemeMode
import com.northfield.resinscale.domain.model.UnitSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "resinscale_prefs")

data class StudioPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val defaultUnitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val defaultWastePct: Double = 8.0,
    val previewProEnabled: Boolean = false,
    val lastSyncedEpochMs: Long = 0L,
    val widgetBatchSummary: String = "",
    val widgetGramsSummary: String = "",
    val activeTimerBatchName: String = "",
    val activeTimerTotalSeconds: Int = 0,
    val activeTimerTargetEpochMs: Long = 0L,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DEFAULT_UNIT = stringPreferencesKey("default_unit")
        val DEFAULT_WASTE_PCT = doublePreferencesKey("default_waste_pct")
        val PREVIEW_PRO = booleanPreferencesKey("preview_pro")
        val LAST_SYNCED = longPreferencesKey("last_synced_ms")
        val WIDGET_BATCH = stringPreferencesKey("widget_batch")
        val WIDGET_GRAMS = stringPreferencesKey("widget_grams")
        val TIMER_BATCH = stringPreferencesKey("timer_batch")
        val TIMER_TOTAL_SEC = intPreferencesKey("timer_total_sec")
        val TIMER_TARGET_MS = longPreferencesKey("timer_target_ms")
    }

    val preferencesFlow: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        StudioPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
            defaultUnitSystem = prefs[Keys.DEFAULT_UNIT]?.let {
                runCatching { UnitSystem.valueOf(it) }.getOrNull()
            } ?: UnitSystem.IMPERIAL,
            defaultWastePct = prefs[Keys.DEFAULT_WASTE_PCT] ?: 8.0,
            previewProEnabled = prefs[Keys.PREVIEW_PRO] ?: false,
            lastSyncedEpochMs = prefs[Keys.LAST_SYNCED] ?: 0L,
            widgetBatchSummary = prefs[Keys.WIDGET_BATCH] ?: "",
            widgetGramsSummary = prefs[Keys.WIDGET_GRAMS] ?: "",
            activeTimerBatchName = prefs[Keys.TIMER_BATCH] ?: "",
            activeTimerTotalSeconds = prefs[Keys.TIMER_TOTAL_SEC] ?: 0,
            activeTimerTargetEpochMs = prefs[Keys.TIMER_TARGET_MS] ?: 0L,
        )
    }

    suspend fun getSnapshot(): StudioPreferences = withContext(Dispatchers.IO) {
        preferencesFlow.first()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        withContext(Dispatchers.IO) {
            context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.studioDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setDefaultUnitSystem(unitSystem: UnitSystem) {
        withContext(Dispatchers.IO) {
            context.studioDataStore.edit { it[Keys.DEFAULT_UNIT] = unitSystem.name }
        }
    }

    suspend fun setPreviewProEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.studioDataStore.edit { it[Keys.PREVIEW_PRO] = enabled }
        }
    }

    suspend fun setLastSyncedEpochMs(epochMs: Long) {
        withContext(Dispatchers.IO) {
            context.studioDataStore.edit { it[Keys.LAST_SYNCED] = epochMs }
        }
    }

    suspend fun updateWidgetSummary(batchTitle: String, gramsLine: String) {
        withContext(Dispatchers.IO) {
            context.studioDataStore.edit {
                it[Keys.WIDGET_BATCH] = batchTitle
                it[Keys.WIDGET_GRAMS] = gramsLine
            }
        }
    }

    suspend fun saveActiveTimer(batchName: String, totalSeconds: Int, targetEpochMs: Long) {
        withContext(Dispatchers.IO) {
            context.studioDataStore.edit {
                it[Keys.TIMER_BATCH] = batchName
                it[Keys.TIMER_TOTAL_SEC] = totalSeconds
                it[Keys.TIMER_TARGET_MS] = targetEpochMs
            }
        }
    }

    suspend fun clearActiveTimer() {
        withContext(Dispatchers.IO) {
            context.studioDataStore.edit {
                it.remove(Keys.TIMER_BATCH)
                it.remove(Keys.TIMER_TOTAL_SEC)
                it.remove(Keys.TIMER_TARGET_MS)
            }
        }
    }
}
