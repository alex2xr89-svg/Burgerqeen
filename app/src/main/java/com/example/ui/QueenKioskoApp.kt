package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutFromKiosk
import com.example.data.KioskRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckoutDialog
import com.example.ui.screens.KioskMainScreen
import com.example.ui.screens.OrderTrackingScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun QueenKioskoApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            KioskSessionContent(
                currentUserId = user.uid,
                accountEmail = user.email ?: user.displayName ?: "Queen POS",
            )
        }
    }
}

@Composable
private fun KioskSessionContent(
    currentUserId: String,
    accountEmail: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KioskViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                KioskViewModel(
                    repository = KioskRepository(app),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val config by viewModel.effectiveConfig.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val categoryCounts by viewModel.categoryCounts.collectAsStateWithLifecycle()
    val availableStockById by viewModel.availableStockById.collectAsStateWithLifecycle()
    val cartQuantities by viewModel.cartQuantities.collectAsStateWithLifecycle()
    val cartSnapshot by viewModel.cartSnapshot.collectAsStateWithLifecycle()
    val checkoutState by viewModel.checkoutState.collectAsStateWithLifecycle()
    val trackingState by viewModel.trackingState.collectAsStateWithLifecycle()

    if (!trackingState.activeOrderId.isNullOrBlank()) {
        OrderTrackingScreen(
            trackingState = trackingState,
            dollarRate = config.dollarRate,
            onTogglePauseAutoReset = viewModel::togglePauseAutoReset,
            onNewOrder = viewModel::startNewOrder,
        )
    } else {
        KioskMainScreen(
            config = config,
            productsState = productsState,
            filteredProducts = filteredProducts,
            selectedCategoryId = selectedCategoryId,
            categoryCounts = categoryCounts,
            availableStockById = availableStockById,
            cartQuantities = cartQuantities,
            cartSnapshot = cartSnapshot,
            accountEmail = accountEmail,
            onSelectCategory = viewModel::selectCategory,
            onAddProduct = viewModel::addProduct,
            onDecrementProduct = viewModel::decrementProduct,
            onRemoveProduct = viewModel::removeProduct,
            onClearCart = viewModel::clearCart,
            onSendOrderClick = viewModel::openCheckoutDialog,
            onSignOutConfirmed = {
                signOutFromKiosk(
                    credentialManager = credentialManager,
                    scope = scope,
                )
            },
        )

        if (checkoutState.isOpen) {
            CheckoutDialog(
                formState = checkoutState,
                cartSnapshot = cartSnapshot,
                tableCount = config.tableCount,
                onDismiss = viewModel::dismissCheckoutDialog,
                onCustomerNameChange = viewModel::updateCustomerName,
                onServiceTypeChange = viewModel::updateServiceType,
                onTableSelect = viewModel::selectTable,
                onNotesChange = viewModel::updateNotes,
                onConfirmOrder = viewModel::submitOrder,
            )
        }
    }
}
