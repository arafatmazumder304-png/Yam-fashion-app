package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PENDING("Pending", 0),
    CONFIRMED("Confirmed", 1),
    PROCESSING("Processing", 2),
    SHIPPED("Shipped", 3),
    OUT_FOR_DELIVERY("Out for Delivery", 4),
    DELIVERED("Delivered", 5),
    CANCELLED("Cancelled", -1),
    RETURNED("Returned", -2);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(val label: String, val subtitle: String, val requiresOnlineVerification: Boolean) {
    COD("Cash on Delivery", "Pay upon garment inspection at doorstep", false),
    BKASH("bKash", "Mobile wallet — verified via server webhook", true),
    NAGAD("Nagad", "Instant mobile wallet — verified via server webhook", true),
    SSLCOMMERZ("SSLCommerz", "Cards, NetBanking & Wallets — verified callback", true);

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid (COD)"),
    PENDING_VERIFICATION("Awaiting Gateway Verification"),
    PAID("Paid & Verified"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class CouponDiscountType(val label: String) {
    PERCENTAGE("Percentage (%)"),
    FIXED("Fixed Amount ($)");

    companion object {
        fun fromRaw(raw: String?): CouponDiscountType =
            entries.firstOrNull { it.name == raw } ?: PERCENTAGE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val streetAddress: String = "",
    val city: String = "",
    val district: String = "",
    val instructions: String = "",
    val defaultAddress: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf<String, Any?>(
            "userId" to uid,
            "label" to label.trim(),
            "recipientName" to recipientName.trim(),
            "phone" to phone.trim(),
            "streetAddress" to streetAddress.trim(),
            "city" to city.trim(),
            "district" to district.trim(),
            "instructions" to instructions.trim().takeIf { it.isNotEmpty() },
            "defaultAddress" to defaultAddress,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val imageKey: String = "",
    val sortOrder: Int = 0,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val title: String = "",
    val brand: String = "Yam Fashion",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val originalPrice: Double = 0.0,
    val discountedPrice: Double = 0.0,
    val imageUrls: List<String> = emptyList(),
    val sizes: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val stockCount: Int = 0,
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val salesCount: Int = 0,
    val featured: Boolean = false,
    val trending: Boolean = false,
    val newArrival: Boolean = false,
    val flashSale: Boolean = false,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val effectivePrice: Double
        get() = if (discountedPrice > 0.0 && discountedPrice < originalPrice) discountedPrice else originalPrice

    val hasDiscount: Boolean
        get() = discountedPrice > 0.0 && discountedPrice < originalPrice

    val discountPercent: Int
        get() = if (hasDiscount && originalPrice > 0.0) {
            (((originalPrice - discountedPrice) / originalPrice) * 100.0).toInt().coerceIn(1, 99)
        } else 0
}

@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val verifiedPurchase: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val productImage: String = "",
    val unitPrice: Double = 0.0,
    val originalPrice: Double = 0.0,
    val selectedSize: String = "",
    val selectedColor: String = "",
    val quantity: Int = 1,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val lineTotal: Double get() = unitPrice * quantity
}

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val productImage: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val categoryName: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val title: String = "",
    val imageUrl: String = "",
    val size: String = "",
    val color: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "title" to title,
        "imageUrl" to imageUrl,
        "size" to size,
        "color" to color,
        "quantity" to quantity,
        "unitPrice" to unitPrice
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val phone: String = "",
    val streetAddress: String = "",
    val city: String = "",
    val district: String = "",
    val deliveryInstructions: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val couponCode: String = "",
    val paymentMethod: String = PaymentMethod.COD.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val paymentReference: String = "",
    val status: String = OrderStatus.PENDING.name,
    val cancelReason: String = "",
    val returnRequested: Boolean = false,
    val returnReason: String = "",
    val trackingNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val orderStatusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val description: String = "",
    val discountType: String = CouponDiscountType.PERCENTAGE.name,
    val discountValue: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val maxDiscountAmount: Double = 0.0,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun calculateDiscount(subtotal: Double): Double {
        if (!active || subtotal < minOrderAmount) return 0.0
        val raw = when (CouponDiscountType.fromRaw(discountType)) {
            CouponDiscountType.PERCENTAGE -> subtotal * (discountValue / 100.0)
            CouponDiscountType.FIXED -> discountValue
        }
        val capped = if (maxDiscountAmount > 0.0) minOf(raw, maxDiscountAmount) else raw
        return minOf(capped, subtotal).coerceAtLeast(0.0)
    }
}

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badgeText: String = "",
    val imageUrl: String = "",
    val targetCategoryId: String = "",
    val sortOrder: Int = 0,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "ORDER",
    val orderId: String = "",
    val read: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val storeName: String = "Yam Fashion",
    val deliveryFee: Double = 8.0,
    val freeShippingThreshold: Double = 150.0,
    val flashSaleTitle: String = "Autumn Atelier Edit",
    val flashSaleActive: Boolean = true,
    val supportEmail: String = "concierge@yamfashion.shop",
    val supportPhone: String = "+880 1700-000000",
    val updatedAt: Timestamp? = null
)
