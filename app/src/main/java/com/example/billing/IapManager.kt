package com.egyphs.agalaqoddam.billing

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class IapUiState(
    val productId: String = IapManager.SKU_OPEN_ROAD_VIP,
    val isBillingReady: Boolean = false,
    val isProductAvailable: Boolean = false,
    val isPurchaseInProgress: Boolean = false,
    val isOwned: Boolean = false,
    val formattedPrice: String? = null,
    val statusMessageAr: String? = null
)

class IapManager(
    context: Context,
    private val onEntitlementUpdated: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext

    private val _uiState = MutableStateFlow(IapUiState())
    val uiState: StateFlow<IapUiState> = _uiState.asStateFlow()

    private var cachedProductDetails: ProductDetails? = null
    private var lastProductQueryCode: Int? = null
    private var billingClient: BillingClient? = null
    private var isConnecting: Boolean = false

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                _uiState.update { it.copy(isPurchaseInProgress = false) }
                if (!purchases.isNullOrEmpty()) {
                    handlePurchases(purchases, userInitiatedRestore = false)
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update {
                    it.copy(
                        isPurchaseInProgress = false,
                        statusMessageAr = "تم إلغاء عملية الشراء."
                    )
                }
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _uiState.update {
                    it.copy(
                        isPurchaseInProgress = false,
                        statusMessageAr = "تم تفعيل وضع السكة المفتوحة لهذا الحساب."
                    )
                }
                restorePurchases(userInitiated = false)
            }

            else -> {
                _uiState.update {
                    it.copy(
                        isPurchaseInProgress = false,
                        statusMessageAr = "تعذّر إتمام الشراء عبر متجر Play حالياً."
                    )
                }
            }
        }
    }

    fun initialize(initialOwnedFromSave: Boolean) {
        _uiState.update { it.copy(isOwned = initialOwnedFromSave) }
        ensureConnected()
    }

    fun syncSavedEntitlement(owned: Boolean) {
        _uiState.update { it.copy(isOwned = owned) }
    }

    private fun getOrCreateClient(): BillingClient? {
        billingClient?.let { return it }
        return try {
            BillingClient.newBuilder(appContext)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .build()
                )
                .enableAutoServiceReconnection()
                .build()
                .also { billingClient = it }
        } catch (_: Throwable) {
            null
        }
    }

    private fun ensureConnected(onReady: (() -> Unit)? = null) {
        val client = getOrCreateClient()
        if (client == null) {
            _uiState.update {
                it.copy(
                    isBillingReady = false,
                    statusMessageAr = null
                )
            }
            return
        }
        if (client.isReady) {
            _uiState.update { it.copy(isBillingReady = true) }
            onReady?.invoke()
            return
        }
        if (isConnecting) return
        isConnecting = true

        try {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    isConnecting = false
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _uiState.update { it.copy(isBillingReady = true) }
                        queryProductDetails()
                        restorePurchases(userInitiated = false)
                        onReady?.invoke()
                    } else {
                        _uiState.update {
                            it.copy(
                                isBillingReady = false,
                                isProductAvailable = false
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isConnecting = false
                    _uiState.update { it.copy(isBillingReady = false) }
                }
            })
        } catch (_: Throwable) {
            isConnecting = false
            _uiState.update { it.copy(isBillingReady = false) }
        }
    }

    fun queryProductDetails() {
        val client = billingClient ?: return
        if (!client.isReady) return

        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(SKU_OPEN_ROAD_VIP)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()

        client.queryProductDetailsAsync(params) { billingResult, result ->
            lastProductQueryCode = billingResult.responseCode
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val details = result.productDetailsList.firstOrNull { it.productId == SKU_OPEN_ROAD_VIP }
                cachedProductDetails = details
                val offer = details?.oneTimePurchaseOfferDetailsList?.firstOrNull()
                val price = offer?.formattedPrice
                _uiState.update {
                    it.copy(
                        isProductAvailable = details != null,
                        formattedPrice = price ?: it.formattedPrice
                    )
                }
            }
        }
    }

    fun launchPurchase(activity: Activity) {
        val current = _uiState.value
        if (current.isOwned) {
            _uiState.update { it.copy(statusMessageAr = "وضع السكة المفتوحة مفعّل بالفعل!") }
            return
        }
        val client = getOrCreateClient()
        if (client == null || !client.isReady) {
            _uiState.update {
                it.copy(
                    statusMessageAr = "متجر Google Play غير متاح حالياً على هذا الجهاز."
                )
            }
            ensureConnected()
            return
        }
        val details = cachedProductDetails
        if (details == null) {
            queryProductDetails()
            val codeSuffix = lastProductQueryCode?.let { " (كود $it)" } ?: ""
            _uiState.update {
                it.copy(
                    statusMessageAr = "المنتج غير متاح في متجر Play$codeSuffix — اتأكد إن حساب الجهاز هو نفس حساب التطبيق وإن المنتج مفعّل في Play Console."
                )
            }
            return
        }

        val offerToken = details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (!offerToken.isNullOrBlank()) {
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        _uiState.update { it.copy(isPurchaseInProgress = true, statusMessageAr = null) }
        val result = client.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _uiState.update {
                it.copy(
                    isPurchaseInProgress = false,
                    statusMessageAr = "تعذّر فتح نافذة الشراء في متجر Play."
                )
            }
        }
    }

    fun restorePurchases(userInitiated: Boolean = true) {
        val client = getOrCreateClient()
        if (client == null || !client.isReady) {
            if (userInitiated) {
                _uiState.update {
                    it.copy(statusMessageAr = "تعذّر الاتصال بمتجر Play لاستعادة المشتريات.")
                }
            }
            ensureConnected()
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, userInitiatedRestore = userInitiated)
            } else if (userInitiated) {
                _uiState.update {
                    it.copy(statusMessageAr = "تعذّر فحص المشتريات السابقة حالياً.")
                }
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>, userInitiatedRestore: Boolean) {
        val vipPurchase = purchases.firstOrNull { SKU_OPEN_ROAD_VIP in it.products }
        if (vipPurchase == null) {
            if (userInitiatedRestore) {
                onEntitlementUpdated(false)
                _uiState.update {
                    it.copy(
                        isOwned = false,
                        statusMessageAr = "لم يتم العثور على مشتريات سابقة لهذا الحساب."
                    )
                }
            }
            return
        }

        when (vipPurchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                acknowledgeIfNeeded(vipPurchase)
                onEntitlementUpdated(true)
                _uiState.update {
                    it.copy(
                        isOwned = true,
                        isPurchaseInProgress = false,
                        statusMessageAr = if (userInitiatedRestore) {
                            "تمت استعادة وضع السكة المفتوحة بنجاح!"
                        } else {
                            "تم تفعيل وضع السكة المفتوحة بنجاح!"
                        }
                    )
                }
            }

            Purchase.PurchaseState.PENDING -> {
                _uiState.update {
                    it.copy(
                        isPurchaseInProgress = false,
                        statusMessageAr = "عملية الشراء قيد التأكيد — سيتم التفعيل فور اكتمال الدفع."
                    )
                }
            }

            else -> Unit
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val client = billingClient ?: return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        client.acknowledgePurchase(params) { }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessageAr = null) }
    }

    fun release() {
        try {
            billingClient?.endConnection()
        } catch (_: Throwable) {
        }
        billingClient = null
        isConnecting = false
    }

    companion object {
        const val SKU_OPEN_ROAD_VIP = "agala_open_road_remove_ads"
    }
}
