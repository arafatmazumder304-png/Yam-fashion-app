package com.example.ui.screens.search

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreFlowError
import com.example.data.repository.CartWishlistRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.PreferencesRepository
import com.example.domain.model.Category
import com.example.domain.model.Product
import com.example.domain.model.UiState
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ProductSortOption(val label: String) {
    NEWEST("Newest Arrivals"),
    POPULARITY("Most Popular"),
    PRICE_ASC("Price: Low to High"),
    PRICE_DESC("Price: High to Low")
}

data class CatalogFilterState(
    val query: String = "",
    val selectedCategoryId: String? = null,
    val onlyNewArrivals: Boolean = false,
    val onlySale: Boolean = false,
    val selectedSize: String? = null,
    val selectedColor: String? = null,
    val selectedBrand: String? = null,
    val minPrice: Float = 0f,
    val maxPrice: Float = 500f,
    val sortOption: ProductSortOption = ProductSortOption.NEWEST
)

data class CatalogScreenData(
    val products: List<Product>,
    val categories: List<Category>,
    val availableBrands: List<String>,
    val availableSizes: List<String>,
    val availableColors: List<String>,
    val wishlistIds: Set<String>,
    val searchHistory: List<String>,
    val suggestions: List<String>,
    val filter: CatalogFilterState,
    val hasMorePages: Boolean
)

class CatalogSearchViewModel(
    private val currentUser: FirebaseUser,
    private val catalogRepository: CatalogRepository,
    private val cartWishlistRepository: CartWishlistRepository,
    private val preferencesRepository: PreferencesRepository,
    initialCategoryId: String? = null,
    initialFilterTag: String? = null
) : ViewModel() {

    private val _filter = MutableStateFlow(
        CatalogFilterState(
            selectedCategoryId = initialCategoryId,
            onlyNewArrivals = initialFilterTag == "NEW",
            onlySale = initialFilterTag == "SALE",
            sortOption = if (initialFilterTag == "BEST") ProductSortOption.POPULARITY else ProductSortOption.NEWEST
        )
    )
    val filter: StateFlow<CatalogFilterState> = _filter.asStateFlow()

    private val _pagedExtras = MutableStateFlow<List<Product>>(emptyList())
    private val _hasMore = MutableStateFlow(true)

    fun applyRoutePreset(categoryId: String?, filterTag: String?) {
        _filter.value = CatalogFilterState(
            selectedCategoryId = categoryId,
            onlyNewArrivals = filterTag == "NEW",
            onlySale = filterTag == "SALE",
            sortOption = if (filterTag == "BEST") ProductSortOption.POPULARITY else ProductSortOption.NEWEST
        )
    }

    val uiState: StateFlow<UiState<CatalogScreenData>> = combine(
        catalogRepository.observeProducts(limitCount = 40),
        catalogRepository.observeCategories(),
        cartWishlistRepository.observeWishlist(currentUser.uid),
        preferencesRepository.searchHistory,
        combine(_filter, _pagedExtras, _hasMore) { f, e, m -> Triple(f, e, m) }
    ) { liveProducts, categories, wishlist, history, (filterState, extraPages, hasMore) ->
        val allProducts = (liveProducts + extraPages).distinctBy { it.id }
        val wishlistIds = wishlist.map { it.productId }.toSet()

        val brands = allProducts.map { it.brand }.filter { it.isNotBlank() }.distinct().sorted()
        val sizes = allProducts.flatMap { it.sizes }.distinct()
        val colors = allProducts.flatMap { it.colors }.distinct()

        val q = filterState.query.trim().lowercase()
        val suggestions = if (q.isNotEmpty()) {
            (allProducts.map { it.title } + allProducts.map { it.brand } + categories.map { it.name })
                .distinct()
                .filter { it.lowercase().contains(q) && !it.equals(filterState.query.trim(), ignoreCase = true) }
                .take(5)
        } else emptyList()

        val filtered = allProducts.filter { product ->
            val matchesQuery = q.isEmpty() ||
                product.title.lowercase().contains(q) ||
                product.brand.lowercase().contains(q) ||
                product.categoryName.lowercase().contains(q) ||
                product.description.lowercase().contains(q)

            val matchesCategory = filterState.selectedCategoryId == null ||
                product.categoryId == filterState.selectedCategoryId

            val matchesNew = !filterState.onlyNewArrivals || product.newArrival
            val matchesSale = !filterState.onlySale || product.hasDiscount || product.flashSale

            val matchesSize = filterState.selectedSize == null ||
                product.sizes.any { it.equals(filterState.selectedSize, ignoreCase = true) }

            val matchesColor = filterState.selectedColor == null ||
                product.colors.any { it.equals(filterState.selectedColor, ignoreCase = true) }

            val matchesBrand = filterState.selectedBrand == null ||
                product.brand.equals(filterState.selectedBrand, ignoreCase = true)

            val price = product.effectivePrice
            val matchesPrice = price >= filterState.minPrice && price <= filterState.maxPrice

            matchesQuery && matchesCategory && matchesNew && matchesSale &&
                matchesSize && matchesColor && matchesBrand && matchesPrice
        }.let { list ->
            when (filterState.sortOption) {
                ProductSortOption.NEWEST -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                ProductSortOption.POPULARITY -> list.sortedByDescending { it.salesCount }
                ProductSortOption.PRICE_ASC -> list.sortedBy { it.effectivePrice }
                ProductSortOption.PRICE_DESC -> list.sortedByDescending { it.effectivePrice }
            }
        }

        UiState.Success(
            CatalogScreenData(
                products = filtered,
                categories = categories,
                availableBrands = brands,
                availableSizes = sizes,
                availableColors = colors,
                wishlistIds = wishlistIds,
                searchHistory = history,
                suggestions = suggestions,
                filter = filterState,
                hasMorePages = hasMore && liveProducts.size >= 40
            )
        ) as UiState<CatalogScreenData>
    }.catch { error ->
        val root = unwrapFirestoreFlowError(error)
        Log.w("CatalogVM", "Error observing catalog", root)
        emit(UiState.Error(root.message ?: "Unable to load catalog"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun updateQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun submitSearch(query: String) {
        _filter.value = _filter.value.copy(query = query)
        viewModelScope.launch { preferencesRepository.addSearchQuery(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { preferencesRepository.clearSearchHistory() }
    }

    fun updateFilter(transform: (CatalogFilterState) -> CatalogFilterState) {
        _filter.value = transform(_filter.value)
    }

    fun resetFilters() {
        _filter.value = CatalogFilterState()
    }

    fun toggleWishlist(product: Product, saved: Boolean) {
        viewModelScope.launch {
            cartWishlistRepository.toggleWishlist(product, saved)
        }
    }

    fun loadMore(lastProduct: Product?) {
        val ts = lastProduct?.createdAt ?: return
        viewModelScope.launch {
            catalogRepository.fetchProductsPage(ts, pageSize = 20).onSuccess { next ->
                if (next.isEmpty()) {
                    _hasMore.value = false
                } else {
                    _pagedExtras.value = (_pagedExtras.value + next).distinctBy { it.id }
                }
            }
        }
    }
}
