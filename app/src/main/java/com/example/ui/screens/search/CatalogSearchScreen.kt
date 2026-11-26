package com.example.ui.screens.search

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.model.Product
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductGridSkeleton

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CatalogSearchScreen(
    state: UiState<CatalogScreenData>,
    isWideScreen: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onUpdateFilter: ((CatalogFilterState) -> CatalogFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
    onLoadMore: (Product?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current

    Column(modifier = modifier.fillMaxSize()) {
        // Search Input Bar
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = "CATALOG & DISCOVERY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
            Spacer(modifier = Modifier.height(6.dp))
            val currentQuery = (state as? UiState.Success)?.data?.filter?.query.orEmpty()
            OutlinedTextField(
                value = currentQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search coats, linen, merino, bags...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (currentQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        onSubmitSearch(currentQuery)
                        keyboard?.hide()
                    }
                ),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input")
            )
        }

        when (state) {
            is UiState.Loading -> ProductGridSkeleton()
            is UiState.Error -> ErrorStateView(message = state.message)
            is UiState.Success -> {
                val data = state.data

                // Live suggestions or recent search history
                if (data.suggestions.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(data.suggestions) { suggestion ->
                            Surface(
                                onClick = {
                                    onSubmitSearch(suggestion)
                                    keyboard?.hide()
                                },
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else if (data.filter.query.isBlank() && data.searchHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(data.searchHistory) { term ->
                                    Surface(
                                        onClick = { onSubmitSearch(term) },
                                        shape = MaterialTheme.shapes.extraSmall,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        TextButton(onClick = onClearHistory) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Category Chips + Filter / Sort Controls
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = data.filter.selectedCategoryId == null && !data.filter.onlyNewArrivals && !data.filter.onlySale,
                            onClick = {
                                onUpdateFilter { it.copy(selectedCategoryId = null, onlyNewArrivals = false, onlySale = false) }
                            },
                            label = { Text("All") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = data.filter.onlyNewArrivals,
                            onClick = {
                                onUpdateFilter { it.copy(onlyNewArrivals = !it.onlyNewArrivals) }
                            },
                            label = { Text("New Arrivals") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = data.filter.onlySale,
                            onClick = {
                                onUpdateFilter { it.copy(onlySale = !it.onlySale) }
                            },
                            label = { Text("Sale") }
                        )
                    }
                    items(data.categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = data.filter.selectedCategoryId == cat.id,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(selectedCategoryId = if (it.selectedCategoryId == cat.id) null else cat.id)
                                }
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${data.products.size} PIECES",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showFilterSheet = true },
                            shape = MaterialTheme.shapes.extraSmall,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("open_filters_button")
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("FILTER", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { showSortSheet = true },
                            shape = MaterialTheme.shapes.extraSmall,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("open_sort_button")
                        ) {
                            Icon(Icons.Outlined.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SORT", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                if (data.products.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.Search,
                        title = "No Matching Pieces",
                        subtitle = "Try adjusting your price range, size, color, or search terms.",
                        actionLabel = "Reset Filters",
                        onAction = onResetFilters
                    )
                } else {
                    val columns = if (isWideScreen) 3 else 2
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(data.products, key = { it.id }) { product ->
                            val isSaved = product.id in data.wishlistIds
                            ProductCard(
                                product = product,
                                isWishlisted = isSaved,
                                onProductClick = onOpenProduct,
                                onToggleWishlist = { onToggleWishlist(it, isSaved) }
                            )
                        }
                        if (data.hasMorePages) {
                            item(span = { GridItemSpan(columns) }) {
                                OutlinedButton(
                                    onClick = { onLoadMore(data.products.lastOrNull()) },
                                    shape = MaterialTheme.shapes.extraSmall,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("LOAD MORE PIECES", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                if (showFilterSheet) {
                    ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Refine Selection", style = MaterialTheme.typography.headlineMedium)
                                TextButton(onClick = { onResetFilters() }) {
                                    Text("RESET", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))

                            // Price range
                            Text(
                                text = "Price Range: $${data.filter.minPrice.toInt()} – $${data.filter.maxPrice.toInt()}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            RangeSlider(
                                value = data.filter.minPrice..data.filter.maxPrice,
                                onValueChange = { range ->
                                    onUpdateFilter { it.copy(minPrice = range.start, maxPrice = range.endInclusive) }
                                },
                                valueRange = 0f..500f
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            Text("Size", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                data.availableSizes.forEach { size ->
                                    FilterChip(
                                        selected = data.filter.selectedSize == size,
                                        onClick = {
                                            onUpdateFilter {
                                                it.copy(selectedSize = if (it.selectedSize == size) null else size)
                                            }
                                        },
                                        label = { Text(size) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text("Color Palette", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                data.availableColors.forEach { color ->
                                    FilterChip(
                                        selected = data.filter.selectedColor == color,
                                        onClick = {
                                            onUpdateFilter {
                                                it.copy(selectedColor = if (it.selectedColor == color) null else color)
                                            }
                                        },
                                        label = { Text(color) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text("Brand / Atelier", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                data.availableBrands.forEach { brand ->
                                    FilterChip(
                                        selected = data.filter.selectedBrand == brand,
                                        onClick = {
                                            onUpdateFilter {
                                                it.copy(selectedBrand = if (it.selectedBrand == brand) null else brand)
                                            }
                                        },
                                        label = { Text(brand) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))
                            Button(
                                onClick = { showFilterSheet = false },
                                shape = MaterialTheme.shapes.extraSmall,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("APPLY FILTERS", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }

                if (showSortSheet) {
                    ModalBottomSheet(onDismissRequest = { showSortSheet = false }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text("Sort By", style = MaterialTheme.typography.headlineMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            ProductSortOption.entries.forEach { option ->
                                val selected = data.filter.sortOption == option
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onUpdateFilter { it.copy(sortOption = option) }
                                            showSortSheet = false
                                        }
                                        .padding(vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selected) {
                                        Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}
