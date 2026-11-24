package com.wolfeleo2.fika.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wolfeleo2.fika.auth.AuthRepository
import com.wolfeleo2.fika.profile.ProfileRepository
import com.wolfeleo2.fika.profile.RiderProfile
import com.wolfeleo2.fika.tracking.LocationTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Signed-in shell state: who the rider is (initials, name) and which shop they work for. */
class MainViewModel(
    private val profiles: ProfileRepository,
    shops: ShopRepository,
    private val auth: AuthRepository,
    private val tracker: LocationTracker,
) : ViewModel() {
    private val _name = MutableStateFlow<String?>(null)
    val riderName: StateFlow<String?> = _name.asStateFlow()
    private val _profile = MutableStateFlow<RiderProfile?>(null)
    val profile: StateFlow<RiderProfile?> = _profile.asStateFlow()
    private val _avatarBytes = MutableStateFlow<ByteArray?>(null)
    val avatarBytes: StateFlow<ByteArray?> = _avatarBytes.asStateFlow()
    private val _isUploadingAvatar = MutableStateFlow(false)
    val isUploadingAvatar: StateFlow<Boolean> = _isUploadingAvatar.asStateFlow()
    private val _shop = MutableStateFlow<ShopInfo?>(null)
    val shop: StateFlow<ShopInfo?> = _shop.asStateFlow()

    init {
        loadProfile()
        viewModelScope.launch { _shop.value = shops.myShop().getOrNull() }
    }

    fun loadProfile() {
        viewModelScope.launch {
            val prof = profiles.riderProfile().getOrNull()
            _profile.value = prof
            _name.value = prof?.fullName?.trim()?.takeIf { it.isNotEmpty() }
            val path = prof?.avatarPath
            if (path != null) {
                val bytes = profiles.loadAvatarBytes(path).getOrNull()
                if (bytes != null) {
                    _avatarBytes.value = bytes
                }
            }
        }
    }

    fun updateAvatar(bytes: ByteArray) {
        viewModelScope.launch {
            _isUploadingAvatar.value = true
            _avatarBytes.value = bytes
            val result = profiles.updateAvatar(bytes)
            if (result.isSuccess) {
                loadProfile()
            }
            _isUploadingAvatar.value = false
        }
    }

    /** Stops tracking first: a signed-out rider must never keep reporting a position. */
    fun signOut() {
        viewModelScope.launch {
            tracker.stop()
            auth.signOut()
        }
    }
}

/** `Leo` for `Leo Wolfe`. */
fun firstName(fullName: String?): String? = fullName?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
