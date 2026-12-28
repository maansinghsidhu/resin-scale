package com.northfield.resinscale

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.resinscale.ui.ResinWorkbenchUiState
import com.northfield.resinscale.ui.ResinWorkbenchViewModel
import com.northfield.resinscale.ui.WorkbenchStation
import com.northfield.resinscale.ui.components.PaywallBottomSheet
import com.northfield.resinscale.ui.screens.CatalystScreen
import com.northfield.resinscale.ui.screens.PourLabScreen
import com.northfield.resinscale.ui.screens.StudioScreen
import com.northfield.resinscale.ui.screens.VaultScreen
import com.northfield.resinscale.ui.theme.ResinScaleTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ResinWorkbenchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleShortcutIntent(intent)
        }
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ResinScaleTheme(
                themeMode = state.preferences.themeMode,
                dynamicColor = state.preferences.dynamicColorEnabled,
            ) {
                ResinScaleRoot(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumeReconcileBilling()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        when (intent?.action) {
            "com.northfield.resinscale.ACTION_CATALYST_TIMER" -> {
                viewModel.selectStation(WorkbenchStation.CATALYST)
            }
            "com.northfield.resinscale.ACTION_RIVER_POUR" -> {
                viewModel.selectStation(WorkbenchStation.POUR_LAB)
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ResinScaleRoot(
    state: ResinWorkbenchUiState,
    viewModel: ResinWorkbenchViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activity = context as? Activity

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                val stations = listOf(
                    Triple(WorkbenchStation.POUR_LAB, R.string.nav_pour_lab, Icons.Rounded.Layers),
                    Triple(WorkbenchStation.CATALYST, R.string.nav_catalyst, Icons.Rounded.Science),
                    Triple(WorkbenchStation.VAULT, R.string.nav_vault, Icons.Rounded.FolderSpecial),
                    Triple(WorkbenchStation.STUDIO, R.string.nav_studio, Icons.Rounded.Tune),
                )
                stations.forEach { (station, labelRes, icon) ->
                    NavigationBarItem(
                        selected = state.activeStation == station,
                        onClick = { viewModel.selectStation(station) },
                        icon = { Icon(imageVector = icon, contentDescription = null) },
                        label = {
                            Text(
                                text = stringResource(labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("nav_${station.name.lowercase()}"),
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (state.activeStation) {
            WorkbenchStation.POUR_LAB -> PourLabScreen(
                state = state,
                onSelectSystem = viewModel::selectResinSystem,
                onSelectGeometry = viewModel::selectGeometry,
                onToggleUnit = viewModel::toggleUnitSystem,
                onTitleChange = viewModel::updateProjectTitle,
                onNumericFieldChange = viewModel::updateNumericField,
                onScrubDepthMm = viewModel::scrubDepthMm,
                onAutoSplitLayers = viewModel::autoSplitLayers,
                onSavePour = viewModel::saveCurrentPourToVault,
                onOpenCatalyst = { viewModel.selectStation(WorkbenchStation.CATALYST) },
                onAnalyzeSlabPhoto = { viewModel.analyzeSlabPhoto(null) },
                onAnalyzeSlabPhotoUri = viewModel::analyzeSlabPhotoUri,
                onApplySlabEstimate = viewModel::applySlabEstimateToWorkbench,
                onRequirePro = viewModel::openPaywall,
                modifier = contentModifier,
            )
            WorkbenchStation.CATALYST -> CatalystScreen(
                state = state,
                onLayerCountChange = viewModel::setLayerCount,
                onUpdatePigmentCost = viewModel::updatePigmentAndCostFields,
                onStartTimer = viewModel::startPotLifeTimer,
                onExtendTimer = viewModel::extendTimerFiveMinutes,
                onMarkPoured = viewModel::markTimerPoured,
                buildMixTicketText = viewModel::buildMixTicketText,
                exportCsvFile = viewModel::exportCsvFile,
                exportPdfFile = viewModel::exportPdfQuoteFile,
                onExportMessage = viewModel::showMessage,
                onRequirePro = viewModel::openPaywall,
                modifier = contentModifier,
            )
            WorkbenchStation.VAULT -> VaultScreen(
                state = state,
                onLoadPour = viewModel::loadSavedPour,
                onDeletePour = viewModel::deleteSavedPour,
                onSelectSystem = viewModel::selectResinSystem,
                onLoadMold = viewModel::applyMoldPreset,
                onSaveCurrentMold = viewModel::saveCurrentAsMoldPreset,
                onExportJsonBackupUri = viewModel::exportVaultBackupToUri,
                onImportJsonBackupUri = viewModel::importVaultBackupFromUri,
                onGoToPourLab = { viewModel.selectStation(WorkbenchStation.POUR_LAB) },
                onRequirePro = viewModel::openPaywall,
                modifier = contentModifier,
            )
            WorkbenchStation.STUDIO -> StudioScreen(
                state = state,
                onOpenPaywall = { viewModel.openPaywall(null) },
                onRestorePurchases = viewModel::restorePurchases,
                onTogglePreviewPro = viewModel::togglePreviewPro,
                onSignInGoogle = viewModel::signInWithGoogle,
                onSyncNow = viewModel::syncNow,
                onSignOut = viewModel::signOut,
                onSelectThemeMode = viewModel::setThemeMode,
                onToggleDynamicColor = viewModel::setDynamicColor,
                modifier = contentModifier,
            )
        }
    }

    if (state.showPaywallSheet) {
        PaywallBottomSheet(
            entitlement = state.entitlement,
            reason = state.paywallReason,
            onDismiss = viewModel::dismissPaywall,
            onSelectPlan = { plan -> activity?.let { viewModel.launchBillingPlan(it, plan) } },
            onRestorePurchases = viewModel::restorePurchases,
            onEnablePreviewPro = { viewModel.togglePreviewPro(true) },
        )
    }
}
