package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.KioskCategories
import com.example.data.KioskConfig
import com.example.data.KioskOrder
import com.example.data.KioskRepository
import com.example.data.Product
import com.example.data.ServiceType
import com.example.data.UiState
import com.example.data.convertMxnToUsd
import com.example.data.roundCurrency
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KioskCartSnapshot(
    val items: List<CartItem> = emptyList(),
    val itemCount: Int = 0,
    val totalMxn: Double = 0.0,
    val totalUsd: Double = 0.0,
)

data class CheckoutFormState(
    val isOpen: Boolean = false,
    val customerName: String = "",
    val serviceType: ServiceType = ServiceType.DINE_IN,
    val selectedTable: Int = 1,
    val notes: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)

data class TrackingScreenState(
    val activeOrderId: String? = null,
    val order: KioskOrder? = null,
    val isListeningError: String? = null,
    val autoResetPaused: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class KioskViewModel(
    private val repository: KioskRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedCategoryId = MutableStateFlow(KioskCategories.ALL_ID)
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId.asStateFlow()

    private val _cartQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())

    private val _checkoutState = MutableStateFlow(CheckoutFormState())
    val checkoutState: StateFlow<CheckoutFormState> = _checkoutState.asStateFlow()

    private val _trackingOrderId = MutableStateFlow<String?>(null)
    private val _lastCreatedOrder = MutableStateFlow<KioskOrder?>(null)
    private val _autoResetPaused = MutableStateFlow(false)

    val configState: StateFlow<UiState<KioskConfig>> = repository.observeConfig(currentUserId)
        .map<KioskConfig, UiState<KioskConfig>> { UiState.Success(it) }
        .catch { error ->
            val rootError = unwrapFirestoreOrRethrow(error)
            Log.w(TAG, "Error observing kiosk config", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudo leer la configuración."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val effectiveConfig: StateFlow<KioskConfig> = configState
        .map { state ->
            if (state is UiState.Success) state.data else KioskConfig(tableCount = 0, dollarRate = KioskConfig.DEFAULT_DOLLAR_RATE)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = KioskConfig(tableCount = 0, dollarRate = KioskConfig.DEFAULT_DOLLAR_RATE),
        )

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts(currentUserId)
        .onEach { products -> clampCartToAvailableStock(products) }
        .map<List<Product>, UiState<List<Product>>> { UiState.Success(it) }
        .catch { error ->
            val rootError = unwrapFirestoreOrRethrow(error)
            Log.w(TAG, "Error observing products", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudo cargar el menú."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val productsById: StateFlow<Map<String, Product>> = productsState
        .map { state ->
            if (state is UiState.Success) state.data.associateBy { it.id } else emptyMap()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap(),
        )

    val availableStockById: StateFlow<Map<String, Int>> = productsState
        .map { state ->
            if (state is UiState.Success) {
                val mapById = state.data.associateBy { it.id }
                state.data.associate { product -> product.id to product.effectiveStock(mapById) }
            } else {
                emptyMap()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap(),
        )

    val categoryCounts: StateFlow<Map<String, Int>> = productsState
        .map { state ->
            if (state is UiState.Success) {
                val counts = mutableMapOf<String, Int>()
                counts[KioskCategories.ALL_ID] = state.data.size
                state.data.forEach { product ->
                    counts[product.category] = (counts[product.category] ?: 0) + 1
                }
                counts
            } else {
                emptyMap()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap(),
        )

    val filteredProducts: StateFlow<List<Product>> = combine(
        productsState,
        _selectedCategoryId,
    ) { state, categoryId ->
        val products = (state as? UiState.Success)?.data ?: return@combine emptyList()
        if (categoryId == KioskCategories.ALL_ID) {
            products
        } else {
            products.filter { it.category.equals(categoryId, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    val cartSnapshot: StateFlow<KioskCartSnapshot> = combine(
        _cartQuantities,
        productsById,
        availableStockById,
        effectiveConfig,
    ) { quantities, byId, stockById, config ->
        val items = quantities.entries.mapNotNull { (productId, qty) ->
            val product = byId[productId] ?: return@mapNotNull null
            val maxAvail = stockById[productId] ?: 0
            if (qty <= 0) return@mapNotNull null
            CartItem(
                product = product,
                quantity = qty,
                maxAvailable = maxAvail,
            )
        }
        val totalMxn = roundCurrency(items.sumOf { it.subtotalMxn })
        val totalUsd = convertMxnToUsd(totalMxn, config.dollarRate)
        KioskCartSnapshot(
            items = items,
            itemCount = items.sumOf { it.quantity },
            totalMxn = totalMxn,
            totalUsd = totalUsd,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = KioskCartSnapshot(),
    )

    val cartQuantities: StateFlow<Map<String, Int>> = _cartQuantities.asStateFlow()

    val trackingState: StateFlow<TrackingScreenState> = combine(
        _trackingOrderId,
        _trackingOrderId.flatMapLatest { orderId ->
            if (orderId.isNullOrBlank()) {
                flowOf(Result.success<KioskOrder?>(null))
            } else {
                repository.observeOrder(currentUserId, orderId)
                    .map<KioskOrder?, Result<KioskOrder?>> { Result.success(it) }
                    .catch { error ->
                        val rootError = unwrapFirestoreOrRethrow(error)
                        Log.w(TAG, "Error observing active order $orderId", rootError)
                        emit(Result.failure(rootError))
                    }
            }
        },
        _lastCreatedOrder,
        _autoResetPaused,
    ) { orderId, remoteResult, fallback, paused ->
        if (orderId.isNullOrBlank()) {
            TrackingScreenState()
        } else {
            val remoteOrder = remoteResult.getOrNull()
            val errorMsg = remoteResult.exceptionOrNull()?.localizedMessage
            TrackingScreenState(
                activeOrderId = orderId,
                order = remoteOrder ?: fallback,
                isListeningError = errorMsg,
                autoResetPaused = paused,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TrackingScreenState(),
    )

    fun selectCategory(categoryId: String) {
        _selectedCategoryId.value = categoryId
    }

    fun addProduct(product: Product) {
        val maxStock = availableStockById.value[product.id] ?: 0
        if (maxStock <= 0) return
        _cartQuantities.update { current ->
            val currentQty = current[product.id] ?: 0
            if (currentQty >= maxStock) {
                current
            } else {
                current + (product.id to (currentQty + 1))
            }
        }
    }

    fun decrementProduct(productId: String) {
        _cartQuantities.update { current ->
            val currentQty = current[productId] ?: return@update current
            if (currentQty <= 1) {
                current - productId
            } else {
                current + (productId to (currentQty - 1))
            }
        }
    }

    fun removeProduct(productId: String) {
        _cartQuantities.update { it - productId }
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
    }

    fun openCheckoutDialog() {
        if (cartSnapshot.value.items.isEmpty()) return
        val tableCount = effectiveConfig.value.tableCount
        val defaultServiceType = if (tableCount > 0) ServiceType.DINE_IN else ServiceType.TAKEOUT
        _checkoutState.value = CheckoutFormState(
            isOpen = true,
            serviceType = defaultServiceType,
            selectedTable = 1,
        )
    }

    fun dismissCheckoutDialog() {
        if (_checkoutState.value.isSubmitting) return
        _checkoutState.update { it.copy(isOpen = false, errorMessage = null) }
    }

    fun updateCustomerName(value: String) {
        val bounded = value.take(KioskRepository.MAX_CUSTOMER_NAME_LENGTH)
        _checkoutState.update { it.copy(customerName = bounded, errorMessage = null) }
    }

    fun updateServiceType(type: ServiceType) {
        val tableCount = effectiveConfig.value.tableCount
        val safeType = if (type == ServiceType.DINE_IN && tableCount <= 0) ServiceType.TAKEOUT else type
        _checkoutState.update { state ->
            state.copy(
                serviceType = safeType,
                selectedTable = state.selectedTable.coerceIn(1, tableCount.coerceAtLeast(1)),
                errorMessage = null,
            )
        }
    }

    fun selectTable(tableNumber: Int) {
        val maxTable = effectiveConfig.value.tableCount.coerceAtLeast(1)
        _checkoutState.update {
            it.copy(
                serviceType = ServiceType.DINE_IN,
                selectedTable = tableNumber.coerceIn(1, maxTable),
                errorMessage = null,
            )
        }
    }

    fun updateNotes(value: String) {
        val bounded = value.take(KioskRepository.MAX_NOTES_LENGTH)
        _checkoutState.update { it.copy(notes = bounded, errorMessage = null) }
    }

    fun submitOrder() {
        val form = _checkoutState.value
        val items = cartSnapshot.value.items
        if (form.isSubmitting || items.isEmpty()) return

        val tableCount = effectiveConfig.value.tableCount
        val finalServiceType = if (form.serviceType == ServiceType.DINE_IN && tableCount <= 0) {
            ServiceType.TAKEOUT
        } else {
            form.serviceType
        }

        _checkoutState.update { it.copy(isSubmitting = true, errorMessage = null) }

        viewModelScope.launch {
            val result = repository.createKioskOrder(
                userId = currentUserId,
                rawCustomerName = form.customerName,
                serviceType = finalServiceType,
                selectedTableNumber = form.selectedTable.coerceIn(1, tableCount.coerceAtLeast(1)),
                rawNotes = form.notes,
                cartItems = items,
            )
            result.fold(
                onSuccess = { created ->
                    _cartQuantities.value = emptyMap()
                    _checkoutState.value = CheckoutFormState()
                    _lastCreatedOrder.value = created.snapshot
                    _autoResetPaused.value = false
                    _trackingOrderId.value = created.orderId
                },
                onFailure = { error ->
                    _checkoutState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.localizedMessage ?: "No se pudo enviar el pedido.",
                        )
                    }
                },
            )
        }
    }

    fun togglePauseAutoReset() {
        _autoResetPaused.update { !it }
    }

    fun startNewOrder() {
        _trackingOrderId.value = null
        _lastCreatedOrder.value = null
        _autoResetPaused.value = false
        _cartQuantities.value = emptyMap()
        _selectedCategoryId.value = KioskCategories.ALL_ID
        _checkoutState.value = CheckoutFormState()
    }

    private fun clampCartToAvailableStock(products: List<Product>) {
        if (_cartQuantities.value.isEmpty()) return
        val byId = products.associateBy { it.id }
        _cartQuantities.update { current ->
            val updated = mutableMapOf<String, Int>()
            current.forEach { (productId, qty) ->
                val product = byId[productId] ?: return@forEach
                val maxStock = product.effectiveStock(byId)
                val clamped = qty.coerceAtMost(maxStock)
                if (clamped > 0) updated[productId] = clamped
            }
            updated
        }
    }

    private fun unwrapFirestoreOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) {
            throw error
        }
        return firestoreError ?: error
    }

    companion object {
        private const val TAG = "KioskViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
