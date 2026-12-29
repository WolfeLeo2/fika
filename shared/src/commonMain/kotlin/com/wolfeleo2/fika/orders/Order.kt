package com.wolfeleo2.fika.orders

import kotlin.time.Instant

enum class OrderStatus(val db: String) {
    Assigned("assigned"), PickedUp("picked_up"), OnTheWay("on_the_way"),
    Delivered("delivered"), Returned("returned"), Cancelled("cancelled");

    companion object {
        fun fromDb(value: String) = entries.first { it.db == value }
    }
}

enum class PayMethod(val db: String) { Cash("cash"), Mpesa("mpesa") }

enum class PaymentMode { Prepaid, PayOnDelivery }

/** How a closed order ended, for the History and Today lists. */
enum class PaymentOutcome { PaidUpfront, Mpesa, Cash, NotPaid, Returned, Cancelled }

/** An open order (assigned, picked up or on the way). */
class Order(
    val id: String,
    val code: String,
    val status: OrderStatus,
    val customerName: String?,
    val customerPhone: String?,
    val landmark: String?,
    val items: String,
    val paymentMode: PaymentMode,
    val paid: Boolean,
    val amountKes: Int?,
    val destLat: Double?,
    val destLng: Double?,
    val riderNotes: String?,
    val etaSeconds: Int?,
    val distanceM: Int?,
    /** Reverse-geocoded name of the pin ("Milimani Road, Nakuru"). The customer's own words stay in [landmark]. */
    val placeName: String? = null,
) {
    /** The best short description of where the drop-off is: the landmark, else the place name. */
    val where: String? get() = landmark?.takeIf { it.isNotBlank() } ?: placeName

    val hasDestination: Boolean get() = destLat != null && destLng != null

    /** KES the rider has to collect, or null when there is nothing to collect. */
    val collectKes: Int? get() = if (paymentMode == PaymentMode.PayOnDelivery && !paid) amountKes else null
}

/** A delivered, returned or cancelled order from `rider_history`. */
class ClosedOrder(
    val id: String,
    val status: OrderStatus,
    val customerFirstName: String?,
    val landmark: String?,
    val outcome: PaymentOutcome,
    val amountKes: Int?,
    val placeName: String? = null,
    /** The shop confirmed it received this order's cash, so the rider no longer holds it. */
    val cashHandedIn: Boolean = false,
    val items: String? = null,
    /** When it was delivered, returned or cancelled. */
    val closedAt: Instant? = null,
    val pickedUpAt: Instant? = null,
) {
    val where: String? get() = landmark?.takeIf { it.isNotBlank() } ?: placeName

    /** Minutes from pick-up to the door, or null for an order that was cancelled or never picked up. */
    val minutesTaken: Int? get() {
        if (status == OrderStatus.Cancelled) return null
        val from = pickedUpAt ?: return null
        val to = closedAt ?: return null
        return (to - from).inWholeMinutes.toInt().coerceAtLeast(1)
    }
}
