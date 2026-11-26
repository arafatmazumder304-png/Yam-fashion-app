package com.example.di

import android.content.Context
import com.example.R
import com.example.data.repository.AdminRepository
import com.example.data.repository.CartWishlistRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.OrderRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.UserRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val databaseId: String = appContext.getString(R.string.firestore_database_id)
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)
    val auth: FirebaseAuth = Firebase.auth

    val preferencesRepository = PreferencesRepository(appContext)
    val catalogRepository = CatalogRepository(firestore, auth)
    val cartWishlistRepository = CartWishlistRepository(firestore, auth)
    val orderRepository = OrderRepository(firestore, auth)
    val userRepository = UserRepository(firestore, auth)
    val adminRepository = AdminRepository(firestore)
}
