package com.northfield.resinscale.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.northfield.resinscale.BuildConfig
import com.northfield.resinscale.ResinScaleApp
import com.northfield.resinscale.data.local.MoldPresetEntity
import com.northfield.resinscale.data.local.ResinPourEntity
import com.northfield.resinscale.data.local.StudioPreferences
import com.northfield.resinscale.domain.engine.ResinCalculatorEngine
import com.northfield.resinscale.domain.engine.ResinCatalog
import com.northfield.resinscale.domain.export.PourExporter
import com.northfield.resinscale.domain.model.EntitlementState
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.PigmentCostItem
import com.northfield.resinscale.domain.model.PourCalculationInput
import com.northfield.resinscale.domain.model.PourCalculationResult
import com.northfield.resinscale.domain.model.ProPlanTier
import com.northfield.resinscale.domain.model.ResinSystem
import com.northfield.resinscale.domain.model.SavedMoldPreset
import com.northfield.resinscale.domain.model.SavedPourRecord
import com.northfield.resinscale.domain.model.SlabPhotoEstimate
import com.northfield.resinscale.domain.model.SyncState
import com.northfield.resinscale.domain.model.ThemeMode
import com.northfield.resinscale.domain.model.TimerState
import com.northfield.resinscale.domain.model.UnitSystem
import com.northfield.resinscale.widget.ResinScaleWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import java.util.UUID

enum class WorkbenchStation {
    POUR_LAB,
    CATALYST,
    VAULT,
    STUDIO,
}

enum class PourNumericField {
    LENGTH,
    WIDTH_START,
    WIDTH_END,
    DEPTH,
    DIAMETER,
    POLYGON_AREA,
    WOOD_DISPLACEMENT,
    WASTE_MARGIN,
    SHOP_TEMP,
}

@Serializable
data class PourInputFields(
    val projectTitle: String = "Walnut River Dining Pour",
    val lengthText: String = "48.0",
    val widthStartText: String = "7.0",
    val widthEndText: String = "9.0",
    val depthText: String = "1.50",
    val diameterText: String = "12.0",
    val polygonAreaText: String = "140.0",
    val woodDisplacementText: String = "15",
    val wasteMarginText: String = "8",
    val shopTempText: String = "72",
    val micaDoseText: String = "12",
    val alcoholDropsText: String = "24",
    val resinCostPerKgText: String = "31.00",
    val pigmentFixedCostText: String = "14.00",
)

data class ResinWorkbenchUiState(
    val activeStation: WorkbenchStation = WorkbenchStation.POUR_LAB,
    val input: PourCalculationInput = PourCalculationInput(resinSystem = ResinCatalog.builtInSystems[1]),
    val fields: PourInputFields = PourInputFields(),
    val result: PourCalculationResult = ResinCalculatorEngine.calculate(
        PourCalculationInput(resinSystem = ResinCatalog.builtInSystems[1]),
    ),
    val resinSystems: List<ResinSystem> = ResinCatalog.builtInSystems,
    val savedPours: List<SavedPourRecord> = emptyList(),
    val moldPresets: List<SavedMoldPreset> = emptyList(),
    val pigmentItems: List<PigmentCostItem> = emptyList(),
    val preferences: StudioPreferences = StudioPreferences(),
    val entitlement: EntitlementState = EntitlementState(),
    val timerState: TimerState = TimerState(),
    val syncState: SyncState = SyncState(),
    val isAnalyzingSlab: Boolean = false,
    val slabEstimate: SlabPhotoEstimate? = null,
    val showPaywallSheet: Boolean = false,
    val paywallReason: String? = null,
    val snackbarMessage: String? = null,
)

class ResinWorkbenchViewModel @JvmOverloads constructor(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : AndroidViewModel(application) {
    private val app = application as ResinScaleApp
    private val db = app.database
    private val prefsRepo = app.preferencesRepository
    private val billingManager = app.billingManager
    private val slabAnalyzer = app.slabAnalyzerRepository
    private val cloudSync = app.cloudSyncRepository
    private val timerController = app.timerController
    private val stateJson = Json { ignoreUnknownKeys = true }
    private var appliedInitialPrefs = false

    private val _uiState = MutableStateFlow(restoreInitialState())
    val uiState: StateFlow<ResinWorkbenchUiState> = _uiState.asStateFlow()

    init {
        billingManager.startConnection()

        viewModelScope.launch {
            combine(
                db.pourDao().observeAll(),
                db.systemDao().observeAll(),
                db.moldDao().observeAll(),
                db.pigmentDao().observeAll(),
                prefsRepo.preferencesFlow,
            ) { pours, systems, molds, pigments, prefs ->
                VaultBundle(
                    pours = pours.map { it.toDomain() },
                    systems = systems.map { it.toDomain() }.ifEmpty { ResinCatalog.builtInSystems },
                    molds = molds.map { it.toDomain() },
                    pigments = pigments.map { it.toDomain() },
                    prefs = prefs,
                )
            }.collect { bundle ->
                val applyPrefsUnit = !appliedInitialPrefs && !savedStateHandle.contains(KEY_INPUT_JSON)
                appliedInitialPrefs = true
                _uiState.update { current ->
                    val nextInput = if (applyPrefsUnit &&
                        bundle.prefs.defaultUnitSystem != current.input.unitSystem
                    ) {
                        current.input.copy(unitSystem = bundle.prefs.defaultUnitSystem)
                    } else {
                        current.input
                    }
                    val nextFields = if (nextInput != current.input) {
                        formatFieldsForUnit(nextInput, current.fields)
                    } else {
                        current.fields
                    }
                    val nextResult = if (nextInput != current.input) {
                        ResinCalculatorEngine.calculate(nextInput)
                    } else {
                        current.result
                    }
                    current.copy(
                        input = nextInput,
                        fields = nextFields,
                        result = nextResult,
                        savedPours = bundle.pours,
                        resinSystems = bundle.systems,
                        moldPresets = bundle.molds,
                        pigmentItems = bundle.pigments,
                        preferences = bundle.prefs,
                    )
                }
            }
        }

        viewModelScope.launch {
            billingManager.state.collect { ent ->
                _uiState.update { it.copy(entitlement = ent) }
            }
        }

        viewModelScope.launch {
            timerController.timerState.collect { timer ->
                _uiState.update { it.copy(timerState = timer) }
            }
        }

        viewModelScope.launch {
            cloudSync.syncState.collect { sync ->
                _uiState.update { it.copy(syncState = sync) }
            }
        }
    }

    fun selectStation(station: WorkbenchStation) {
        savedStateHandle[KEY_STATION] = station.name
        _uiState.update { it.copy(activeStation = station) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun openPaywall(reason: String? = null) {
        savedStateHandle[KEY_PAYWALL] = true
        _uiState.update { it.copy(showPaywallSheet = true, paywallReason = reason) }
    }

    fun dismissPaywall() {
        savedStateHandle[KEY_PAYWALL] = false
        _uiState.update { it.copy(showPaywallSheet = false, paywallReason = null) }
    }

    fun selectResinSystem(system: ResinSystem) {
        val current = _uiState.value
        val updatedInput = current.input.copy(resinSystem = system)
        val updatedFields = current.fields.copy(
            resinCostPerKgText = String.format(Locale.US, "%.2f", system.costPerKgUsd),
        )
        recalculate(updatedInput, updatedFields)
    }

    fun selectGeometry(geometry: MoldGeometry) {
        val current = _uiState.value
        recalculate(current.input.copy(geometry = geometry), current.fields)
    }

    fun toggleUnitSystem() {
        val current = _uiState.value
        val nextUnit = if (current.input.unitSystem == UnitSystem.IMPERIAL) {
            UnitSystem.METRIC
        } else {
            UnitSystem.IMPERIAL
        }
        val input = current.input.copy(unitSystem = nextUnit)
        val nextFields = formatFieldsForUnit(input, current.fields)
        recalculate(input, nextFields)
        viewModelScope.launch {
            prefsRepo.setDefaultUnitSystem(nextUnit)
        }
    }

    fun updateProjectTitle(title: String) {
        val current = _uiState.value
        recalculate(current.input.copy(projectTitle = title), current.fields.copy(projectTitle = title))
    }

    fun updateNumericField(field: PourNumericField, text: String) {
        val current = _uiState.value
        val parsed = text.toDoubleOrNull()
        val unit = current.input.unitSystem
        val nextInput = if (parsed != null) {
            applyParsedValue(current.input, field, parsed, unit)
        } else {
            current.input
        }
        val nextFields = applyFieldText(current.fields, field, text)
        recalculate(nextInput, nextFields)
    }

    private fun applyParsedValue(
        input: PourCalculationInput,
        field: PourNumericField,
        value: Double,
        unit: UnitSystem,
    ): PourCalculationInput = when (field) {
        PourNumericField.LENGTH -> input.copy(lengthMm = toMm(value, unit))
        PourNumericField.WIDTH_START -> input.copy(widthStartMm = toMm(value, unit))
        PourNumericField.WIDTH_END -> input.copy(widthEndMm = toMm(value, unit))
        PourNumericField.DEPTH -> input.copy(depthMm = toMm(value, unit))
        PourNumericField.DIAMETER -> input.copy(diameterMm = toMm(value, unit))
        PourNumericField.POLYGON_AREA -> input.copy(
            polygonAreaCm2 = if (unit == UnitSystem.IMPERIAL) value * 6.4516 else value,
        )
        PourNumericField.WOOD_DISPLACEMENT -> input.copy(woodDisplacementPct = value.coerceIn(0.0, 95.0))
        PourNumericField.WASTE_MARGIN -> input.copy(wasteMarginPct = value.coerceIn(0.0, 50.0))
        PourNumericField.SHOP_TEMP -> {
            val rawTempC = if (unit == UnitSystem.IMPERIAL) {
                ResinCalculatorEngine.fahrenheitToCelsius(value)
            } else {
                value
            }
            input.copy(shopTempCelsius = rawTempC.coerceIn(5.0, 45.0))
        }
    }

    private fun applyFieldText(
        fields: PourInputFields,
        field: PourNumericField,
        text: String,
    ): PourInputFields = when (field) {
        PourNumericField.LENGTH -> fields.copy(lengthText = text)
        PourNumericField.WIDTH_START -> fields.copy(widthStartText = text)
        PourNumericField.WIDTH_END -> fields.copy(widthEndText = text)
        PourNumericField.DEPTH -> fields.copy(depthText = text)
        PourNumericField.DIAMETER -> fields.copy(diameterText = text)
        PourNumericField.POLYGON_AREA -> fields.copy(polygonAreaText = text)
        PourNumericField.WOOD_DISPLACEMENT -> fields.copy(woodDisplacementText = text)
        PourNumericField.WASTE_MARGIN -> fields.copy(wasteMarginText = text)
        PourNumericField.SHOP_TEMP -> fields.copy(shopTempText = text)
    }

    fun scrubDepthMm(depthMm: Double) {
        val current = _uiState.value
        val depthText = if (current.input.unitSystem == UnitSystem.IMPERIAL) {
            String.format(Locale.US, "%.2f", ResinCalculatorEngine.mmToInches(depthMm))
        } else {
            String.format(Locale.US, "%.1f", depthMm)
        }
        recalculate(
            current.input.copy(depthMm = depthMm),
            current.fields.copy(depthText = depthText),
        )
    }

    fun setLayerCount(layers: Int) {
        val current = _uiState.value
        recalculate(current.input.copy(requestedLayers = layers.coerceIn(1, 20)), current.fields)
    }

    fun autoSplitLayers() {
        val current = _uiState.value
        val recommended = current.result.recommendedLayers.coerceAtLeast(1)
        recalculate(current.input.copy(requestedLayers = recommended), current.fields)
    }

    fun updatePigmentAndCostFields(
        micaDoseText: String? = null,
        alcoholDropsText: String? = null,
        resinCostPerKgText: String? = null,
        pigmentCostText: String? = null,
    ) {
        val current = _uiState.value
        val nextFields = current.fields.copy(
            micaDoseText = micaDoseText ?: current.fields.micaDoseText,
            alcoholDropsText = alcoholDropsText ?: current.fields.alcoholDropsText,
            resinCostPerKgText = resinCostPerKgText ?: current.fields.resinCostPerKgText,
            pigmentFixedCostText = pigmentCostText ?: current.fields.pigmentFixedCostText,
        )
        val costPerKg = nextFields.resinCostPerKgText.toDoubleOrNull() ?: current.input.resinSystem.costPerKgUsd
        val nextInput = current.input.copy(
            micaGramsPerLiter = nextFields.micaDoseText.toDoubleOrNull() ?: current.input.micaGramsPerLiter,
            alcoholDropsPerLiter = nextFields.alcoholDropsText.toDoubleOrNull() ?: current.input.alcoholDropsPerLiter,
            pigmentFixedCostUsd = nextFields.pigmentFixedCostText.toDoubleOrNull() ?: current.input.pigmentFixedCostUsd,
            resinSystem = current.input.resinSystem.copy(costPerKgUsd = costPerKg),
        )
        recalculate(nextInput, nextFields)
    }

    fun analyzeSlabPhotoUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingSlab = true) }
            val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(uri) }
            val scaleIn = ResinCalculatorEngine.mmToInches(_uiState.value.input.lengthMm).coerceAtLeast(24.0)
            val estimate = slabAnalyzer.analyzeSlabPhoto(bitmap, scaleIn)
            _uiState.update {
                it.copy(
                    isAnalyzingSlab = false,
                    slabEstimate = estimate,
                )
            }
            cloudSync.saveAiEstimateHistory(estimate)
        }
    }

    fun analyzeSlabPhoto(bitmap: Bitmap?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingSlab = true) }
            val scaleIn = ResinCalculatorEngine.mmToInches(_uiState.value.input.lengthMm).coerceAtLeast(24.0)
            val estimate = slabAnalyzer.analyzeSlabPhoto(bitmap, scaleIn)
            _uiState.update {
                it.copy(
                    isAnalyzingSlab = false,
                    slabEstimate = estimate,
                )
            }
            cloudSync.saveAiEstimateHistory(estimate)
        }
    }

    fun applySlabEstimateToWorkbench() {
        val current = _uiState.value
        val est = current.slabEstimate ?: return
        val deepPour = current.resinSystems.firstOrNull { it.id == "sys_deep_pour_2_1" } ?: current.input.resinSystem
        val nextInput = current.input.copy(
            geometry = MoldGeometry.RIVER_CHANNEL,
            resinSystem = deepPour,
            lengthMm = ResinCalculatorEngine.inchesToMm(est.estimatedLengthInches),
            widthStartMm = ResinCalculatorEngine.inchesToMm(est.estimatedStartWidthInches),
            widthEndMm = ResinCalculatorEngine.inchesToMm(est.estimatedEndWidthInches),
            depthMm = ResinCalculatorEngine.inchesToMm(est.estimatedDepthInches),
            woodDisplacementPct = (100.0 - est.voidAreaPercent).coerceIn(5.0, 85.0),
            requestedLayers = est.recommendedLayers,
        )
        val nextFields = formatFieldsForUnit(nextInput, current.fields)
        recalculate(nextInput, nextFields)
        _uiState.update { it.copy(slabEstimate = null, snackbarMessage = "Applied slab void estimate to workbench") }
    }

    fun saveCurrentPourToVault() {
        val current = _uiState.value
        val record = SavedPourRecord(
            id = "pour_${UUID.randomUUID().toString().take(8)}",
            title = current.input.projectTitle.ifBlank { "Resin Pour" },
            geometry = current.input.geometry,
            resinSystemId = current.input.resinSystem.id,
            resinSystemName = current.input.resinSystem.name,
            totalVolumeCm3 = current.result.grossVolumeCm3,
            totalGrams = current.result.totalGrams,
            partAGrams = current.result.partAGrams,
            partBGrams = current.result.partBGrams,
            layerCount = current.result.layers.size,
            depthMm = current.input.depthMm,
            wasteMarginPct = current.input.wasteMarginPct,
            totalCostUsd = current.result.totalBatchCostUsd,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        viewModelScope.launch(Dispatchers.IO) {
            db.pourDao().upsert(ResinPourEntity.fromDomain(record))
        }
        updateWidgetNow(record.title, current.result)
        showMessage("Saved \"${record.title}\" to Vault")
    }

    fun loadSavedPour(record: SavedPourRecord) {
        val current = _uiState.value
        val sys = current.resinSystems.firstOrNull { it.id == record.resinSystemId } ?: current.input.resinSystem
        val nextInput = current.input.copy(
            projectTitle = record.title,
            geometry = record.geometry,
            resinSystem = sys,
            depthMm = record.depthMm,
            wasteMarginPct = record.wasteMarginPct,
            requestedLayers = record.layerCount,
        )
        val nextFields = formatFieldsForUnit(nextInput, current.fields.copy(projectTitle = record.title))
        recalculate(nextInput, nextFields)
        _uiState.update {
            it.copy(
                activeStation = WorkbenchStation.POUR_LAB,
                snackbarMessage = "Loaded ${record.title}",
            )
        }
    }

    fun deleteSavedPour(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.pourDao().deleteById(id)
        }
    }

    fun applyMoldPreset(preset: SavedMoldPreset) {
        val current = _uiState.value
        val nextInput = current.input.copy(
            projectTitle = preset.name,
            geometry = preset.geometry,
            lengthMm = preset.lengthMm,
            widthStartMm = preset.widthStartMm,
            widthEndMm = preset.widthEndMm,
            depthMm = preset.depthMm,
            diameterMm = preset.diameterMm,
            polygonAreaCm2 = preset.polygonAreaCm2,
            woodDisplacementPct = preset.woodDisplacementPct,
        )
        val nextFields = formatFieldsForUnit(nextInput, current.fields.copy(projectTitle = preset.name))
        recalculate(nextInput, nextFields)
        _uiState.update {
            it.copy(
                activeStation = WorkbenchStation.POUR_LAB,
                snackbarMessage = "Loaded mold ${preset.name}",
            )
        }
    }

    fun saveCurrentAsMoldPreset(name: String) {
        val current = _uiState.value
        val preset = SavedMoldPreset(
            id = "mold_${UUID.randomUUID().toString().take(8)}",
            name = name.ifBlank { current.input.projectTitle },
            geometry = current.input.geometry,
            lengthMm = current.input.lengthMm,
            widthStartMm = current.input.widthStartMm,
            widthEndMm = current.input.widthEndMm,
            depthMm = current.input.depthMm,
            diameterMm = current.input.diameterMm,
            polygonAreaCm2 = current.input.polygonAreaCm2,
            woodDisplacementPct = current.input.woodDisplacementPct,
        )
        viewModelScope.launch(Dispatchers.IO) {
            db.moldDao().upsert(MoldPresetEntity.fromDomain(preset))
        }
        showMessage("Saved mold \"${preset.name}\"")
    }

    fun startPotLifeTimer() {
        val current = _uiState.value
        timerController.startTimer(
            batchName = current.input.projectTitle,
            durationMinutes = current.result.tempAdjustedPotLifeMinutes,
        )
        updateWidgetNow(current.input.projectTitle, current.result)
    }

    fun extendTimerFiveMinutes() = timerController.extendFiveMinutes()

    fun markTimerPoured() = timerController.markPoured()

    fun buildMixTicketText(): String = PourExporter.buildMixTicketText(_uiState.value.input, _uiState.value.result)

    suspend fun exportCsvFile(context: Context): File = withContext(Dispatchers.IO) {
        PourExporter.writeCsvFile(context, _uiState.value.input, _uiState.value.result)
    }

    suspend fun exportPdfQuoteFile(context: Context): File = withContext(Dispatchers.IO) {
        PourExporter.writeBrandedPdfQuote(context, _uiState.value.input, _uiState.value.result)
    }

    fun exportVaultBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val payload = PourExporter.exportVaultJson(_uiState.value.savedPours)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
            }
            showMessage(if (ok) "Exported Vault backup" else "Could not write backup file")
        }
    }

    fun importVaultBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
            }
            if (bytes == null) {
                showMessage("Could not read backup file")
                return@launch
            }
            val parsed = withContext(Dispatchers.IO) { PourExporter.parseVaultJson(bytes) }
            parsed.onSuccess { records ->
                withContext(Dispatchers.IO) {
                    db.pourDao().upsertAll(records.map(ResinPourEntity::fromDomain))
                }
                showMessage("Imported ${records.size} pours into Vault")
            }.onFailure { err ->
                showMessage("Import failed: ${err.localizedMessage ?: "Invalid file"}")
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDynamicColor(enabled) }
    }

    fun togglePreviewPro(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        billingManager.setPreviewPro(enabled)
        viewModelScope.launch { prefsRepo.setPreviewProEnabled(enabled) }
    }

    fun launchBillingPlan(activity: Activity, plan: ProPlanTier) {
        billingManager.launchPurchaseFlow(activity, plan)
    }

    fun restorePurchases() = billingManager.restorePurchases()

    fun onResumeReconcileBilling() = billingManager.reconcilePurchases()

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            cloudSync.signInWithGoogle(activity)
        }
    }

    fun signOut() {
        viewModelScope.launch { cloudSync.signOut() }
    }

    fun syncNow() {
        viewModelScope.launch { cloudSync.syncNow() }
    }

    private fun updateWidgetNow(title: String, result: PourCalculationResult) {
        viewModelScope.launch(Dispatchers.IO) {
            val summary = String.format(
                Locale.US,
                "A: %.0fg · B: %.0fg (%dL)",
                result.partAGrams,
                result.partBGrams,
                result.layers.size,
            )
            prefsRepo.updateWidgetSummary(title, summary)
            runCatching { ResinScaleWidget().updateAll(app) }
        }
    }

    private fun recalculate(input: PourCalculationInput, fields: PourInputFields) {
        val result = ResinCalculatorEngine.calculate(input)
        savedStateHandle[KEY_INPUT_JSON] = stateJson.encodeToString(input)
        savedStateHandle[KEY_FIELDS_JSON] = stateJson.encodeToString(fields)
        _uiState.update {
            it.copy(
                input = input,
                fields = fields,
                result = result,
            )
        }
    }

    private fun restoreInitialState(): ResinWorkbenchUiState {
        val station = savedStateHandle.get<String>(KEY_STATION)?.let {
            runCatching { WorkbenchStation.valueOf(it) }.getOrNull()
        } ?: WorkbenchStation.POUR_LAB
        val restoredInput = savedStateHandle.get<String>(KEY_INPUT_JSON)?.let {
            runCatching { stateJson.decodeFromString<PourCalculationInput>(it) }.getOrNull()
        } ?: PourCalculationInput(resinSystem = ResinCatalog.builtInSystems[1])
        val restoredFields = savedStateHandle.get<String>(KEY_FIELDS_JSON)?.let {
            runCatching { stateJson.decodeFromString<PourInputFields>(it) }.getOrNull()
        } ?: PourInputFields()
        val paywall = savedStateHandle.get<Boolean>(KEY_PAYWALL) ?: false
        return ResinWorkbenchUiState(
            activeStation = station,
            input = restoredInput,
            fields = restoredFields,
            result = ResinCalculatorEngine.calculate(restoredInput),
            showPaywallSheet = paywall,
        )
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(app.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 1280) {
                    decoder.setTargetSampleSize((maxSide / 1280).coerceAtLeast(2))
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val raw = MediaStore.Images.Media.getBitmap(app.contentResolver, uri)
            val maxSide = maxOf(raw.width, raw.height)
            if (maxSide > 1280) {
                val scale = 1280f / maxSide
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                raw
            }
        }
    }.getOrNull()

    companion object {
        private const val KEY_STATION = "wb_station"
        private const val KEY_INPUT_JSON = "wb_input_json"
        private const val KEY_FIELDS_JSON = "wb_fields_json"
        private const val KEY_PAYWALL = "wb_paywall"
    }

    private fun toMm(value: Double, unitSystem: UnitSystem): Double {
        return if (unitSystem == UnitSystem.IMPERIAL) {
            ResinCalculatorEngine.inchesToMm(value)
        } else {
            value
        }
    }

    private fun formatFieldsForUnit(input: PourCalculationInput, base: PourInputFields): PourInputFields {
        val isImp = input.unitSystem == UnitSystem.IMPERIAL
        return base.copy(
            projectTitle = input.projectTitle,
            lengthText = String.format(
                Locale.US,
                "%.1f",
                if (isImp) ResinCalculatorEngine.mmToInches(input.lengthMm) else input.lengthMm,
            ),
            widthStartText = String.format(
                Locale.US,
                "%.1f",
                if (isImp) ResinCalculatorEngine.mmToInches(input.widthStartMm) else input.widthStartMm,
            ),
            widthEndText = String.format(
                Locale.US,
                "%.1f",
                if (isImp) ResinCalculatorEngine.mmToInches(input.widthEndMm) else input.widthEndMm,
            ),
            depthText = String.format(
                Locale.US,
                if (isImp) "%.2f" else "%.1f",
                if (isImp) ResinCalculatorEngine.mmToInches(input.depthMm) else input.depthMm,
            ),
            diameterText = String.format(
                Locale.US,
                "%.1f",
                if (isImp) ResinCalculatorEngine.mmToInches(input.diameterMm) else input.diameterMm,
            ),
            polygonAreaText = String.format(
                Locale.US,
                "%.1f",
                if (isImp) input.polygonAreaCm2 / 6.4516 else input.polygonAreaCm2,
            ),
            woodDisplacementText = input.woodDisplacementPct.toInt().toString(),
            wasteMarginText = input.wasteMarginPct.toInt().toString(),
            shopTempText = String.format(
                Locale.US,
                "%.0f",
                if (isImp) ResinCalculatorEngine.celsiusToFahrenheit(input.shopTempCelsius) else input.shopTempCelsius,
            ),
        )
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.release()
    }

    private data class VaultBundle(
        val pours: List<SavedPourRecord>,
        val systems: List<ResinSystem>,
        val molds: List<SavedMoldPreset>,
        val pigments: List<PigmentCostItem>,
        val prefs: StudioPreferences,
    )
}
