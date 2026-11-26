package com.example.ui.screens.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.UiState
import com.example.ui.components.AtelierTopBar
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductGridSkeleton
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun OrdersScreen(
    state: UiState<List<Order>>,
    onBack: () -> Unit,
    onOpenOrder: (String) -> Unit
) {
    Scaffold(
        topBar = {
            Column {
                AtelierTopBar(title = "My Orders", onBack = onBack)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(innerPadding).padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = state.message, modifier = Modifier.padding(innerPadding))
            is UiState.Success -> {
                val orders = state.data
                if (orders.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "No Orders Yet",
                        subtitle = "Your completed orders and shipment tracking will appear here.",
                        modifier = Modifier.padding(innerPadding)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(orders, key = { it.id }) { order ->
                            OrderSummaryCard(order = order, onClick = { onOpenOrder(order.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(order: Order, onClick: () -> Unit) {
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }
    val dateLabel = order.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"
    val status = order.orderStatusEnum

    Surface(
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(order.orderNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                OrderStatusBadge(status)
            }
            Text(
                text = "$dateLabel • ${order.items.sumOf { it.quantity }} piece(s) • ${order.paymentMethodEnum.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.paymentStatusEnum.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = "$${String.format(Locale.US, "%.2f", order.totalAmount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    val bg = when (status) {
        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
        OrderStatus.CANCELLED, OrderStatus.RETURNED -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    }
    val fg = when (status) {
        OrderStatus.CANCELLED, OrderStatus.RETURNED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(color = bg, shape = MaterialTheme.shapes.extraSmall) {
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OrderDetailScreen(
    state: UiState<Order>,
    actionMessage: String?,
    onClearMessage: () -> Unit,
    onCancelOrder: (String, String) -> Unit,
    onRequestReturn: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showReturnDialog by remember { mutableStateOf(false) }

    LaunchedEffect(actionMessage) {
        if (actionMessage != null) {
            snackbarHostState.showSnackbar(actionMessage)
            onClearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                AtelierTopBar(title = "Order Details", onBack = onBack)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(innerPadding).padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = state.message, modifier = Modifier.padding(innerPadding))
            is UiState.Success -> {
                val order = state.data
                val status = order.orderStatusEnum

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(order.orderNumber, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "${order.paymentMethodEnum.label} • ${order.paymentStatusEnum.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        OrderStatusBadge(status)
                    }

                    // Order Timeline
                    if (status.stepIndex >= 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("SHIPMENT TIMELINE", style = MaterialTheme.typography.labelLarge)
                                val steps = listOf(
                                    OrderStatus.PENDING,
                                    OrderStatus.CONFIRMED,
                                    OrderStatus.PROCESSING,
                                    OrderStatus.SHIPPED,
                                    OrderStatus.OUT_FOR_DELIVERY,
                                    OrderStatus.DELIVERED
                                )
                                steps.forEach { step ->
                                    val reached = status.stepIndex >= step.stepIndex
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (reached) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outline
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = step.label,
                                            style = if (reached) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                                            color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (order.trackingNote.isNotBlank()) {
                                    HorizontalDivider()
                                    Text(order.trackingNote, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    } else if (order.cancelReason.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Reason: ${order.cancelReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Delivery Info
                    Surface(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("DELIVERY ADDRESS", style = MaterialTheme.typography.labelMedium)
                            Text("${order.customerName} • ${order.phone}", style = MaterialTheme.typography.titleSmall)
                            Text("${order.streetAddress}, ${order.city}, ${order.district}", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Items
                    Text("ITEMS (${order.items.size})", style = MaterialTheme.typography.labelLarge)
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditorialImage(
                                imageSource = item.imageUrl,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .size(width = 64.dp, height = 82.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Size: ${item.size} • Color: ${item.color} • Qty: ${item.quantity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$${String.format(Locale.US, "%.2f", item.unitPrice * item.quantity)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }

                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Paid / Due", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("$${String.format(Locale.US, "%.2f", order.totalAmount)}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }

                    // Actions
                    if (status == OrderStatus.PENDING || status == OrderStatus.CONFIRMED) {
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            shape = MaterialTheme.shapes.extraSmall,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cancel_order_button")
                        ) {
                            Text("CANCEL ORDER", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                        }
                    } else if (status == OrderStatus.DELIVERED && !order.returnRequested) {
                        OutlinedButton(
                            onClick = { showReturnDialog = true },
                            shape = MaterialTheme.shapes.extraSmall,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("request_return_button")
                        ) {
                            Text("REQUEST RETURN", style = MaterialTheme.typography.labelLarge)
                        }
                    } else if (order.returnRequested) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Return Requested: ${order.returnReason}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (showCancelDialog) {
                    var reason by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { showCancelDialog = false },
                        title = { Text("Cancel Order ${order.orderNumber}?") },
                        text = {
                            OutlinedTextField(
                                value = reason,
                                onValueChange = { reason = it },
                                label = { Text("Reason for cancellation") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    onCancelOrder(order.id, reason)
                                    showCancelDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("CONFIRM CANCEL") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCancelDialog = false }) { Text("KEEP ORDER") }
                        }
                    )
                }

                if (showReturnDialog) {
                    var reason by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { showReturnDialog = false },
                        title = { Text("Request Return") },
                        text = {
                            OutlinedTextField(
                                value = reason,
                                onValueChange = { reason = it },
                                label = { Text("Describe fit or item issue") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                onRequestReturn(order.id, reason)
                                showReturnDialog = false
                            }) { Text("SUBMIT RETURN") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showReturnDialog = false }) { Text("CLOSE") }
                        }
                    )
                }
            }
        }
    }
}
