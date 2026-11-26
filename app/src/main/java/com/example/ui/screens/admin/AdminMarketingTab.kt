package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.Banner
import com.example.domain.model.Coupon
import com.example.domain.model.CouponDiscountType

@Composable
fun AdminMarketingTab(
    data: AdminDashboardData,
    onSaveCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSaveBanner: (Banner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onSaveSettings: (AppSettings) -> Unit
) {
    var editingCoupon by remember { mutableStateOf<Coupon?>(null) }
    var editingBanner by remember { mutableStateOf<Banner?>(null) }

    var deliveryFee by remember(data.settings) { mutableStateOf(data.settings.deliveryFee.toString()) }
    var freeThreshold by remember(data.settings) { mutableStateOf(data.settings.freeShippingThreshold.toString()) }
    var flashTitle by remember(data.settings) { mutableStateOf(data.settings.flashSaleTitle) }
    var flashActive by remember(data.settings) { mutableStateOf(data.settings.flashSaleActive) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Coupons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DISCOUNT COUPONS (${data.coupons.size})", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { editingCoupon = Coupon(discountValue = 10.0, minOrderAmount = 50.0) }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" NEW COUPON", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        items(data.coupons, key = { "coup_${it.id}" }) { coupon ->
            Surface(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(coupon.code, style = MaterialTheme.typography.titleSmall)
                        Text(coupon.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteCoupon(coupon.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete coupon")
                    }
                }
            }
        }

        // Banners
        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PROMOTIONAL BANNERS (${data.banners.size})", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { editingBanner = Banner(imageUrl = "drawable:img_hero_editorial", sortOrder = data.banners.size + 1) }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" NEW BANNER", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        items(data.banners, key = { "ban_${it.id}" }) { banner ->
            Surface(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(banner.title, style = MaterialTheme.typography.titleSmall)
                        Text(banner.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteBanner(banner.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete banner")
                    }
                }
            }
        }

        // Storefront Settings
        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))
            Text("STOREFRONT SETTINGS", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deliveryFee,
                        onValueChange = { deliveryFee = it },
                        label = { Text("Delivery Fee ($)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = freeThreshold,
                        onValueChange = { freeThreshold = it },
                        label = { Text("Free Shipping Min ($)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = flashTitle,
                    onValueChange = { flashTitle = it },
                    label = { Text("Flash Sale Campaign Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Flash Sale Active", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = flashActive, onCheckedChange = { flashActive = it })
                }
                Button(
                    onClick = {
                        onSaveSettings(
                            data.settings.copy(
                                deliveryFee = deliveryFee.toDoubleOrNull() ?: 8.0,
                                freeShippingThreshold = freeThreshold.toDoubleOrNull() ?: 150.0,
                                flashSaleTitle = flashTitle,
                                flashSaleActive = flashActive
                            )
                        )
                    },
                    shape = MaterialTheme.shapes.extraSmall,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("SAVE STOREFRONT SETTINGS", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (editingCoupon != null) {
        var code by remember { mutableStateOf(editingCoupon!!.code) }
        var desc by remember { mutableStateOf(editingCoupon!!.description) }
        var type by remember { mutableStateOf(CouponDiscountType.fromRaw(editingCoupon!!.discountType)) }
        var discountVal by remember { mutableStateOf(editingCoupon!!.discountValue.toString()) }
        var minOrder by remember { mutableStateOf(editingCoupon!!.minOrderAmount.toString()) }

        AlertDialog(
            onDismissRequest = { editingCoupon = null },
            title = { Text("Create Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Coupon Code") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CouponDiscountType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    OutlinedTextField(value = discountVal, onValueChange = { discountVal = it }, label = { Text("Discount Value") }, singleLine = true)
                    OutlinedTextField(value = minOrder, onValueChange = { minOrder = it }, label = { Text("Min Order ($)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCoupon(
                            editingCoupon!!.copy(
                                code = code,
                                description = desc,
                                discountType = type.name,
                                discountValue = discountVal.toDoubleOrNull() ?: 10.0,
                                minOrderAmount = minOrder.toDoubleOrNull() ?: 0.0
                            )
                        )
                        editingCoupon = null
                    },
                    enabled = code.length >= 2
                ) { Text("SAVE") }
            },
            dismissButton = { TextButton(onClick = { editingCoupon = null }) { Text("CANCEL") } }
        )
    }

    if (editingBanner != null) {
        var title by remember { mutableStateOf(editingBanner!!.title) }
        var subtitle by remember { mutableStateOf(editingBanner!!.subtitle) }
        var badge by remember { mutableStateOf(editingBanner!!.badgeText) }
        var imageUrl by remember { mutableStateOf(editingBanner!!.imageUrl) }

        AlertDialog(
            onDismissRequest = { editingBanner = null },
            title = { Text("New Promotional Banner") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") })
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") })
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Badge Text") }, singleLine = true)
                    OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Image URL or Drawable") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBanner(
                            editingBanner!!.copy(
                                title = title,
                                subtitle = subtitle,
                                badgeText = badge,
                                imageUrl = imageUrl
                            )
                        )
                        editingBanner = null
                    },
                    enabled = title.length >= 2
                ) { Text("SAVE") }
            },
            dismissButton = { TextButton(onClick = { editingBanner = null }) { Text("CANCEL") } }
        )
    }
}
