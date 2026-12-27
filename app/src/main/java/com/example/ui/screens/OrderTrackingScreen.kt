package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KioskOrder
import com.example.data.OrderStatus
import com.example.data.convertMxnToUsd
import com.example.ui.TrackingScreenState
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonPrimaryContainer
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenContainer
import com.example.ui.theme.MustardContainer
import com.example.ui.theme.MustardSecondary
import com.example.ui.theme.OnCrimsonPrimaryContainer
import com.example.ui.theme.OnFreshGreenContainer
import com.example.ui.theme.OnMustardContainer
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueContainer
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WarmOutlineSubtle
import kotlinx.coroutines.delay

private const val AUTO_RESET_SECONDS = 25

@Composable
fun OrderTrackingScreen(
    trackingState: TrackingScreenState,
    dollarRate: Double,
    onTogglePauseAutoReset: () -> Unit,
    onNewOrder: () -> Unit,
) {
    BackHandler(onBack = onNewOrder)

    val order = trackingState.order
    val status = order?.parsedStatus ?: OrderStatus.PENDING
    val totalUsd = convertMxnToUsd(order?.total ?: 0.0, dollarRate)

    var secondsLeft by remember(trackingState.activeOrderId) { mutableIntStateOf(AUTO_RESET_SECONDS) }

    LaunchedEffect(trackingState.activeOrderId, trackingState.autoResetPaused) {
        if (trackingState.autoResetPaused) return@LaunchedEffect
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        onNewOrder()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        CreamBackground,
                        FreshGreenContainer.copy(alpha = 0.35f),
                        CreamBackground,
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(22.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar with countdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CrimsonPrimary)
                            .border(2.5.dp, MustardSecondary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.tracking_header),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrimsonPrimary,
                        )
                        Text(
                            text = stringResource(R.string.tracking_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Auto-reset timer chip + pause toggle
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CreamSurface,
                    border = BorderStroke(1.dp, WarmOutline),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (trackingState.autoResetPaused) {
                                "Temporizador pausado"
                            } else {
                                stringResource(R.string.tracking_auto_reset, secondsLeft)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(
                            onClick = onTogglePauseAutoReset,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("toggle_timer_button"),
                        ) {
                            Icon(
                                imageVector = if (trackingState.autoResetPaused) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                                contentDescription = null,
                                tint = CrimsonPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (trackingState.autoResetPaused) "Reanudar" else stringResource(R.string.tracking_keep_watching),
                                color = CrimsonPrimary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            if (!trackingState.autoResetPaused) {
                LinearProgressIndicator(
                    progress = { secondsLeft.toFloat() / AUTO_RESET_SECONDS.toFloat() },
                    color = FreshGreen,
                    trackColor = WarmOutlineSubtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                )
            }

            // Main Split Content
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // LEFT: Giant Order Number + Live Status Stepper
                Surface(
                    modifier = Modifier
                        .weight(1.18f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(30.dp),
                    color = CreamSurface,
                    border = BorderStroke(1.5.dp, WarmOutline),
                    shadowElevation = 5.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val (heroBg, heroFg, heroIcon) = statusVisuals(status)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(heroBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = heroIcon,
                                    contentDescription = null,
                                    tint = heroFg,
                                    modifier = Modifier.size(40.dp),
                                )
                            }

                            Text(
                                text = stringResource(R.string.tracking_order_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 1.sp,
                            )

                            Text(
                                text = stringResource(R.string.tracking_order_number, order?.orderNumber ?: 0),
                                style = MaterialTheme.typography.displayLarge,
                                color = CrimsonPrimary,
                                modifier = Modifier.testTag("order_number_text"),
                            )

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MustardContainer,
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.tracking_service_summary,
                                        order?.customerName ?: stringResource(R.string.default_customer_name),
                                        order?.tableName ?: stringResource(R.string.takeout_table_name),
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnMustardContainer,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                )
                            }
                        }

                        // Current live status callout
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = heroBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(statusLabelRes(status)),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = heroFg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("order_status_text"),
                                )
                                Text(
                                    text = stringResource(statusDescriptionRes(status)),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = heroFg.copy(alpha = 0.9f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        // Live 4-step progress tracker (hidden when CANCELLED)
                        if (status != OrderStatus.CANCELLED) {
                            OrderStatusStepper(currentStatus = status)
                        }
                    }
                }

                // RIGHT: Order Details + Big "Nuevo pedido" Button
                Surface(
                    modifier = Modifier
                        .weight(0.82f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(30.dp),
                    color = CreamSurface,
                    border = BorderStroke(1.5.dp, WarmOutline),
                    shadowElevation = 5.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Totals banner
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.tracking_total_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatMxn(order?.total ?: 0.0),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = CrimsonPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(R.string.price_usd_format, totalUsd),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (!order?.notes.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MustardContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.tracking_notes_prefix)} ${order?.notes.orEmpty()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnMustardContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.tracking_items_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(order?.items.orEmpty()) { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "${item.quantity}×",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CrimsonPrimary,
                                        )
                                        Text(text = item.emoji, fontSize = 20.sp)
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = formatMxnShort(item.unitPrice * item.quantity),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                HorizontalDivider(
                                    color = WarmOutlineSubtle,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }

                        if (trackingState.isListeningError != null) {
                            Text(
                                text = trackingState.isListeningError,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonPrimary,
                            )
                        }

                        Button(
                            onClick = onNewOrder,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonPrimary,
                                contentColor = Color.White,
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .testTag("new_order_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.tracking_new_order),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderStatusStepper(currentStatus: OrderStatus) {
    val steps = listOf(
        OrderStatus.PENDING to Icons.Rounded.HourglassTop,
        OrderStatus.PREPARING to Icons.Rounded.LocalFireDepartment,
        OrderStatus.READY to Icons.Rounded.NotificationsActive,
        OrderStatus.COMPLETED to Icons.Rounded.DoneAll,
    )
    val activeIndex = steps.indexOfFirst { it.first == currentStatus }.coerceAtLeast(0)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        steps.forEachIndexed { index, (stepStatus, icon) ->
            val reached = index <= activeIndex
            val isCurrent = index == activeIndex
            val circleColor by animateColorAsState(
                targetValue = when {
                    isCurrent -> CrimsonPrimary
                    reached -> FreshGreen
                    else -> WarmOutlineSubtle
                },
                label = "step_color",
            )
            val iconTint = if (reached) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 52.dp else 44.dp)
                        .clip(CircleShape)
                        .background(circleColor)
                        .then(
                            if (isCurrent) Modifier.border(3.dp, MustardSecondary, CircleShape) else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(if (isCurrent) 26.dp else 22.dp),
                    )
                }
                Text(
                    text = stringResource(statusLabelRes(stepStatus)),
                    style = if (isCurrent) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }

            if (index < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(0.45f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (index < activeIndex) FreshGreen else WarmOutlineSubtle),
                )
            }
        }
    }
}

private fun statusVisuals(status: OrderStatus): Triple<Color, Color, ImageVector> = when (status) {
    OrderStatus.PENDING -> Triple(StatusAmberContainer, StatusAmber, Icons.Rounded.HourglassTop)
    OrderStatus.PREPARING -> Triple(StatusBlueContainer, StatusBlue, Icons.Rounded.LocalFireDepartment)
    OrderStatus.READY -> Triple(FreshGreenContainer, FreshGreen, Icons.Rounded.NotificationsActive)
    OrderStatus.COMPLETED -> Triple(FreshGreenContainer, OnFreshGreenContainer, Icons.Rounded.CheckCircle)
    OrderStatus.CANCELLED -> Triple(CrimsonPrimaryContainer, OnCrimsonPrimaryContainer, Icons.Rounded.Cancel)
}

private fun statusLabelRes(status: OrderStatus): Int = when (status) {
    OrderStatus.PENDING -> R.string.status_pending
    OrderStatus.PREPARING -> R.string.status_preparing
    OrderStatus.READY -> R.string.status_ready
    OrderStatus.COMPLETED -> R.string.status_completed
    OrderStatus.CANCELLED -> R.string.status_cancelled
}

private fun statusDescriptionRes(status: OrderStatus): Int = when (status) {
    OrderStatus.PENDING -> R.string.status_pending_desc
    OrderStatus.PREPARING -> R.string.status_preparing_desc
    OrderStatus.READY -> R.string.status_ready_desc
    OrderStatus.COMPLETED -> R.string.status_completed_desc
    OrderStatus.CANCELLED -> R.string.status_cancelled_desc
}
