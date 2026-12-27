package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TakeoutDining
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.KioskRepository
import com.example.data.ServiceType
import com.example.ui.CheckoutFormState
import com.example.ui.KioskCartSnapshot
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonPrimaryContainer
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.MustardContainer
import com.example.ui.theme.MustardSecondary
import com.example.ui.theme.OnCrimsonPrimaryContainer
import com.example.ui.theme.OnMustardContainer
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WarmOutlineSubtle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckoutDialog(
    formState: CheckoutFormState,
    cartSnapshot: KioskCartSnapshot,
    tableCount: Int,
    onDismiss: () -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onServiceTypeChange: (ServiceType) -> Unit,
    onTableSelect: (Int) -> Unit,
    onNotesChange: (String) -> Unit,
    onConfirmOrder: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !formState.isSubmitting,
            dismissOnClickOutside = !formState.isSubmitting,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 960.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, WarmOutline),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.checkout_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrimsonPrimary,
                        )
                        Text(
                            text = stringResource(R.string.checkout_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        enabled = !formState.isSubmitting,
                        modifier = Modifier.testTag("checkout_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = WarmOutlineSubtle)
                Spacer(modifier = Modifier.height(16.dp))

                // Split Body
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    // LEFT: Form Fields
                    Column(
                        modifier = Modifier
                            .weight(1.25f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Customer Name
                        OutlinedTextField(
                            value = formState.customerName,
                            onValueChange = onCustomerNameChange,
                            enabled = !formState.isSubmitting,
                            singleLine = true,
                            label = { Text(stringResource(R.string.checkout_name_label)) },
                            placeholder = { Text(stringResource(R.string.checkout_name_placeholder)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = CrimsonPrimary,
                                )
                            },
                            supportingText = {
                                Text(
                                    stringResource(
                                        R.string.checkout_name_helper,
                                        formState.customerName.length,
                                    )
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CrimsonPrimary,
                                unfocusedBorderColor = WarmOutline,
                                focusedLabelColor = CrimsonPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input"),
                        )

                        // Service Type
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.checkout_service_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ServiceOptionCard(
                                    title = stringResource(R.string.checkout_service_dine_in),
                                    icon = Icons.Rounded.Restaurant,
                                    selected = formState.serviceType == ServiceType.DINE_IN,
                                    enabled = !formState.isSubmitting && tableCount > 0,
                                    onClick = { onServiceTypeChange(ServiceType.DINE_IN) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("service_dine_in_button"),
                                )

                                ServiceOptionCard(
                                    title = stringResource(R.string.checkout_service_takeout),
                                    icon = Icons.Rounded.TakeoutDining,
                                    selected = formState.serviceType == ServiceType.TAKEOUT,
                                    enabled = !formState.isSubmitting,
                                    onClick = { onServiceTypeChange(ServiceType.TAKEOUT) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("service_takeout_button"),
                                )
                            }

                            if (tableCount <= 0) {
                                Text(
                                    text = stringResource(R.string.checkout_no_tables),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Table Selector Grid when Dine-In
                        if (formState.serviceType == ServiceType.DINE_IN && tableCount > 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.checkout_table_label),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    (1..tableCount).forEach { tableNum ->
                                        val isSelected = formState.selectedTable == tableNum
                                        Surface(
                                            onClick = { onTableSelect(tableNum) },
                                            enabled = !formState.isSubmitting,
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) MustardSecondary else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) OnMustardContainer else WarmOutline,
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .widthIn(min = 96.dp)
                                                .testTag("table_chip_$tableNum"),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.checkout_table_item, tableNum),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isSelected) OnMustardContainer else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Preparation Notes
                        OutlinedTextField(
                            value = formState.notes,
                            onValueChange = onNotesChange,
                            enabled = !formState.isSubmitting,
                            minLines = 2,
                            maxLines = 3,
                            label = { Text(stringResource(R.string.checkout_notes_label)) },
                            placeholder = { Text(stringResource(R.string.checkout_notes_placeholder)) },
                            supportingText = {
                                Text(
                                    stringResource(
                                        R.string.checkout_notes_helper,
                                        formState.notes.length,
                                    )
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CrimsonPrimary,
                                unfocusedBorderColor = WarmOutline,
                                focusedLabelColor = CrimsonPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_notes_input"),
                        )
                    }

                    // RIGHT: Summary & Actions
                    Surface(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(0.95f),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, WarmOutline),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.checkout_summary_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f, fill = true)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(cartSnapshot.items, key = { it.product.id }) { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = "${item.quantity}×",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CrimsonPrimary,
                                            )
                                            Text(text = item.product.emoji, fontSize = 18.sp)
                                            Text(
                                                text = item.product.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formatMxnShort(item.subtotalMxn),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = WarmOutline)

                            // Selected service & customer preview pill
                            val previewName = formState.customerName.trim()
                                .take(KioskRepository.MAX_CUSTOMER_NAME_LENGTH)
                                .ifBlank { stringResource(R.string.default_customer_name) }
                            val previewPlace = if (formState.serviceType == ServiceType.DINE_IN && tableCount > 0) {
                                stringResource(R.string.checkout_table_item, formState.selectedTable)
                            } else {
                                stringResource(R.string.takeout_table_name)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MustardContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "$previewName  •  $previewPlace",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OnMustardContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Text(
                                    text = stringResource(R.string.cart_total),
                                    style = MaterialTheme.typography.titleLarge,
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

                            if (formState.errorMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CrimsonPrimaryContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = CrimsonPrimary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = formState.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnCrimsonPrimaryContainer,
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = onConfirmOrder,
                                enabled = !formState.isSubmitting && cartSnapshot.items.isNotEmpty(),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FreshGreen,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("confirm_order_button"),
                            ) {
                                if (formState.isSubmitting) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.checkout_sending),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.checkout_confirm_button),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onDismiss,
                                enabled = !formState.isSubmitting,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("checkout_cancel_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.action_cancel),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceOptionCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = when {
            !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            selected -> CrimsonPrimaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.2.dp,
            color = if (selected) CrimsonPrimary else WarmOutline,
        ),
        modifier = modifier.heightIn(min = 64.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        color = if (selected) CrimsonPrimary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) OnCrimsonPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
