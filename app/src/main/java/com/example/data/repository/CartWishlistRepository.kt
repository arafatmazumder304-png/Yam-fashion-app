package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.domain.model.CartItem
import com.example.domain.model.Product
import com.example.domain.model.WishlistItem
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

class CartWishlistRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Must be signed in with Google")

    fun observeCart(userId: String): Flow<List<CartItem>> =
        db.collection("users").document(userId).collection("cart")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(CartItem::class.java, est) }

    fun observeWishlist(userId: String): Flow<List<WishlistItem>> =
        db.collection("users").document(userId).collection("wishlist")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(WishlistItem::class.java, est) }

    suspend fun addToCart(
        product: Product,
        selectedSize: String,
        selectedColor: String,
        quantity: Int = 1
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val safeKey = "${product.id}_${selectedSize}_${selectedColor}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(120)
        val path = "users/$uid/cart/$safeKey"
        return try {
            val activeUid = requireUserId()
            require(product.stockCount > 0) { "This item is currently out of stock" }
            require(selectedSize.isNotBlank()) { "Please select a size" }
            require(selectedColor.isNotBlank()) { "Please select a color" }

            val docRef = db.collection("users").document(activeUid).collection("cart").document(safeKey)
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                val currentQty = (existingSnap.getLong("quantity") ?: 1L).toInt()
                val nextQty = (currentQty + quantity).coerceIn(1, minOf(20, product.stockCount))
                docRef.update(
                    mapOf(
                        "quantity" to nextQty,
                        "unitPrice" to product.effectivePrice,
                        "originalPrice" to product.originalPrice,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to activeUid,
                    "productId" to product.id,
                    "productTitle" to product.title.take(120),
                    "productImage" to (product.imageUrls.firstOrNull() ?: ""),
                    "unitPrice" to product.effectivePrice,
                    "originalPrice" to product.originalPrice,
                    "selectedSize" to selectedSize.take(20),
                    "selectedColor" to selectedColor.take(30),
                    "quantity" to quantity.coerceIn(1, minOf(20, product.stockCount)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(cartItemId: String, quantity: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/cart/$cartItemId"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid).collection("cart").document(cartItemId)
            if (quantity <= 0) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to quantity.coerceIn(1, 20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(cartItemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/cart/$cartItemId"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid).collection("cart").document(cartItemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(product: Product, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/wishlist/${product.id}"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid).collection("wishlist").document(product.id)
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to activeUid,
                    "productId" to product.id,
                    "productTitle" to product.title.take(120),
                    "productImage" to (product.imageUrls.firstOrNull() ?: ""),
                    "price" to product.effectivePrice,
                    "originalPrice" to product.originalPrice,
                    "categoryName" to product.categoryName.ifBlank { "Atelier" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
