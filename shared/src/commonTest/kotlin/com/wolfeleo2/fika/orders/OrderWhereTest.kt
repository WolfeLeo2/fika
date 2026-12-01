package com.wolfeleo2.fika.orders

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OrderWhereTest {
    private fun order(landmark: String?, placeName: String?) = Order(
        id = "1", code = "0001", status = OrderStatus.Assigned, customerName = null, customerPhone = null,
        landmark = landmark, items = "", paymentMode = PaymentMode.Prepaid, paid = true, amountKes = null,
        destLat = null, destLng = null, riderNotes = null, etaSeconds = null, distanceM = null, placeName = placeName,
    )

    @Test
    fun landmarkWinsOverPlaceName() = assertEquals("Green gate", order("Green gate", "Milimani, Nakuru").where)

    @Test
    fun blankLandmarkFallsBackToPlaceName() = assertEquals("Milimani, Nakuru", order("  ", "Milimani, Nakuru").where)

    @Test
    fun neitherGivesNull() = assertNull(order(null, null).where)
}
