package com.wolfeleo2.fika.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

sealed interface HistoryPeriod {
    data object Today : HistoryPeriod
    data object Yesterday : HistoryPeriod
    data object Week : HistoryPeriod
    data object Month : HistoryPeriod
    data class DateRange(val fromDate: LocalDate, val toDate: LocalDate) : HistoryPeriod
}

data class HistoryUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val offline: Boolean = false,
    /** Today in Africa/Nairobi; the date picker never goes past it. */
    val today: LocalDate,
    val period: HistoryPeriod = HistoryPeriod.Today,
    val orders: List<ClosedOrder> = emptyList(),
) {
    val deliveredCount: Int get() = orders.count { it.status == OrderStatus.Delivered }
    val returnedCount: Int get() = orders.count { it.status == OrderStatus.Returned }
    val cashCollectedKes: Int get() = orders.cashKes()

    /** Cash from these deliveries the rider still holds: the shop hasn't confirmed receiving it. */
    val cashToHandInKes: Int get() = orders.cashToHandInKes()
}

private fun List<ClosedOrder>.cashToHandInKes() = filterNot { it.cashHandedIn }.cashKes()

private fun List<ClosedOrder>.cashKes() = filter { it.outcome == PaymentOutcome.Cash }.sumOf { it.amountKes ?: 0 }

/** One Africa/Nairobi day of closed orders. [date] is null only if the server sent no closing time. */
class HistoryDay(val date: LocalDate?, val orders: List<ClosedOrder>) {
    val deliveredCount: Int get() = orders.count { it.status == OrderStatus.Delivered }
    val cashKes: Int get() = orders.cashKes()
    val cashToHandInKes: Int get() = orders.cashToHandInKes()
}

/** Groups by day, keeping the order the list came in (newest first). */
fun List<ClosedOrder>.byDay(): List<HistoryDay> =
    groupBy { it.closedAt?.toLocalDateTime(NairobiTime)?.date }.map { (date, orders) -> HistoryDay(date, orders) }

class HistoryViewModel(
    private val repo: OrdersRepository,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState(today = clock.now().toLocalDateTime(NairobiTime).date))
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            repo.changes().collect { load(_state.value.period, showSpinner = false, showSkeleton = false) }
        }
    }

    /** Refresh silently when returning to the History tab or resuming the app. */
    fun onResume() = load(_state.value.period, showSpinner = false, showSkeleton = false)

    fun refresh() = load(_state.value.period, showSpinner = true, showSkeleton = false)

    /** Switch between Today, the last 7 days, or a custom DateRange. */
    fun selectPeriod(period: HistoryPeriod) {
        if (_state.value.period == period) return
        // Dropped, so a failed load can't show the old period's cash under the new period's name.
        _state.update { it.copy(period = period, loading = true, orders = emptyList()) }
        load(period, showSpinner = false, showSkeleton = true)
    }

    private fun load(period: HistoryPeriod, showSpinner: Boolean, showSkeleton: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (showSpinner) _state.update { it.copy(refreshing = true) }
            else if (showSkeleton) _state.update { it.copy(loading = true) }

            val todayStart = startOfTodayNairobi(clock.now())
            val result = fetchPeriod(period, todayStart)

            _state.update { s ->
                if (s.period != period) return@update s
                s.copy(
                    today = todayStart.toLocalDateTime(NairobiTime).date,
                    loading = false,
                    refreshing = false,
                    offline = result.isFailure,
                    // Keep showing the last good list when offline.
                    orders = result.getOrNull() ?: s.orders,
                )
            }
        }
    }

    /** Days are Africa/Nairobi calendar days; a DateRange is inclusive of both ends. */
    private suspend fun fetchPeriod(
        period: HistoryPeriod,
        todayStart: Instant,
    ): Result<List<ClosedOrder>> = when (period) {
        HistoryPeriod.Today -> repo.closedSince(todayStart)
        HistoryPeriod.Yesterday -> repo.closedSince(since = todayStart - 1.days, until = todayStart)
        HistoryPeriod.Week -> repo.closedSince(todayStart - 6.days)
        HistoryPeriod.Month -> {
            val today = todayStart.toLocalDateTime(NairobiTime).date
            val monthStart = LocalDate(today.year, today.month, 1).atStartOfDayIn(NairobiTime)
            repo.closedSince(monthStart)
        }
        is HistoryPeriod.DateRange -> repo.closedSince(
            since = period.fromDate.atStartOfDayIn(NairobiTime),
            until = period.toDate.plus(1, DateTimeUnit.DAY).atStartOfDayIn(NairobiTime),
        )
    }
}
