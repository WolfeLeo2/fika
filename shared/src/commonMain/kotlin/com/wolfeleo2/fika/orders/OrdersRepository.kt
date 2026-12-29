package com.wolfeleo2.fika.orders

import com.wolfeleo2.fika.auth.ShopStatus
import com.wolfeleo2.fika.tracking.Ping
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface OrdersRepository {
    /** The rider's assigned, picked up and on-the-way orders, newest first. */
    suspend fun openOrders(): Result<List<Order>>

    /**
     * Delivered, returned and cancelled orders with `since <= closed_at < until`, newest first
     * (no upper bound when [until] is null).
     */
    suspend fun closedSince(since: Instant, until: Instant? = null): Result<List<ClosedOrder>>

    /**
     * Emits on every change to the rider's orders. A reassigned order sends nothing, so callers
     * must also refetch on resume and pull to refresh.
     */
    fun changes(): Flow<Unit>

    /** Status of one of the rider's own orders in any state, or null if it is not theirs (any more). */
    suspend fun statusOf(orderId: String): Result<OrderStatus?>

    /** `rider_mark_picked_up`. Failures carry an [RpcFailure]. */
    suspend fun markPickedUp(orderId: String): Result<Unit>

    /** `rider_start_delivery`. Failures carry an [RpcFailure]. */
    suspend fun startDelivery(orderId: String): Result<Unit>

    /**
     * `rider_mark_delivered`. Pay-on-delivery orders need exactly one of [method] (how they paid) or
     * [unpaidReason] (delivered, customer kept the items, did not pay); prepaid orders need neither.
     * [spot] is saved as the customer's location; the server ignores it when the order already has a pin.
     */
    suspend fun markDelivered(
        orderId: String,
        method: PayMethod?,
        mpesaCode: String?,
        unpaidReason: String?,
        spot: Ping? = null,
    ): Result<Unit>

    /** `rider_mark_returned`: the rider is bringing the items back. */
    suspend fun markReturned(orderId: String, reason: String): Result<Unit>
}

/** The rider's shop, for the till number and the "Call shop" button. */
class ShopInfo(
    val name: String,
    val phone: String?,
    val tillNumber: String?,
    val paybillNumber: String?,
    val paybillAccount: String?,
    val shopCode: String? = null,
    val town: String? = null,
    val whatsapp: String? = null,
    /** Logo from the public `logos` bucket, null when there is none or it failed to load. */
    val logoBytes: ByteArray? = null,
)

interface ShopRepository {
    suspend fun myShop(): Result<ShopInfo>

    /** Just the status, without the logo download: re-read on launch and every resume. */
    suspend fun status(): Result<ShopStatus>
}


