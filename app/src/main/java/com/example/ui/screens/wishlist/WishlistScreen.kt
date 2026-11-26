package com.example.ui.screens.wishlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Product
import com.example.domain.model.UiState
import com.example.domain.model.WishlistItem
import com.example.ui.components.AtelierTopBar
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductGridSkeleton
import java.util.Locale

@Composable
fun WishlistScreen(
    state: UiState<List<WishlistItem>>,
    onOpenProduct: (String) -> Unit,
    onRemoveWishlist: (Product) -> Unit,
    onExploreCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        AtelierTopBar(title = "Saved Wardrobe")
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = state.message)
            is UiState.Success -> {
                val items = state.data
                if (items.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = "Nothing Saved Yet",
                        subtitle = "Tap the heart on any garment or accessory to curate your personal wishlist.",
                        actionLabel = "Discover Pieces",
                        onAction = onExploreCatalog
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items, key = { it.productId }) { item ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenProduct(item.productId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EditorialImage(
                                        imageSource = item.productImage,
                                        contentDescription = item.productTitle,
                                        modifier = Modifier
                                            .size(width = 78.dp, height = 98.dp)
                                            .clip(MaterialTheme.shapes.extraSmall)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.categoryName.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(item.productTitle, style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "$${String.format(Locale.US, "%.2f", item.price)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onRemoveWishlist(
                                                Product(
                                                    id = item.productId,
                                                    title = item.productTitle
                                                )
                                            )
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove from wishlist"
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
