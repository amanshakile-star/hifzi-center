package com.example.myapplication.ui.notifications

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.AppNotification
import com.example.myapplication.data.model.User
import com.example.myapplication.data.repository.FirestoreNotificationRepository
import com.example.myapplication.data.repository.NotificationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationViewModel @JvmOverloads constructor(
    application: Application,
    private val notificationRepository: NotificationRepository = FirestoreNotificationRepository()
) : AndroidViewModel(application) {

    private val _currentUserId = MutableStateFlow("")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    val notifications: StateFlow<List<AppNotification>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList())
            else notificationRepository.observeNotifications(uid)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unreadCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setCurrentUser(user: User?) {
        _currentUserId.value = user?.id ?: ""
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId)
        }
    }

    fun markAllAsRead() {
        val uid = _currentUserId.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            notificationRepository.markAllAsRead(uid)
        }
    }
}

