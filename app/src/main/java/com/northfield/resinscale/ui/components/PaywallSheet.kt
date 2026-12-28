package com.northfield.resinscale.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.northfield.resinscale.BuildConfig
import com.northfield.resinscale.R
import com.northfield.resinscale.domain.model.EntitlementState
import com.northfield.resinscale.domain.model.ProPlanTier

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PaywallBottomSheet(
    entitlement: EntitlementState,
    reason: String?,
    onDismiss: () -> Unit,
    onSelectPlan: (ProPlanTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onEnablePreviewPro: () -> Unit,
) {
    var selectedPlan by rememberSaveable { mutableStateOf(ProPlanTier.YEARLY) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .semantics { testTagsAsResourceId = true }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.studio_pro_card_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = reason ?: stringResource(R.string.studio_pro_card_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            PlanOptionCard(
                title = stringResource(R.string.plan_yearly_title),
                price = entitlement.availablePrices[ProPlanTier.YEARLY.productId]
                    ?: stringResource(R.string.plan_yearly_price),
                badge = stringResource(R.string.plan_yearly_badge),
                selected = selectedPlan == ProPlanTier.YEARLY,
                onClick = { selectedPlan = ProPlanTier.YEARLY },
                modifier = Modifier.testTag("plan_yearly_card"),
            )
            PlanOptionCard(
                title = stringResource(R.string.plan_monthly_title),
                price = entitlement.availablePrices[ProPlanTier.MONTHLY.productId]
                    ?: stringResource(R.string.plan_monthly_price),
                badge = null,
                selected = selectedPlan == ProPlanTier.MONTHLY,
                onClick = { selectedPlan = ProPlanTier.MONTHLY },
                modifier = Modifier.testTag("plan_monthly_card"),
            )
            PlanOptionCard(
                title = stringResource(R.string.plan_lifetime_title),
                price = entitlement.availablePrices[ProPlanTier.LIFETIME.productId]
                    ?: stringResource(R.string.plan_lifetime_price),
                badge = null,
                selected = selectedPlan == ProPlanTier.LIFETIME,
                onClick = { selectedPlan = ProPlanTier.LIFETIME },
                modifier = Modifier.testTag("plan_lifetime_card"),
            )

            Text(
                text = stringResource(R.string.billing_subscription_disclosure),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = { onSelectPlan(selectedPlan) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paywall_subscribe_button"),
            ) {
                Text(stringResource(R.string.billing_subscribe_cta))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.testTag("paywall_restore_button"),
                ) {
                    Text(stringResource(R.string.billing_restore))
                }
                if (BuildConfig.DEBUG) {
                    OutlinedButton(
                        onClick = {
                            onEnablePreviewPro()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("paywall_preview_pro_button"),
                    ) {
                        Text(stringResource(R.string.billing_preview_switch))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            Text(text = price, style = MaterialTheme.typography.titleMedium)
        }
    }
}
