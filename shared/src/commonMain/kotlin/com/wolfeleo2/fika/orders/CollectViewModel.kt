package com.wolfeleo2.fika.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wolfeleo2.fika.tracking.LocationTracker
import com.wolfeleo2.fika.tracking.Ping
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

/** How the delivery ended; the screen navigates away once this is set. */
sealed interface CollectDone {
    class Delivered(val customerName: String?, val outcome: PaymentOutcome, val amountKes: Int, val at: Instant) : CollectDone
    data object Returned : CollectDone
}

data class CollectUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val shop: ShopInfo? = null,
    val method: PayMethod? = null,
    val mpesaCode: String = "",
    /** Save where the rider is as the customer's location. Only offered when [canSaveSpot]. */
    val saveSpot: Boolean = true,
    val locationPermission: Boolean = false,
    val busy: Boolean = false,
    val error: RpcError? = null,
    val done: CollectDone? = null,
    /** The order is no longer on the way (cancelled, reassigned, or closed elsewhere). */
    val gone: Boolean = false,
) {
    val prepaid: Boolean get() = order?.paymentMode == PaymentMode.Prepaid
    /** The customer never dropped a pin, and the rider's position is available to fill it in. */
    val canSaveSpot: Boolean get() = order?.hasDestination == false && locationPermission
    val mpesaCodeValid: Boolean get() = mpesaCode.isEmpty() || MPESA_CODE.matches(mpesaCode)
    val canConfirm: Boolean
        get() = order != null && !busy &&
            (prepaid || (method != null && (method != PayMethod.Mpesa || mpesaCodeValid)))
}

/** A vaguer fix than this would send the next rider to the wrong gate, so it isn't saved. */
private const val MAX_SPOT_ACCURACY_M = 100f

private val MPESA_CODE = Regex("[A-Z0-9]{8,12}")

class CollectViewModel(
    private val orderId: String,
    private val repo: OrdersRepository,
    private val shops: ShopRepository,
    private val clock: Clock,
    private val tracker: LocationTracker,
) : ViewModel() {
    private val _state = MutableStateFlow(CollectUiState())
    val state: StateFlow<CollectUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val order = repo.openOrders().getOrNull()?.firstOrNull { it.id == orderId && it.status == OrderStatus.OnTheWay }
            val shop = shops.myShop().getOrNull()
            _state.update { it.copy(loading = false, order = order, shop = shop, gone = order == null, locationPermission = tracker.hasPermission()) }
        }
    }

    fun selectMethod(method: PayMethod) = _state.update { it.copy(method = method, error = null) }

    fun onSaveSpotChange(save: Boolean) = _state.update { it.copy(saveSpot = save) }

    /** Uppercase and strip everything but letters and digits, as the server does. */
    fun onMpesaCodeChange(raw: String) =
        _state.update { it.copy(mpesaCode = raw.uppercase().filter(Char::isLetterOrDigit).take(12), error = null) }

    fun dismissError() = _state.update { it.copy(error = null) }

    /** "Paid and delivered" (pay on delivery) or "Delivered" (prepaid). */
    fun confirm() {
        val s = _state.value
        val order = s.order ?: return
        if (!s.canConfirm) return
        val method = if (s.prepaid) null else s.method
        val code = if (method == PayMethod.Mpesa) s.mpesaCode.ifEmpty { null } else null
        val outcome = when {
            s.prepaid -> PaymentOutcome.PaidUpfront
            method == PayMethod.Mpesa -> PaymentOutcome.Mpesa
            else -> PaymentOutcome.Cash
        }
        submit(order, outcome) { spot -> repo.markDelivered(order.id, method, code, null, spot) }
    }

    /** "Leave items, not paid": delivered, the customer keeps the items and owes the money. */
    fun leaveUnpaid(reason: String) {
        val order = _state.value.order ?: return
        if (reason.isBlank() || order.paymentMode == PaymentMode.Prepaid) return
        submit(order, PaymentOutcome.NotPaid) { spot -> repo.markDelivered(order.id, null, null, reason.trim(), spot) }
    }

    /** "Bring items back": order becomes `returned`. */
    fun bringBack(reason: String) {
        val order = _state.value.order ?: return
        if (reason.isBlank() || _state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val failure = repo.markReturned(order.id, reason.trim()).exceptionOrNull()
            if (failure == null) tracker.stop()
            _state.update { it.copy(busy = false, error = failure.toRpcError(), done = if (failure == null) CollectDone.Returned else null) }
        }
    }

    private fun submit(order: Order, outcome: PaymentOutcome, call: suspend (spot: Ping?) -> Result<Unit>) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val s = _state.value
            // No good fix never blocks the delivery: it just goes through without a saved spot.
            val spot = if (s.canSaveSpot && s.saveSpot) {
                tracker.currentPosition()?.takeIf { (it.accuracy ?: Float.MAX_VALUE) <= MAX_SPOT_ACCURACY_M }
            } else null
            val failure = call(spot).exceptionOrNull()
            if (failure == null) tracker.stop()
            _state.update {
                it.copy(
                    busy = false,
                    error = failure.toRpcError(),
                    done = if (failure == null) CollectDone.Delivered(order.customerName, outcome, order.amountKes ?: 0, clock.now()) else null,
                )
            }
        }
    }

    private fun Throwable?.toRpcError(): RpcError? = this?.let { (it as? RpcFailure)?.error ?: RpcError.Unknown }
}
