package com.example.data.billing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.model.MatchmakerEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class KhatabaBillingUiState(
    val isPaid: Boolean = false,
    val orderId: String = "",
    val showConfirmationDialog: Boolean = false,
    val isLoading: Boolean = false,
    val formattedPrice: String = "10$",
    val statusMessage: String? = null
)

data class KhatabaFeeBillingUiState(
    val isLoading: Boolean = false,
    val loadingMatchmakerId: Long? = null,
    val showConfirmationDialog: Boolean = false,
    val confirmedMatchmakerName: String = "",
    val confirmedMatchmakerWhatsapp: String = "",
    val confirmedOrderId: String = "",
    val formattedPrice: String = "",
    val statusMessage: String? = null
)

class PlayBillingManager(context: Context) {

    companion object {
        const val KHATABA_SUB_PRODUCT_ID = "khataba_sub"
        const val KHATABA_FEE_PRODUCT_ID = "khataba_fee"
        private const val PREFS_NAME = "khataba_play_billing_prefs"
        private const val KEY_IS_PAID = "is_khataba_sub_paid"
        private const val KEY_ORDER_ID = "khataba_sub_order_id"
        private const val KEY_PURCHASE_TOKEN = "khataba_sub_purchase_token"
        private const val KEY_PENDING_FEE_MM_ID = "pending_fee_matchmaker_id"
        private const val KEY_PENDING_FEE_MM_NAME = "pending_fee_matchmaker_name"
        private const val KEY_PENDING_FEE_MM_WHATSAPP = "pending_fee_matchmaker_whatsapp"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var cachedProductDetails: ProductDetails? = null
    private var cachedFeeProductDetails: ProductDetails? = null
    private var activeFlowProductId: String = KHATABA_SUB_PRODUCT_ID

    private var pendingFeeMatchmakerId: Long = prefs.getLong(KEY_PENDING_FEE_MM_ID, -1L)
    private var pendingFeeMatchmakerName: String = prefs.getString(KEY_PENDING_FEE_MM_NAME, "") ?: ""
    private var pendingFeeMatchmakerWhatsapp: String = prefs.getString(KEY_PENDING_FEE_MM_WHATSAPP, "") ?: ""

    private val _uiState = MutableStateFlow(
        KhatabaBillingUiState(
            isPaid = prefs.getBoolean(KEY_IS_PAID, false),
            orderId = prefs.getString(KEY_ORDER_ID, "") ?: ""
        )
    )
    val uiState: StateFlow<KhatabaBillingUiState> = _uiState.asStateFlow()

    private val _feeUiState = MutableStateFlow(KhatabaFeeBillingUiState())
    val feeUiState: StateFlow<KhatabaFeeBillingUiState> = _feeUiState.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    for (purchase in purchases) {
                        val isFeePurchase = purchase.products.contains(KHATABA_FEE_PRODUCT_ID) ||
                            (purchase.products.isEmpty() && activeFlowProductId == KHATABA_FEE_PRODUCT_ID)
                        val isSubPurchase = purchase.products.contains(KHATABA_SUB_PRODUCT_ID) ||
                            (purchase.products.isEmpty() && activeFlowProductId == KHATABA_SUB_PRODUCT_ID)

                        if (isFeePurchase) {
                            handleFeePurchase(purchase)
                        } else if (isSubPurchase) {
                            handlePurchase(purchase, openDialogOnConfirm = true)
                        }
                    }
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    _feeUiState.value = _feeUiState.value.copy(isLoading = false, loadingMatchmakerId = null)
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases(openDialogIfFound = true)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                if (activeFlowProductId == KHATABA_FEE_PRODUCT_ID) {
                    _feeUiState.value = _feeUiState.value.copy(
                        isLoading = false,
                        loadingMatchmakerId = null,
                        statusMessage = "تم إلغاء عملية دفع أتعاب الخطابة من قِبل المستخدم."
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        statusMessage = "تم إلغاء عملية الدفع من قِبل المستخدم."
                    )
                }
            }
            else -> {
                val errorMsg = "تعذر إتمام عملية الدفع (${billingResult.debugMessage.ifBlank { "رمز: ${billingResult.responseCode}" }})"
                if (activeFlowProductId == KHATABA_FEE_PRODUCT_ID) {
                    _feeUiState.value = _feeUiState.value.copy(
                        isLoading = false,
                        loadingMatchmakerId = null,
                        statusMessage = errorMsg
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        statusMessage = errorMsg
                    )
                }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    init {
        connectBillingService()
    }

    fun connectBillingService(onConnected: (() -> Unit)? = null) {
        if (billingClient.isReady) {
            queryProductDetails(onReady = onConnected)
            queryExistingPurchases(openDialogIfFound = false)
            return
        }

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProductDetails(onReady = onConnected)
                    queryExistingPurchases(openDialogIfFound = false)
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    _feeUiState.value = _feeUiState.value.copy(isLoading = false, loadingMatchmakerId = null)
                    onConnected?.invoke()
                }
            }

            override fun onBillingServiceDisconnected() {
                // Retry on next user action
            }
        })
    }

    private fun queryProductDetails(onReady: (() -> Unit)? = null) {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(KHATABA_SUB_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(KHATABA_FEE_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val list = productDetailsResult.productDetailsList
                val subDetails = list.firstOrNull { it.productId == KHATABA_SUB_PRODUCT_ID }
                if (subDetails != null) {
                    cachedProductDetails = subDetails
                    val price = subDetails.oneTimePurchaseOfferDetails?.formattedPrice ?: "10$"
                    _uiState.value = _uiState.value.copy(formattedPrice = price)
                }

                val feeDetails = list.firstOrNull { it.productId == KHATABA_FEE_PRODUCT_ID }
                if (feeDetails != null) {
                    cachedFeeProductDetails = feeDetails
                    val feePrice = feeDetails.oneTimePurchaseOfferDetails?.formattedPrice ?: ""
                    _feeUiState.value = _feeUiState.value.copy(formattedPrice = feePrice)
                }
            }
            onReady?.invoke()
        }
    }

    fun queryExistingPurchases(openDialogIfFound: Boolean = false) {
        if (!billingClient.isReady) return

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchasesList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                // Check unconsumed consumable fee purchases first so they never block repeat purchases
                val matchingFeePurchase = purchasesList.firstOrNull {
                    it.products.contains(KHATABA_FEE_PRODUCT_ID) &&
                        it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                if (matchingFeePurchase != null) {
                    handleFeePurchase(matchingFeePurchase)
                } else {
                    _feeUiState.value = _feeUiState.value.copy(isLoading = false, loadingMatchmakerId = null)
                }

                // Check one-time subscription product for matchmakers
                val matchingSubPurchase = purchasesList.firstOrNull {
                    it.products.contains(KHATABA_SUB_PRODUCT_ID) &&
                        it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                if (matchingSubPurchase != null) {
                    handlePurchase(matchingSubPurchase, openDialogOnConfirm = openDialogIfFound && activeFlowProductId == KHATABA_SUB_PRODUCT_ID)
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                }
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false)
                _feeUiState.value = _feeUiState.value.copy(isLoading = false, loadingMatchmakerId = null)
            }
        }
    }

    fun launchKhatabaPurchaseFlow(context: Context) {
        val activity = context.findActivity()
        if (activity == null) {
            _uiState.value = _uiState.value.copy(
                statusMessage = "تعذر فتح نافذة الدفع: لم يتم العثور على نافذة التطبيق النشطة."
            )
            return
        }

        activeFlowProductId = KHATABA_SUB_PRODUCT_ID
        _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null)

        val executeLaunch = {
            val details = cachedProductDetails
            if (details != null && billingClient.isReady) {
                val productDetailsParamsList = listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(productDetailsParamsList)
                    .build()

                mainHandler.post {
                    val launchResult = billingClient.launchBillingFlow(activity, billingFlowParams)
                    if (launchResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                        queryExistingPurchases(openDialogIfFound = true)
                    } else if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            statusMessage = "تعذر بدء الدفع عبر متجر قوقل بلاي (رمز: ${launchResult.responseCode})."
                        )
                    }
                }
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    statusMessage = "تعذر تحميل المنتج ($KHATABA_SUB_PRODUCT_ID) من متجر قوقل بلاي. تأكد من تثبيت التطبيق عبر Google Play وتفعيل المنتج."
                )
            }
        }

        if (billingClient.isReady && cachedProductDetails != null) {
            executeLaunch()
        } else {
            connectBillingService {
                executeLaunch()
            }
        }
    }

    fun launchKhatabaFeePurchaseFlow(context: Context, matchmaker: MatchmakerEntity) {
        val activity = context.findActivity()
        if (activity == null) {
            _feeUiState.value = _feeUiState.value.copy(
                statusMessage = "تعذر فتح نافذة الدفع: لم يتم العثور على نافذة التطبيق النشطة."
            )
            return
        }

        activeFlowProductId = KHATABA_FEE_PRODUCT_ID
        pendingFeeMatchmakerId = matchmaker.id
        pendingFeeMatchmakerName = matchmaker.fullName
        pendingFeeMatchmakerWhatsapp = matchmaker.whatsapp.ifBlank { matchmaker.phone }

        prefs.edit()
            .putLong(KEY_PENDING_FEE_MM_ID, pendingFeeMatchmakerId)
            .putString(KEY_PENDING_FEE_MM_NAME, pendingFeeMatchmakerName)
            .putString(KEY_PENDING_FEE_MM_WHATSAPP, pendingFeeMatchmakerWhatsapp)
            .apply()

        _feeUiState.value = _feeUiState.value.copy(
            isLoading = true,
            loadingMatchmakerId = matchmaker.id,
            statusMessage = null
        )

        val executeLaunch = {
            val details = cachedFeeProductDetails
            if (details != null && billingClient.isReady) {
                val productDetailsParamsList = listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(productDetailsParamsList)
                    .build()

                mainHandler.post {
                    val launchResult = billingClient.launchBillingFlow(activity, billingFlowParams)
                    if (launchResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                        queryExistingPurchases(openDialogIfFound = true)
                    } else if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                        _feeUiState.value = _feeUiState.value.copy(
                            isLoading = false,
                            loadingMatchmakerId = null,
                            statusMessage = "تعذر بدء دفع أتعاب الخطابة عبر متجر قوقل بلاي (رمز: ${launchResult.responseCode})."
                        )
                    }
                }
            } else {
                _feeUiState.value = _feeUiState.value.copy(
                    isLoading = false,
                    loadingMatchmakerId = null,
                    statusMessage = "تعذر تحميل المنتج ($KHATABA_FEE_PRODUCT_ID) من متجر قوقل بلاي. تأكد من تثبيت التطبيق عبر Google Play وتفعيل المنتج."
                )
            }
        }

        if (billingClient.isReady && cachedFeeProductDetails != null) {
            executeLaunch()
        } else {
            connectBillingService {
                executeLaunch()
            }
        }
    }

    private fun handleFeePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val extractedOrderId = purchase.orderId?.takeIf { it.isNotBlank() }
                ?: purchase.purchaseToken.take(24)

            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()

            // Consume the purchase using consumeAsync so the visitor can pay fees multiple times or for multiple matchmakers
            billingClient.consumeAsync(consumeParams) { billingResult, _ ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val resolvedName = pendingFeeMatchmakerName.ifBlank {
                        prefs.getString(KEY_PENDING_FEE_MM_NAME, "") ?: "الخطابة المعتمدة"
                    }
                    val resolvedWhatsapp = pendingFeeMatchmakerWhatsapp.ifBlank {
                        prefs.getString(KEY_PENDING_FEE_MM_WHATSAPP, "") ?: ""
                    }
                    _feeUiState.value = _feeUiState.value.copy(
                        isLoading = false,
                        loadingMatchmakerId = null,
                        showConfirmationDialog = true,
                        confirmedMatchmakerName = resolvedName,
                        confirmedMatchmakerWhatsapp = resolvedWhatsapp,
                        confirmedOrderId = extractedOrderId,
                        statusMessage = null
                    )
                } else {
                    _feeUiState.value = _feeUiState.value.copy(
                        isLoading = false,
                        loadingMatchmakerId = null,
                        statusMessage = "تم الدفع ولكن تعذر استهلاك العملية لتكرارها (${billingResult.responseCode}). يرجى المحاولة مرة أخرى."
                    )
                }
            }
        } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            _feeUiState.value = _feeUiState.value.copy(
                isLoading = false,
                loadingMatchmakerId = null,
                statusMessage = "عملية دفع الأتعاب قيد المعالجة (Pending) لدى متجر قوقل بلاي. سيتم التأكيد فور اكتمالها."
            )
        } else {
            _feeUiState.value = _feeUiState.value.copy(
                isLoading = false,
                loadingMatchmakerId = null
            )
        }
    }

    private fun handlePurchase(purchase: Purchase, openDialogOnConfirm: Boolean) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val extractedOrderId = purchase.orderId?.takeIf { it.isNotBlank() }
                ?: purchase.purchaseToken.take(24)

            if (!purchase.isAcknowledged) {
                val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()

                billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        saveConfirmedPayment(
                            orderId = extractedOrderId,
                            purchaseToken = purchase.purchaseToken,
                            openDialog = true
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            statusMessage = "تم الدفع ولكن تعذر تأكيد العملية برمجياً (${billingResult.responseCode}). يرجى المحاولة مرة أخرى."
                        )
                    }
                }
            } else {
                saveConfirmedPayment(
                    orderId = extractedOrderId,
                    purchaseToken = purchase.purchaseToken,
                    openDialog = openDialogOnConfirm
                )
            }
        } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                statusMessage = "عملية الدفع قيد المعالجة (Pending) لدى متجر قوقل بلاي. سيتم التأكيد فور اكتمالها."
            )
        } else {
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    private fun saveConfirmedPayment(
        orderId: String,
        purchaseToken: String,
        openDialog: Boolean
    ) {
        prefs.edit()
            .putBoolean(KEY_IS_PAID, true)
            .putString(KEY_ORDER_ID, orderId)
            .putString(KEY_PURCHASE_TOKEN, purchaseToken)
            .apply()

        _uiState.value = _uiState.value.copy(
            isPaid = true,
            orderId = orderId,
            showConfirmationDialog = openDialog || _uiState.value.showConfirmationDialog,
            isLoading = false,
            statusMessage = null
        )
    }

    fun showSavedReceiptDialog() {
        if (_uiState.value.isPaid) {
            _uiState.value = _uiState.value.copy(showConfirmationDialog = true)
        }
    }

    fun dismissConfirmationDialog() {
        _uiState.value = _uiState.value.copy(showConfirmationDialog = false)
    }

    fun dismissFeeConfirmationDialog() {
        _feeUiState.value = _feeUiState.value.copy(showConfirmationDialog = false)
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun clearFeeStatusMessage() {
        _feeUiState.value = _feeUiState.value.copy(statusMessage = null)
    }

    fun endConnection() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}

fun Context.findActivity(): Activity? {
    var currentContext = this
    while (currentContext is ContextWrapper) {
        if (currentContext is Activity) return currentContext
        currentContext = currentContext.baseContext
    }
    return null
}
