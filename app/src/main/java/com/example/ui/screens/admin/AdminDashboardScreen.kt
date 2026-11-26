package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.Banner
import com.example.domain.model.Category
import com.example.domain.model.Coupon
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentStatus
import com.example.domain.model.Product
import com.example.domain.model.UiState
import com.example.ui.components.AtelierTopBar
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductGridSkeleton
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    state: UiState<AdminDashboardData>,
    feedback: String?,
    onClearFeedback: () -> Unit,
    onInitializeCatalog: () -> Unit,
    onSaveProduct: (Product) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onUpdateOrderStatus: (Order, OrderStatus, PaymentStatus, String) -> Unit,
    onSaveCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSaveBanner: (Banner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Catalog", "Orders", "Marketing", "Customers")

    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback)
            onClearFeedback()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                AtelierTopBar(title = "Admin Atelier", onBack = onBack)
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 12.dp
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label.uppercase(), style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("admin_tab_${label.lowercase()}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(innerPadding).padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = state.message, modifier = Modifier.padding(innerPadding))
            is UiState.Success -> {
                val data = state.data
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (selectedTab) {
                        0 -> AdminOverviewTab(data = data, onInitializeCatalog = onInitializeCatalog)
                        1 -> AdminCatalogTab(
                            data = data,
                            onSaveProduct = onSaveProduct,
                            onDeleteProduct = onDeleteProduct,
                            onSaveCategory = onSaveCategory,
                            onDeleteCategory = onDeleteCategory
                        )
                        2 -> AdminOrdersTab(
                            orders = data.orders,
                            onUpdateOrderStatus = onUpdateOrderStatus
                        )
                        3 -> AdminMarketingTab(
                            data = data,
                            onSaveCoupon = onSaveCoupon,
                            onDeleteCoupon = onDeleteCoupon,
                            onSaveBanner = onSaveBanner,
                            onDeleteBanner = onDeleteBanner,
                            onSaveSettings = onSaveSettings
                        )
                        4 -> AdminCustomersTab(data = data)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    data: AdminDashboardData,
    onInitializeCatalog: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (data.products.isEmpty()) {
            item {
                Button(
                    onClick = onInitializeCatalog,
                    shape = MaterialTheme.shapes.extraSmall,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                    Text("  PUBLISH INITIAL ATELIER CATALOG", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // KPI Grid
        item {
            Text("EXECUTIVE METRICS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(
                        title = "TOTAL REVENUE",
                        value = "$${String.format(Locale.US, "%.2f", data.totalRevenue)}",
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        title = "TOTAL ORDERS",
                        value = data.orders.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(
                        title = "PENDING ORDERS",
                        value = data.pendingOrderCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        title = "CUSTOMERS",
                        value = data.customers.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(
                        title = "ACTIVE PRODUCTS",
                        value = data.products.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        title = "CATEGORIES",
                        value = data.categories.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Sales Analytics by Order Status
        item {
            Surface(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("REVENUE & FULFILLMENT BREAKDOWN", style = MaterialTheme.typography.labelLarge)
                    val totalOrdersFloat = data.orders.size.coerceAtLeast(1).toFloat()
                    OrderStatus.entries.forEach { st ->
                        val matching = data.orders.filter { it.orderStatusEnum == st }
                        if (matching.isNotEmpty() || st == OrderStatus.PENDING || st == OrderStatus.DELIVERED) {
                            val ratio = matching.size / totalOrdersFloat
                            val rev = matching.sumOf { it.totalAmount }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${st.label} (${matching.size})", style = MaterialTheme.typography.bodySmall)
                                    Text("$${String.format(Locale.US, "%.0f", rev)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                }
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Best-Selling Products
        item {
            Text("BEST-SELLING PRODUCTS", style = MaterialTheme.typography.labelLarge)
        }
        items(data.bestSellers, key = { "best_${it.id}" }) { prod ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.title, style = MaterialTheme.typography.titleSmall)
                        Text("${prod.categoryName} • ${prod.salesCount} sold • Stock: ${prod.stockCount}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = "$${String.format(Locale.US, "%.0f", prod.effectivePrice * prod.salesCount)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        // Low-Stock Alerts
        if (data.lowStockProducts.isNotEmpty()) {
            item {
                Text("LOW INVENTORY ALERTS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
            }
            items(data.lowStockProducts, key = { "low_${it.id}" }) { prod ->
                Surface(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(prod.title, style = MaterialTheme.typography.bodyMedium)
                        Text("${prod.stockCount} left", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun AdminCustomersTab(data: AdminDashboardData) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("REGISTERED CLIENTS (${data.customers.size})", style = MaterialTheme.typography.labelLarge)
        }
        items(data.customers, key = { it.id }) { customer ->
            val customerOrders = data.orders.filter { it.userId == customer.userId }
            val spent = customerOrders.sumOf { it.totalAmount }
            Surface(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(customer.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(customer.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (customer.phone.isNotBlank()) {
                            Text(customer.phone, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${customerOrders.size} order(s)", style = MaterialTheme.typography.labelSmall)
                        Text("$${String.format(Locale.US, "%.0f", spent)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}
