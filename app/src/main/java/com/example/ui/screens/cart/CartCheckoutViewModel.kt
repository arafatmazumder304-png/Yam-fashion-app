package com.example.ui.screens.cart

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreFlowError
import com.example.data.repository.CartWishlistRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.OrderRepository
import com.example.data.repository.UserRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.CartItem
import com.example.domain.model.Coupon
import com.example.domain.model.DeliveryAddress
import com.example.domain.model.Order
import com.example.domain.model.PaymentMethod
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
import java.util.UUID

data class CartTotals(
    val items: List<CartItem>,
    val subtotal: Double,
    val discountAmount: Double,
    val deliveryFee: Double,
    val totalPayable: Double,
    val appliedCoupon: Coupon?,
    val settings: AppSettings,
    val savedAddresses: List<DeliveryAddress>
)

class CartCheckoutViewModel(
    private val currentUser: FirebaseUser,
    private val cartWishlistRepository: CartWishlistRepository,
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon: StateFlow<Coupon?> = _appliedCoupon.asStateFlow()

    private val _couponFeedback = MutableStateFlow<String?>(null)
    val couponFeedback: StateFlow<String?> = _couponFeedback.asStateFlow()

    private val _isPlacingOrder = MutableStateFlow(false)
    val isPlacingOrder: StateFlow<Boolean> = _isPlacingOrder.asStateFlow()

    private val _checkoutError = MutableStateFlow<String?>(null)
    val checkoutError: StateFlow<String?> = _checkoutError.asStateFlow()

    private val _confirmedOrder = MutableStateFlow<Order?>(null)
    val confirmedOrder: StateFlow<Order?> = _confirmedOrder.asStateFlow()

    private var currentCheckoutKey: String = UUID.randomUUID().toString().replace("-", "").take(24)

    val cartState: StateFlow<UiState<CartTotals>> = combine(
        cartWishlistRepository.observeCart(currentUser.uid),
        catalogRepository.observeAppSettings(),
        userRepository.observeAddresses(currentUser.uid),
        _appliedCoupon
    ) { items, settings, addresses, coupon ->
        val subtotal = items.sumOf { it.lineTotal }
        val discount = coupon?.calculateDiscount(subtotal) ?: 0.0
        val afterDiscount = (subtotal - discount).coerceAtLeast(0.0)
        val delivery = if (items.isEmpty() || afterDiscount >= settings.freeShippingThreshold) 0.0 else settings.deliveryFee
        val total = (afterDiscount + delivery).coerceAtLeast(0.0)

        UiState.Success(
            CartTotals(
                items = items,
                subtotal = subtotal,
                discountAmount = discount,
                deliveryFee = delivery,
                totalPayable = total,
                appliedCoupon = coupon,
                settings = settings,
                savedAddresses = addresses
            )
        ) as UiState<CartTotals>
    }.catch { error ->
        val root = unwrapFirestoreFlowError(error)
        Log.w("CartVM", "Failed to observe cart", root)
        emit(UiState.Error(root.message ?: "Failed to load bag"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun updateQuantity(cartItemId: String, quantity: Int) {
        viewModelScope.launch {
            cartWishlistRepository.updateCartQuantity(cartItemId, quantity)
        }
    }

    fun removeItem(cartItemId: String) {
        viewModelScope.launch {
            cartWishlistRepository.removeFromCart(cartItemId)
        }
    }

    fun applyCoupon(code: String, subtotal: Double) {
        viewModelScope.launch {
            _couponFeedback.value = null
            orderRepository.validateCoupon(code, subtotal)
                .onSuccess { coupon ->
                    _appliedCoupon.value = coupon
                    _couponFeedback.value = "Applied ${coupon.code}: ${coupon.description}"
                }
                .onFailure {
                    _couponFeedback.value = it.localizedMessage ?: "Invalid coupon code"
                }
        }
    }

    fun removeCoupon() {
        _appliedCoupon.value = null
        _couponFeedback.value = null
    }

    fun placeOrder(
        customerName: String,
        phone: String,
        streetAddress: String,
        city: String,
        district: String,
        deliveryInstructions: String,
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod,
        paymentReference: String
    ) {
        if (_isPlacingOrder.value) return
        _isPlacingOrder.value = true
        _checkoutError.value = null
        viewModelScope.launch {
            val result = orderRepository.placeOrder(
                customerName = customerName,
                phone = phone,
                streetAddress = streetAddress,
                city = city,
                district = district,
                deliveryInstructions = deliveryInstructions,
                cartItems = cartItems,
                couponCode = _appliedCoupon.value?.code,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                idempotencyKey = currentCheckoutKey
            )
            _isPlacingOrder.value = false
            result.onSuccess { order ->
                _appliedCoupon.value = null
                _confirmedOrder.value = order
                currentCheckoutKey = UUID.randomUUID().toString().replace("-", "").take(24)
            }.onFailure { err ->
                _checkoutError.value = err.localizedMessage ?: "Failed to submit order"
            }
        }
    }

    fun clearConfirmedOrder() {
        _confirmedOrder.value = null
    }

    fun clearCheckoutError() {
        _checkoutError.value = null
    }
}
