package com.northfield.resinscale.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.resinscale.domain.model.EntitlementState
import com.northfield.resinscale.domain.model.ProPlanTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PlayBillingManager(context: Context) : PurchasesUpdatedListener {
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(EntitlementState())
    val state: StateFlow<EntitlementState> = _state.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private var isConnected = false

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .build()

    fun startConnection() {
        if (isConnected) {
            reconcilePurchases()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            isConnected = true
                            queryCatalog()
                            reconcilePurchases()
                        } else {
                            isConnected = false
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        isConnected = false
                    }
                },
            )
        }
    }

    fun setPreviewPro(enabled: Boolean) {
        _state.update { it.copy(previewProActive = enabled) }
    }

    fun reconcilePurchases() {
        if (!isConnected) return
        queryOwnedType(BillingClient.ProductType.SUBS)
        queryOwnedType(BillingClient.ProductType.INAPP)
    }

    fun restorePurchases() {
        if (!isConnected) {
            startConnection()
            _state.update { it.copy(statusMessage = "Connecting to Google Play Billing…") }
            return
        }
        reconcilePurchases()
        _state.update { it.copy(statusMessage = "Purchases reconciled with Google Play") }
    }

    fun launchPurchaseFlow(activity: Activity, plan: ProPlanTier) {
        val details = productDetailsMap[plan.productId]
        if (!isConnected || details == null) {
            _state.update {
                it.copy(
                    statusMessage = "Play Store catalog unavailable offline. Use Preview Pro Mode for testing.",
                )
            }
            return
        }
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (plan != ProPlanTier.LIFETIME) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach(::handlePurchase)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase canceled") }
            }
            else -> {
                _state.update {
                    it.copy(statusMessage = "Play Billing status: ${billingResult.debugMessage}")
                }
            }
        }
    }

    private fun queryCatalog() {
        val subsList = listOf(ProPlanTier.MONTHLY.productId, ProPlanTier.YEARLY.productId).map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val inappList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(ProPlanTier.LIFETIME.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
        )

        billingClient.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(subsList).build(),
        ) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val prices = mutableMapOf<String, String>()
                detailsResult.productDetailsList.forEach { details ->
                    productDetailsMap[details.productId] = details
                    val formatted = details.subscriptionOfferDetails
                        ?.firstOrNull()
                        ?.pricingPhases
                        ?.pricingPhaseList
                        ?.firstOrNull()
                        ?.formattedPrice
                    if (formatted != null) {
                        prices[details.productId] = formatted
                    }
                }
                _state.update { current ->
                    current.copy(availablePrices = current.availablePrices + prices)
                }
            }
        }

        billingClient.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(inappList).build(),
        ) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val prices = mutableMapOf<String, String>()
                detailsResult.productDetailsList.forEach { details ->
                    productDetailsMap[details.productId] = details
                    val formatted = details.oneTimePurchaseOfferDetails?.formattedPrice
                    if (formatted != null) {
                        prices[details.productId] = formatted
                    }
                }
                _state.update { current ->
                    current.copy(availablePrices = current.availablePrices + prices)
                }
            }
        }
    }

    private fun queryOwnedType(productType: String) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(productType)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val hasActive = purchases.any { purchase ->
                    val isKnown = purchase.products.any { prod ->
                        ProPlanTier.entries.any { it.productId == prod }
                    }
                    if (isKnown) {
                        handlePurchase(purchase)
                    }
                    isKnown && purchase.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                val hasPending = purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }
                _state.update { current ->
                    current.copy(
                        playProActive = current.playProActive || hasActive,
                        isPendingPurchase = hasPending,
                    )
                }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        val knownProduct = purchase.products.firstOrNull { id ->
            ProPlanTier.entries.any { it.productId == id }
        } ?: return

        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                if (!purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ackParams) { ackResult ->
                        if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            _state.update {
                                it.copy(
                                    playProActive = true,
                                    isPendingPurchase = false,
                                    activeProductId = knownProduct,
                                    statusMessage = "ResinScale Pro unlocked",
                                )
                            }
                        }
                    }
                } else {
                    _state.update {
                        it.copy(
                            playProActive = true,
                            isPendingPurchase = false,
                            activeProductId = knownProduct,
                        )
                    }
                }
            }
            Purchase.PurchaseState.PENDING -> {
                _state.update {
                    it.copy(
                        isPendingPurchase = true,
                        statusMessage = "Purchase pending Play confirmation…",
                    )
                }
            }
            else -> Unit
        }
    }

    fun release() {
        runCatching { billingClient.endConnection() }
        isConnected = false
    }
}
