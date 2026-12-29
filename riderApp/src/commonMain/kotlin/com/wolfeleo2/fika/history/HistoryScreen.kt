package com.wolfeleo2.fika.history

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LoadingIndicator
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.wolfeleo2.fika.orders.HistoryDay
import com.wolfeleo2.fika.orders.byDay
import com.wolfeleo2.fika.orders.timeLabel
import com.wolfeleo2.fika.theme.HeroBlock
import com.wolfeleo2.fika.theme.HeroHeadline
import com.wolfeleo2.fika.theme.MoneyPill
import com.wolfeleo2.fika.theme.Pill
import com.wolfeleo2.fika.theme.Road
import com.wolfeleo2.fika.today.SectionHeading
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScrollField
import androidx.compose.material3.ScrollFieldColors
import androidx.compose.material3.ScrollFieldDefaults
import androidx.compose.material3.ScrollFieldState
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberScrollFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.bold.AltArrowDown
import io.github.wolfeleo2.solaricons.bold.CheckSquare
import io.github.wolfeleo2.solaricons.boldduotone.Calendar
import io.github.wolfeleo2.solaricons.core.SolarIcon
import com.wolfeleo2.fika.orders.ClosedOrder
import com.wolfeleo2.fika.orders.HistoryPeriod
import com.wolfeleo2.fika.orders.HistoryUiState
import com.wolfeleo2.fika.orders.HistoryViewModel
import com.wolfeleo2.fika.orders.OrderStatus
import com.wolfeleo2.fika.orders.PaymentOutcome
import com.wolfeleo2.fika.orders.displayName
import com.wolfeleo2.fika.orders.formatKes
import com.wolfeleo2.fika.theme.FikaTheme
import com.wolfeleo2.fika.theme.ShimmerBox
import com.wolfeleo2.fika.theme.segmentedShapes
import com.wolfeleo2.fika.today.OfflineBanner
import fika.riderapp.generated.resources.*
import io.github.wolfeleo2.solaricons.bold.Calendar
import io.github.wolfeleo2.solaricons.boldduotone.BillCross
import io.github.wolfeleo2.solaricons.linear.AltArrowDown
import io.github.wolfeleo2.solaricons.linear.Calendar
import io.github.wolfeleo2.solaricons.linear.CalendarRange
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val SegmentGap = 2.dp

/** Keeps rows readable on tablets, foldables and landscape. */
private val ContentMaxWidth = 600.dp

private enum class HistoryFilter(val label: StringResource, val outcome: PaymentOutcome?) {
    All(Res.string.history_filter_all, null),
    Cash(Res.string.history_filter_cash, PaymentOutcome.Cash),
    Mpesa(Res.string.history_filter_mpesa, PaymentOutcome.Mpesa),
    Prepaid(Res.string.history_filter_prepaid, PaymentOutcome.PaidUpfront),
}

private val LocalDateSaver = Saver<LocalDate, String>(
    save = { it.toString() },
    restore = { LocalDate.parse(it) },
)

private fun formatDate(date: LocalDate, months: List<String>): String =
    "${months[date.monthNumber - 1]} ${date.dayOfMonth}, ${date.year}"

@Composable
fun HistoryRoute(
    contentPadding: PaddingValues,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    HistoryScreen(
        state = state,
        onSelectPeriod = viewModel::selectPeriod,
        onRefresh = viewModel::refresh,
        contentPadding = contentPadding,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onSelectPeriod: (HistoryPeriod) -> Unit,
    onRefresh: () -> Unit,
    contentPadding: PaddingValues,
) {
    val spacing = FikaTheme.spacing
    var filter by rememberSaveable { mutableStateOf(HistoryFilter.All) }

    val orders = state.orders
    val days = remember(orders, filter) {
        orders.filter { filter.outcome == null || it.outcome == filter.outcome }.byDay()
    }
    // A failed load with nothing to show must not read as "no deliveries".
    val loadFailed = state.offline && orders.isEmpty()

    PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh) {
        BoxWithConstraints {
            // The blue block is as wide as the screen; the rows under it stop at a readable width.
            val side = maxOf(spacing.md, (maxWidth - ContentMaxWidth) / 2)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + spacing.lg),
                verticalArrangement = Arrangement.spacedBy(SegmentGap),
            ) {
                item(key = "hero") {
                    HistoryHero(state, loadFailed, onSelectPeriod, contentPadding.calculateTopPadding())
                }

                if (state.offline) {
                    item(key = "offline") {
                        OfflineBanner(Modifier.padding(start = side, end = side, top = spacing.md), onRetry = onRefresh)
                    }
                }

                if (state.loading) {
                    item(key = "skeleton") {
                        HistorySkeleton(Modifier.padding(start = side, end = side, top = spacing.md))
                    }
                } else if (!loadFailed) {
                    if (orders.isNotEmpty()) {
                        item(key = "filters") {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().padding(top = spacing.sm),
                                contentPadding = PaddingValues(horizontal = side),
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                items(HistoryFilter.entries) { option ->
                                    FilterChip(
                                        selected = filter == option,
                                        onClick = { filter = option },
                                        label = { Text(stringResource(option.label)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    if (days.isEmpty()) {
                        item(key = "empty") {
                            HistoryEmptyState(
                                hasAnyInPeriod = orders.isNotEmpty(),
                                period = state.period,
                                modifier = Modifier.padding(start = side, end = side, top = spacing.xl),
                            )
                        }
                    }
                    days.forEach { day ->
                        item(key = "day-${day.date}") {
                            DayHeading(day, state.today, Modifier.animateItem().padding(horizontal = side - spacing.md))
                        }
                        itemsIndexed(day.orders, key = { _, order -> order.id }) { index, order ->
                            HistoryRow(
                                order = order,
                                shapes = segmentedShapes(index, day.orders.size),
                                modifier = Modifier.animateItem().padding(horizontal = side),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** What the rider owes the shop from these deliveries, or how many there were when they owe nothing. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HistoryHero(state: HistoryUiState, loadFailed: Boolean, onSelectPeriod: (HistoryPeriod) -> Unit, topInset: Dp) {
    val spacing = FikaTheme.spacing
    val summary = when {
        state.returnedCount == 0 -> stringResource(Res.string.history_delivered, state.deliveredCount)
        state.deliveredCount == 0 -> stringResource(Res.string.history_returned, state.returnedCount)
        else -> stringResource(Res.string.history_delivered_returned, state.deliveredCount, state.returnedCount)
    }
    HeroBlock(Road.Bend, topInset, Modifier.heightIn(min = topInset + 208.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.history_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            PeriodSelector(selected = state.period, today = state.today, onSelect = onSelectPeriod)
        }
        when {
            state.loading -> LoadingIndicator(Modifier.size(56.dp), color = FikaTheme.hero.content)
            loadFailed -> HeroHeadline(stringResource(Res.string.today_load_failed), maxSize = 40.sp)
            state.cashToHandInKes > 0 -> {
                Text(stringResource(Res.string.history_hand_in), style = MaterialTheme.typography.titleMedium)
                HeroHeadline(formatKes(state.cashToHandInKes), maxLines = 1)
                Text(summary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = spacing.xs))
            }
            else -> {
                HeroHeadline(summary, maxSize = 48.sp)
                Text(
                    text = if (state.cashCollectedKes > 0) {
                        stringResource(Res.string.history_cash_handed_in, formatKes(state.cashCollectedKes))
                    } else {
                        stringResource(Res.string.history_no_cash)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = spacing.xs),
                )
            }
        }
    }
}

/** The day, how many were delivered, and the cash still owed for it, so the days add up to the hero's amount. */
@Composable
private fun DayHeading(day: HistoryDay, today: LocalDate, modifier: Modifier = Modifier) {
    val months = stringArrayResource(Res.array.months_short)
    val date = day.date
    val delivered = day.deliveredCount
    SectionHeading(
        title = when (date) {
            null -> ""
            today -> stringResource(Res.string.history_period_today)
            today.minus(1, DateTimeUnit.DAY) -> stringResource(Res.string.history_period_yesterday)
            else -> "${date.day} ${months[date.month.ordinal]}"
        },
        trailing = when {
            day.cashToHandInKes > 0 -> stringResource(Res.string.history_day_hand_in, delivered, formatKes(day.cashToHandInKes))
            day.cashKes > 0 -> stringResource(Res.string.history_day_handed_in, delivered, formatKes(day.cashKes))
            else -> stringResource(Res.string.history_delivered, delivered)
        },
        modifier = modifier,
    )
}

/**
 * Month / day / year wheels. [ScrollField] is an endless pager and derives its value as
 * `currentPage % itemCount`, so the day wheel is rebuilt (keyed on [maxDays]) with the current
 * day carried over; otherwise changing month would silently change the selected day.
 * The wheels cannot hide future values, so a future pick snaps back to [today].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DateScrollPicker(
    date: LocalDate,
    today: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val months = stringArrayResource(Res.array.months_short)
    val years = remember(today) { ((today.year - 2)..today.year).toList() }

    val monthState = rememberScrollFieldState(itemCount = 12, index = date.monthNumber - 1)
    val yearState = rememberScrollFieldState(
        itemCount = years.size,
        index = years.indexOf(date.year).coerceAtLeast(0),
    )
    val year = years[yearState.selectedOption]
    val month = monthState.selectedOption + 1
    val maxDays = remember(month, year) { daysInMonth(year, month) }

    var day by remember { mutableIntStateOf(date.dayOfMonth) }
    val dayState = key(maxDays) {
        rememberScrollFieldState(itemCount = maxDays, index = day.coerceAtMost(maxDays) - 1)
    }
    LaunchedEffect(dayState) {
        snapshotFlow { dayState.selectedOption + 1 }.collect { day = it }
    }

    LaunchedEffect(year, month, dayState.selectedOption) {
        val picked = LocalDate(year, month, dayState.selectedOption + 1)
        if (picked > today) {
            yearState.animateScrollToOption(years.indexOf(today.year))
            monthState.animateScrollToOption(today.monthNumber - 1)
            dayState.animateScrollToOption(today.dayOfMonth - 1)
        } else {
            onDateChange(picked)
        }
    }

    val colors = ScrollFieldDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        selectedContentColor = MaterialTheme.colorScheme.onSurface,
        unselectedContentColor = MaterialTheme.colorScheme.outline,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(ScrollFieldDefaults.ScrollFieldHeight * 0.8f),
        horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Wheel(
            state = monthState,
            description = stringResource(Res.string.history_field_month),
            colors = colors,
            modifier = Modifier.weight(1.2f),
        ) { months[it] }
        Wheel(
            state = dayState,
            description = stringResource(Res.string.history_field_day),
            colors = colors,
            modifier = Modifier.weight(1f),
        ) { (it + 1).toString().padStart(2, '0') }
        Wheel(
            state = yearState,
            description = stringResource(Res.string.history_field_year),
            colors = colors,
            modifier = Modifier.weight(1f),
        ) { years[it].toString() }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Wheel(
    state: ScrollFieldState,
    description: String,
    colors: ScrollFieldColors,
    modifier: Modifier = Modifier,
    label: (index: Int) -> String,
) {
    ScrollField(
        state = state,
        colors = colors,
        modifier = modifier
            .fillMaxHeight()
            .semantics { contentDescription = description },
    ) { index, selected ->
        Text(
            text = label(index),
            style = if (selected) {
                MaterialTheme.typography.headlineMedium
            } else {
                MaterialTheme.typography.titleMedium
            },
            color = if (selected) colors.selectedContentColor else colors.unselectedContentColor,
            maxLines = 1,
        )
    }
}

private fun daysInMonth(year: Int, month: Int): Int = when (month) {
    2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

@Composable
private fun DatePill(text: String, selected: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHighest,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/**
 * One segment: a header row (icon, label, date pill) with the wheels revealed below it inside the
 * same container, so the segment itself grows when [expanded]. The header is a flat, transparent
 * list item; the outer [Surface] supplies the segmented shape and clips the ripple to it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DateRow(
    label: String,
    dateText: String,
    expanded: Boolean,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    picker: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val spacing = FikaTheme.spacing
    val flat = RectangleShape
    Surface(shape = shapes.shape, color = scheme.surfaceContainerHigh) {
        Column {
            SegmentedListItem(
                onClick = onClick,
                shapes = ListItemDefaults.shapes(flat, flat, flat, flat, flat, flat),
                colors = ListItemDefaults.segmentedColors(containerColor = Color.Transparent),
                leadingContent = {
                    SolarIcon(
                        icon = SolarIcons.Linear.CalendarRange,
                        contentDescription = null,
                        primaryColor = scheme.onSurfaceVariant,
                    )
                },
                trailingContent = { DatePill(text = dateText, selected = expanded) },
            ) {
                Text(text = label, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            }
            // The picker leaves composition when collapsed and is rebuilt from the date on expand.
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Box(Modifier.padding(start = spacing.md, end = spacing.md, bottom = spacing.md)) {
                    picker()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CustomDateRangeContent(
    initialFrom: LocalDate,
    initialTo: LocalDate,
    today: LocalDate,
    onApply: (from: LocalDate, to: LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 0 = From open, 1 = To open, -1 = both collapsed.
    var expanded by rememberSaveable { mutableIntStateOf(0) }
    var fromDate by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(initialFrom) }
    var toDate by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(initialTo) }
    val months = stringArrayResource(Res.array.months_short)

    val isInvalidRange = fromDate > toDate
    val spacing = FikaTheme.spacing
    val medium = ButtonDefaults.MediumContainerHeight

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md)
            .padding(bottom = spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = stringResource(Res.string.history_custom_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
            DateRow(
                label = stringResource(Res.string.history_range_from),
                dateText = formatDate(fromDate, months),
                expanded = expanded == 0,
                shapes = segmentedShapes(0, 2),
                onClick = { expanded = if (expanded == 0) -1 else 0 },
            ) {
                DateScrollPicker(date = fromDate, today = today, onDateChange = { fromDate = it })
            }
            DateRow(
                label = stringResource(Res.string.history_range_to),
                dateText = formatDate(toDate, months),
                expanded = expanded == 1,
                shapes = segmentedShapes(1, 2),
                onClick = { expanded = if (expanded == 1) -1 else 1 },
            ) {
                DateScrollPicker(date = toDate, today = today, onDateChange = { toDate = it })
            }
        }

        if (isInvalidRange) {
            Text(
                text = stringResource(Res.string.history_range_invalid),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(horizontal = spacing.xxs),
            )
        }

        Button(
            onClick = { onApply(fromDate, toDate) },
            enabled = !isInvalidRange,
            shapes = ButtonDefaults.shapesFor(medium),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = medium),
        ) {
            Text(
                text = stringResource(Res.string.history_custom_apply),
                style = ButtonDefaults.textStyleFor(medium),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomTimeframeBottomSheet(
    initialFrom: LocalDate,
    initialTo: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onApply: (from: LocalDate, to: LocalDate) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        CustomDateRangeContent(
            initialFrom = initialFrom,
            initialTo = initialTo,
            today = today,
            onApply = { from, to ->
                onApply(from, to)
                // Animate out first; removing the sheet right away skips the hide animation.
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    if (!sheetState.isVisible) onDismiss()
                }
            },
        )
    }
}

@Composable
private fun PeriodSelector(
    selected: HistoryPeriod,
    today: LocalDate,
    onSelect: (HistoryPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showCustomSheet by rememberSaveable { mutableStateOf(false) }
    val months = stringArrayResource(Res.array.months_short)

    val customRangeLabel = if (selected is HistoryPeriod.DateRange) {
        val from = selected.fromDate
        val to = selected.toDate
        val fromText = "${months[from.monthNumber - 1]} ${from.dayOfMonth}"
        val toText = if (from.monthNumber == to.monthNumber && from.year == to.year) {
            "${to.dayOfMonth}"
        } else {
            "${months[to.monthNumber - 1]} ${to.dayOfMonth}"
        }
        "$fromText–$toText"
    } else null

    val selectedLabel = when (selected) {
        HistoryPeriod.Today -> stringResource(Res.string.history_period_today)
        HistoryPeriod.Yesterday -> stringResource(Res.string.history_period_yesterday)
        HistoryPeriod.Week -> stringResource(Res.string.history_period_week)
        HistoryPeriod.Month -> stringResource(Res.string.history_period_month)
        is HistoryPeriod.DateRange -> customRangeLabel ?: stringResource(Res.string.history_period_custom)
    }

    val presets = listOf(
        HistoryPeriod.Today to stringResource(Res.string.history_period_today),
        HistoryPeriod.Yesterday to stringResource(Res.string.history_period_yesterday),
        HistoryPeriod.Week to stringResource(Res.string.history_period_week),
        HistoryPeriod.Month to stringResource(Res.string.history_period_month),
    )

    val chevronRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "period-chevron",
    )

    val hero = FikaTheme.hero
    val onHero = ButtonDefaults.buttonColors(containerColor = hero.road, contentColor = hero.content)

    Box(modifier = modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.TonalLeadingButton(
                    onClick = {
                        if (selected is HistoryPeriod.DateRange) showCustomSheet = true
                        else menuExpanded = true
                    },
                    colors = onHero,
                ) {
                    SolarIcon(
                        icon = SolarIcons.Linear.Calendar,
                        contentDescription = null,
                        modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                    )
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(
                        text = selectedLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TonalTrailingButton(
                    checked = menuExpanded,
                    onCheckedChange = { menuExpanded = it },
                    colors = onHero,
                    modifier = Modifier.semantics {
                        contentDescription = selectedLabel
                    },
                ) {
                    SolarIcon(
                        icon = SolarIcons.Linear.AltArrowDown,
                        contentDescription = null,
                        modifier = Modifier
                            .size(SplitButtonDefaults.TrailingIconSize)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            },
        )

        DropdownMenu(
            expanded = menuExpanded,
            shape = MenuDefaults.shape,
            onDismissRequest = { menuExpanded = false },
        ) {
            presets.forEach { (period, label) ->
                val isSelected = selected == period
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        menuExpanded = false
                        onSelect(period)
                    },
                    trailingIcon = if (isSelected) {
                        {
                            SolarIcon(
                                icon = SolarIcons.Bold.CheckSquare,
                                contentDescription = null,
                                primaryColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else null,
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        if (customRangeLabel != null) {
                            "${stringResource(Res.string.history_period_custom)} ($customRangeLabel)"
                        } else {
                            stringResource(Res.string.history_period_custom)
                        },
                    )
                },
                leadingIcon = {
                    SolarIcon(
                        icon = SolarIcons.Linear.CalendarRange,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = if (selected is HistoryPeriod.DateRange) {
                    {
                        SolarIcon(
                            icon = SolarIcons.Bold.CheckSquare,
                            contentDescription = null,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else null,
                onClick = {
                    menuExpanded = false
                    showCustomSheet = true
                },
            )
        }
    }

    if (showCustomSheet) {
        val (initFrom, initTo) = (selected as? HistoryPeriod.DateRange)
            ?.let { it.fromDate to it.toDate }
            ?: (today to today)
        CustomTimeframeBottomSheet(
            initialFrom = initFrom,
            initialTo = initTo,
            today = today,
            onDismiss = { showCustomSheet = false },
            onApply = { from, to -> onSelect(HistoryPeriod.DateRange(from, to)) },
        )
    }
}

@Preview
@Composable
private fun CustomTimeframeBottomSheetPreview() {
    val sampleDate = LocalDate(2026, 11, 12)
    FikaTheme {
        Surface {
            CustomDateRangeContent(
                initialFrom = sampleDate,
                initialTo = sampleDate,
                today = sampleDate,
                onApply = { _, _ -> },
            )
        }
    }
}

/** Matches FilterChips + 3 segmented HistoryRows while loading. */
@Composable
private fun HistorySkeleton(modifier: Modifier = Modifier) {
    val spacing = FikaTheme.spacing

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        // Filter chip placeholders
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
            ShimmerBox(Modifier.width(52.dp).height(32.dp), shape = FikaTheme.shapes.small)
            ShimmerBox(Modifier.width(68.dp).height(32.dp), shape = FikaTheme.shapes.small)
            ShimmerBox(Modifier.width(76.dp).height(32.dp), shape = FikaTheme.shapes.small)
            ShimmerBox(Modifier.width(76.dp).height(32.dp), shape = FikaTheme.shapes.small)
        }

        // 3 segmented history row placeholders
        Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
            HistoryRowSkeleton(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
            HistoryRowSkeleton(RoundedCornerShape(4.dp))
            HistoryRowSkeleton(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
        }
    }
}

@Composable
private fun HistoryRowSkeleton(shape: RoundedCornerShape) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = FikaTheme.spacing.md, vertical = FikaTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShimmerBox(Modifier.width(104.dp).height(16.dp))
                ShimmerBox(Modifier.width(140.dp).height(13.dp))
            }
            ShimmerBox(Modifier.width(76.dp).height(15.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HistoryRow(order: ClosedOrder, shapes: ListItemShapes, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val amount = formatKes(order.amountKes ?: 0)
    val outcomeText = when (order.outcome) {
        PaymentOutcome.PaidUpfront -> stringResource(Res.string.outcome_paid_upfront)
        PaymentOutcome.Mpesa -> stringResource(Res.string.outcome_mpesa, amount)
        PaymentOutcome.Cash -> stringResource(Res.string.outcome_cash, amount)
        PaymentOutcome.NotPaid -> stringResource(Res.string.outcome_not_paid)
        PaymentOutcome.Returned -> stringResource(Res.string.outcome_returned)
        PaymentOutcome.Cancelled -> stringResource(Res.string.outcome_cancelled)
    }

    val time = order.closedAt?.let { at ->
        order.minutesTaken?.let { stringResource(Res.string.history_time_taken, timeLabel(at), it) } ?: timeLabel(at)
    }

    // Read-only: the row opens nothing, so it takes no taps.
    SegmentedListItem(
        onClick = {},
        enabled = false,
        shapes = shapes,
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(
            disabledContainerColor = scheme.surfaceContainer,
            disabledContentColor = scheme.onSurface,
            disabledSupportingContentColor = scheme.onSurfaceVariant,
        ),
        supportingContent = {
            Column {
                order.where?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                order.items?.takeIf { it.isNotBlank() }?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                time?.let { Text(it) }
            }
        },
        trailingContent = {
            when (order.outcome) {
                PaymentOutcome.Cash -> MoneyPill(outcomeText, paid = false)
                PaymentOutcome.PaidUpfront, PaymentOutcome.Mpesa -> MoneyPill(outcomeText, paid = true)
                PaymentOutcome.NotPaid -> Pill(outcomeText, scheme.errorContainer, scheme.onErrorContainer)
                PaymentOutcome.Returned, PaymentOutcome.Cancelled -> Pill(outcomeText, scheme.inverseSurface, scheme.inverseOnSurface)
            }
        },
    ) {
        Text(displayName(order.customerFirstName), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun HistoryEmptyState(
    hasAnyInPeriod: Boolean,
    period: HistoryPeriod,
    modifier: Modifier = Modifier,
) {
    val hintRes = if (period == HistoryPeriod.Today) {
        Res.string.history_empty_hint
    } else {
        Res.string.history_empty_period_hint
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs),
    ) {
        SolarIcon(
            icon = SolarIcons.BoldDuotone.BillCross,
            contentDescription = null,
            primaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = stringResource(if (hasAnyInPeriod) Res.string.history_empty_filter_title else Res.string.history_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(hintRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val sampleClosed = listOf(
    ClosedOrder(
        id = "1",
        status = OrderStatus.Delivered,
        customerFirstName = "Collins",
        landmark = "Lanet, next to the Total petrol station",
        outcome = PaymentOutcome.Cash,
        amountKes = 1100,
        cashHandedIn = false,
        items = "1 cap, 1 belt",
        closedAt = Instant.parse("2026-11-12T06:32:00Z"),
        pickedUpAt = Instant.parse("2026-11-12T06:18:00Z"),
    ),
    ClosedOrder(
        id = "2",
        status = OrderStatus.Returned,
        customerFirstName = "Rose",
        landmark = "Section 58, blue gate",
        outcome = PaymentOutcome.Returned,
        amountKes = 2900,
        cashHandedIn = false,
        items = "1 pair of heels",
        closedAt = Instant.parse("2026-11-12T06:10:00Z"),
        pickedUpAt = Instant.parse("2026-11-12T05:39:00Z"),
    ),
    ClosedOrder(
        id = "3",
        status = OrderStatus.Delivered,
        customerFirstName = "Ibrahim",
        landmark = "Milimani",
        outcome = PaymentOutcome.NotPaid,
        amountKes = 2200,
        cashHandedIn = false,
        items = "1 pair of jeans",
        closedAt = Instant.parse("2026-11-12T05:48:00Z"),
        pickedUpAt = Instant.parse("2026-11-12T05:26:00Z"),
    ),
    ClosedOrder(
        id = "4",
        status = OrderStatus.Delivered,
        customerFirstName = "Samuel",
        landmark = "Naka estate, block B",
        outcome = PaymentOutcome.Mpesa,
        amountKes = 3800,
        cashHandedIn = false,
        items = "2 shirts, 1 tie",
        closedAt = Instant.parse("2026-11-12T05:06:00Z"),
        pickedUpAt = Instant.parse("2026-11-12T04:50:00Z"),
    ),
    ClosedOrder(
        id = "5",
        status = OrderStatus.Delivered,
        customerFirstName = "Wanjiru",
        landmark = "Opposite Naivas Milimani",
        outcome = PaymentOutcome.Cash,
        amountKes = 3500,
        cashHandedIn = true,
        items = "2 dresses, 1 scarf",
        closedAt = Instant.parse("2026-11-11T13:20:00Z"),
        pickedUpAt = Instant.parse("2026-11-11T12:54:00Z"),
    ),
    ClosedOrder(
        id = "6",
        status = OrderStatus.Delivered,
        customerFirstName = "Kevin",
        landmark = "Kiamunyi",
        outcome = PaymentOutcome.PaidUpfront,
        amountKes = 1500,
        cashHandedIn = false,
        items = "1 denim jacket",
        closedAt = Instant.parse("2026-11-10T11:05:00Z"),
        pickedUpAt = Instant.parse("2026-11-10T10:46:00Z"),
    ),
)

@Preview
@Composable
private fun HistoryScreenPreview() {
    FikaTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HistoryScreen(
                state = HistoryUiState(
                    today = LocalDate(2026, 11, 12),
                    loading = false,
                    orders = sampleClosed,
                ),
                onSelectPeriod = {},
                onRefresh = {},
                contentPadding = PaddingValues(0.dp),
            )
        }
    }
}

@Preview
@Composable
private fun HistoryScreenLoadingPreview() {
    FikaTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HistoryScreen(
                state = HistoryUiState(
                    today = LocalDate(2026, 11, 12),
                    loading = true,
                    period = HistoryPeriod.Week,
                ),
                onSelectPeriod = {},
                onRefresh = {},
                contentPadding = PaddingValues(0.dp),
            )
        }
    }
}

@Preview
@Composable
private fun HistoryScreenDarkPreview() {
    FikaTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HistoryScreen(
                state = HistoryUiState(today = LocalDate(2026, 11, 12), loading = false, period = HistoryPeriod.Week, orders = sampleClosed),
                onSelectPeriod = {},
                onRefresh = {},
                contentPadding = PaddingValues(0.dp),
            )
        }
    }
}

@Preview
@Composable
private fun HistoryScreenEmptyPreview() {
    FikaTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HistoryScreen(
                state = HistoryUiState(today = LocalDate(2026, 11, 12), loading = false),
                onSelectPeriod = {},
                onRefresh = {},
                contentPadding = PaddingValues(0.dp),
            )
        }
    }
}
