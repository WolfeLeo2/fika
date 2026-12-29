package com.wolfeleo2.fika.orders

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import com.wolfeleo2.fika.tracking.FakeTracker
import com.wolfeleo2.fika.tracking.Ping
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private fun order(id: String, status: OrderStatus, mode: PaymentMode = PaymentMode.PayOnDelivery, paid: Boolean = false, kes: Int? = 1000, lat: Double? = -0.3) =
    Order(id, id, status, "Ann Lee", "0700", "Near the shop", "shirt", mode, paid, kes, lat, 36.0, null, null, null)

private class FakeOrders : OrdersRepository {
    var open: Result<List<Order>> = Result.success(emptyList())
    var closed: Result<List<ClosedOrder>> = Result.success(emptyList())
    val events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    var openCalls = 0
    override suspend fun openOrders() = open.also { openCalls++ }
    override suspend fun closedSince(since: Instant, until: Instant?) = closed
    override fun changes(): Flow<Unit> = events
    override suspend fun statusOf(orderId: String): Result<OrderStatus?> = Result.success(null)
    override suspend fun markPickedUp(orderId: String): Result<Unit> = Result.success(Unit)
    override suspend fun startDelivery(orderId: String): Result<Unit> = Result.success(Unit)
    override suspend fun markDelivered(orderId: String, method: PayMethod?, mpesaCode: String?, unpaidReason: String?, spot: Ping?): Result<Unit> = Result.success(Unit)
    override suspend fun markReturned(orderId: String, reason: String): Result<Unit> = Result.success(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {
    private val clock = object : Clock { override fun now() = Instant.parse("2026-11-12T12:00:00Z") }

    private val tracker = FakeTracker()

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun onTheWayIsPinnedAndTotalsCountOnlyUnpaidPayOnDelivery() {
        val repo = FakeOrders().apply {
            open = Result.success(
                listOf(
                    order("a", OrderStatus.Assigned, kes = 2200),
                    order("b", OrderStatus.OnTheWay, kes = 3500),
                    order("c", OrderStatus.PickedUp, mode = PaymentMode.Prepaid, paid = true, kes = null),
                ),
            )
        }
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        val s = vm.state.value
        assertEquals("b", s.onTheWay?.id)
        assertEquals(listOf("a", "c"), s.upNext.map { it.id })
        assertEquals(3, s.toDeliver)
        assertEquals(5700, s.toCollectKes)
        assertFalse(s.loading)
    }

    @Test
    fun nextIsTheFirstBagOrderWithALocationAndLeavesTheOthersInTheBag() {
        val s = TodayUiState(
            loading = false,
            orders = listOf(
                order("shop", OrderStatus.Assigned),
                order("noPin", OrderStatus.PickedUp, lat = null),
                order("pin", OrderStatus.PickedUp),
            ),
        )
        assertEquals("pin", s.next?.id)
        assertEquals(listOf("noPin"), s.inBag.map { it.id })
        assertEquals(listOf("shop"), s.atShop.map { it.id })
        assertEquals("noPin", s.copy(orders = s.orders.dropLast(1)).next?.id)
    }

    @Test
    fun nothingIsSuggestedWhileADeliveryIsOnTheWayOrTheBagIsEmpty() {
        val riding = TodayUiState(orders = listOf(order("way", OrderStatus.OnTheWay), order("bag", OrderStatus.PickedUp)))
        assertEquals(null, riding.next)
        assertEquals(listOf("bag"), riding.inBag.map { it.id })
        assertEquals(null, TodayUiState(orders = listOf(order("shop", OrderStatus.Assigned))).next)
    }

    @Test
    fun realtimeEventRefetches() {
        val repo = FakeOrders()
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        val before = repo.openCalls
        repo.open = Result.success(listOf(order("new", OrderStatus.Assigned)))
        repo.events.tryEmit(Unit)
        assertEquals(before + 1, repo.openCalls)
        assertEquals(listOf("new"), vm.state.value.orders.map { it.id })
    }

    @Test
    fun failedRefetchKeepsOldOrdersAndFlagsOffline() {
        val repo = FakeOrders().apply { open = Result.success(listOf(order("a", OrderStatus.Assigned))) }
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        repo.open = Result.failure(RuntimeException("no network"))
        vm.refresh()
        assertTrue(vm.state.value.offline)
        assertEquals(listOf("a"), vm.state.value.orders.map { it.id })
        assertFalse(vm.state.value.refreshing)
    }

    @Test
    fun deliveredCountIgnoresReturns() {
        val repo = FakeOrders().apply {
            closed = Result.success(
                listOf(
                    ClosedOrder("1", OrderStatus.Delivered, "A", null, PaymentOutcome.Cash, 100),
                    ClosedOrder("2", OrderStatus.Returned, "B", null, PaymentOutcome.Returned, null),
                ),
            )
        }
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        assertEquals(1, vm.state.value.deliveredCount)
        assertEquals(2, vm.state.value.closedToday.size)
    }

    @Test
    fun dayTotalsSplitCashFromMpesa() {
        val repo = FakeOrders().apply {
            open = Result.success(listOf(order("a", OrderStatus.Assigned)))
            closed = Result.success(
                listOf(
                    ClosedOrder("1", OrderStatus.Delivered, "A", null, PaymentOutcome.Cash, 2450),
                    ClosedOrder("2", OrderStatus.Delivered, "B", null, PaymentOutcome.Cash, 650),
                    ClosedOrder("3", OrderStatus.Delivered, "C", null, PaymentOutcome.Mpesa, 1800),
                    ClosedOrder("4", OrderStatus.Delivered, "D", null, PaymentOutcome.PaidUpfront, 900),
                    ClosedOrder("5", OrderStatus.Returned, "E", null, PaymentOutcome.Returned, 1200),
                ),
            )
        }
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        val s = vm.state.value
        assertEquals(3100, s.cashKes)
        assertEquals(1800, s.mpesaKes)
        assertEquals("Thursday 12 November", s.dateLabel)
    }

    @Test
    fun handedInCashAndCancelledOrdersDropOutOfToday() {
        val repo = FakeOrders().apply {
            closed = Result.success(
                listOf(
                    ClosedOrder("1", OrderStatus.Delivered, "A", null, PaymentOutcome.Cash, 2450, cashHandedIn = true),
                    ClosedOrder("2", OrderStatus.Delivered, "B", null, PaymentOutcome.Cash, 650),
                    ClosedOrder("3", OrderStatus.Cancelled, "C", null, PaymentOutcome.Cancelled, 900),
                ),
            )
        }
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        assertEquals(650, vm.state.value.cashKes)
        assertEquals(listOf("1", "2"), vm.state.value.closedToday.map { it.id })
    }

    @Test
    fun trackingStopsWhenNothingIsOnTheWay() {
        val repo = FakeOrders().apply { open = Result.success(listOf(order("a", OrderStatus.Assigned))) }
        TodayViewModel(repo, clock, tracker).onResume()
        assertEquals(1, tracker.stops)
    }

    @Test
    fun trackingKeepsGoingWhileAnOrderIsOnTheWay() {
        val repo = FakeOrders().apply { open = Result.success(listOf(order("a", OrderStatus.OnTheWay))) }
        TodayViewModel(repo, clock, tracker).onResume()
        assertEquals(0, tracker.stops)
    }

    @Test
    fun trackingIsNotStoppedByAFailedRefetch() {
        val repo = FakeOrders().apply { open = Result.failure(RuntimeException("offline")) }
        TodayViewModel(repo, clock, tracker).onResume()
        assertEquals(0, tracker.stops)
    }

    @Test
    fun resumeTrackingRestartsForTheOnTheWayOrder() {
        val repo = FakeOrders().apply { open = Result.success(listOf(order("a", OrderStatus.OnTheWay))) }
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        vm.resumeTracking()
        assertEquals(listOf("a" to "Ann"), tracker.started)
        assertTrue(vm.state.value.tracking)
    }

    @Test
    fun missingPermissionIsReported() {
        val repo = FakeOrders().apply { open = Result.success(listOf(order("a", OrderStatus.OnTheWay))) }
        tracker.permission = false
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        assertFalse(vm.state.value.locationPermission)
    }

    @Test
    fun failedHistoryLoadIsNotReadAsNoDeliveries() {
        val repo = FakeOrders().apply { closed = Result.failure(Exception("boom")) }
        val vm = TodayViewModel(repo, clock, tracker)
        vm.onResume()
        assertFalse(vm.state.value.closedKnown)
        repo.closed = Result.success(emptyList())
        vm.onResume()
        assertTrue(vm.state.value.closedKnown)
        repo.closed = Result.failure(Exception("boom"))
        vm.onResume()
        assertTrue(vm.state.value.closedKnown, "an earlier good load stays known")
    }
}
