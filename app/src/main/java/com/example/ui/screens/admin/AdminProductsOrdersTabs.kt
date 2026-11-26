package com.example.ui.screens.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.domain.model.Category
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentStatus
import com.example.domain.model.Product
import com.example.ui.components.EditorialImage
import com.example.ui.screens.orders.OrderStatusBadge
import java.util.Locale

@Composable
fun AdminCatalogTab(
    data: AdminDashboardData,
    onSaveProduct: (Product) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Categories Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CATEGORIES (${data.categories.size})", style = MaterialTheme.typography.labelLarge)
                TextButton(
                    onClick = { editingCategory = Category(sortOrder = data.categories.size + 1) },
                    modifier = Modifier.testTag("admin_add_category")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" NEW CATEGORY", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        items(data.categories, key = { "cat_${it.id}" }) { cat ->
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
                        Text(cat.name, style = MaterialTheme.typography.titleSmall)
                        Text("Slug: ${cat.slug} • Order: ${cat.sortOrder}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row {
                        IconButton(onClick = { editingCategory = cat }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit category")
                        }
                        IconButton(onClick = { onDeleteCategory(cat.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete category")
                        }
                    }
                }
            }
        }

        // Products Section
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PRODUCTS & INVENTORY (${data.products.size})", style = MaterialTheme.typography.labelLarge)
                Button(
                    onClick = {
                        val firstCat = data.categories.firstOrNull()
                        editingProduct = Product(
                            categoryId = firstCat?.id ?: "cat_women",
                            categoryName = firstCat?.name ?: "Women",
                            imageUrls = listOf("drawable:img_hero_editorial"),
                            sizes = listOf("S", "M", "L"),
                            colors = listOf("Obsidian", "Ivory"),
                            stockCount = 15,
                            newArrival = true
                        )
                    },
                    shape = MaterialTheme.shapes.extraSmall,
                    modifier = Modifier.testTag("admin_add_product")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" ADD PIECE", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        items(data.products, key = { "prod_${it.id}" }) { prod ->
            Surface(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialImage(
                        imageSource = prod.imageUrls.firstOrNull().orEmpty(),
                        contentDescription = prod.title,
                        modifier = Modifier.size(width = 56.dp, height = 72.dp).clip(MaterialTheme.shapes.extraSmall)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${prod.categoryName} • $${String.format(Locale.US, "%.0f", prod.effectivePrice)} • Stock: ${prod.stockCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { editingProduct = prod }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit product")
                    }
                    IconButton(onClick = { onDeleteProduct(prod.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete product")
                    }
                }
            }
        }
    }

    if (editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct!!,
            categories = data.categories,
            onDismiss = { editingProduct = null },
            onSave = {
                onSaveProduct(it)
                editingProduct = null
            }
        )
    }

    if (editingCategory != null) {
        CategoryEditorDialog(
            initial = editingCategory!!,
            onDismiss = { editingCategory = null },
            onSave = {
                onSaveCategory(it)
                editingCategory = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductEditorDialog(
    initial: Product,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var brand by remember { mutableStateOf(initial.brand) }
    var description by remember { mutableStateOf(initial.description) }
    var selectedCategoryId by remember { mutableStateOf(initial.categoryId) }
    var selectedCategoryName by remember { mutableStateOf(initial.categoryName) }
    var origPriceText by remember { mutableStateOf(if (initial.originalPrice > 0) initial.originalPrice.toString() else "160.0") }
    var discPriceText by remember { mutableStateOf(if (initial.discountedPrice > 0) initial.discountedPrice.toString() else "135.0") }
    var stockText by remember { mutableStateOf(initial.stockCount.toString()) }
    var sizesText by remember { mutableStateOf(initial.sizes.joinToString(", ")) }
    var colorsText by remember { mutableStateOf(initial.colors.joinToString(", ")) }
    var imagesText by remember { mutableStateOf(initial.imageUrls.joinToString(", ")) }
    var featured by remember { mutableStateOf(initial.featured) }
    var trending by remember { mutableStateOf(initial.trending) }
    var newArrival by remember { mutableStateOf(initial.newArrival) }
    var flashSale by remember { mutableStateOf(initial.flashSale) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val current = imagesText.split(",").map { it.trim() }.filter { it.isNotBlank() }
            imagesText = (current + uris.map { it.toString() }).distinct().joinToString(", ")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Create Product" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Product Name") }, singleLine = true)
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2)

                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = {
                                selectedCategoryId = cat.id
                                selectedCategoryName = cat.name
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = origPriceText, onValueChange = { origPriceText = it }, label = { Text("Original $") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = discPriceText, onValueChange = { discPriceText = it }, label = { Text("Sale $") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text("Stock Count") }, singleLine = true)
                OutlinedTextField(value = sizesText, onValueChange = { sizesText = it }, label = { Text("Sizes (comma separated)") })
                OutlinedTextField(value = colorsText, onValueChange = { colorsText = it }, label = { Text("Colors (comma separated)") })
                OutlinedTextField(value = imagesText, onValueChange = { imagesText = it }, label = { Text("Image URLs / Drawables") })
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("  PICK DEVICE PHOTOS")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured", style = MaterialTheme.typography.bodySmall)
                    Checkbox(checked = trending, onCheckedChange = { trending = it })
                    Text("Trending", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = newArrival, onCheckedChange = { newArrival = it })
                    Text("New Arrival", style = MaterialTheme.typography.bodySmall)
                    Checkbox(checked = flashSale, onCheckedChange = { flashSale = it })
                    Text("Flash Sale", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val orig = origPriceText.toDoubleOrNull() ?: 100.0
                val disc = (discPriceText.toDoubleOrNull() ?: orig).coerceAtMost(orig)
                val stock = stockText.toIntOrNull() ?: 10
                val sizes = sizesText.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("M") }
                val colors = colorsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("Obsidian") }
                val imgs = imagesText.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("drawable:img_hero_editorial") }
                onSave(
                    initial.copy(
                        title = title,
                        brand = brand,
                        description = description,
                        categoryId = selectedCategoryId,
                        categoryName = selectedCategoryName,
                        originalPrice = orig,
                        discountedPrice = disc,
                        stockCount = stock,
                        sizes = sizes,
                        colors = colors,
                        imageUrls = imgs,
                        featured = featured,
                        trending = trending,
                        newArrival = newArrival,
                        flashSale = flashSale
                    )
                )
            }) { Text("SAVE") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

@Composable
private fun CategoryEditorDialog(
    initial: Category,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var imageKey by remember { mutableStateOf(initial.imageKey.ifBlank { "drawable:img_collection_women" }) }
    var sortOrder by remember { mutableStateOf(initial.sortOrder.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                OutlinedTextField(value = imageKey, onValueChange = { imageKey = it }, label = { Text("Image Key or URL") })
                OutlinedTextField(value = sortOrder, onValueChange = { sortOrder = it }, label = { Text("Sort Order") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            slug = name.trim().lowercase().replace(" ", "-"),
                            imageKey = imageKey,
                            sortOrder = sortOrder.toIntOrNull() ?: 1
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("SAVE") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOrdersTab(
    orders: List<Order>,
    onUpdateOrderStatus: (Order, OrderStatus, PaymentStatus, String) -> Unit
) {
    var editingOrder by remember { mutableStateOf<Order?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("ALL ORDERS (${orders.size})", style = MaterialTheme.typography.labelLarge)
        }
        items(orders, key = { it.id }) { order ->
            Surface(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingOrder = order }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                        OrderStatusBadge(order.orderStatusEnum)
                    }
                    Text(
                        text = "${order.city}, ${order.district} • ${order.paymentMethodEnum.label} (${order.paymentStatusEnum.label})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (order.paymentReference.isNotBlank()) {
                        Text("Tx Ref: ${order.paymentReference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${order.items.sumOf { it.quantity }} piece(s)", style = MaterialTheme.typography.bodySmall)
                        Text("$${String.format(Locale.US, "%.2f", order.totalAmount)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }

    if (editingOrder != null) {
        val ord = editingOrder!!
        var status by remember { mutableStateOf(ord.orderStatusEnum) }
        var paymentStatus by remember { mutableStateOf(ord.paymentStatusEnum) }
        var note by remember { mutableStateOf(ord.trackingNote) }

        AlertDialog(
            onDismissRequest = { editingOrder = null },
            title = { Text("Manage ${ord.orderNumber}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Order Status", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrderStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    HorizontalDivider()
                    Text("Payment Verification", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentStatus.entries.forEach { ps ->
                            FilterChip(
                                selected = paymentStatus == ps,
                                onClick = { paymentStatus = ps },
                                label = { Text(ps.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Customer Tracking Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateOrderStatus(ord, status, paymentStatus, note)
                    editingOrder = null
                }) { Text("UPDATE") }
            },
            dismissButton = {
                TextButton(onClick = { editingOrder = null }) { Text("CLOSE") }
            }
        )
    }
}
