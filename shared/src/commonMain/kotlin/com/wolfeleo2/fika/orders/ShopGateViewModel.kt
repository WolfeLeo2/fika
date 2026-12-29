package com.wolfeleo2.fika.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wolfeleo2.fika.auth.AuthRepository
import com.wolfeleo2.fika.auth.ShopStatus
import com.wolfeleo2.fika.tracking.LocationTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Replaces the whole signed-in app with the paused screen while the rider's shop is suspended. */
class ShopGateViewModel(
    private val shops: ShopRepository,
    private val auth: AuthRepository,
    private val tracker: LocationTracker,
) : ViewModel() {
    private val _paused = MutableStateFlow(false)
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    init {
        // Tracking also stops when the server refuses a ping, so find out whether the shop is why.
        viewModelScope.launch { tracker.isTracking.drop(1).collect { on -> if (!on) check() } }
    }

    /** Call on launch, on every resume, and when an action fails with `shop_suspended`. */
    fun check() {
        viewModelScope.launch {
            // Offline: keep what we last knew.
            val status = shops.status().getOrNull() ?: return@launch
            _paused.value = status == ShopStatus.Suspended
            if (_paused.value) tracker.stop()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            tracker.stop()
            auth.signOut()
            _paused.value = false
        }
    }
}
