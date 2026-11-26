package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.SeedCatalogData
import com.example.data.firebase.handleFirestoreError
import com.example.domain.model.AppSettings
import com.example.domain.model.Banner
import com.example.domain.model.Category
import com.example.domain.model.Coupon
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentStatus
import com.example.domain.model.Product
import com.example.domain.model.UserProfile
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    fun observeAllProducts(): Flow<List<Product>> =
        db.collection("products")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Product::class.java, est) }

    fun observeAllCategories(): Flow<List<Category>> =
        db.collection("categories")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Category::class.java, est) }

    fun observeAllOrders(): Flow<List<Order>> =
        db.collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Order::class.java, est) }

    fun observeAllCustomers(): Flow<List<UserProfile>> =
        db.collection("users")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, est) }

    fun observeAllCoupons(): Flow<List<Coupon>> =
        db.collection("coupons")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Coupon::class.java, est) }

    fun observeAllBanners(): Flow<List<Banner>> =
        db.collection("banners")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Banner::class.java, est) }

    suspend fun initializeStorefrontCatalog(): Result<Boolean> =
        SeedCatalogData.seedStorefrontIfEmpty(db)

    suspend fun saveProduct(product: Product): Result<Unit> {
        val docId = product.id.ifBlank { db.collection("products").document().id }
        val path = "products/$docId"
        return try {
            require(product.title.trim().length >= 2) { "Title must be at least 2 characters" }
            require(product.originalPrice > 0.0) { "Original price must be > 0" }
            require(product.discountedPrice >= 0.0 && product.discountedPrice <= product.originalPrice) {
                "Discounted price cannot exceed original price"
            }
            require(product.sizes.isNotEmpty() && product.colors.isNotEmpty()) {
                "At least one size and color are required"
            }

            val ref = db.collection("products").document(docId)
            val safeImages = product.imageUrls.ifEmpty { listOf("drawable:img_hero_editorial") }.take(10)
            if (product.id.isBlank()) {
                val payload = mapOf(
                    "title" to product.title.trim().take(100),
                    "brand" to product.brand.trim().ifBlank { "Yam Fashion" }.take(50),
                    "description" to product.description.trim().ifBlank { "Atelier collection piece." }.take(1500),
                    "categoryId" to product.categoryId.trim().ifBlank { "cat_women" },
                    "categoryName" to product.categoryName.trim().ifBlank { "Women" },
                    "originalPrice" to product.originalPrice,
                    "discountedPrice" to product.discountedPrice,
                    "imageUrls" to safeImages,
                    "sizes" to product.sizes.take(12),
                    "colors" to product.colors.take(12),
                    "stockCount" to product.stockCount.coerceAtLeast(0),
                    "rating" to product.rating.coerceIn(0.0, 5.0),
                    "reviewCount" to product.reviewCount.coerceAtLeast(0),
                    "salesCount" to product.salesCount.coerceAtLeast(0),
                    "featured" to product.featured,
                    "trending" to product.trending,
                    "newArrival" to product.newArrival,
                    "flashSale" to product.flashSale,
                    "active" to product.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val updates = mapOf(
                    "title" to product.title.trim().take(100),
                    "brand" to product.brand.trim().ifBlank { "Yam Fashion" }.take(50),
                    "description" to product.description.trim().ifBlank { "Atelier collection piece." }.take(1500),
                    "categoryId" to product.categoryId,
                    "categoryName" to product.categoryName,
                    "originalPrice" to product.originalPrice,
                    "discountedPrice" to product.discountedPrice,
                    "imageUrls" to safeImages,
                    "sizes" to product.sizes.take(12),
                    "colors" to product.colors.take(12),
                    "stockCount" to product.stockCount.coerceAtLeast(0),
                    "featured" to product.featured,
                    "trending" to product.trending,
                    "newArrival" to product.newArrival,
                    "flashSale" to product.flashSale,
                    "active" to product.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> = try {
        db.collection("products").document(productId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "products/$productId")
        Result.failure(e)
    }

    suspend fun saveCategory(category: Category): Result<Unit> {
        val docId = category.id.ifBlank {
            "cat_${category.name.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
        }
        val path = "categories/$docId"
        return try {
            require(category.name.trim().isNotEmpty()) { "Category name required" }
            val ref = db.collection("categories").document(docId)
            val slug = category.slug.ifBlank { category.name.trim().lowercase().replace(" ", "-") }
            if (category.id.isBlank()) {
                ref.set(
                    mapOf(
                        "name" to category.name.trim().take(40),
                        "slug" to slug.take(40),
                        "imageKey" to category.imageKey.ifBlank { "drawable:img_collection_women" },
                        "sortOrder" to category.sortOrder.coerceIn(0, 1000),
                        "active" to category.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to category.name.trim().take(40),
                        "slug" to slug.take(40),
                        "imageKey" to category.imageKey,
                        "sortOrder" to category.sortOrder.coerceIn(0, 1000),
                        "active" to category.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> = try {
        db.collection("categories").document(categoryId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "categories/$categoryId")
        Result.failure(e)
    }

    suspend fun updateOrderStatus(
        order: Order,
        newStatus: OrderStatus,
        newPaymentStatus: PaymentStatus,
        trackingNote: String
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "status" to newStatus.name,
                    "paymentStatus" to newPaymentStatus.name,
                    "trackingNote" to trackingNote.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Notify customer
            if (order.userId.isNotBlank()) {
                val notifRef = db.collection("users").document(order.userId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to order.userId,
                        "title" to "Order ${order.orderNumber}: ${newStatus.label}",
                        "message" to trackingNote.ifBlank { "Your order status has been updated to ${newStatus.label}." },
                        "type" to "ORDER",
                        "orderId" to order.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(coupon: Coupon): Result<Unit> {
        val cleanCode = coupon.code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        val docId = coupon.id.ifBlank { cleanCode.lowercase() }
        val path = "coupons/$docId"
        return try {
            require(cleanCode.length >= 2) { "Coupon code must be at least 2 characters" }
            require(coupon.discountValue > 0.0) { "Discount value must be > 0" }
            val ref = db.collection("coupons").document(docId)
            if (coupon.id.isBlank()) {
                ref.set(
                    mapOf(
                        "code" to cleanCode.take(30),
                        "description" to coupon.description.trim().ifBlank { "Atelier Offer" }.take(150),
                        "discountType" to coupon.discountType,
                        "discountValue" to coupon.discountValue,
                        "minOrderAmount" to coupon.minOrderAmount.coerceAtLeast(0.0),
                        "maxDiscountAmount" to coupon.maxDiscountAmount.coerceAtLeast(0.0),
                        "active" to coupon.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "code" to cleanCode.take(30),
                        "description" to coupon.description.trim().take(150),
                        "discountType" to coupon.discountType,
                        "discountValue" to coupon.discountValue,
                        "minOrderAmount" to coupon.minOrderAmount.coerceAtLeast(0.0),
                        "maxDiscountAmount" to coupon.maxDiscountAmount.coerceAtLeast(0.0),
                        "active" to coupon.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> = try {
        db.collection("coupons").document(couponId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "coupons/$couponId")
        Result.failure(e)
    }

    suspend fun saveBanner(banner: Banner): Result<Unit> {
        val docId = banner.id.ifBlank { db.collection("banners").document().id }
        val path = "banners/$docId"
        return try {
            require(banner.title.trim().length >= 2) { "Banner title required" }
            val ref = db.collection("banners").document(docId)
            if (banner.id.isBlank()) {
                ref.set(
                    mapOf(
                        "title" to banner.title.trim().take(80),
                        "subtitle" to banner.subtitle.trim().take(160),
                        "badgeText" to banner.badgeText.trim().take(40),
                        "imageUrl" to banner.imageUrl.ifBlank { "drawable:img_hero_editorial" },
                        "targetCategoryId" to banner.targetCategoryId,
                        "sortOrder" to banner.sortOrder.coerceIn(0, 100),
                        "active" to banner.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to banner.title.trim().take(80),
                        "subtitle" to banner.subtitle.trim().take(160),
                        "badgeText" to banner.badgeText.trim().take(40),
                        "imageUrl" to banner.imageUrl,
                        "targetCategoryId" to banner.targetCategoryId,
                        "sortOrder" to banner.sortOrder.coerceIn(0, 100),
                        "active" to banner.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> = try {
        db.collection("banners").document(bannerId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "banners/$bannerId")
        Result.failure(e)
    }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> = try {
        db.collection("app_settings").document("storefront").set(
            mapOf(
                "storeName" to settings.storeName.trim().ifBlank { "Yam Fashion" },
                "deliveryFee" to settings.deliveryFee.coerceAtLeast(0.0),
                "freeShippingThreshold" to settings.freeShippingThreshold.coerceAtLeast(0.0),
                "flashSaleTitle" to settings.flashSaleTitle.trim().take(80),
                "flashSaleActive" to settings.flashSaleActive,
                "supportEmail" to settings.supportEmail.trim().take(100),
                "supportPhone" to settings.supportPhone.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/storefront")
        Result.failure(e)
    }
}
