package com.example.ui.screens.cart

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Order
import com.example.domain.model.PaymentMethod
import com.example.domain.model.UiState
import com.example.ui.components.AtelierTopBar
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductGridSkeleton
import java.util.Locale

@Composable
fun CheckoutScreen(
    cartState: UiState<CartTotals>,
    defaultUserName: String,
    couponFeedback: String?,
    isPlacingOrder: Boolean,
    checkoutError: String?,
    confirmedOrder: Order?,
    onApplyCoupon: (String, Double) -> Unit,
    onPlaceOrder: (
        customerName: String,
        phone: String,
        streetAddress: String,
        city: String,
        district: String,
        deliveryInstructions: String,
        paymentMethod: PaymentMethod,
        paymentReference: String
    ) -> Unit,
    onBack: () -> Unit,
    onTrackConfirmedOrder: (String) -> Unit,
    onContinueShopping: () -> Unit
) {
    if (confirmedOrder != null) {
        OrderConfirmedView(
            order = confirmedOrder,
            onTrackOrder = { onTrackConfirmedOrder(confirmedOrder.id) },
            onContinueShopping = onContinueShopping
        )
        return
    }

    var currentStep by remember { mutableIntStateOf(0) } // 0 = Shipping, 1 = Payment, 2 = Review
    var customerName by remember { mutableStateOf(defaultUserName) }
    var phone by remember { mutableStateOf("") }
    var streetAddress by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var couponCode by remember { mutableStateOf("") }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.COD) }
    var paymentReference by remember { mutableStateOf("") }
    var stepValidationError by remember { mutableStateOf<String?>(null) }

    val cartData = (cartState as? UiState.Success)?.data
    LaunchedEffect(cartData?.savedAddresses) {
        val defaultAddr = cartData?.savedAddresses?.firstOrNull { it.defaultAddress }
            ?: cartData?.savedAddresses?.firstOrNull()
        if (defaultAddr != null && streetAddress.isBlank()) {
            customerName = defaultAddr.recipientName
            phone = defaultAddr.phone
            streetAddress = defaultAddr.streetAddress
            city = defaultAddr.city
            district = defaultAddr.district
            instructions = defaultAddr.instructions
        }
    }

    Scaffold(
        topBar = {
            Column {
                AtelierTopBar(
                    title = "Checkout",
                    onBack = {
                        if (currentStep > 0) currentStep -= 1 else onBack()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        when (cartState) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(innerPadding).padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = cartState.message, modifier = Modifier.padding(innerPadding))
            is UiState.Success -> {
                val data = cartState.data
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                    ) {
                        // Stepper Indicator
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("1. Delivery", "2. Payment", "3. Confirm").forEachIndexed { idx, label ->
                                val active = idx == currentStep
                                val completed = idx < currentStep
                                Surface(
                                    color = when {
                                        active -> MaterialTheme.colorScheme.primary
                                        completed -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = MaterialTheme.shapes.extraSmall,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (currentStep) {
                                0 -> {
                                    if (data.savedAddresses.isNotEmpty()) {
                                        Text("SAVED ADDRESSES", style = MaterialTheme.typography.labelMedium)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(data.savedAddresses, key = { it.id }) { addr ->
                                                FilterChip(
                                                    selected = streetAddress == addr.streetAddress && city == addr.city,
                                                    onClick = {
                                                        customerName = addr.recipientName
                                                        phone = addr.phone
                                                        streetAddress = addr.streetAddress
                                                        city = addr.city
                                                        district = addr.district
                                                        instructions = addr.instructions
                                                    },
                                                    label = { Text("${addr.label} • ${addr.city}") }
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = customerName,
                                        onValueChange = { customerName = it },
                                        label = { Text("Recipient Full Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
                                    )
                                    OutlinedTextField(
                                        value = phone,
                                        onValueChange = { phone = it },
                                        label = { Text("Phone Number") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
                                    )
                                    OutlinedTextField(
                                        value = streetAddress,
                                        onValueChange = { streetAddress = it },
                                        label = { Text("Full Street Address & Apartment") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = city,
                                            onValueChange = { city = it },
                                            label = { Text("City") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("checkout_city_input")
                                        )
                                        OutlinedTextField(
                                            value = district,
                                            onValueChange = { district = it },
                                            label = { Text("District") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("checkout_district_input")
                                        )
                                    }
                                    OutlinedTextField(
                                        value = instructions,
                                        onValueChange = { instructions = it },
                                        label = { Text("Delivery Instructions (Optional)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                1 -> {
                                    Text("DISCOUNT COUPON", style = MaterialTheme.typography.labelLarge)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = couponCode,
                                            onValueChange = { couponCode = it.uppercase() },
                                            placeholder = { Text("NOIR15 or ATELIER25") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = { onApplyCoupon(couponCode, data.subtotal) },
                                            shape = MaterialTheme.shapes.extraSmall,
                                            modifier = Modifier.height(54.dp)
                                        ) {
                                            Text("APPLY", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    if (!couponFeedback.isNullOrBlank()) {
                                        Text(
                                            text = couponFeedback,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("PAYMENT METHOD", style = MaterialTheme.typography.labelLarge)
                                    PaymentMethod.entries.forEach { method ->
                                        val isSelected = selectedPayment == method
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedPayment = method }
                                                .testTag("payment_method_${method.name}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = { selectedPayment = method }
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(method.label, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        text = method.subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (selectedPayment.requiresOnlineVerification) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "Server-Verified Gateway Architecture",
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                }
                                                Text(
                                                    text = "${selectedPayment.label} transactions are never auto-approved client-side. Submit your payment transaction ID below; status stays Awaiting Verification until confirmed by your backend webhook / admin.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                OutlinedTextField(
                                                    value = paymentReference,
                                                    onValueChange = { paymentReference = it },
                                                    label = { Text("${selectedPayment.label} Transaction ID / Ref") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth().testTag("payment_reference_input")
                                                )
                                            }
                                        }
                                    }
                                }

                                2 -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Outlined.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("SHIP TO", style = MaterialTheme.typography.labelMedium)
                                            }
                                            Text("$customerName • $phone", style = MaterialTheme.typography.titleSmall)
                                            Text("$streetAddress, $city, $district", style = MaterialTheme.typography.bodySmall)
                                            if (instructions.isNotBlank()) {
                                                Text("Note: $instructions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }

                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("PAYMENT", style = MaterialTheme.typography.labelMedium)
                                            }
                                            Text(selectedPayment.label, style = MaterialTheme.typography.titleSmall)
                                            if (selectedPayment.requiresOnlineVerification) {
                                                Text(
                                                    text = "Ref: $paymentReference (Awaiting Server Verification)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                    }

                                    Text("ORDER SUMMARY (${data.items.sumOf { it.quantity }} ITEMS)", style = MaterialTheme.typography.labelLarge)
                                    data.items.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${item.quantity}x ${item.productTitle} (${item.selectedSize}, ${item.selectedColor})",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "$${String.format(Locale.US, "%.2f", item.lineTotal)}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    }
                                    HorizontalDivider()
                                    SummaryPriceRow("Subtotal", data.subtotal)
                                    if (data.discountAmount > 0.0) {
                                        SummaryPriceRow("Discount", -data.discountAmount)
                                    }
                                    SummaryPriceRow("Delivery", data.deliveryFee, freeIfZero = true)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("FINAL PAYABLE", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            text = "$${String.format(Locale.US, "%.2f", data.totalPayable)}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }

                            val activeError = stepValidationError ?: checkoutError
                            if (!activeError.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = activeError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (currentStep > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            stepValidationError = null
                                            currentStep -= 1
                                        },
                                        shape = MaterialTheme.shapes.extraSmall,
                                        modifier = Modifier.weight(0.4f).height(50.dp)
                                    ) {
                                        Text("BACK", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                Button(
                                    onClick = {
                                        stepValidationError = null
                                        when (currentStep) {
                                            0 -> {
                                                if (customerName.trim().length < 2 || phone.trim().length < 5 ||
                                                    streetAddress.trim().length < 3 || city.isBlank() || district.isBlank()
                                                ) {
                                                    stepValidationError = "Please complete name, phone, street address, city, and district."
                                                } else {
                                                    currentStep = 1
                                                }
                                            }
                                            1 -> {
                                                if (selectedPayment.requiresOnlineVerification && paymentReference.trim().length < 4) {
                                                    stepValidationError = "Enter a valid ${selectedPayment.label} transaction reference."
                                                } else {
                                                    currentStep = 2
                                                }
                                            }
                                            2 -> {
                                                onPlaceOrder(
                                                    customerName,
                                                    phone,
                                                    streetAddress,
                                                    city,
                                                    district,
                                                    instructions,
                                                    selectedPayment,
                                                    paymentReference
                                                )
                                            }
                                        }
                                    },
                                    enabled = !isPlacingOrder && data.items.isNotEmpty(),
                                    shape = MaterialTheme.shapes.extraSmall,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("checkout_primary_cta")
                                ) {
                                    if (isPlacingOrder) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text(
                                            text = when (currentStep) {
                                                0 -> "CONTINUE TO PAYMENT"
                                                1 -> "REVIEW ORDER"
                                                else -> "CONFIRM ORDER • $${String.format(Locale.US, "%.2f", data.totalPayable)}"
                                            },
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderConfirmedView(
    order: Order,
    onTrackOrder: () -> Unit,
    onContinueShopping: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = "Order Confirmed",
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text("Order Placed", style = MaterialTheme.typography.displayMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Order ${order.orderNumber}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.tertiary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Total: $${String.format(Locale.US, "%.2f", order.totalAmount)} • ${order.paymentMethodEnum.label} (${order.paymentStatusEnum.label})",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onTrackOrder,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("track_confirmed_order")
        ) {
            Text("TRACK ORDER", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onContinueShopping,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("CONTINUE SHOPPING", style = MaterialTheme.typography.labelLarge)
        }
    }
}
