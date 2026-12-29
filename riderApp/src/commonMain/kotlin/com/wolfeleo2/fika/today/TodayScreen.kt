package com.wolfeleo2.fika.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wolfeleo2.fika.orders.ClosedOrder
import com.wolfeleo2.fika.orders.Order
import com.wolfeleo2.fika.orders.OrderStatus
import com.wolfeleo2.fika.orders.PaymentMode
import com.wolfeleo2.fika.orders.PaymentOutcome
import com.wolfeleo2.fika.orders.TodayUiState
import com.wolfeleo2.fika.orders.TodayViewModel
import com.wolfeleo2.fika.orders.displayName
import com.wolfeleo2.fika.orders.etaMinutes
import com.wolfeleo2.fika.orders.formatDistance
import com.wolfeleo2.fika.orders.formatKes
import com.wolfeleo2.fika.theme.FikaTheme
import com.wolfeleo2.fika.theme.HeroBlock
import com.wolfeleo2.fika.theme.HeroButton
import com.wolfeleo2.fika.theme.HeroHeadline
import com.wolfeleo2.fika.theme.HeroIconButton
import com.wolfeleo2.fika.theme.MoneyPill
import com.wolfeleo2.fika.theme.RiderRoad
import com.wolfeleo2.fika.theme.Road
import com.wolfeleo2.fika.theme.ShimmerBox
import com.wolfeleo2.fika.theme.segmentedShapes
import com.wolfeleo2.fika.tracking.TrackingBanner
import com.wolfeleo2.fika.tracking.rememberTrackingPermissions
import fika.riderapp.generated.resources.*
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.bold.Gps
import io.github.wolfeleo2.solaricons.bold.Phone
import io.github.wolfeleo2.solaricons.bold.Plane
import io.github.wolfeleo2.solaricons.boldduotone.BillList
import io.github.wolfeleo2.solaricons.boldduotone.Card
import io.github.wolfeleo2.solaricons.boldduotone.Wallet
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.AltArrowRight
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Gap between rows of one segmented list; sections get their own top padding. */
private val SegmentGap = 2.dp

/** Always kept free between the time and the address on a delivery in progress, for the rider's dot. */
private val RoadGap = 72.dp

@Composable
fun TodayRoute(
    shopName: String?,
    riderName: String?,
    onOpenOrder: (String) -> Unit,
    onStartDelivery: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenHistory: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permissions = rememberTrackingPermissions()
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    TodayScreen(
        state = state,
        shopName = shopName,
        riderName = riderName,
        onRefresh = viewModel::refresh,
        onOpenOrder = onOpenOrder,
        onStartDelivery = onStartDelivery,
        onNavigate = onNavigate,
        onOpenHistory = onOpenHistory,
        onResumeTracking = viewModel::resumeTracking,
        onOpenSettings = permissions::openSettings,
        contentPadding = contentPadding,
    )
}

/**
 * One blue block says what to do now, and the rest of the day is a plain list under it. The block fills most of
 * the screen while a delivery is on the way and shrinks between deliveries, when choosing from the list matters more.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TodayScreen(
    state: TodayUiState,
    shopName: String?,
    riderName: String?,
    onRefresh: () -> Unit,
    onOpenOrder: (String) -> Unit,
    onStartDelivery: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onResumeTracking: () -> Unit,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues,
) {
    val spacing = FikaTheme.spacing
    val topInset = contentPadding.calculateTopPadding()
    val riding = state.onTheWay
    val next = state.next
    // A failed first load leaves the list empty, which must not read as "no deliveries".
    val loadFailed = state.isEmpty && state.offline
    val dayDone = state.isEmpty && !state.offline && state.deliveredCount > 0
    val trackingOff = riding != null && !state.tracking

    PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh) {
        BoxWithConstraints {
            // Leaves the next section peeking out above the nav bar. A banner below needs that room and more.
            val tall = maxHeight * if (trackingOff || state.offline) 0.52f else 0.72f
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + spacing.lg),
                verticalArrangement = Arrangement.spacedBy(SegmentGap),
            ) {
                item(key = "hero") {
                    when {
                        state.loading -> LoadingHero(shopName, topInset)
                        riding != null -> RidingHero(
                            order = riding,
                            shopName = shopName,
                            topInset = topInset,
                            onOpen = { onOpenOrder(riding.id) },
                            onNavigate = { onNavigate(riding.id) },
                            modifier = Modifier.heightIn(min = tall),
                        )
                        next != null -> NextHero(
                            order = next,
                            shopName = shopName,
                            topInset = topInset,
                            onOpen = { onOpenOrder(next.id) },
                            onStart = { onStartDelivery(next.id) },
                        )
                        state.atShop.isNotEmpty() -> MessageHero(
                            shopName, topInset,
                            title = stringResource(Res.string.today_pick_up_at_shop, state.atShop.size),
                            text = stringResource(Res.string.today_pick_up_hint),
                        )
                        loadFailed -> MessageHero(
                            shopName, topInset,
                            title = stringResource(Res.string.today_load_failed),
                            text = stringResource(Res.string.error_no_connection),
                        ) {
                            HeroButton(onRefresh, Modifier.fillMaxWidth().padding(top = spacing.lg)) {
                                Text(stringResource(Res.string.action_try_again), style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        dayDone -> DoneHero(state, shopName, riderName, topInset)
                        else -> MessageHero(
                            shopName, topInset,
                            title = stringResource(
                                // If today's history failed to load, or everything came back, "No deliveries yet" would be false.
                                if (state.closedKnown && state.closedToday.isEmpty()) Res.string.today_empty_title
                                else Res.string.today_nothing_now,
                            ),
                            text = stringResource(Res.string.today_empty_hint),
                        )
                    }
                }

                if (state.offline && !loadFailed) {
                    item(key = "offline") {
                        OfflineBanner(
                            Modifier.padding(start = spacing.md, end = spacing.md, top = spacing.md),
                            message = stringResource(Res.string.today_load_failed),
                            onRetry = onRefresh,
                        )
                    }
                }

                if (state.loading) {
                    item(key = "list-gap") { Spacer(Modifier.height(spacing.sm)) }
                    items(3) { RowSkeleton(segmentedShapes(it, 3).shape) }
                } else {
                    if (trackingOff) {
                        item(key = "tracking-banner") {
                            TrackingBanner(
                                state.locationPermission, onResumeTracking, onOpenSettings,
                                Modifier.padding(start = spacing.md, end = spacing.md, top = spacing.md),
                            )
                        }
                    }

                    val more = state.upNext.size
                    if (state.inBag.isNotEmpty()) {
                        item(key = "in-bag") {
                            SectionHeading(
                                title = stringResource(if (next != null) Res.string.today_also_in_bag else Res.string.today_in_bag, state.inBag.size),
                                trailing = if (riding != null && state.atShop.isNotEmpty()) stringResource(Res.string.today_more_to_deliver, more) else null,
                                modifier = Modifier.animateItem(),
                            )
                        }
                        orderRows(state.inBag, onOpenOrder)
                    }
                    if (state.atShop.isNotEmpty()) {
                        // With an empty bag and nothing on the way, the hero already says this.
                        item(key = "at-shop") {
                            if (riding != null || next != null) {
                                SectionHeading(stringResource(Res.string.today_at_shop, state.atShop.size), Modifier.animateItem())
                            } else {
                                Spacer(Modifier.height(spacing.sm))
                            }
                        }
                        orderRows(state.atShop, onOpenOrder)
                    }

                    if (dayDone) {
                        item(key = "done") {
                            Column(
                                Modifier.padding(start = spacing.md, end = spacing.md, top = spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(SegmentGap),
                            ) {
                                val rows = if (state.mpesaKes > 0) 2 else 1
                                if (state.mpesaKes > 0) {
                                    InfoRow(
                                        icon = SolarIcons.BoldDuotone.Card,
                                        title = stringResource(Res.string.today_mpesa, formatKes(state.mpesaKes)),
                                        text = stringResource(Res.string.today_mpesa_hint),
                                        shapes = segmentedShapes(0, rows),
                                    )
                                }
                                InfoRow(
                                    icon = SolarIcons.BoldDuotone.BillList,
                                    title = stringResource(Res.string.today_see_deliveries),
                                    shapes = segmentedShapes(rows - 1, rows),
                                    onClick = onOpenHistory,
                                )
                            }
                        }
                    } else if (state.closedKnown && state.cashKes > 0) {
                        item(key = "cash") {
                            InfoRow(
                                icon = SolarIcons.BoldDuotone.Wallet,
                                title = stringResource(Res.string.today_cash_on_you),
                                value = formatKes(state.cashKes),
                                shapes = segmentedShapes(0, 1),
                                onClick = onOpenHistory,
                                modifier = Modifier.animateItem().padding(start = spacing.md, end = spacing.md, top = spacing.lg),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Which shop's deliveries these are: a rider with two shops has two accounts and must be able to tell. */
@Composable
private fun ShopName(name: String?) {
    // Takes its line even while the shop loads, so the text below doesn't jump when the name arrives.
    Text(
        text = name.orEmpty(),
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(bottom = FikaTheme.spacing.md),
    )
}

/** The delivery in progress. Glance order: how long, then where, then how much to collect, then one big action. */
@Composable
private fun RidingHero(
    order: Order,
    shopName: String?,
    topInset: Dp,
    onOpen: () -> Unit,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = FikaTheme.spacing
    val firstName = displayName(order.customerName).substringBefore(' ')
    val eta = order.etaSeconds
    HeroBlock(road = null, topInset, modifier, onClick = onOpen, onClickLabel = stringResource(Res.string.action_open_delivery)) {
        ShopName(shopName)
        // Until the first time estimate arrives, the customer is the headline.
        Text(
            text = if (eta != null) stringResource(Res.string.today_on_the_way_to, firstName) else stringResource(Res.string.status_on_the_way),
            style = MaterialTheme.typography.titleLarge,
        )
        HeroHeadline(
            text = if (eta != null) stringResource(Res.string.today_eta, etaMinutes(eta)) else firstName,
            maxSize = 104.sp,
            maxLines = 1,
            modifier = Modifier.semantics { heading() },
        )
        order.distanceM?.let {
            Text(stringResource(Res.string.distance_away, formatDistance(it)), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.weight(1f))
        RiderRoad(Modifier.height(RoadGap))
        Spacer(Modifier.weight(1f))
        Destination(order, MaterialTheme.typography.titleLarge)
        CollectPill(order, large = true)
        HeroActions(order, height = 72.dp) {
            // Without a pin there is nowhere to navigate to, but the delivery can still be finished from its page.
            if (order.hasDestination) {
                HeroButton(onNavigate, Modifier.weight(1f), height = 72.dp) {
                    SolarIcon(SolarIcons.Bold.Plane, contentDescription = null, modifier = Modifier.size(24.dp))
                    Text(
                        stringResource(Res.string.action_navigate),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = spacing.sm),
                    )
                }
            } else {
                HeroButton(onOpen, Modifier.weight(1f), height = 72.dp) {
                    Text(stringResource(Res.string.action_open_delivery), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

/** Nothing on the way: the order in the bag to do next. */
@Composable
private fun NextHero(order: Order, shopName: String?, topInset: Dp, onOpen: () -> Unit, onStart: () -> Unit) {
    HeroBlock(Road.Bend, topInset, onClick = onOpen, onClickLabel = stringResource(Res.string.action_open_delivery)) {
        ShopName(shopName)
        Text(stringResource(Res.string.today_next_in_bag), style = MaterialTheme.typography.titleMedium)
        HeroHeadline(displayName(order.customerName), Modifier.semantics { heading() })
        Spacer(Modifier.height(FikaTheme.spacing.xs))
        Destination(order, MaterialTheme.typography.titleMedium)
        CollectPill(order, large = false)
        HeroActions(order, height = 60.dp) {
            // No pin yet: opening the order shows the number to call, rather than setting off to nowhere.
            HeroButton(if (order.hasDestination) onStart else onOpen, Modifier.weight(1f)) {
                Text(
                    stringResource(if (order.hasDestination) Res.string.action_start_delivery else Res.string.action_open_delivery),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

/** After the last delivery: what the rider still owes the shop. */
@Composable
private fun DoneHero(state: TodayUiState, shopName: String?, riderName: String?, topInset: Dp) {
    val firstName = riderName?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
    HeroBlock(Road.Bend, topInset) {
        ShopName(shopName)
        Text(stringResource(Res.string.today_delivered_count, state.deliveredCount), style = MaterialTheme.typography.titleMedium)
        HeroHeadline(
            text = if (firstName != null) stringResource(Res.string.today_done_name, firstName) else stringResource(Res.string.today_done),
            modifier = Modifier.semantics { heading() },
        )
        if (state.cashKes > 0) {
            Spacer(Modifier.height(FikaTheme.spacing.xl))
            Text(stringResource(Res.string.today_hand_in), style = MaterialTheme.typography.titleMedium)
            HeroHeadline(formatKes(state.cashKes), maxLines = 1)
        }
    }
}

@Composable
private fun MessageHero(shopName: String?, topInset: Dp, title: String, text: String, action: @Composable () -> Unit = {}) {
    HeroBlock(Road.Bend, topInset) {
        ShopName(shopName)
        HeroHeadline(title, Modifier.semantics { heading() })
        Spacer(Modifier.height(FikaTheme.spacing.sm))
        Text(text, style = MaterialTheme.typography.titleMedium)
        action()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LoadingHero(shopName: String?, topInset: Dp) {
    HeroBlock(Road.Bend, topInset, Modifier.heightIn(min = topInset + 240.dp)) {
        ShopName(shopName)
        LoadingIndicator(Modifier.size(56.dp), color = FikaTheme.hero.content)
    }
}

/** The customer's own words first, then the area name from the pin, or that there is no location at all. */
@Composable
private fun Destination(order: Order, style: TextStyle) {
    order.where?.let { Text(it, style = style, maxLines = 3, overflow = TextOverflow.Ellipsis) }
    if (!order.hasDestination) {
        Row(
            Modifier.padding(top = FikaTheme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs),
        ) {
            SolarIcon(SolarIcons.Bold.Gps, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(Res.string.today_no_location), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun CollectPill(order: Order, large: Boolean) {
    val collect = order.collectKes
    MoneyPill(
        text = if (collect != null) stringResource(Res.string.badge_collect, formatKes(collect)) else stringResource(Res.string.detail_paid),
        paid = collect == null,
        large = large,
        modifier = Modifier.padding(top = FikaTheme.spacing.sm),
    )
}

@Composable
private fun HeroActions(order: Order, height: Dp, primary: @Composable RowScope.() -> Unit) {
    val uriHandler = LocalUriHandler.current
    Row(Modifier.padding(top = FikaTheme.spacing.md), horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.sm)) {
        primary()
        // No phone, no call button: a button that does nothing is worse than none.
        order.customerPhone?.let { phone ->
            HeroIconButton(SolarIcons.Bold.Phone, stringResource(Res.string.action_call), { uriHandler.openUri("tel:$phone") }, height)
        }
    }
}

@Composable
internal fun SectionHeading(title: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val spacing = FikaTheme.spacing
    Row(
        modifier.fillMaxWidth().padding(start = spacing.lg, end = spacing.lg, top = spacing.lg, bottom = spacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        trailing?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.orderRows(orders: List<Order>, onOpen: (String) -> Unit) {
    itemsIndexed(orders, key = { _, order -> order.id }) { index, order ->
        OrderRow(
            order = order,
            shapes = segmentedShapes(index, orders.size),
            modifier = Modifier.animateItem().padding(horizontal = FikaTheme.spacing.md),
            onClick = { onOpen(order.id) },
        )
    }
}

/** One order in the list: who, how much, where. Its items and notes are on the order's own page. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OrderRow(order: Order, shapes: ListItemShapes, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val collect = order.collectKes
    val place = order.where
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier,
        // Same raised card colour as History, so rows read the same on every tab.
        colors = ListItemDefaults.segmentedColors(containerColor = scheme.surfaceContainer),
        supportingContent = if (place == null && order.hasDestination) null else {
            {
                Column {
                    place?.let { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    if (!order.hasDestination) {
                        Text(stringResource(Res.string.today_no_location), style = MaterialTheme.typography.titleSmall, color = scheme.error)
                    }
                }
            }
        },
        trailingContent = {
            MoneyPill(if (collect != null) formatKes(collect) else stringResource(Res.string.detail_paid), paid = collect == null)
        },
    ) {
        Text(displayName(order.customerName), style = MaterialTheme.typography.titleMedium)
    }
}

/** A single fact or link under the list. With [onClick] it shows an arrow. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InfoRow(
    icon: SolarIcon,
    title: String,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    text: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    SegmentedListItem(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shapes = shapes,
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(
            containerColor = scheme.surfaceContainer,
            disabledContainerColor = scheme.surfaceContainer,
            disabledContentColor = scheme.onSurface,
            disabledLeadingContentColor = scheme.onSurfaceVariant,
            disabledSupportingContentColor = scheme.onSurfaceVariant,
        ),
        leadingContent = { SolarIcon(icon, contentDescription = null, modifier = Modifier.size(24.dp)) },
        supportingContent = text?.let { { Text(it) } },
        trailingContent = if (onClick == null) null else {
            {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs)) {
                    value?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface) }
                    SolarIcon(SolarIcons.Linear.AltArrowRight, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
        },
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

/** Matches [OrderRow] so the list doesn't jump when it loads. */
@Composable
private fun RowSkeleton(shape: Shape) {
    val spacing = FikaTheme.spacing
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = spacing.md),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ShimmerBox(Modifier.width(120.dp).height(18.dp))
                ShimmerBox(Modifier.width(80.dp).height(18.dp))
            }
            ShimmerBox(Modifier.width(200.dp).height(14.dp))
        }
    }
}

/** A load failed and what's shown may be stale. With [onRetry], the banner offers "Try again". */
@Composable
internal fun OfflineBanner(
    modifier: Modifier = Modifier,
    message: String = stringResource(Res.string.error_no_connection),
    onRetry: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = FikaTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            Modifier.padding(start = FikaTheme.spacing.md, end = FikaTheme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(vertical = FikaTheme.spacing.sm),
            )
            onRetry?.let {
                TextButton(
                    onClick = it,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(Res.string.action_try_again)) }
            }
        }
    }
}

private val PreviewOrders = listOf(
    Order(
        id = "ord-1",
        code = "FK-104",
        status = OrderStatus.OnTheWay,
        customerName = "Wanjiku Mwangi",
        customerPhone = "+254712345678",
        landmark = "Delta Towers, 4th Floor",
        items = "2x Flat White, 1x Croissant",
        paymentMode = PaymentMode.Prepaid,
        paid = true,
        amountKes = 850,
        destLat = -1.268,
        destLng = 36.811,
        riderNotes = "Call upon arrival",
        etaSeconds = 480,
        distanceM = 1400,
    ),
    Order(
        id = "ord-2",
        code = "FK-105",
        status = OrderStatus.PickedUp,
        customerName = "Brian Ochieng",
        customerPhone = "+254722334455",
        landmark = "Riverside Square, Block B",
        items = "1x Iced Latte, 1x Blueberry Muffin",
        paymentMode = PaymentMode.PayOnDelivery,
        paid = false,
        amountKes = 650,
        destLat = -1.261,
        destLng = 36.804,
        riderNotes = null,
        etaSeconds = null,
        distanceM = null,
    ),
    Order(
        id = "ord-3",
        code = "FK-106",
        status = OrderStatus.Assigned,
        customerName = "Amina Hassan",
        customerPhone = "+254733445566",
        landmark = null,
        items = "3x Cappuccino",
        paymentMode = PaymentMode.Prepaid,
        paid = true,
        amountKes = 1200,
        destLat = null,
        destLng = null,
        riderNotes = null,
        etaSeconds = null,
        distanceM = null,
    ),
)

private val PreviewClosed = listOf(
    ClosedOrder(
        id = "ord-0",
        status = OrderStatus.Delivered,
        customerFirstName = "Kevin",
        landmark = "ABC Place",
        outcome = PaymentOutcome.Cash,
        amountKes = 500,
    ),
    ClosedOrder(
        id = "ord-00",
        status = OrderStatus.Delivered,
        customerFirstName = "Faith",
        landmark = "Sarit Centre",
        outcome = PaymentOutcome.Mpesa,
        amountKes = 750,
    ),
)

@Composable
private fun PreviewToday(state: TodayUiState, dark: Boolean = false) {
    FikaTheme(darkTheme = dark) {
        // MainScreen provides this Surface in the app.
        Surface(Modifier.fillMaxSize()) {
            TodayScreen(
                state = state.copy(closedKnown = !state.loading, tracking = true),
                shopName = "Amani Boutique",
                riderName = "Brian Kiprop",
                onRefresh = {},
                onOpenOrder = {},
                onStartDelivery = {},
                onNavigate = {},
                onOpenHistory = {},
                onResumeTracking = {},
                onOpenSettings = {},
                contentPadding = PaddingValues(top = 32.dp, bottom = 92.dp),
            )
        }
    }
}

@Preview
@Composable
private fun TodayRidingPreview() = PreviewToday(TodayUiState(loading = false, orders = PreviewOrders, closedToday = PreviewClosed))

@Preview
@Composable
private fun TodayRidingDarkPreview() = PreviewToday(TodayUiState(loading = false, orders = PreviewOrders), dark = true)

@Preview
@Composable
private fun TodayNextPreview() = PreviewToday(TodayUiState(loading = false, orders = PreviewOrders.drop(1), closedToday = PreviewClosed))

@Preview
@Composable
private fun TodayPickUpPreview() = PreviewToday(TodayUiState(loading = false, orders = PreviewOrders.drop(2)))

@Preview
@Composable
private fun TodayDonePreview() = PreviewToday(TodayUiState(loading = false, closedToday = PreviewClosed))

@Preview
@Composable
private fun TodayEmptyPreview() = PreviewToday(TodayUiState(loading = false))

@Preview
@Composable
private fun TodayLoadFailedPreview() = PreviewToday(TodayUiState(loading = false, offline = true))

@Preview
@Composable
private fun TodayLoadingPreview() = PreviewToday(TodayUiState(loading = true))
