package com.example.ui.screens.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.SeedCatalogData
import com.example.data.firebase.unwrapFirestoreFlowError
import com.example.data.repository.CartWishlistRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.UserRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.Banner
import com.example.domain.model.Category
import com.example.domain.model.Product
import com.example.domain.model.UiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeFeedData(
    val banners: List<Banner>,
    val categories: List<Category>,
    val allProducts: List<Product>,
    val flashSaleProducts: List<Product>,
    val newArrivals: List<Product>,
    val trendingProducts: List<Product>,
    val bestSellers: List<Product>,
    val featuredProducts: List<Product>,
    val recommendedProducts: List<Product>,
    val recentlyViewedProducts: List<Product>,
    val wishlistProductIds: Set<String>,
    val settings: AppSettings,
    val unreadNotificationsCount: Int
)

class HomeViewModel(
    private val db: FirebaseFirestore,
    private val currentUser: FirebaseUser,
    private val catalogRepository: CatalogRepository,
    private val cartWishlistRepository: CartWishlistRepository,
    private val userRepository: UserRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    init {
        viewModelScope.launch {
            userRepository.ensureProfileInitialized(currentUser)
            val admin = userRepository.isUserAdmin(currentUser)
            _isAdmin.value = admin
            if (admin) {
                SeedCatalogData.seedStorefrontIfEmpty(db)
            }
        }
    }

    private val catalogBundleFlow = combine(
        catalogRepository.observeBanners(),
        catalogRepository.observeCategories(),
        catalogRepository.observeProducts(limitCount = 60),
        catalogRepository.observeAppSettings()
    ) { banners, categories, products, settings ->
        CatalogBundle(banners, categories, products, settings)
    }

    private val userBundleFlow = combine(
        cartWishlistRepository.observeWishlist(currentUser.uid),
        preferencesRepository.recentlyViewedIds,
        userRepository.observeNotifications(currentUser.uid)
    ) { wishlist, recentIds, notifications ->
        UserBundle(
            wishlistIds = wishlist.map { it.productId }.toSet(),
            recentIds = recentIds,
            unreadCount = notifications.count { !it.read }
        )
    }

    val homeState: StateFlow<UiState<HomeFeedData>> = combine(
        catalogBundleFlow,
        userBundleFlow
    ) { catalog, user ->
        val products = catalog.products
        val byId = products.associateBy { it.id }
        val recentlyViewed = user.recentIds.mapNotNull { byId[it] }

        val favoriteCategories = products
            .filter { it.id in user.wishlistIds || it.id in user.recentIds }
            .map { it.categoryId }
            .toSet()

        val recommended = if (favoriteCategories.isNotEmpty()) {
            products.filter { it.categoryId in favoriteCategories && it.id !in user.wishlistIds }
                .ifEmpty { products.sortedByDescending { it.rating } }
        } else {
            products.sortedByDescending { it.rating }
        }.take(8)

        val data = HomeFeedData(
            banners = catalog.banners,
            categories = catalog.categories,
            allProducts = products,
            flashSaleProducts = products.filter { it.flashSale || it.hasDiscount }.take(8),
            newArrivals = products.filter { it.newArrival }.ifEmpty { products }.take(8),
            trendingProducts = products.filter { it.trending }.ifEmpty { products }.take(6),
            bestSellers = products.sortedByDescending { it.salesCount }.take(8),
            featuredProducts = products.filter { it.featured }.ifEmpty { products }.take(6),
            recommendedProducts = recommended,
            recentlyViewedProducts = recentlyViewed,
            wishlistProductIds = user.wishlistIds,
            settings = catalog.settings,
            unreadNotificationsCount = user.unreadCount
        )
        UiState.Success(data) as UiState<HomeFeedData>
    }.catch { error ->
        val root = unwrapFirestoreFlowError(error)
        Log.w("HomeVM", "Failed to observe home feed", root)
        emit(UiState.Error(root.message ?: "Failed to load Yam Fashion catalog"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun toggleWishlist(product: Product, currentlySaved: Boolean) {
        viewModelScope.launch {
            cartWishlistRepository.toggleWishlist(product, currentlySaved)
                .onSuccess {
                    _actionMessage.value = if (currentlySaved) "Removed from Saved" else "Saved to Wishlist"
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Failed to update wishlist"
                }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    private data class CatalogBundle(
        val banners: List<Banner>,
        val categories: List<Category>,
        val products: List<Product>,
        val settings: AppSettings
    )

    private data class UserBundle(
        val wishlistIds: Set<String>,
        val recentIds: List<String>,
        val unreadCount: Int
    )
}
