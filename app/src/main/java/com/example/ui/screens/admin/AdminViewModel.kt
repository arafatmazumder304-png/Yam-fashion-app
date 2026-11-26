package com.example.ui.screens.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreFlowError
import com.example.data.repository.AdminRepository
import com.example.data.repository.CatalogRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.Banner
import com.example.domain.model.Category
import com.example.domain.model.Coupon
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentStatus
import com.example.domain.model.Product
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminDashboardData(
    val products: List<Product>,
    val categories: List<Category>,
    val orders: List<Order>,
    val customers: List<UserProfile>,
    val coupons: List<Coupon>,
    val banners: List<Banner>,
    val settings: AppSettings,
    val totalRevenue: Double,
    val pendingOrderCount: Int,
    val bestSellers: List<Product>,
    val lowStockProducts: List<Product>
)

class AdminViewModel(
    private val adminRepository: AdminRepository,
    catalogRepository: CatalogRepository
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val catalogFlow = combine(
        adminRepository.observeAllProducts(),
        adminRepository.observeAllCategories(),
        adminRepository.observeAllCoupons(),
        adminRepository.observeAllBanners()
    ) { products, categories, coupons, banners ->
        AdminCatalogTuple(products, categories, coupons, banners)
    }

    private val opsFlow = combine(
        adminRepository.observeAllOrders(),
        adminRepository.observeAllCustomers(),
        catalogRepository.observeAppSettings()
    ) { orders, customers, settings ->
        Triple(orders, customers, settings)
    }

    val dashboardState: StateFlow<UiState<AdminDashboardData>> = combine(
        catalogFlow,
        opsFlow
    ) { catalog, (orders, customers, settings) ->
        val validOrders = orders.filter { it.orderStatusEnum != OrderStatus.CANCELLED && it.orderStatusEnum != OrderStatus.RETURNED }
        val totalRevenue = validOrders.sumOf { it.totalAmount }
        val pendingCount = orders.count { it.orderStatusEnum == OrderStatus.PENDING }
        val bestSellers = catalog.products.sortedByDescending { it.salesCount }.take(5)
        val lowStock = catalog.products.filter { it.stockCount <= 5 }

        UiState.Success(
            AdminDashboardData(
                products = catalog.products,
                categories = catalog.categories,
                orders = orders,
                customers = customers,
                coupons = catalog.coupons,
                banners = catalog.banners,
                settings = settings,
                totalRevenue = totalRevenue,
                pendingOrderCount = pendingCount,
                bestSellers = bestSellers,
                lowStockProducts = lowStock
            )
        ) as UiState<AdminDashboardData>
    }.catch { error ->
        val root = unwrapFirestoreFlowError(error)
        Log.w("AdminVM", "Admin stream error", root)
        emit(UiState.Error(root.message ?: "Admin access verification failed"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun initializeCatalog() {
        viewModelScope.launch {
            adminRepository.initializeStorefrontCatalog()
                .onSuccess { seeded ->
                    _feedback.value = if (seeded) "Storefront catalog published to Firestore" else "Catalog already populated"
                }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to initialize catalog" }
        }
    }

    fun saveProduct(product: Product) {
        viewModelScope.launch {
            adminRepository.saveProduct(product)
                .onSuccess { _feedback.value = "Product saved" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to save product" }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            adminRepository.deleteProduct(productId)
                .onSuccess { _feedback.value = "Product deleted" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to delete product" }
        }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch {
            adminRepository.saveCategory(category)
                .onSuccess { _feedback.value = "Category saved" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to save category" }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            adminRepository.deleteCategory(categoryId)
                .onSuccess { _feedback.value = "Category deleted" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to delete category" }
        }
    }

    fun updateOrderStatus(order: Order, status: OrderStatus, paymentStatus: PaymentStatus, note: String) {
        viewModelScope.launch {
            adminRepository.updateOrderStatus(order, status, paymentStatus, note)
                .onSuccess { _feedback.value = "Order ${order.orderNumber} updated to ${status.label}" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to update order" }
        }
    }

    fun saveCoupon(coupon: Coupon) {
        viewModelScope.launch {
            adminRepository.saveCoupon(coupon)
                .onSuccess { _feedback.value = "Coupon ${coupon.code} saved" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to save coupon" }
        }
    }

    fun deleteCoupon(couponId: String) {
        viewModelScope.launch {
            adminRepository.deleteCoupon(couponId)
                .onSuccess { _feedback.value = "Coupon deleted" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to delete coupon" }
        }
    }

    fun saveBanner(banner: Banner) {
        viewModelScope.launch {
            adminRepository.saveBanner(banner)
                .onSuccess { _feedback.value = "Banner saved" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to save banner" }
        }
    }

    fun deleteBanner(bannerId: String) {
        viewModelScope.launch {
            adminRepository.deleteBanner(bannerId)
                .onSuccess { _feedback.value = "Banner deleted" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to delete banner" }
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        viewModelScope.launch {
            adminRepository.saveAppSettings(settings)
                .onSuccess { _feedback.value = "Storefront settings updated" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to update settings" }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private data class AdminCatalogTuple(
        val products: List<Product>,
        val categories: List<Category>,
        val coupons: List<Coupon>,
        val banners: List<Banner>
    )
}
