package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.domain.model.AppSettings
import com.example.domain.model.CartItem
import com.example.domain.model.Coupon
import com.example.domain.model.Order
import com.example.domain.model.OrderLineItem
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.Product
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class OrderRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Must be signed in")

    fun observeUserOrders(userId: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Order::class.java, est) }

    fun observeOrder(orderId: String): Flow<Order?> =
        db.collection("orders").document(orderId)
            .snapshots()
            .map { snap -> snap.toObject(Order::class.java, est) }

    suspend fun validateCoupon(code: String, subtotal: Double): Result<Coupon> {
        val clean = code.trim().uppercase()
        return try {
            requireUserId()
            require(clean.length >= 2) { "Enter a valid coupon code" }
            val snap = db.collection("coupons")
                .whereEqualTo("code", clean)
                .limit(1)
                .get()
                .await()
            val coupon = snap.documents.firstOrNull()?.toObject(Coupon::class.java, est)
                ?: return Result.failure(IllegalArgumentException("Coupon code \"$clean\" not found"))
            if (!coupon.active) {
                return Result.failure(IllegalArgumentException("This coupon has expired"))
            }
            if (subtotal < coupon.minOrderAmount) {
                return Result.failure(IllegalArgumentException("Minimum order of $${coupon.minOrderAmount.toInt()} required"))
            }
            Result.success(coupon)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "coupons/$clean")
            Result.failure(e)
        }
    }

    /**
     * Places an order atomically:
     * - Re-verifies product pricing & available stock from Firestore
     * - Re-validates coupon discount & delivery fee against AppSettings
     * - Prevents client-forged PAID status on online gateways (uses PENDING_VERIFICATION)
     * - Clears user's cart & creates an order notification in a single WriteBatch
     */
    suspend fun placeOrder(
        customerName: String,
        phone: String,
        streetAddress: String,
        city: String,
        district: String,
        deliveryInstructions: String,
        cartItems: List<CartItem>,
        couponCode: String?,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        idempotencyKey: String = UUID.randomUUID().toString().replace("-", "").take(24)
    ): Result<Order> {
        val orderDocId = "ord_$idempotencyKey"
        val path = "orders/$orderDocId"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Authentication required")
            require(cartItems.isNotEmpty()) { "Your bag is empty" }
            require(customerName.trim().length >= 2) { "Full name is required" }
            require(phone.trim().length >= 5) { "Valid phone number is required" }
            require(streetAddress.trim().length >= 3) { "Delivery address is required" }
            require(city.trim().isNotEmpty() && district.trim().isNotEmpty()) { "City and district are required" }

            if (paymentMethod.requiresOnlineVerification) {
                require(paymentReference.trim().length >= 4) {
                    "Enter your ${paymentMethod.label} transaction reference for server verification"
                }
            }

            // Idempotency check to prevent duplicate submissions
            val existingOrderSnap = db.collection("orders").document(orderDocId).get().await()
            if (existingOrderSnap.exists()) {
                val existing = existingOrderSnap.toObject(Order::class.java, est)
                if (existing != null) return Result.success(existing)
            }

            // Server-authoritative price, stock, and delivery fee lookup
            val verifiedProducts = mutableMapOf<String, Product>()
            for (item in cartItems) {
                if (!verifiedProducts.containsKey(item.productId)) {
                    val pSnap = db.collection("products").document(item.productId).get().await()
                    val product = pSnap.toObject(Product::class.java, est)
                        ?: throw IllegalStateException("${item.productTitle} is no longer available")
                    verifiedProducts[item.productId] = product
                }
            }

            // Check combined quantities per product against stock
            val qtyPerProduct = cartItems.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
            for ((prodId, neededQty) in qtyPerProduct) {
                val prod = verifiedProducts.getValue(prodId)
                if (prod.stockCount < neededQty) {
                    throw IllegalStateException("Only ${prod.stockCount} left in stock for ${prod.title}")
                }
            }

            val settingsSnap = db.collection("app_settings").document("storefront").get().await()
            val settings = settingsSnap.toObject(AppSettings::class.java, est) ?: AppSettings()

            val lineItems = cartItems.map { item ->
                val prod = verifiedProducts.getValue(item.productId)
                OrderLineItem(
                    productId = prod.id,
                    title = prod.title,
                    imageUrl = prod.imageUrls.firstOrNull() ?: item.productImage,
                    size = item.selectedSize,
                    color = item.selectedColor,
                    quantity = item.quantity,
                    unitPrice = prod.effectivePrice
                )
            }
            val subtotal = lineItems.sumOf { it.unitPrice * it.quantity }

            var discountAmount = 0.0
            val cleanCoupon = couponCode?.trim()?.uppercase().orEmpty()
            if (cleanCoupon.isNotEmpty()) {
                val couponRes = validateCoupon(cleanCoupon, subtotal).getOrNull()
                if (couponRes != null) {
                    discountAmount = couponRes.calculateDiscount(subtotal)
                }
            }

            val deliveryFee = if (subtotal - discountAmount >= settings.freeShippingThreshold) 0.0 else settings.deliveryFee
            val totalAmount = (subtotal - discountAmount + deliveryFee).coerceAtLeast(0.0)
            val orderNumber = "MN-${(100000..999999).random()}"

            val initialPaymentStatus = if (paymentMethod == PaymentMethod.COD) {
                PaymentStatus.UNPAID.name
            } else {
                PaymentStatus.PENDING_VERIFICATION.name
            }

            val orderPayload = mapOf<String, Any?>(
                "orderNumber" to orderNumber,
                "userId" to user.uid,
                "customerName" to customerName.trim().take(80),
                "customerEmail" to (user.email ?: "").take(120),
                "phone" to phone.trim().take(30),
                "streetAddress" to streetAddress.trim().take(200),
                "city" to city.trim().take(60),
                "district" to district.trim().take(60),
                "deliveryInstructions" to deliveryInstructions.trim().take(250).takeIf { it.isNotEmpty() },
                "items" to lineItems.map { it.toMap() },
                "subtotal" to subtotal,
                "discountAmount" to discountAmount,
                "deliveryFee" to deliveryFee,
                "totalAmount" to totalAmount,
                "couponCode" to cleanCoupon.takeIf { it.isNotEmpty() && discountAmount > 0.0 },
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to initialPaymentStatus,
                "paymentReference" to paymentReference.trim().take(80).takeIf { it.isNotEmpty() },
                "status" to OrderStatus.PENDING.name,
                "returnRequested" to false,
                "trackingNote" to if (paymentMethod == PaymentMethod.COD) {
                    "Order received. Cash on Delivery selected."
                } else {
                    "Order queued. ${paymentMethod.label} reference submitted for backend verification."
                },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.mapValues { it.value!! }

            val batch = db.batch()
            val orderRef = db.collection("orders").document(orderDocId)
            batch.set(orderRef, orderPayload)

            // Decrement stock & increment salesCount atomically
            for ((prodId, neededQty) in qtyPerProduct) {
                val prod = verifiedProducts.getValue(prodId)
                batch.update(
                    db.collection("products").document(prodId),
                    mapOf(
                        "stockCount" to (prod.stockCount - neededQty).coerceAtLeast(0),
                        "salesCount" to (prod.salesCount + neededQty),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Clear cart items
            for (item in cartItems) {
                batch.delete(db.collection("users").document(user.uid).collection("cart").document(item.id))
            }

            // Create in-app notification
            val notifRef = db.collection("users").document(user.uid).collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to user.uid,
                    "title" to "Order $orderNumber Placed",
                    "message" to "Thank you for shopping with Yam Fashion. Total: $${String.format("%.2f", totalAmount)}.",
                    "type" to "ORDER",
                    "orderId" to orderDocId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()

            val createdOrder = Order(
                id = orderDocId,
                orderNumber = orderNumber,
                userId = user.uid,
                customerName = customerName.trim(),
                customerEmail = user.email.orEmpty(),
                phone = phone.trim(),
                streetAddress = streetAddress.trim(),
                city = city.trim(),
                district = district.trim(),
                deliveryInstructions = deliveryInstructions.trim(),
                items = lineItems,
                subtotal = subtotal,
                discountAmount = discountAmount,
                deliveryFee = deliveryFee,
                totalAmount = totalAmount,
                couponCode = cleanCoupon,
                paymentMethod = paymentMethod.name,
                paymentStatus = initialPaymentStatus,
                paymentReference = paymentReference.trim(),
                status = OrderStatus.PENDING.name
            )
            Result.success(createdOrder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String, reason: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim().ifBlank { "Cancelled by customer" }.take(200)
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(orderId),
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "cancelReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Order Cancelled",
                    "message" to "Your cancellation request has been confirmed.",
                    "type" to "ORDER",
                    "orderId" to orderId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestReturn(orderId: String, reason: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val cleanReason = reason.trim().ifBlank { "Fit or sizing return request" }.take(200)
            db.collection("orders").document(orderId).update(
                mapOf(
                    "returnRequested" to true,
                    "returnReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
