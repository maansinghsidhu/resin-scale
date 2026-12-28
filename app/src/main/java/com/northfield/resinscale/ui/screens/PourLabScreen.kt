package com.northfield.resinscale.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.resinscale.R
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.ResinSystem
import com.northfield.resinscale.domain.model.UnitSystem
import com.northfield.resinscale.ui.PourNumericField
import com.northfield.resinscale.ui.ResinWorkbenchUiState
import com.northfield.resinscale.ui.components.PourDepthCrossSectionCanvas
import com.northfield.resinscale.ui.theme.MonoNumericLarge
import com.northfield.resinscale.ui.theme.MonoNumericMedium
import com.northfield.resinscale.ui.theme.MonoNumericSmall
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PourLabScreen(
    state: ResinWorkbenchUiState,
    onSelectSystem: (ResinSystem) -> Unit,
    onSelectGeometry: (MoldGeometry) -> Unit,
    onToggleUnit: () -> Unit,
    onTitleChange: (String) -> Unit,
    onNumericFieldChange: (PourNumericField, String) -> Unit,
    onScrubDepthMm: (Double) -> Unit,
    onAutoSplitLayers: () -> Unit,
    onSavePour: () -> Unit,
    onOpenCatalyst: () -> Unit,
    onAnalyzeSlabPhoto: () -> Unit,
    onAnalyzeSlabPhotoUri: (Uri) -> Unit,
    onApplySlabEstimate: () -> Unit,
    onRequirePro: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unitSystem = state.input.unitSystem
    val linearUnit = if (unitSystem == UnitSystem.IMPERIAL) {
        stringResource(R.string.unit_in)
    } else {
        stringResource(R.string.unit_mm)
    }
    val areaUnit = if (unitSystem == UnitSystem.IMPERIAL) {
        stringResource(R.string.unit_sq_in)
    } else {
        stringResource(R.string.unit_sq_cm)
    }
    val tempUnit = if (unitSystem == UnitSystem.IMPERIAL) {
        stringResource(R.string.unit_deg_f)
    } else {
        stringResource(R.string.unit_deg_c)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onAnalyzeSlabPhotoUri(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Studio Workbench Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onToggleUnit,
                modifier = Modifier.testTag("unit_toggle_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (unitSystem == UnitSystem.IMPERIAL) {
                        stringResource(R.string.unit_toggle_short_imperial)
                    } else {
                        stringResource(R.string.unit_toggle_short_metric)
                    },
                )
            }
        }

        // Resin System Quick Selector Strip
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.resin_system_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.resinSystems.forEach { sys ->
                    FilterChip(
                        selected = sys.id == state.input.resinSystem.id,
                        onClick = { onSelectSystem(sys) },
                        label = { Text(text = sys.name) },
                        modifier = Modifier.testTag("resin_chip_${sys.id}"),
                    )
                }
            }
        }

        // Signature Interactive Cross-Section Canvas
        PourDepthCrossSectionCanvas(
            geometry = state.input.geometry,
            unitSystem = unitSystem,
            totalDepthMm = state.input.depthMm,
            result = state.result,
            onDepthScrubbedMm = onScrubDepthMm,
            onAutoSplitLayers = onAutoSplitLayers,
        )

        // Live Stoichiometric Readout Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.output_total_volume),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.1f fl oz · %.0f mL",
                                state.result.totalFluidOunces,
                                state.result.grossVolumeCm3,
                            ),
                            style = MonoNumericLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("total_volume_readout"),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.output_mix_ratio,
                                state.input.resinSystem.ratioType.displayRatio,
                            ),
                            style = MonoNumericSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetricBox(
                        label = stringResource(R.string.output_part_a),
                        value = String.format(Locale.US, "%.0f g", state.result.partAGrams),
                        subValue = String.format(Locale.US, "%.1f fl oz", state.result.partAFluidOunces),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("part_a_readout"),
                    )
                    MetricBox(
                        label = stringResource(R.string.output_part_b),
                        value = String.format(Locale.US, "%.0f g", state.result.partBGrams),
                        subValue = String.format(Locale.US, "%.1f fl oz", state.result.partBFluidOunces),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("part_b_readout"),
                    )
                    MetricBox(
                        label = stringResource(R.string.output_est_cogs),
                        value = String.format(Locale.US, "$%.2f", state.result.totalBatchCostUsd),
                        subValue = stringResource(R.string.output_per_layer, state.result.layers.size),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("batch_cost_readout"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onSavePour,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_pour_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.save_to_vault),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onOpenCatalyst,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_catalyst_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.open_catalyst_lab),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Geometry & Mold Dimensions Studio
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = state.fields.projectTitle,
                    onValueChange = onTitleChange,
                    label = { Text(stringResource(R.string.batch_title_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_title_input"),
                )

                Text(
                    text = stringResource(R.string.geometry_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val geomEntries = listOf(
                        MoldGeometry.RIVER_CHANNEL to R.string.geom_river_channel,
                        MoldGeometry.RECTANGULAR_SLAB to R.string.geom_rectangular_slab,
                        MoldGeometry.CYLINDER to R.string.geom_cylinder,
                        MoldGeometry.SPHERE to R.string.geom_sphere,
                        MoldGeometry.CUSTOM_POLYGON to R.string.geom_custom_polygon,
                    )
                    geomEntries.forEach { (geom, labelRes) ->
                        FilterChip(
                            selected = state.input.geometry == geom,
                            onClick = { onSelectGeometry(geom) },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier.testTag("geom_${geom.name.lowercase()}"),
                        )
                    }
                }

                when (state.input.geometry) {
                    MoldGeometry.RIVER_CHANNEL -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField(
                                value = state.fields.lengthText,
                                onValueChange = { onNumericFieldChange(PourNumericField.LENGTH, it) },
                                label = "${stringResource(R.string.dim_length)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_length"),
                            )
                            NumericField(
                                value = state.fields.depthText,
                                onValueChange = { onNumericFieldChange(PourNumericField.DEPTH, it) },
                                label = "${stringResource(R.string.dim_depth)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_depth"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField(
                                value = state.fields.widthStartText,
                                onValueChange = { onNumericFieldChange(PourNumericField.WIDTH_START, it) },
                                label = "${stringResource(R.string.dim_width_start)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_width_start"),
                            )
                            NumericField(
                                value = state.fields.widthEndText,
                                onValueChange = { onNumericFieldChange(PourNumericField.WIDTH_END, it) },
                                label = "${stringResource(R.string.dim_width_end)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_width_end"),
                            )
                        }
                    }
                    MoldGeometry.RECTANGULAR_SLAB -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField(
                                value = state.fields.lengthText,
                                onValueChange = { onNumericFieldChange(PourNumericField.LENGTH, it) },
                                label = "${stringResource(R.string.dim_length)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_length"),
                            )
                            NumericField(
                                value = state.fields.widthStartText,
                                onValueChange = { onNumericFieldChange(PourNumericField.WIDTH_START, it) },
                                label = "${stringResource(R.string.dim_width)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_width_start"),
                            )
                        }
                        NumericField(
                            value = state.fields.depthText,
                            onValueChange = { onNumericFieldChange(PourNumericField.DEPTH, it) },
                            label = "${stringResource(R.string.dim_depth)} ($linearUnit)",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_depth"),
                        )
                    }
                    MoldGeometry.CYLINDER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField(
                                value = state.fields.diameterText,
                                onValueChange = { onNumericFieldChange(PourNumericField.DIAMETER, it) },
                                label = "${stringResource(R.string.dim_diameter)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_diameter"),
                            )
                            NumericField(
                                value = state.fields.depthText,
                                onValueChange = { onNumericFieldChange(PourNumericField.DEPTH, it) },
                                label = "${stringResource(R.string.dim_depth)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_depth"),
                            )
                        }
                    }
                    MoldGeometry.SPHERE -> {
                        NumericField(
                            value = state.fields.diameterText,
                            onValueChange = { onNumericFieldChange(PourNumericField.DIAMETER, it) },
                            label = "${stringResource(R.string.dim_diameter)} ($linearUnit)",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_diameter"),
                        )
                    }
                    MoldGeometry.CUSTOM_POLYGON -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField(
                                value = state.fields.polygonAreaText,
                                onValueChange = { onNumericFieldChange(PourNumericField.POLYGON_AREA, it) },
                                label = "${stringResource(R.string.dim_polygon_area)} ($areaUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_polygon_area"),
                            )
                            NumericField(
                                value = state.fields.depthText,
                                onValueChange = { onNumericFieldChange(PourNumericField.DEPTH, it) },
                                label = "${stringResource(R.string.dim_depth)} ($linearUnit)",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_depth"),
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(
                        value = state.fields.woodDisplacementText,
                        onValueChange = { onNumericFieldChange(PourNumericField.WOOD_DISPLACEMENT, it) },
                        label = stringResource(R.string.dim_wood_displacement),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_wood_displacement"),
                    )
                    NumericField(
                        value = state.fields.wasteMarginText,
                        onValueChange = { onNumericFieldChange(PourNumericField.WASTE_MARGIN, it) },
                        label = stringResource(R.string.dim_waste_margin),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_waste_margin"),
                    )
                    NumericField(
                        value = state.fields.shopTempText,
                        onValueChange = { onNumericFieldChange(PourNumericField.SHOP_TEMP, it) },
                        label = "${stringResource(R.string.dim_shop_temp)} ($tempUnit)",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_shop_temp"),
                    )
                }
            }
        }

        // Gemini 2.5 Flash Live-Edge Slab Photo Void Estimator
        val proLockedMsg = stringResource(R.string.pro_locked_message)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ai_analyzer_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = if (state.slabEstimate?.isOfflinePreview == false) {
                                stringResource(R.string.ai_live_badge)
                            } else {
                                stringResource(R.string.ai_preview_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.ai_analyzer_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (state.entitlement.isPro) {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            } else {
                                onRequirePro(proLockedMsg)
                            }
                        },
                        enabled = !state.isAnalyzingSlab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_pick_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.ai_pick_photo),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = {
                            if (state.entitlement.isPro) {
                                onAnalyzeSlabPhoto()
                            } else {
                                onRequirePro(proLockedMsg)
                            }
                        },
                        enabled = !state.isAnalyzingSlab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_sample_analyze_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.ai_run_sample),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (state.isAnalyzingSlab) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.ai_analyzing),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                state.slabEstimate?.let { est ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val dimSummary = String.format(
                                Locale.US,
                                "%.1f×%.2f in",
                                est.estimatedLengthInches,
                                est.estimatedDepthInches,
                            )
                            Text(
                                text = stringResource(
                                    R.string.ai_result_summary,
                                    est.voidAreaPercent,
                                    est.recommendedLayers,
                                    dimSummary,
                                ),
                                style = MonoNumericSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("ai_estimate_summary"),
                            )
                            Text(
                                text = est.summaryNote,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = onApplySlabEstimate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_apply_estimate_button"),
                            ) {
                                Text(text = stringResource(R.string.ai_apply_to_workbench))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    subValue: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MonoNumericMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subValue,
                style = MonoNumericSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NumericField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        textStyle = MonoNumericSmall,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}
