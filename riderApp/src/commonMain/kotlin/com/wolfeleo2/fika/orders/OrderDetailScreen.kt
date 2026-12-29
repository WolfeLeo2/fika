package com.wolfeleo2.fika.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.ui.semantics.heading
import com.wolfeleo2.fika.LightStatusBarIcons
import com.wolfeleo2.fika.theme.HeroBlock
import com.wolfeleo2.fika.theme.HeroHeadline
import com.wolfeleo2.fika.theme.Road
import com.wolfeleo2.fika.theme.bigButtonShapes
import com.wolfeleo2.fika.theme.segmentedShapes
import io.github.wolfeleo2.solaricons.bold.Phone
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.toShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.bold.AltArrowLeft
import io.github.wolfeleo2.solaricons.bold.CheckSquare
import io.github.wolfeleo2.solaricons.bold.Plane
import io.github.wolfeleo2.solaricons.boldduotone.Gps
import io.github.wolfeleo2.solaricons.boldduotone.Notes
import io.github.wolfeleo2.solaricons.boldduotone.Phone
import io.github.wolfeleo2.solaricons.boldduotone.StreetsNavigation
import io.github.wolfeleo2.solaricons.core.SolarIcon
import com.wolfeleo2.fika.theme.FikaTheme
import com.wolfeleo2.fika.today.OfflineBanner
import com.wolfeleo2.fika.tracking.BatteryDialog
import com.wolfeleo2.fika.tracking.LocationReasonDialog
import com.wolfeleo2.fika.tracking.TrackingBanner
import com.wolfeleo2.fika.tracking.rememberTrackingPermissions
import fika.riderapp.generated.resources.*
import io.github.wolfeleo2.solaricons.bold.StreetsNavigation
import io.github.wolfeleo2.solaricons.bold.VerifiedCheck
import io.github.wolfeleo2.solaricons.linear.AltArrowLeft
import io.github.wolfeleo2.solaricons.linear.Notes
import io.github.wolfeleo2.solaricons.linear.Phone
import io.github.wolfeleo2.solaricons.linear.Plane
import io.github.wolfeleo2.solaricons.linear.StreetsNavigation
import io.github.wolfeleo2.solaricons.linear.VerifiedCheck
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun OrderDetailRoute(
    orderId: String,
    startNow: Boolean,
    onBack: () -> Unit,
    onDelivered: () -> Unit,
    onNavigate: () -> Unit,
    onShopSuspended: () -> Unit,
) {
    val viewModel: OrderDetailViewModel = koinViewModel(key = "order-$orderId", parameters = { parametersOf(orderId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permissions = rememberTrackingPermissions()
    var askReason by remember { mutableStateOf(false) }
    var askBattery by remember { mutableStateOf(false) }

    // Location is asked for on the first Start delivery, with a reason. Declining never blocks the delivery.
    val start = { if (permissions.hasLocation()) viewModel.startDelivery() else askReason = true }

    // "Start delivery" on Today: start once the order is loaded, and never again when coming back to this screen.
    var startPending by rememberSaveable { mutableStateOf(startNow) }
    LaunchedEffect(state.canStart) {
        if (startPending && state.canStart) {
            startPending = false
            start()
        }
    }

    // A started delivery opens in-app navigation, after the one-time battery question if it is due.
    LaunchedEffect(state.justStarted) {
        if (!state.justStarted) return@LaunchedEffect
        delay(250.milliseconds)
        viewModel.onStartedHandled()
        if (permissions.shouldAskBatteryExemption()) askBattery = true else onNavigate()
    }

    LaunchedEffect(state.error) { if (state.error == RpcError.ShopSuspended) onShopSuspended() }

    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose {}
    }

    OrderDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::onResume,
        onPickedUp = viewModel::markPickedUp,
        onStartDelivery = start,
        onNavigate = onNavigate,
        onDelivered = onDelivered,
        onResumeTracking = viewModel::resumeTracking,
        onOpenSettings = permissions::openSettings,
    )
    if (askReason) {
        LocationReasonDialog(
            onContinue = { askReason = false; permissions.request { viewModel.startDelivery() } },
            onSkip = { askReason = false; viewModel.startDelivery() },
        )
    }
    if (askBattery) {
        BatteryDialog(
            onAllow = { askBattery = false; permissions.requestBatteryExemption(); onNavigate() },
            onLater = { askBattery = false; permissions.skipBatteryExemption(); onNavigate() },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrderDetailScreen(
    state: OrderDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPickedUp: () -> Unit,
    onStartDelivery: () -> Unit,
    onNavigate: () -> Unit,
    onDelivered: () -> Unit,
    onResumeTracking: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val order = state.order
    val gone = state.gone
    LightStatusBarIcons()
    val hero = FikaTheme.hero
    val snackbar = remember { SnackbarHostState() }
    val errorText = state.error?.let { rpcErrorText(it) }
    LaunchedEffect(errorText) { errorText?.let { snackbar.showSnackbar(it) } }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (order != null) stringResource(Res.string.order_code, order.code) else stringResource(Res.string.detail_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        SolarIcon(SolarIcons.Linear.AltArrowLeft, stringResource(Res.string.back))
                    }
                },
                // Same blue as the hero under it, so the two read as one block and the bar stays when the hero scrolls away.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = hero.container,
                    titleContentColor = hero.content,
                    navigationIconContentColor = hero.content,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (order != null && gone == null) {
                BottomActionSection(order, state, onPickedUp, onStartDelivery, onNavigate, onDelivered)
            }
        },
    ) { innerPadding ->
        when {
            gone != null -> Box(Modifier.fillMaxSize().padding(innerPadding)) { GoneMessage(gone, order, onBack) }
            order == null -> Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) {
                if (state.loading) {
                    LoadingIndicator()
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(FikaTheme.spacing.md),
                        modifier = Modifier.padding(FikaTheme.spacing.lg),
                    ) {
                        Text(stringResource(Res.string.error_no_connection), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onRetry, shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight)) {
                            Text(stringResource(Res.string.action_try_again), style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
                        }
                    }
                }
            }
            else -> OrderContent(order, state, innerPadding, onResumeTracking, onOpenSettings)
        }
    }
}

@Composable
private fun GoneMessage(reason: GoneReason, order: Order?, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(FikaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(FikaTheme.spacing.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = when (reason) {
                GoneReason.Reassigned -> stringResource(Res.string.gone_reassigned, displayName(order?.customerName).substringBefore(' '))
                GoneReason.Cancelled -> stringResource(Res.string.gone_cancelled)
                GoneReason.Finished -> stringResource(Res.string.gone_finished)
            },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Button(
            onClick = onBack,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
            modifier = Modifier.fillMaxWidth().heightIn(min = ButtonDefaults.MediumContainerHeight),
        ) {
            Text(stringResource(Res.string.back), style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
        }
    }
}

@Composable
private fun OrderContent(
    order: Order,
    state: OrderDetailUiState,
    innerPadding: PaddingValues,
    onResumeTracking: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val spacing = FikaTheme.spacing
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .verticalScroll(rememberScrollState()),
    ) {
        CustomerHero(order)
        Column(
            Modifier.padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            StatusProgress(order.status)
            if (state.offline) OfflineBanner()
            if (order.status == OrderStatus.OnTheWay && !state.tracking) {
                TrackingBanner(state.locationPermission, onResumeTracking, onOpenSettings)
            }
            if (!order.hasDestination) MissingDestinationBanner()
            if (order.hasDestination) {
                DeliveryMap(
                    destLat = order.destLat!!,
                    destLng = order.destLng!!,
                    title = displayName(order.customerName),
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(FikaTheme.shapes.large),
                )
                // The in-progress route lives behind the bottom bar's Navigate; before that this previews it in Google Maps.
                if (order.status != OrderStatus.OnTheWay) {
                    FilledTonalButton(
                        onClick = { uriHandler.openDirections(order.destLat, order.destLng) },
                        shapes = bigButtonShapes(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        SolarIcon(SolarIcons.Linear.StreetsNavigation, contentDescription = null, modifier = Modifier.size(22.dp))
                        Text(
                            stringResource(Res.string.action_google_maps),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = spacing.xs),
                        )
                    }
                }
            }
            PaymentBlock(order)
            ItemsToCarry(order.items)
            order.riderNotes?.takeIf { it.isNotBlank() }?.let { RiderNotesCallout(it) }
        }
    }
}

/** Who the order is for and where they are. While riding, how far away they are too. */
@Composable
private fun CustomerHero(order: Order) {
    HeroBlock(Road.Bend, topInset = 0.dp) {
        HeroHeadline(displayName(order.customerName), Modifier.semantics { heading() })
        order.etaSeconds?.takeIf { order.status == OrderStatus.OnTheWay }?.let { eta ->
            val minutes = stringResource(Res.string.today_eta, etaMinutes(eta))
            val away = order.distanceM?.let { stringResource(Res.string.distance_away, formatDistance(it)) }
            Text(
                text = listOfNotNull(minutes, away).joinToString(", "),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = FikaTheme.spacing.xs),
            )
        }
        order.landmark?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = FikaTheme.spacing.xs))
        }
        order.placeName?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = FikaTheme.spacing.xxs))
        }
    }
}

/** Three steps toward the customer: assigned, picked up, on the way. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatusProgress(status: OrderStatus, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val green = FikaTheme.success
    val step = when (status) {
        OrderStatus.Assigned -> 1
        OrderStatus.PickedUp -> 2
        else -> 3
    }
    val label = stringResource(
        when (status) {
            OrderStatus.Assigned -> Res.string.status_assigned
            OrderStatus.PickedUp -> Res.string.status_picked_up
            OrderStatus.OnTheWay -> Res.string.status_on_the_way
            OrderStatus.Delivered -> Res.string.status_delivered
            OrderStatus.Returned -> Res.string.status_returned
            OrderStatus.Cancelled -> Res.string.status_cancelled
        },
    )
    val description = stringResource(Res.string.detail_step, label, step)

    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(3) { index ->
                val isCompleted = index < step
                val color by animateColorAsState(
                    if (isCompleted) green.success else scheme.surfaceContainerHighest,
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "step-$index",
                )
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .background(color, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(color, MaterialShapes.Cookie9Sided.toShape()),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isCompleted) {
                            SolarIcon(
                                icon = SolarIcons.Bold.VerifiedCheck,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                primaryColor = green.onSuccess,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .background(color, CircleShape),
                    )
                }
            }
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
    }
}

@Composable
private fun MissingDestinationBanner(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = FikaTheme.shapes.medium, color = scheme.errorContainer, contentColor = scheme.onErrorContainer) {
        Row(
            Modifier.padding(FikaTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SolarIcon(SolarIcons.BoldDuotone.Gps, contentDescription = null, modifier = Modifier.size(24.dp))
            Text(stringResource(Res.string.banner_no_location), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The one number the rider needs at the door: amber to collect, green when there is nothing to collect. */
@Composable
private fun PaymentBlock(order: Order) {
    val scheme = MaterialTheme.colorScheme
    val collect = order.collectKes
    Surface(
        Modifier.fillMaxWidth(),
        shape = FikaTheme.shapes.large,
        color = if (collect != null) scheme.tertiaryContainer else FikaTheme.success.successContainer,
        contentColor = if (collect != null) scheme.tertiary else FikaTheme.success.success,
    ) {
        Row(
            Modifier.padding(horizontal = FikaTheme.spacing.lg, vertical = FikaTheme.spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(if (collect != null) Res.string.detail_to_collect else Res.string.detail_payment),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = when {
                    collect != null -> formatKes(collect)
                    order.paymentMode == PaymentMode.Prepaid -> stringResource(Res.string.outcome_paid_upfront)
                    else -> stringResource(Res.string.detail_paid)
                },
                style = if (collect != null) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ItemsToCarry(items: String) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs)) {
        Text(
            stringResource(Res.string.detail_carry),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = FikaTheme.spacing.xs, top = FikaTheme.spacing.xs).semantics { heading() },
        )
        SegmentedListItem(
            onClick = {},
            enabled = false,
            shapes = segmentedShapes(0, 1),
            colors = ListItemDefaults.segmentedColors(
                disabledContainerColor = scheme.surfaceContainer,
                disabledContentColor = scheme.onSurface,
            ),
        ) {
            Text(items, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun RiderNotesCallout(notes: String, modifier: Modifier = Modifier) {
    Surface(
        modifier.fillMaxWidth(),
        shape = FikaTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(Modifier.padding(FikaTheme.spacing.md), horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.sm)) {
            SolarIcon(SolarIcons.Linear.Notes, contentDescription = null, modifier = Modifier.size(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xxs)) {
                Text(stringResource(Res.string.detail_note), style = MaterialTheme.typography.labelLarge)
                Text(notes, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val ActionHeight = 60.dp

/** One primary action per status. Starting the delivery is a swipe, the rest are taps. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BottomActionSection(
    order: Order,
    state: OrderDetailUiState,
    onPickedUp: () -> Unit,
    onStartDelivery: () -> Unit,
    onNavigate: () -> Unit,
    onDelivered: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val spacing = FikaTheme.spacing
    val label = MaterialTheme.typography.titleLarge
    Surface(Modifier.fillMaxWidth(), color = scheme.surfaceContainer, contentColor = scheme.onSurface) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            when (order.status) {
                OrderStatus.Assigned -> ActionRow(order.customerPhone) {
                    Button(
                        onClick = onPickedUp,
                        enabled = !state.busy,
                        shapes = bigButtonShapes(),
                        modifier = Modifier.weight(1f).heightIn(min = ActionHeight),
                    ) {
                        if (state.busy) LoadingIndicator(Modifier.size(24.dp))
                        else Text(stringResource(Res.string.action_picked_up), style = label)
                    }
                }
                OrderStatus.PickedUp -> {
                    ActionRow(order.customerPhone) {
                        SwipeToConfirm(
                            label = stringResource(Res.string.action_swipe_start),
                            enabled = state.canStart || state.busy,
                            busy = state.busy,
                            onConfirm = onStartDelivery,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = stringResource(if (state.otherOnTheWay) Res.string.start_blocked else Res.string.action_start_delivery_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = spacing.xs),
                    )
                }
                else -> {
                    ActionRow(order.customerPhone) {
                        FilledTonalButton(
                            onClick = onNavigate,
                            enabled = order.hasDestination,
                            shapes = bigButtonShapes(),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = scheme.primaryContainer,
                                contentColor = scheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = ActionHeight),
                        ) {
                            SolarIcon(SolarIcons.Bold.Plane, contentDescription = null, modifier = Modifier.size(22.dp))
                            Text(stringResource(Res.string.action_navigate), style = label, modifier = Modifier.padding(start = spacing.xs))
                        }
                    }
                    Button(
                        onClick = onDelivered,
                        shapes = bigButtonShapes(),
                        colors = ButtonDefaults.buttonColors(containerColor = FikaTheme.success.success, contentColor = FikaTheme.success.onSuccess),
                        modifier = Modifier.fillMaxWidth().heightIn(min = ActionHeight),
                    ) {
                        Text(stringResource(Res.string.action_delivered), style = label)
                    }
                }
            }
        }
    }
}

/** The status's main action with the call button beside it. No phone, no call button. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActionRow(phone: String?, action: @Composable RowScope.() -> Unit) {
    val uriHandler = LocalUriHandler.current
    val primary = MaterialTheme.colorScheme.primary
    Row(horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        action()
        phone?.let {
            OutlinedButton(
                onClick = { uriHandler.openUri("tel:$it") },
                shapes = bigButtonShapes(),
                border = BorderStroke(2.dp, primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primary),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(ActionHeight),
            ) {
                SolarIcon(SolarIcons.Bold.Phone, stringResource(Res.string.action_call), Modifier.size(26.dp))
            }
        }
    }
}

@Preview
@Composable
private fun OrderDetailAssignedPreview() {
    FikaTheme {
        OrderDetailScreen(
            state = OrderDetailUiState(
                loading = false,
                order = Order(
                    id = "ord-1",
                    code = "FK-104",
                    status = OrderStatus.Assigned,
                    customerName = "Wanjiku Mwangi",
                    customerPhone = "+254712345678",
                    landmark = "Delta Towers, Westlands (Drop off at 4th floor reception)",
                    items = "2x Flat White, 1x Almond Croissant",
                    paymentMode = PaymentMode.PayOnDelivery,
                    paid = false,
                    amountKes = 850,
                    destLat = -1.268,
                    destLng = 36.811,
                    riderNotes = "Call when arriving at security gate for badge entry.",
                    etaSeconds = null,
                    distanceM = null,
                ),
            ),
            onBack = {},
            onRetry = {},
            onPickedUp = {},
            onStartDelivery = {},
            onNavigate = {},
            onDelivered = {},
            onResumeTracking = {},
            onOpenSettings = {},
        )
    }
}

@Preview
@Composable
private fun OrderDetailOnTheWayPreview() {
    FikaTheme {
        OrderDetailScreen(
            state = OrderDetailUiState(
                loading = false,
                order = Order(
                    id = "ord-2",
                    code = "FK-105",
                    status = OrderStatus.OnTheWay,
                    customerName = "Brian Ochieng",
                    customerPhone = "+254722334455",
                    landmark = "Riverside Square, Apt 3B",
                    items = "1x Iced Latte, 1x Blueberry Muffin",
                    paymentMode = PaymentMode.Prepaid,
                    paid = true,
                    amountKes = 650,
                    destLat = -1.261,
                    destLng = 36.804,
                    riderNotes = null,
                    etaSeconds = 480,
                    distanceM = 1200,
                ),
                tracking = true,
            ),
            onBack = {},
            onRetry = {},
            onPickedUp = {},
            onStartDelivery = {},
            onNavigate = {},
            onDelivered = {},
            onResumeTracking = {},
            onOpenSettings = {},
        )
    }
}

@Preview
@Composable
private fun OrderDetailPickedUpNoPinPreview() {
    FikaTheme(darkTheme = true) {
        OrderDetailScreen(
            state = OrderDetailUiState(
                loading = false,
                order = Order(
                    id = "ord-3",
                    code = "0021",
                    status = OrderStatus.PickedUp,
                    customerName = "Esther Njoroge",
                    customerPhone = "+254722334455",
                    landmark = null,
                    items = "1 handbag",
                    paymentMode = PaymentMode.PayOnDelivery,
                    paid = false,
                    amountKes = 950,
                    destLat = null,
                    destLng = null,
                    riderNotes = null,
                    etaSeconds = null,
                    distanceM = null,
                ),
            ),
            onBack = {},
            onRetry = {},
            onPickedUp = {},
            onStartDelivery = {},
            onNavigate = {},
            onDelivered = {},
            onResumeTracking = {},
            onOpenSettings = {},
        )
    }
}
