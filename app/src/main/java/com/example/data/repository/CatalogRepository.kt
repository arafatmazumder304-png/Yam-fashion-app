package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.domain.model.AppSettings
import com.example.domain.model.Banner
import com.example.domain.model.Category
import com.example.domain.model.Product
import com.example.domain.model.ProductReview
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
import kotlin.math.roundToInt

class CatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authentication required")

    fun observeCategories(): Flow<List<Category>> =
        db.collection("categories")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Category::class.java, est).filter { it.active } }

    fun observeProducts(limitCount: Long = 50): Flow<List<Product>> =
        db.collection("products")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap -> snap.toObjects(Product::class.java, est).filter { it.active } }

    suspend fun fetchProductsPage(
        lastCreatedAt: com.google.firebase.Timestamp?,
        pageSize: Long = 20
    ): Result<List<Product>> = try {
        requireUserId()
        var query = db.collection("products")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(pageSize)
        if (lastCreatedAt != null) {
            query = query.startAfter(lastCreatedAt)
        }
        val snap = query.get().await()
        Result.success(snap.toObjects(Product::class.java, est).filter { it.active })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "products")
        Result.failure(e)
    }

    fun observeProduct(productId: String): Flow<Product?> =
        db.collection("products").document(productId)
            .snapshots()
            .map { snap -> snap.toObject(Product::class.java, est) }

    fun observeBanners(): Flow<List<Banner>> =
        db.collection("banners")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Banner::class.java, est).filter { it.active } }

    fun observeAppSettings(): Flow<AppSettings> =
        db.collection("app_settings").document("storefront")
            .snapshots()
            .map { snap -> snap.toObject(AppSettings::class.java, est) ?: AppSettings() }

    fun observeProductReviews(productId: String): Flow<List<ProductReview>> =
        db.collection("products").document(productId)
            .collection("reviews")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snap -> snap.toObjects(ProductReview::class.java, est) }

    suspend fun submitReview(
        productId: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val path = "products/$productId/reviews"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Must be signed in to review")
            val cleanComment = comment.trim()
            require(cleanComment.isNotEmpty() && cleanComment.length <= 500) { "Review must be 1–500 characters" }
            val clampedRating = rating.coerceIn(1, 5)

            val productRef = db.collection("products").document(productId)
            val reviewRef = productRef.collection("reviews").document()

            val productSnap = productRef.get().await()
            val product = productSnap.toObject(Product::class.java, est)
                ?: throw IllegalStateException("Product not found")

            val newCount = product.reviewCount + 1
            val newRating = (((product.rating * product.reviewCount) + clampedRating) / newCount * 10.0).roundToInt() / 10.0

            val reviewPayload = mapOf(
                "productId" to productId,
                "userId" to user.uid,
                "authorName" to (user.displayName?.take(60)?.ifBlank { "Atelier Member" } ?: "Atelier Member"),
                "rating" to clampedRating,
                "comment" to cleanComment,
                "verifiedPurchase" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(reviewRef, reviewPayload)
            batch.update(
                productRef,
                mapOf(
                    "rating" to newRating,
                    "reviewCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
