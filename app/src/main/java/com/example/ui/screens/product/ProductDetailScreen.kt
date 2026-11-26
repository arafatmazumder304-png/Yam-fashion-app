package com.example.ui.screens.product

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.model.Product
import com.example.domain.model.ProductReview
import com.example.domain.model.UiState
import com.example.ui.components.EditorialImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductGridSkeleton
import com.example.ui.components.colorSwatchForName
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    state: UiState<ProductDetailData>,
    selectedSize: String,
    selectedColor: String,
    isSubmitting: Boolean,
    feedback: String?,
    onClearFeedback: () -> Unit,
    onSelectSize: (String) -> Unit,
    onSelectColor: (String) -> Unit,
    onBack: () -> Unit,
    onAddToCart: (Product) -> Unit,
    onBuyNow: (Product) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onOpenProduct: (String) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showSizeGuide by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback)
            onClearFeedback()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (state is UiState.Success) {
                val product = state.data.product
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAddToCart(product) },
                            enabled = !isSubmitting && product.stockCount > 0,
                            shape = MaterialTheme.shapes.extraSmall,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("add_to_cart_button")
                        ) {
                            Text("ADD TO BAG", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { onBuyNow(product) },
                            enabled = !isSubmitting && product.stockCount > 0,
                            shape = MaterialTheme.shapes.extraSmall,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("buy_now_button")
                        ) {
                            Text(
                                text = if (product.stockCount > 0) "BUY NOW" else "SOLD OUT",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(innerPadding).padding(top = 24.dp))
            is UiState.Error -> ErrorStateView(message = state.message, modifier = Modifier.padding(innerPadding))
            is UiState.Success -> {
                val data = state.data
                val product = data.product
                val images = product.imageUrls.ifEmpty { listOf("drawable:img_hero_editorial") }
                val pagerState = rememberPagerState(pageCount = { images.size })

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Multi-image swipeable gallery
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.82f)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { idx ->
                                EditorialImage(
                                    imageSource = images[idx],
                                    contentDescription = "${product.title} view ${idx + 1}",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Floating Back & Wishlist Top Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                                        .testTag("product_detail_back")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                                IconButton(
                                    onClick = { onToggleWishlist(product, data.wishlisted) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                                        .testTag("product_detail_wishlist")
                                ) {
                                    Icon(
                                        imageVector = if (data.wishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Toggle Wishlist",
                                        tint = if (data.wishlisted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (images.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    repeat(images.size) { i ->
                                        Box(
                                            modifier = Modifier
                                                .size(if (pagerState.currentPage == i) 9.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (pagerState.currentPage == i) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Header, Price, Stock, Rating
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${product.brand.uppercase()} • ${product.categoryName.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", product.rating)} (${product.reviewCount})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = product.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "$${String.format(Locale.US, "%.2f", product.effectivePrice)}",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (product.hasDiscount) {
                                    Text(
                                        text = "$${String.format(Locale.US, "%.2f", product.originalPrice)}",
                                        style = MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.LineThrough),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = MaterialTheme.shapes.extraSmall
                                    ) {
                                        Text(
                                            text = "SAVE ${product.discountPercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when {
                                    product.stockCount <= 0 -> "Out of Stock"
                                    product.stockCount <= 5 -> "Low Stock — Only ${product.stockCount} remaining"
                                    else -> "In Stock (${product.stockCount} available)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (product.stockCount <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                            )

                            Spacer(modifier = Modifier.height(20.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(18.dp))

                            // Size Selector + Size Guide
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SELECT SIZE: $selectedSize",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                TextButton(
                                    onClick = { showSizeGuide = true },
                                    modifier = Modifier.testTag("size_guide_button")
                                ) {
                                    Icon(Icons.Outlined.Straighten, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("SIZE GUIDE", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                product.sizes.forEach { size ->
                                    val isSelected = size == selectedSize
                                    Surface(
                                        onClick = { onSelectSize(size) },
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .testTag("size_option_$size")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 18.dp)
                                        ) {
                                            Text(
                                                text = size,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                            // Color Selector
                            Text(
                                text = "COLOR: $selectedColor",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                product.colors.forEach { color ->
                                    val isSelected = color == selectedColor
                                    Surface(
                                        onClick = { onSelectColor(color) },
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .testTag("color_option_$color")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(colorSwatchForName(color))
                                                    .border(0.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(text = color, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(18.dp))

                            Text("ATELIER NOTES", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = product.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Customer Reviews Section
                    item {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Client Reviews (${data.reviews.size})",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            TextButton(
                                onClick = { showReviewDialog = true },
                                modifier = Modifier.testTag("write_review_button")
                            ) {
                                Icon(Icons.Outlined.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WRITE REVIEW", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        if (data.reviews.isEmpty()) {
                            Text(
                                text = "Be the first client to share styling and fit feedback on this piece.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        } else {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                data.reviews.take(5).forEach { review ->
                                    ReviewCard(review)
                                }
                            }
                        }
                    }

                    // Related Products
                    if (data.relatedProducts.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(26.dp))
                            Text(
                                text = "Complete the Look",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(data.relatedProducts, key = { it.id }) { related ->
                                    ProductCard(
                                        product = related,
                                        isWishlisted = false,
                                        onProductClick = onOpenProduct,
                                        onToggleWishlist = { onToggleWishlist(it, false) },
                                        modifier = Modifier.width(160.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (showSizeGuide) {
                    ModalBottomSheet(onDismissRequest = { showSizeGuide = false }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text("Yam Fashion Size Guide", style = MaterialTheme.typography.headlineMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Measurements shown in inches for tailored atelier fit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            val rows = listOf(
                                listOf("SIZE", "CHEST", "WAIST", "HIP"),
                                listOf("XS", "33–34\"", "26–27\"", "35–36\""),
                                listOf("S", "35–36\"", "28–29\"", "37–38\""),
                                listOf("M", "37–39\"", "30–32\"", "39–41\""),
                                listOf("L", "40–42\"", "33–35\"", "42–44\""),
                                listOf("XL", "43–45\"", "36–38\"", "45–47\"")
                            )
                            rows.forEachIndexed { idx, cols ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    cols.forEach { cell ->
                                        Text(
                                            text = cell,
                                            style = if (idx == 0) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }

                if (showReviewDialog) {
                    var reviewRating by remember { mutableIntStateOf(5) }
                    var reviewComment by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { showReviewDialog = false },
                        title = { Text("Share Your Fit Review") },
                        text = {
                            Column {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (1..5).forEach { star ->
                                        Icon(
                                            imageVector = if (star <= reviewRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "Rate $star stars",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clickable { reviewRating = star }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = reviewComment,
                                    onValueChange = { reviewComment = it },
                                    label = { Text("Comment on fabric, tailoring & fit") },
                                    minLines = 3,
                                    maxLines = 5,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    if (reviewComment.isNotBlank()) {
                                        onSubmitReview(reviewRating, reviewComment)
                                        showReviewDialog = false
                                    }
                                },
                                enabled = reviewComment.isNotBlank() && !isSubmitting
                            ) {
                                Text("PUBLISH")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showReviewDialog = false }) { Text("CANCEL") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(review: ProductReview) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(review.authorName, style = MaterialTheme.typography.titleSmall)
                    if (review.verifiedPurchase) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = "Verified client",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row {
                    repeat(review.rating.coerceIn(1, 5)) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = review.comment,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
