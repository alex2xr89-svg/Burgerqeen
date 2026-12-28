package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CartItem
import com.example.data.KioskCategories
import com.example.data.KioskCategory
import com.example.data.KioskConfig
import com.example.data.Product
import com.example.data.UiState
import com.example.data.convertMxnToUsd
import com.example.ui.KioskCartSnapshot
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonPrimaryContainer
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenContainer
import com.example.ui.theme.MustardContainer
import com.example.ui.theme.MustardSecondary
import com.example.ui.theme.OnCrimsonPrimaryContainer
import com.example.ui.theme.OnFreshGreenContainer
import com.example.ui.theme.OnMustardContainer
import com.example.ui.theme.SoldOutSurface
import com.example.ui.theme.SoldOutText
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueContainer
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WarmOutlineSubtle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KioskMainScreen(
    config: KioskConfig,
    productsState: UiState<List<Product>>,
    filteredProducts: List<Product>,
    selectedCategoryId: String?,
    categoryCounts: Map<String, Int>,
    availableStockById: Map<String, Int>,
    cartQuantities: Map<String, Int>,
    cartSnapshot: KioskCartSnapshot,
    accountEmail: String,
    onSelectCategory: (String) -> Unit,
    onBackToSections: () -> Unit,
    onAddProduct: (Product) -> Unit,
    onDecrementProduct: (String) -> Unit,
    onRemoveProduct: (String) -> Unit,
    onClearCart: () -> Unit,
    onSendOrderClick: () -> Unit,
    hasUpdateAvailable: Boolean,
    onCheckUpdateClick: () -> Unit,
    onSignOutConfirmed: () -> Unit,
) {
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }

    if (selectedCategoryId != null && !showCartSheet) {
        BackHandler(onBack = onBackToSections)
    }

    if (showSignOutDialog) {
        SignOutConfirmDialog(
            accountEmail = accountEmail,
            onDismiss = { showSignOutDialog = false },
            onConfirm = {
                showSignOutDialog = false
                onSignOutConfirmed()
            },
        )
    }

    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            CartSheetContent(
                cartSnapshot = cartSnapshot,
                dollarRate = config.dollarRate,
                onAddProduct = onAddProduct,
                onDecrementProduct = onDecrementProduct,
                onRemoveProduct = onRemoveProduct,
                onClearCart = onClearCart,
                onSendOrderClick = {
                    showCartSheet = false
                    onSendOrderClick()
                },
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            KioskTopBar(
                config = config,
                accountLabel = accountEmail,
                hasUpdateAvailable = hasUpdateAvailable,
                onCheckUpdateClick = onCheckUpdateClick,
                onSignOutClick = { showSignOutDialog = true },
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
            )
        },
        bottomBar = {
            BottomCartBar(
                cartSnapshot = cartSnapshot,
                onOpenCart = { showCartSheet = true },
                onSendOrderClick = onSendOrderClick,
            )
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedCategoryId,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 4 } + fadeOut())
                }
            },
            label = "kiosk_section_navigation",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { activeSectionId ->
            if (activeSectionId == null) {
                SectionsHomePane(
                    productsState = productsState,
                    categoryCounts = categoryCounts,
                    onSelectCategory = onSelectCategory,
                )
            } else {
                val activeCategory = KioskCategories.findById(activeSectionId)
                CategoryProductsPane(
                    category = activeCategory,
                    fallbackTitle = activeSectionId,
                    productsState = productsState,
                    products = filteredProducts,
                    dollarRate = config.dollarRate,
                    availableStockById = availableStockById,
                    cartQuantities = cartQuantities,
                    onBackToSections = onBackToSections,
                    onAddProduct = onAddProduct,
                    onDecrementProduct = onDecrementProduct,
                )
            }
        }
    }
}

@Composable
private fun SectionsHomePane(
    productsState: UiState<List<Product>>,
    categoryCounts: Map<String, Int>,
    onSelectCategory: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.sections_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.sections_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when (productsState) {
            is UiState.Loading -> MenuLoadingState()
            is UiState.Error -> MenuErrorState(message = productsState.message)
            is UiState.Success -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val columns = if (maxWidth >= 680.dp) 4 else 2
                    val cardMinHeight = if (maxWidth >= 600.dp) 172.dp else 148.dp
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 18.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("sections_grid"),
                    ) {
                        items(
                            items = KioskCategories.sections,
                            key = { it.id },
                        ) { category ->
                            val count = categoryCounts.entries
                                .firstOrNull { it.key.equals(category.id, ignoreCase = true) }
                                ?.value ?: 0
                            SectionBigCard(
                                category = category,
                                count = count,
                                minHeight = cardMinHeight,
                                onClick = { onSelectCategory(category.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionBigCard(
    category: KioskCategory,
    count: Int,
    minHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val (accentBg, accentInk, borderTint) = sectionColors(category.id)
    val countText = when (count) {
        0 -> stringResource(R.string.sections_no_items)
        1 -> stringResource(R.string.sections_item_count_one)
        else -> stringResource(R.string.sections_item_count_many, count)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, borderTint),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .testTag("section_card_${category.id.lowercase().replace(" ", "_")}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = category.emoji,
                    fontSize = 32.sp,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = category.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = accentBg,
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentInk,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = accentInk,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryProductsPane(
    category: KioskCategory?,
    fallbackTitle: String,
    productsState: UiState<List<Product>>,
    products: List<Product>,
    dollarRate: Double,
    availableStockById: Map<String, Int>,
    cartQuantities: Map<String, Int>,
    onBackToSections: () -> Unit,
    onAddProduct: (Product) -> Unit,
    onDecrementProduct: (String) -> Unit,
) {
    val title = category?.label ?: fallbackTitle
    val emoji = category?.emoji ?: "🍽️"
    val (accentBg, accentInk, _) = sectionColors(category?.id ?: fallbackTitle)

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Prominent Back-to-Sections Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalButton(
                onClick = onBackToSections,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CrimsonPrimaryContainer,
                    contentColor = OnCrimsonPrimaryContainer,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("back_to_sections_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.sections_back_button),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = emoji, fontSize = 22.sp)
                }

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when (products.size) {
                            0 -> stringResource(R.string.sections_no_items)
                            1 -> stringResource(R.string.sections_item_count_one)
                            else -> stringResource(R.string.sections_item_count_many, products.size)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accentInk,
                    )
                }
            }
        }

        HorizontalDivider(
            color = WarmOutlineSubtle,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(6.dp))

        when (productsState) {
            is UiState.Loading -> MenuLoadingState()
            is UiState.Error -> MenuErrorState(message = productsState.message)
            is UiState.Success -> {
                if (products.isEmpty()) {
                    MenuEmptyState()
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 158.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 20.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("products_grid"),
                    ) {
                        items(
                            items = products,
                            key = { it.id },
                        ) { product ->
                            val available = availableStockById[product.id] ?: 0
                            val qtyInCart = cartQuantities[product.id] ?: 0
                            ProductCard(
                                product = product,
                                dollarRate = dollarRate,
                                availableStock = available,
                                quantityInCart = qtyInCart,
                                onAdd = { onAddProduct(product) },
                                onDecrement = { onDecrementProduct(product.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sectionColors(categoryId: String): Triple<Color, Color, Color> =
    when (categoryId.lowercase()) {
        "hamburguesas" -> Triple(CrimsonPrimaryContainer, OnCrimsonPrimaryContainer, CrimsonPrimary.copy(alpha = 0.28f))
        "hotdogs" -> Triple(StatusAmberContainer, OnMustardContainer, MustardSecondary.copy(alpha = 0.45f))
        "hotdogs costco" -> Triple(MustardContainer, OnMustardContainer, MustardSecondary.copy(alpha = 0.55f))
        "papas" -> Triple(MustardContainer, OnMustardContainer, WarmOutline)
        "nachos" -> Triple(StatusAmberContainer, OnMustardContainer, MustardSecondary.copy(alpha = 0.5f))
        "extras" -> Triple(StatusBlueContainer, StatusBlue, StatusBlue.copy(alpha = 0.25f))
        "mega combos" -> Triple(CrimsonPrimaryContainer, CrimsonPrimary, CrimsonPrimary.copy(alpha = 0.35f))
        "promociones" -> Triple(FreshGreenContainer, OnFreshGreenContainer, FreshGreen.copy(alpha = 0.35f))
        else -> Triple(MustardContainer, OnMustardContainer, WarmOutline)
    }

@Composable
private fun ProductCard(
    product: Product,
    dollarRate: Double,
    availableStock: Int,
    quantityInCart: Int,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
) {
    val isSoldOut = availableStock <= 0
    val canAddMore = quantityInCart < availableStock
    val priceUsd = convertMxnToUsd(product.price, dollarRate)
    val inCart = quantityInCart > 0

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSoldOut) SoldOutSurface else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (inCart) 2.2.dp else 1.dp,
            color = when {
                inCart -> CrimsonPrimary
                isSoldOut -> WarmOutlineSubtle
                else -> WarmOutline
            },
        ),
        shadowElevation = if (inCart) 4.dp else if (isSoldOut) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isSoldOut && canAddMore, onClick = onAdd)
            .alpha(if (isSoldOut) 0.72f else 1f)
            .testTag("product_card_${product.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSoldOut) WarmOutlineSubtle else MustardContainer.copy(alpha = 0.75f)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = product.emoji,
                        fontSize = 26.sp,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (product.isCombo) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MustardSecondary,
                        ) {
                            Text(
                                text = stringResource(R.string.product_combo_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = OnMustardContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    val (badgeBg, badgeFg, badgeText) = when {
                        isSoldOut -> Triple(
                            CrimsonPrimaryContainer,
                            OnCrimsonPrimaryContainer,
                            stringResource(R.string.product_sold_out),
                        )
                        availableStock <= 5 -> Triple(
                            StatusAmberContainer,
                            OnMustardContainer,
                            stringResource(R.string.product_low_stock, availableStock),
                        )
                        else -> Triple(
                            FreshGreenContainer,
                            OnFreshGreenContainer,
                            stringResource(R.string.product_available_count, availableStock),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBg,
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (isSoldOut) SoldOutText else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = formatMxn(product.price),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isSoldOut) SoldOutText else CrimsonPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.price_usd_format, priceUsd),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            if (inCart) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CrimsonPrimaryContainer.copy(alpha = 0.55f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FilledTonalIconButton(
                        onClick = onDecrement,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White,
                            contentColor = CrimsonPrimary,
                        ),
                        modifier = Modifier.testTag("card_dec_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.cart_decrease_cd, product.name),
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Text(
                        text = quantityInCart.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = OnCrimsonPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                    )

                    FilledIconButton(
                        onClick = onAdd,
                        enabled = canAddMore,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = CrimsonPrimary,
                            contentColor = Color.White,
                            disabledContainerColor = WarmOutline,
                            disabledContentColor = SoldOutText,
                        ),
                        modifier = Modifier.testTag("card_inc_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cart_increase_cd, product.name),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                Button(
                    onClick = onAdd,
                    enabled = !isSoldOut,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White,
                        disabledContainerColor = WarmOutlineSubtle,
                        disabledContentColor = SoldOutText,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("card_add_${product.id}"),
                ) {
                    if (isSoldOut) {
                        Text(
                            text = stringResource(R.string.product_sold_out),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.product_add_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomCartBar(
    cartSnapshot: KioskCartSnapshot,
    onOpenCart: () -> Unit,
    onSendOrderClick: () -> Unit,
) {
    val hasItems = cartSnapshot.items.isNotEmpty()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 10.dp,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, WarmOutline),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .clickable(enabled = hasItems, onClick = onOpenCart)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("bottom_cart_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Cart icon with badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasItems) CrimsonPrimaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingCart,
                    contentDescription = null,
                    tint = if (hasItems) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                if (hasItems) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(CrimsonPrimary)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = cartSnapshot.itemCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                if (hasItems) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = formatMxn(cartSnapshot.totalMxn),
                            style = MaterialTheme.typography.titleMedium,
                            color = CrimsonPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.cart_view_button),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "${stringResource(R.string.cart_items_count, cartSnapshot.itemCount)} · ${formatUsd(cartSnapshot.totalUsd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.cart_empty_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.cart_empty_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (hasItems) {
                Button(
                    onClick = onSendOrderClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreshGreen,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("send_order_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.cart_send_short),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CartSheetContent(
    cartSnapshot: KioskCartSnapshot,
    dollarRate: Double,
    onAddProduct: (Product) -> Unit,
    onDecrementProduct: (String) -> Unit,
    onRemoveProduct: (String) -> Unit,
    onClearCart: () -> Unit,
    onSendOrderClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CrimsonPrimaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        tint = CrimsonPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.cart_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.cart_items_count, cartSnapshot.itemCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (cartSnapshot.items.isNotEmpty()) {
                TextButton(
                    onClick = onClearCart,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("clear_cart_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = CrimsonPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.cart_clear),
                        color = CrimsonPrimary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = WarmOutlineSubtle)
        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .testTag("cart_items_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(cartSnapshot.items, key = { it.product.id }) { item ->
                CartItemRow(
                    item = item,
                    dollarRate = dollarRate,
                    onIncrement = { onAddProduct(item.product) },
                    onDecrement = { onDecrementProduct(item.product.id) },
                    onRemove = { onRemoveProduct(item.product.id) },
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.cart_subtotal),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatMxn(cartSnapshot.totalMxn),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                HorizontalDivider(color = WarmOutline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = stringResource(R.string.cart_total),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatMxn(cartSnapshot.totalMxn),
                            style = MaterialTheme.typography.headlineSmall,
                            color = CrimsonPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.price_usd_format, cartSnapshot.totalUsd),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onSendOrderClick,
            enabled = cartSnapshot.items.isNotEmpty(),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FreshGreen,
                contentColor = Color.White,
                disabledContainerColor = WarmOutlineSubtle,
                disabledContentColor = SoldOutText,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("sheet_send_order_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.cart_send_order),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    dollarRate: Double,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
) {
    val canAddMore = item.quantity < item.maxAvailable
    val subtotalUsd = convertMxnToUsd(item.subtotalMxn, dollarRate)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutlineSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MustardContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = item.product.emoji, fontSize = 22.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatMxnShort(item.subtotalMxn)} · ${formatUsd(subtotalUsd)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonPrimary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FilledTonalIconButton(
                    onClick = if (item.quantity <= 1) onRemove else onDecrement,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = CrimsonPrimaryContainer.copy(alpha = 0.7f),
                        contentColor = CrimsonPrimary,
                    ),
                    modifier = Modifier.testTag("cart_dec_${item.product.id}"),
                ) {
                    Icon(
                        imageVector = if (item.quantity <= 1) Icons.Rounded.DeleteOutline else Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cart_decrease_cd, item.product.name),
                        modifier = Modifier.size(18.dp),
                    )
                }

                Text(
                    text = item.quantity.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                FilledIconButton(
                    onClick = onIncrement,
                    enabled = canAddMore,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White,
                        disabledContainerColor = WarmOutlineSubtle,
                        disabledContentColor = SoldOutText,
                    ),
                    modifier = Modifier.testTag("cart_inc_${item.product.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cart_increase_cd, item.product.name),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuLoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CircularProgressIndicator(
                color = CrimsonPrimary,
                strokeWidth = 4.dp,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = stringResource(R.string.menu_loading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MenuEmptyState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Text(text = "🍔", fontSize = 54.sp)
            Text(
                text = stringResource(R.string.menu_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.menu_empty_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MenuErrorState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrimsonPrimaryContainer,
            modifier = Modifier.padding(24.dp),
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = CrimsonPrimary,
                    modifier = Modifier.size(34.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.menu_error_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = OnCrimsonPrimaryContainer,
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnCrimsonPrimaryContainer,
                    )
                }
            }
        }
    }
}
