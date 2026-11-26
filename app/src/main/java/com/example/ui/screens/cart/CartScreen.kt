package com.example.ui.screens.cart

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.domain.model.CartItem
import com.example.domain.model.UiState
import com.example.ui.components.AtelierTopBar
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductGridSkeleton
import java.util.Locale

@Composable
fun CartScreen(
    state: UiState<CartTotals>,
    couponFeedback: String?,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onApplyCoupon: (String, Double) -> Unit,
    onRemoveCoupon: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onExploreCatalog: () -> Unit,
    onProceedToCheckout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var couponInput by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        AtelierTopBar(title = "Shopping Bag")
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = state.message)
            is UiState.Success -> {
                val data = state.data
                if (data.items.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.ShoppingBag,
                        title = "Your Bag Is Empty",
                        subtitle = "Explore our curated seasonal tailoring, merino knits, and leather goods.",
                        actionLabel = "Explore Atelier",
                        onAction = onExploreCatalog
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Free shipping threshold progress banner
                            item {
                                val remaining = (data.settings.freeShippingThreshold - (data.subtotal - data.discountAmount)).coerceAtLeast(0.0)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (remaining <= 0.0) {
                                            "Complimentary express atelier delivery unlocked."
                                        } else {
                                            "Add $${String.format(Locale.US, "%.0f", remaining)} more for complimentary delivery."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            items(data.items, key = { it.id }) { item ->
                                CartLineRow(
                                    item = item,
                                    onOpenProduct = { onOpenProduct(item.productId) },
                                    onDecrement = { onUpdateQuantity(item.id, item.quantity - 1) },
                                    onIncrement = { onUpdateQuantity(item.id, item.quantity + 1) },
                                    onRemove = { onRemoveItem(item.id) }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }

                            // Coupon Box
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("PROMO CODE", style = MaterialTheme.typography.labelLarge)
                                    if (data.appliedCoupon != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Outlined.LocalOffer,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.tertiary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "${data.appliedCoupon.code} (-$${String.format(Locale.US, "%.2f", data.discountAmount)})",
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                }
                                                TextButton(onClick = onRemoveCoupon) {
                                                    Text("REMOVE", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = couponInput,
                                                onValueChange = { couponInput = it.uppercase() },
                                                placeholder = { Text("Try NOIR15") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("coupon_code_input")
                                            )
                                            OutlinedButton(
                                                onClick = { onApplyCoupon(couponInput, data.subtotal) },
                                                shape = MaterialTheme.shapes.extraSmall,
                                                modifier = Modifier
                                                    .height(54.dp)
                                                    .testTag("apply_coupon_button")
                                            ) {
                                                Text("APPLY", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                    if (!couponFeedback.isNullOrBlank()) {
                                        Text(
                                            text = couponFeedback,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                        }

                        // Totals Footer
                        Surface(
                            tonalElevation = 2.dp,
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SummaryPriceRow("Subtotal", data.subtotal)
                                if (data.discountAmount > 0.0) {
                                    SummaryPriceRow("Coupon Discount", -data.discountAmount)
                                }
                                SummaryPriceRow(
                                    label = "Delivery",
                                    amount = data.deliveryFee,
                                    freeIfZero = true
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("TOTAL PAYABLE", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "$${String.format(Locale.US, "%.2f", data.totalPayable)}",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = onProceedToCheckout,
                                    shape = MaterialTheme.shapes.extraSmall,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("proceed_to_checkout_button")
                                ) {
                                    Text("PROCEED TO CHECKOUT", style = MaterialTheme.typography.labelLarge)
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
private fun CartLineRow(
    item: CartItem,
    onOpenProduct: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EditorialImage(
            imageSource = item.productImage,
            contentDescription = item.productTitle,
            modifier = Modifier
                .size(width = 86.dp, height = 112.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onOpenProduct)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = item.productTitle,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("remove_cart_${item.id}")
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove item",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "Size: ${item.selectedSize}  •  Color: ${item.selectedColor}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(MaterialTheme.shapes.extraSmall)
                ) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = item.quantity.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(
                        onClick = onIncrement,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Increase quantity", modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = "$${String.format(Locale.US, "%.2f", item.lineTotal)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun SummaryPriceRow(
    label: String,
    amount: Double,
    freeIfZero: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val formatted = when {
            freeIfZero && amount == 0.0 -> "Complimentary"
            amount < 0.0 -> "-$${String.format(Locale.US, "%.2f", kotlin.math.abs(amount))}"
            else -> "$${String.format(Locale.US, "%.2f", amount)}"
        }
        Text(
            text = formatted,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = if (amount < 0.0 || (freeIfZero && amount == 0.0)) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
        )
    }
}
