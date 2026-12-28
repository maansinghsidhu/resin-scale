package com.northfield.resinscale.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.northfield.resinscale.R
import com.northfield.resinscale.ui.ResinWorkbenchUiState
import com.northfield.resinscale.ui.theme.MonoNumericLarge
import com.northfield.resinscale.ui.theme.MonoNumericMedium
import com.northfield.resinscale.ui.theme.MonoNumericSmall
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun CatalystScreen(
    state: ResinWorkbenchUiState,
    onLayerCountChange: (Int) -> Unit,
    onUpdatePigmentCost: (String?, String?, String?, String?) -> Unit,
    onStartTimer: () -> Unit,
    onExtendTimer: () -> Unit,
    onMarkPoured: () -> Unit,
    buildMixTicketText: () -> String,
    exportCsvFile: suspend (android.content.Context) -> File,
    exportPdfFile: suspend (android.content.Context) -> File,
    onExportMessage: (String) -> Unit,
    onRequirePro: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    val proLockedMsg = stringResource(R.string.pro_locked_message)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.catalyst_header),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        // Digital Scale Tare Sequence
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
                    Text(
                        text = stringResource(R.string.scale_tare_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onLayerCountChange(state.result.layers.size - 1) },
                            modifier = Modifier.testTag("layer_decrement_button"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = null)
                        }
                        Text(
                            text = stringResource(R.string.layer_count_label, state.result.layers.size),
                            style = MonoNumericSmall,
                            modifier = Modifier.testTag("catalyst_layer_count"),
                        )
                        IconButton(
                            onClick = { onLayerCountChange(state.result.layers.size + 1) },
                            modifier = Modifier.testTag("layer_increment_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                        }
                    }
                }

                val perLayerA = state.result.layers.firstOrNull()?.partAGrams ?: state.result.partAGrams
                val perLayerB = state.result.layers.firstOrNull()?.partBGrams ?: state.result.partBGrams

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.scale_step_zero),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(R.string.scale_step_part_a, perLayerA),
                            style = MonoNumericMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("scale_part_a_target"),
                        )
                        Text(
                            text = stringResource(R.string.scale_step_part_b, perLayerA + perLayerB),
                            style = MonoNumericMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("scale_total_target"),
                        )
                    }
                }
            }
        }

        // Pot-Life & Gel-Time Countdown Console
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.timer_section_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        R.string.timer_effective_pot_life,
                        state.result.tempAdjustedPotLifeMinutes,
                    ),
                    style = MonoNumericSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val timer = state.timerState
                if (timer.isRunning || timer.isCompleted) {
                    val mins = timer.remainingSeconds / 60
                    val secs = timer.remainingSeconds % 60
                    val progress = if (timer.totalSeconds > 0) {
                        timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()
                    } else {
                        0f
                    }
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        style = MonoNumericLarge,
                        color = if (timer.isGelWarning) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.testTag("pot_life_countdown_text"),
                    )
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                    )
                    if (timer.isCompleted) {
                        Text(
                            text = stringResource(R.string.timer_complete),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else if (timer.isGelWarning) {
                        Text(
                            text = stringResource(R.string.timer_gel_warning),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = onExtendTimer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("timer_extend_button"),
                        ) {
                            Text(text = stringResource(R.string.timer_extend_5m))
                        }
                        Button(
                            onClick = onMarkPoured,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("timer_poured_button"),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.timer_mark_poured))
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            onStartTimer()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_timer_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.timer_start))
                    }
                }
            }
        }

        // Pigment, Mica & COGS Costing
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.pigment_section_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.fields.micaDoseText,
                        onValueChange = { onUpdatePigmentCost(it, null, null, null) },
                        label = { Text(stringResource(R.string.pigment_mica_label)) },
                        textStyle = MonoNumericSmall,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_mica_dose"),
                    )
                    OutlinedTextField(
                        value = state.fields.alcoholDropsText,
                        onValueChange = { onUpdatePigmentCost(null, it, null, null) },
                        label = { Text(stringResource(R.string.pigment_alcohol_label)) },
                        textStyle = MonoNumericSmall,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_alcohol_drops"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.fields.resinCostPerKgText,
                        onValueChange = { onUpdatePigmentCost(null, null, it, null) },
                        label = { Text(stringResource(R.string.cost_resin_per_kg)) },
                        textStyle = MonoNumericSmall,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_resin_cost_kg"),
                    )
                    OutlinedTextField(
                        value = state.fields.pigmentFixedCostText,
                        onValueChange = { onUpdatePigmentCost(null, null, null, it) },
                        label = { Text(stringResource(R.string.cost_pigment_per_batch)) },
                        textStyle = MonoNumericSmall,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_pigment_fixed_cost"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${stringResource(R.string.cost_total_batch)}: ${
                            String.format(Locale.US, "$%.2f", state.result.totalBatchCostUsd)
                        }",
                        style = MonoNumericMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${stringResource(R.string.cost_per_layer)}: ${
                            String.format(Locale.US, "$%.2f", state.result.costPerLayerUsd)
                        }",
                        style = MonoNumericSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Exports: Mix Ticket, CSV, Pro PDF Quote
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.export_section_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedButton(
                    onClick = {
                        val ticket = buildMixTicketText()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, ticket)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, null))
                        }
                        onExportMessage(context.getString(R.string.export_success_msg, "Mix Ticket"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_mix_ticket_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.export_mix_ticket))
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val file = exportCsvFile(context)
                                shareFile(context, file, "text/csv")
                                onExportMessage(context.getString(R.string.export_success_msg, file.name))
                            }.onFailure { err ->
                                onExportMessage(
                                    context.getString(R.string.export_error_msg, err.localizedMessage ?: "CSV"),
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_csv_button"),
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.export_csv))
                }

                Button(
                    onClick = {
                        if (!state.entitlement.isPro) {
                            onRequirePro(proLockedMsg)
                            return@Button
                        }
                        scope.launch {
                            runCatching {
                                val file = exportPdfFile(context)
                                shareFile(context, file, "application/pdf")
                                onExportMessage(context.getString(R.string.export_success_msg, file.name))
                            }.onFailure { err ->
                                onExportMessage(
                                    context.getString(R.string.export_error_msg, err.localizedMessage ?: "PDF"),
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_pdf_button"),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.export_pdf_pro))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private fun shareFile(context: android.content.Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, null))
    }
}
