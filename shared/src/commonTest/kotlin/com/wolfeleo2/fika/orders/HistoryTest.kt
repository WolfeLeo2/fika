package com.wolfeleo2.fika.orders

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class HistoryTest {
    private fun closed(id: String, outcome: PaymentOutcome, kes: Int, at: String, pickedUp: String? = null, handedIn: Boolean = false) = ClosedOrder(
        id = id,
        status = when (outcome) {
            PaymentOutcome.Returned -> OrderStatus.Returned
            PaymentOutcome.Cancelled -> OrderStatus.Cancelled
            else -> OrderStatus.Delivered
        },
        customerFirstName = "A",
        landmark = null,
        outcome = outcome,
        amountKes = kes,
        cashHandedIn = handedIn,
        closedAt = Instant.parse(at),
        pickedUpAt = pickedUp?.let(Instant::parse),
    )

    private val orders = listOf(
        closed("1", PaymentOutcome.Cash, 1100, "2026-12-29T06:32:00Z", pickedUp = "2026-12-29T06:18:00Z"),
        closed("2", PaymentOutcome.Returned, 900, "2026-12-29T06:10:00Z"),
        // 00:30 on the 29th in Nairobi, still the 28th in UTC.
        closed("3", PaymentOutcome.Mpesa, 3800, "2026-12-28T21:30:00Z"),
        closed("4", PaymentOutcome.Cash, 3500, "2026-12-28T13:20:00Z", handedIn = true),
        closed("5", PaymentOutcome.Cancelled, 700, "2026-12-28T12:00:00Z", pickedUp = "2026-12-28T11:00:00Z"),
    )

    @Test
    fun cashToHandInLeavesOutWhatTheShopAlreadyHas() {
        val state = HistoryUiState(today = LocalDate(2026, 12, 29), orders = orders)
        assertEquals(1100, state.cashToHandInKes)
        assertEquals(4600, state.cashCollectedKes)
        assertEquals(3, state.deliveredCount)
        assertEquals(1, state.returnedCount)
    }

    @Test
    fun daysAreNairobiDaysNewestFirst() {
        val days = orders.byDay()
        assertEquals(listOf(LocalDate(2026, 12, 29), LocalDate(2026, 12, 28)), days.map { it.date })
        assertEquals(listOf("1", "2", "3"), days[0].orders.map { it.id })
        assertEquals(2, days[0].deliveredCount)
        assertEquals(1100, days[0].cashToHandInKes)
        assertEquals(3500, days[1].cashKes)
        assertEquals(0, days[1].cashToHandInKes)
    }

    @Test
    fun minutesTakenRunsFromPickUpToTheDoor() {
        assertEquals(14, orders[0].minutesTaken)
        assertNull(orders[1].minutesTaken)
        assertNull(orders[4].minutesTaken)
    }
}
