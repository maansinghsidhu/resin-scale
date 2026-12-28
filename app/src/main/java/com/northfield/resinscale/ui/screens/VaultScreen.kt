package com.northfield.resinscale.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.resinscale.R
import com.northfield.resinscale.domain.model.ResinSystem
import com.northfield.resinscale.domain.model.SavedMoldPreset
import com.northfield.resinscale.domain.model.SavedPourRecord
import com.northfield.resinscale.ui.ResinWorkbenchUiState
import com.northfield.resinscale.ui.theme.MonoNumericSmall
import java.util.Locale

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VaultScreen(
    state: ResinWorkbenchUiState,
    onLoadPour: (SavedPourRecord) -> Unit,
    onDeletePour: (String) -> Unit,
    onSelectSystem: (ResinSystem) -> Unit,
    onLoadMold: (SavedMoldPreset) -> Unit,
    onSaveCurrentMold: (String) -> Unit,
    onExportJsonBackupUri: (Uri) -> Unit,
    onImportJsonBackupUri: (Uri) -> Unit,
    onGoToPourLab: () -> Unit,
    onRequirePro: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddMoldDialog by rememberSaveable { mutableStateOf(false) }
    var newMoldName by rememberSaveable { mutableStateOf("") }
    val pendingDelete = state.savedPours.firstOrNull { it.id == pendingDeleteId }

    val proLockedMsg = stringResource(R.string.pro_locked_message)

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            onExportJsonBackupUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportJsonBackupUri(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_vault),
            style = MaterialTheme.typography.headlineMedium,
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.vault_search_hint)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vault_search_input"),
        )

        if (state.savedPours.isNotEmpty()) {
            val avgWaste = state.savedPours.map { it.wasteMarginPct }.average()
            val totalLiters = state.savedPours.sumOf { it.totalVolumeCm3 } / 1000.0
            val estSavings = totalLiters * 4.50
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = stringResource(R.string.vault_waste_analytics_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = stringResource(
                            R.string.vault_waste_analytics_summary,
                            avgWaste,
                            totalLiters,
                            estSavings,
                        ),
                        style = MonoNumericSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(stringResource(R.string.vault_tab_pours)) },
                modifier = Modifier.testTag("vault_tab_pours"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(stringResource(R.string.vault_tab_systems)) },
                modifier = Modifier.testTag("vault_tab_systems"),
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(stringResource(R.string.vault_tab_molds)) },
                modifier = Modifier.testTag("vault_tab_molds"),
            )
        }

        val query = searchQuery.trim().lowercase(Locale.US)

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (selectedTab) {
                0 -> {
                    val filtered = state.savedPours.filter {
                        query.isEmpty() ||
                            it.title.lowercase(Locale.US).contains(query) ||
                            it.resinSystemName.lowercase(Locale.US).contains(query)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.vault_empty_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = stringResource(R.string.vault_empty_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = onGoToPourLab,
                                        modifier = Modifier.testTag("vault_empty_cta"),
                                    ) {
                                        Text(stringResource(R.string.vault_empty_cta))
                                    }
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { pour ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = pour.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${pour.resinSystemName} · ${pour.layerCount}L",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.0f g (A %.0f / B %.0f) · $%.2f",
                                                pour.totalGrams,
                                                pour.partAGrams,
                                                pour.partBGrams,
                                                pour.totalCostUsd,
                                            ),
                                            style = MonoNumericSmall,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = { onLoadPour(pour) },
                                            modifier = Modifier.testTag("vault_load_pour_${pour.id}"),
                                        ) {
                                            Text(stringResource(R.string.vault_load_pour))
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteId = pour.id },
                                            modifier = Modifier.testTag("vault_delete_pour_${pour.id}"),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = stringResource(R.string.vault_delete_pour),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { exportBackupLauncher.launch("resinscale_vault_backup.json") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_backup_export"),
                            ) {
                                Text(stringResource(R.string.vault_backup_export))
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_backup_import"),
                            ) {
                                Text(stringResource(R.string.vault_backup_import))
                            }
                        }
                    }
                }
                1 -> {
                    val filteredSystems = state.resinSystems.filter {
                        query.isEmpty() ||
                            it.name.lowercase(Locale.US).contains(query) ||
                            it.brand.lowercase(Locale.US).contains(query)
                    }
                    items(filteredSystems, key = { it.id }) { sys ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = sys.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${sys.brand} · ${sys.ratioType.displayRatio}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Max %.1f mm · Pot %d min · $%.2f/kg",
                                            sys.maxPourDepthMm,
                                            sys.basePotLifeMinutes,
                                            sys.costPerKgUsd,
                                        ),
                                        style = MonoNumericSmall,
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onSelectSystem(sys)
                                        onGoToPourLab()
                                    },
                                ) {
                                    Text(stringResource(R.string.vault_load_pour))
                                }
                            }
                        }
                    }
                }
                else -> {
                    val filteredMolds = state.moldPresets.filter {
                        query.isEmpty() || it.name.lowercase(Locale.US).contains(query)
                    }
                    item {
                        Button(
                            onClick = {
                                if (state.entitlement.isPro) {
                                    newMoldName = state.fields.projectTitle
                                    showAddMoldDialog = true
                                } else {
                                    onRequirePro(proLockedMsg)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_add_mold_button"),
                        ) {
                            Text(stringResource(R.string.vault_add_mold))
                        }
                    }
                    items(filteredMolds, key = { it.id }) { mold ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = mold.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = mold.geometry.name,
                                        style = MonoNumericSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = { onLoadMold(mold) }) {
                                    Text(stringResource(R.string.vault_load_pour))
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = {
                Text(
                    text = stringResource(R.string.vault_confirm_delete_title),
                    modifier = Modifier.semantics { testTagsAsResourceId = true },
                )
            },
            text = {
                Text(stringResource(R.string.vault_confirm_delete_body, record.title))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePour(record.id)
                        pendingDeleteId = null
                    },
                    modifier = Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag("confirm_delete_button"),
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteId = null },
                    modifier = Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag("cancel_delete_button"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showAddMoldDialog) {
        AlertDialog(
            onDismissRequest = { showAddMoldDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.vault_add_mold),
                    modifier = Modifier.semantics { testTagsAsResourceId = true },
                )
            },
            text = {
                OutlinedTextField(
                    value = newMoldName,
                    onValueChange = { newMoldName = it },
                    singleLine = true,
                    modifier = Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag("new_mold_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCurrentMold(newMoldName)
                        showAddMoldDialog = false
                    },
                    modifier = Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag("save_new_mold_confirm"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddMoldDialog = false },
                    modifier = Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag("cancel_new_mold_button"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
