package com.example.ui.screens.orders

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreFlowError
import com.example.data.repository.OrderRepository
import com.example.domain.model.Order
import com.example.domain.model.UiState
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OrdersViewModel(
    currentUser: FirebaseUser,
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val ordersState: StateFlow<UiState<List<Order>>> = orderRepository.observeUserOrders(currentUser.uid)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreFlowError(error)
            Log.w("OrdersVM", "Failed to observe orders", root)
            emit(UiState.Error(root.message ?: "Unable to load order history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun observeOrder(orderId: String): StateFlow<UiState<Order>> =
        orderRepository.observeOrder(orderId)
            .map<Order?, UiState<Order>> { order ->
                if (order == null) UiState.Error("Order not found") else UiState.Success(order)
            }
            .catch { error ->
                val root = unwrapFirestoreFlowError(error)
                emit(UiState.Error(root.message ?: "Unable to load order"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun cancelOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            orderRepository.cancelOrder(orderId, reason)
                .onSuccess { _actionMessage.value = "Order cancelled" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to cancel order" }
        }
    }

    fun requestReturn(orderId: String, reason: String) {
        viewModelScope.launch {
            orderRepository.requestReturn(orderId, reason)
                .onSuccess { _actionMessage.value = "Return request submitted to Atelier Concierge" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to request return" }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}
