package com.northfield.resinscale.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.resinscale.BuildConfig
import com.northfield.resinscale.R
import com.northfield.resinscale.domain.model.ThemeMode
import com.northfield.resinscale.ui.ResinWorkbenchUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    state: ResinWorkbenchUiState,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onTogglePreviewPro: (Boolean) -> Unit,
    onSignInGoogle: (Activity) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_studio),
            style = MaterialTheme.typography.headlineMedium,
        )

        // Pro Membership & Billing v8 Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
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
                        text = stringResource(R.string.studio_pro_card_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.entitlement.isPro) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.testTag("pro_active_badge"),
                        ) {
                            Text(
                                text = stringResource(R.string.studio_pro_active),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.studio_pro_card_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onOpenPaywall,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_paywall_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_upgrade_pro),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("restore_purchases_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.billing_restore),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (BuildConfig.DEBUG) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.billing_preview_switch),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = stringResource(R.string.billing_preview_caption),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Switch(
                            checked = state.entitlement.previewProActive,
                            onCheckedChange = onTogglePreviewPro,
                            modifier = Modifier.testTag("preview_pro_switch"),
                        )
                    }
                }
            }
        }

        // Optional Multi-Tenant Cloud Sync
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
                    text = stringResource(R.string.sync_section_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = if (state.syncState.isSignedIn) {
                        state.syncState.userEmail ?: stringResource(R.string.sync_status_offline)
                    } else {
                        stringResource(R.string.sync_signed_out_desc)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                state.syncState.lastSyncedLabel?.let { lbl ->
                    Text(
                        text = stringResource(R.string.sync_last_time, lbl),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                state.syncState.statusMessage?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (state.syncState.isSignedIn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !state.syncState.isSyncing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_now_button"),
                        ) {
                            Text(stringResource(R.string.sync_now))
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("google_signout_button"),
                        ) {
                            Text(stringResource(R.string.sync_sign_out))
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { activity?.let(onSignInGoogle) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_signin_button"),
                    ) {
                        Text(stringResource(R.string.sync_sign_in_google))
                    }
                }
            }
        }

        // Appearance & Shop Preferences
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.prefs_section_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.prefs_theme_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        ThemeMode.SYSTEM to R.string.prefs_theme_system,
                        ThemeMode.LIGHT to R.string.prefs_theme_light,
                        ThemeMode.DARK to R.string.prefs_theme_dark,
                    ).forEach { (mode, labelRes) ->
                        FilterChip(
                            selected = state.preferences.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.prefs_dynamic_color),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = state.preferences.dynamicColorEnabled,
                        onCheckedChange = onToggleDynamicColor,
                        modifier = Modifier.testTag("dynamic_color_switch"),
                    )
                }

                OutlinedButton(
                    onClick = {
                        val uri = Uri.parse(
                            "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#resin-scale",
                        )
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_policy_button"),
                ) {
                    Text(stringResource(R.string.prefs_privacy_policy))
                }

                Text(
                    text = stringResource(R.string.prefs_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
