package com.example.ui.screens.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreFlowError
import com.example.data.repository.CartWishlistRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.UserRepository
import com.example.domain.model.DeliveryAddress
import com.example.domain.model.NotificationItem
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.example.domain.model.WishlistItem
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileData(
    val profile: UserProfile?,
    val addresses: List<DeliveryAddress>,
    val notifications: List<NotificationItem>,
    val themeMode: String,
    val isAdmin: Boolean
)

class ProfileViewModel(
    private val currentUser: FirebaseUser,
    private val userRepository: UserRepository,
    private val cartWishlistRepository: CartWishlistRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    init {
        viewModelScope.launch {
            _isAdmin.value = userRepository.isUserAdmin(currentUser)
        }
    }

    val profileState: StateFlow<UiState<ProfileData>> = combine(
        userRepository.observeProfile(currentUser.uid),
        userRepository.observeAddresses(currentUser.uid),
        userRepository.observeNotifications(currentUser.uid),
        preferencesRepository.themeMode,
        _isAdmin
    ) { profile, addresses, notifications, themeMode, isAdmin ->
        UiState.Success(
            ProfileData(
                profile = profile,
                addresses = addresses,
                notifications = notifications,
                themeMode = themeMode,
                isAdmin = isAdmin
            )
        ) as UiState<ProfileData>
    }.catch { error ->
        val root = unwrapFirestoreFlowError(error)
        Log.w("ProfileVM", "Failed to observe profile", root)
        emit(UiState.Error(root.message ?: "Unable to load account"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    val wishlistState: StateFlow<UiState<List<WishlistItem>>> =
        cartWishlistRepository.observeWishlist(currentUser.uid)
            .map<List<WishlistItem>, UiState<List<WishlistItem>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreFlowError(error)
                emit(UiState.Error(root.message ?: "Unable to load wishlist"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun updateProfile(displayName: String, phone: String) {
        viewModelScope.launch {
            userRepository.updateProfile(displayName, phone)
                .onSuccess { _feedback.value = "Profile updated" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    fun saveAddress(address: DeliveryAddress) {
        viewModelScope.launch {
            userRepository.saveAddress(address)
                .onSuccess { _feedback.value = "Address saved" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to save address" }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            userRepository.deleteAddress(addressId)
                .onSuccess { _feedback.value = "Address removed" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to delete address" }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            userRepository.markNotificationRead(id)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
