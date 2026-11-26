package com.example.data.repository

import com.example.data.firebase.AuthManager
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.domain.model.DeliveryAddress
import com.example.domain.model.NotificationItem
import com.example.domain.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Must be signed in")

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, est) }

    fun observeAddresses(userId: String): Flow<List<DeliveryAddress>> =
        db.collection("users").document(userId).collection("addresses")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(DeliveryAddress::class.java, est) }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("users").document(userId).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snap -> snap.toObjects(NotificationItem::class.java, est) }

    suspend fun ensureProfileInitialized(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to user.uid,
                    "displayName" to (user.displayName?.take(60)?.ifBlank { "Atelier Client" } ?: "Atelier Client"),
                    "email" to (user.email ?: "").take(120),
                    "photoUrl" to (user.photoUrl?.toString()?.take(500)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun isUserAdmin(user: FirebaseUser): Boolean {
        if (user.isEmailVerified && user.email.equals(AuthManager.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun updateProfile(displayName: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            val cleanName = displayName.trim()
            require(cleanName.length in 1..60) { "Name must be 1–60 characters" }
            val updates = mapOf<String, Any>(
                "displayName" to cleanName,
                "phone" to phone.trim().take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(activeUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAddress(address: DeliveryAddress): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docId = address.id.ifBlank { db.collection("users").document(uid).collection("addresses").document().id }
        val path = "users/$uid/addresses/$docId"
        return try {
            val activeUid = requireUserId()
            require(address.label.trim().isNotEmpty()) { "Label is required" }
            require(address.recipientName.trim().isNotEmpty()) { "Recipient name is required" }
            require(address.phone.trim().length >= 5) { "Phone number is required" }
            require(address.streetAddress.trim().length >= 3) { "Street address is required" }
            require(address.city.trim().isNotEmpty() && address.district.trim().isNotEmpty()) {
                "City and district are required"
            }

            val ref = db.collection("users").document(activeUid).collection("addresses").document(docId)
            if (address.id.isBlank()) {
                ref.set(address.toCreateMap(activeUid)).await()
            } else {
                val updates = mapOf<String, Any?>(
                    "label" to address.label.trim().take(30),
                    "recipientName" to address.recipientName.trim().take(60),
                    "phone" to address.phone.trim().take(30),
                    "streetAddress" to address.streetAddress.trim().take(200),
                    "city" to address.city.trim().take(60),
                    "district" to address.district.trim().take(60),
                    "instructions" to address.instructions.trim().take(200),
                    "defaultAddress" to address.defaultAddress,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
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

    suspend fun deleteAddress(addressId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/addresses/$addressId"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/notifications/$notificationId"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid).collection("notifications")
                .document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
