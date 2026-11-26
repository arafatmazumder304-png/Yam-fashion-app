package com.example.ui.screens.product

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreFlowError
import com.example.data.repository.CartWishlistRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.PreferencesRepository
import com.example.domain.model.Product
import com.example.domain.model.ProductReview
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

data class ProductDetailData(
    val product: Product,
    val reviews: List<ProductReview>,
    val relatedProducts: List<Product>,
    val wishlisted: Boolean
)

class ProductDetailViewModel(
    private val productId: String,
    private val currentUser: FirebaseUser,
    private val catalogRepository: CatalogRepository,
    private val cartWishlistRepository: CartWishlistRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _selectedSize = MutableStateFlow("")
    val selectedSize: StateFlow<String> = _selectedSize.asStateFlow()

    private val _selectedColor = MutableStateFlow("")
    val selectedColor: StateFlow<String> = _selectedColor.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.recordProductViewed(productId)
        }
    }

    val uiState: StateFlow<UiState<ProductDetailData>> = combine(
        catalogRepository.observeProduct(productId),
        catalogRepository.observeProductReviews(productId),
        catalogRepository.observeProducts(limitCount = 24),
        cartWishlistRepository.observeWishlist(currentUser.uid)
    ) { product, reviews, allProducts, wishlist ->
        if (product == null) {
            UiState.Error("This piece is no longer available in the catalog.")
        } else {
            if (_selectedSize.value.isBlank() && product.sizes.isNotEmpty()) {
                _selectedSize.value = product.sizes.first()
            }
            if (_selectedColor.value.isBlank() && product.colors.isNotEmpty()) {
                _selectedColor.value = product.colors.first()
            }
            val related = allProducts
                .filter { it.id != product.id && (it.categoryId == product.categoryId || it.brand == product.brand) }
                .take(6)
                .ifEmpty { allProducts.filter { it.id != product.id }.take(6) }

            UiState.Success(
                ProductDetailData(
                    product = product,
                    reviews = reviews,
                    relatedProducts = related,
                    wishlisted = wishlist.any { it.productId == product.id }
                )
            )
        }
    }.catch { error ->
        val root = unwrapFirestoreFlowError(error)
        Log.w("ProductDetailVM", "Failed to load product $productId", root)
        emit(UiState.Error(root.message ?: "Unable to load product details"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun selectSize(size: String) {
        _selectedSize.value = size
    }

    fun selectColor(color: String) {
        _selectedColor.value = color
    }

    fun addToCart(product: Product, onAdded: () -> Unit = {}) {
        val size = _selectedSize.value.ifBlank { product.sizes.firstOrNull() ?: "One Size" }
        val color = _selectedColor.value.ifBlank { product.colors.firstOrNull() ?: "Obsidian" }
        _isSubmitting.value = true
        viewModelScope.launch {
            val res = cartWishlistRepository.addToCart(product, size, color, 1)
            _isSubmitting.value = false
            res.onSuccess {
                _feedback.value = "Added to Shopping Bag"
                onAdded()
            }.onFailure {
                _feedback.value = it.localizedMessage ?: "Failed to add to bag"
            }
        }
    }

    fun toggleWishlist(product: Product, currentlySaved: Boolean) {
        viewModelScope.launch {
            cartWishlistRepository.toggleWishlist(product, currentlySaved)
                .onSuccess {
                    _feedback.value = if (currentlySaved) "Removed from Saved" else "Saved to Wishlist"
                }
                .onFailure {
                    _feedback.value = it.localizedMessage ?: "Wishlist update failed"
                }
        }
    }

    fun submitReview(rating: Int, comment: String) {
        _isSubmitting.value = true
        viewModelScope.launch {
            val res = catalogRepository.submitReview(productId, rating, comment)
            _isSubmitting.value = false
            res.onSuccess {
                _feedback.value = "Thank you — your review is live."
            }.onFailure {
                _feedback.value = it.localizedMessage ?: "Could not publish review"
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
