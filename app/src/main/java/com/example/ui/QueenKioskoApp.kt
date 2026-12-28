package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.example.ui.screens.UpdateAvailableDialog
import com.example.ui.screens.UpdateSettingsDialog
import com.example.update.GitHubUpdateChecker
import com.example.update.UpdateCheckResult
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun QueenKioskoApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    var configuredRepo by remember { mutableStateOf(GitHubUpdateChecker.getConfiguredRepo(context)) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var showAvailablePrompt by remember { mutableStateOf(false) }
    var showUpdateSettings by remember { mutableStateOf(false) }

    val availableUpdate = updateResult as? UpdateCheckResult.UpdateAvailable

    val performUpdateCheck: (String?) -> Unit = { repoOverride ->
        if (!isCheckingUpdate) {
            scope.launch {
                val repoToUse = if (repoOverride != null) {
                    val saved = GitHubUpdateChecker.saveConfiguredRepo(context, repoOverride)
                    configuredRepo = saved
                    saved
                } else {
                    GitHubUpdateChecker.getConfiguredRepo(context)
                }
                isCheckingUpdate = true
                val result = GitHubUpdateChecker.checkForUpdate(context, repoToUse)
                updateResult = result
                isCheckingUpdate = false
                if (repoOverride == null && result is UpdateCheckResult.UpdateAvailable) {
                    showAvailablePrompt = true
                }
            }
        }
    }

    val currentAutoCheck by rememberUpdatedState {
        val repo = GitHubUpdateChecker.getConfiguredRepo(context)
        if (repo.isNotEmpty() && !showUpdateSettings) {
            performUpdateCheck(null)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                currentAutoCheck()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
            hasUpdateAvailable = availableUpdate != null,
            onCheckUpdateClick = { showUpdateSettings = true },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            KioskSessionContent(
                currentUserId = user.uid,
                accountEmail = user.email ?: user.displayName ?: "Queen POS",
                hasUpdateAvailable = availableUpdate != null,
                onCheckUpdateClick = { showUpdateSettings = true },
            )
        }
    }

    if (showAvailablePrompt && availableUpdate != null && !showUpdateSettings) {
        UpdateAvailableDialog(
            info = availableUpdate.info,
            currentVersion = availableUpdate.currentVersion,
            onDismiss = { showAvailablePrompt = false },
        )
    }

    if (showUpdateSettings) {
        UpdateSettingsDialog(
            initialRepo = configuredRepo,
            currentVersion = GitHubUpdateChecker.currentVersionName(),
            isChecking = isCheckingUpdate,
            lastResult = updateResult,
            onCheckNow = { enteredRepo -> performUpdateCheck(enteredRepo) },
            onDismiss = { showUpdateSettings = false },
        )
    }
}

@Composable
private fun KioskSessionContent(
    currentUserId: String,
    accountEmail: String,
    hasUpdateAvailable: Boolean,
    onCheckUpdateClick: () -> Unit,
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
            onBackToSections = viewModel::backToSections,
            onAddProduct = viewModel::addProduct,
            onDecrementProduct = viewModel::decrementProduct,
            onRemoveProduct = viewModel::removeProduct,
            onClearCart = viewModel::clearCart,
            onSendOrderClick = viewModel::openCheckoutDialog,
            hasUpdateAvailable = hasUpdateAvailable,
            onCheckUpdateClick = onCheckUpdateClick,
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
