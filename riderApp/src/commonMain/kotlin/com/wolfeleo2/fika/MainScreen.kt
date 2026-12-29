package com.wolfeleo2.fika

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wolfeleo2.fika.history.HistoryRoute
import com.wolfeleo2.fika.orders.MainViewModel
import com.wolfeleo2.fika.orders.Order
import com.wolfeleo2.fika.orders.TodayViewModel
import com.wolfeleo2.fika.orders.displayName
import com.wolfeleo2.fika.orders.endNavigationSession
import com.wolfeleo2.fika.orders.etaMinutes
import com.wolfeleo2.fika.tracking.rememberTrackingPermissions
import com.wolfeleo2.fika.orders.initials
import com.wolfeleo2.fika.settings.ThemeSettings
import com.wolfeleo2.fika.settings.UpdatesViewModel
import com.wolfeleo2.fika.theme.EmphasizedAccelerate
import com.wolfeleo2.fika.theme.EmphasizedDecelerate
import com.wolfeleo2.fika.theme.FikaTheme
import com.wolfeleo2.fika.today.TodayRoute
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.bold.Bill
import io.github.wolfeleo2.solaricons.bold.Home
import io.github.wolfeleo2.solaricons.bold.Plane
import io.github.wolfeleo2.solaricons.bold.User
import io.github.wolfeleo2.solaricons.boldduotone.Bill
import io.github.wolfeleo2.solaricons.boldduotone.Home
import io.github.wolfeleo2.solaricons.boldduotone.User
import fika.riderapp.generated.resources.*
import io.github.wolfeleo2.solaricons.bold.BillList
import io.github.wolfeleo2.solaricons.boldduotone.BillList
import io.github.wolfeleo2.solaricons.linear.BillList
import io.github.wolfeleo2.solaricons.linear.Home
import io.github.wolfeleo2.solaricons.linear.User
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private enum class Tab(val label: StringResource, val icon: SolarIcon, val selectedIcon: SolarIcon) {
    Today(Res.string.nav_today, SolarIcons.Linear.Home, SolarIcons.Bold.Home),
    History(Res.string.nav_history, SolarIcons.Linear.BillList, SolarIcons.Bold.BillList),
    Account(Res.string.nav_account, SolarIcons.Linear.User, SolarIcons.Bold.User),
}

/** Space the seamless bottom nav and its fade mask occupy, so lists scroll clear of it. */
private val NavClearance = 92.dp

/** Height of the fade above the nav icons. */
private val NavFadeHeight = 32.dp

/** Extra space while the active delivery chip sits above the bottom nav. */
private val ChipClearance = 56.dp

/** Signed-in shell: Today, History, and Account, with a seamless centered bottom nav. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MainScreen(
    snackbarHostState: SnackbarHostState,
    onOpenOrder: (String) -> Unit,
    onStartDelivery: (String) -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: MainViewModel = koinViewModel(),
    // Held here as well as in Today/History, so the active delivery stays known on every tab.
    todayViewModel: TodayViewModel = koinViewModel(),
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    val name by viewModel.riderName.collectAsStateWithLifecycle()
    val shop by viewModel.shop.collectAsStateWithLifecycle()
    val avatarBytes by viewModel.avatarBytes.collectAsStateWithLifecycle()
    val isUploadingAvatar by viewModel.isUploadingAvatar.collectAsStateWithLifecycle()
    val today by todayViewModel.state.collectAsStateWithLifecycle()
    val themeSettings = koinInject<ThemeSettings>()
    val themeMode by themeSettings.mode.collectAsStateWithLifecycle()
    val activeOrder = today.onTheWay.takeIf { tab != Tab.Today }

    // Back from any other tab goes to Today first, as Android users expect, instead of leaving the app.
    BackHandler(enabled = tab != Tab.Today) { tab = Tab.Today }

    val reduced = rememberReducedMotion()
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val arrive = tween<Float>(260, delayMillis = 60, easing = EmphasizedDecelerate)
    val leave = tween<Float>(120, easing = EmphasizedAccelerate)

    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val bottom = insets.calculateBottomPadding() + NavClearance + if (activeOrder != null) ChipClearance else 0.dp
    val contentPadding = PaddingValues(top = insets.calculateTopPadding(), bottom = bottom)

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (reduced) {
                    ContentTransform(EnterTransition.None, ExitTransition.None)
                } else {
                    // Tabs sit side by side, so content moves in the direction the rider navigated.
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    ContentTransform(
                        slideInHorizontally(slide) { dir * it / 5 } + fadeIn(arrive),
                        slideOutHorizontally(slide) { -dir * it / 5 } + fadeOut(leave),
                    )
                }
            },
            label = "tabs",
        ) { current ->
            when (current) {
                Tab.Today -> TodayRoute(
                    shopName = shop?.name,
                    riderName = name,
                    onOpenOrder = onOpenOrder,
                    onStartDelivery = onStartDelivery,
                    onNavigate = onNavigate,
                    onOpenHistory = { tab = Tab.History },
                    contentPadding = contentPadding,
                    viewModel = todayViewModel,
                )
                Tab.History -> HistoryRoute(
                    contentPadding = contentPadding,
                )
                Tab.Account -> {
                    val permissions = rememberTrackingPermissions()
                    val updates: UpdatesViewModel = koinViewModel()
                    val updateState by updates.state.collectAsStateWithLifecycle()
                    AccountScreen(
                        name = name,
                        shop = shop,
                        themeMode = themeMode,
                        onThemeChange = themeSettings::set,
                        onSignOut = { endNavigationSession(); viewModel.signOut() },
                        contentPadding = contentPadding,
                        locationPermission = permissions.hasLocation(),
                        hasActiveDelivery = activeOrder != null,
                        appVersion = updates.installedVersion,
                        canCheckUpdates = updates.canCheck,
                        updateState = updateState,
                        onCheckUpdates = updates::check,
                        avatarBytes = avatarBytes,
                        isUploadingAvatar = isUploadingAvatar,
                        onAvatarPick = viewModel::updateAvatar,
                        onOpenLocationSettings = permissions::openSettings,
                    )
                }
            }
        }

        if (tab == Tab.Today) {
            // The blue block runs under the status bar, and its strip stays when the block scrolls away.
            LightStatusBarIcons()
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().height(insets.calculateTopPadding())
                    .background(FikaTheme.hero.container),
            )
        } else {
            TopScrim(insets.calculateTopPadding(), Modifier.align(Alignment.TopCenter))
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(bottom = bottom))

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (activeOrder != null) {
                Box(Modifier.padding(bottom = 8.dp)) {
                    ActiveDeliveryChip(activeOrder) { onOpenOrder(activeOrder.id) }
                }
            }
            SeamlessBottomNav(
                selected = tab,
                initials = initials(name),
                avatarBytes = avatarBytes,
                onSelect = { tab = it },
            )
        }
    }
}

/**
 * Fades scrolling content out under the status bar so its icons stay legible, in place of an app bar.
 * Solid behind the system icons, then fading to clear.
 */
@Composable
private fun TopScrim(statusBarHeight: Dp, modifier: Modifier = Modifier) {
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier
            .fillMaxWidth()
            .height(statusBarHeight + 24.dp)
            .background(Brush.verticalGradient(0f to surface, 0.6f to surface, 1f to surface.copy(alpha = 0f))),
    )
}

/** Tracking runs while the rider is on another tab, so the delivery stays visible and one tap away. */
@Composable
private fun ActiveDeliveryChip(order: Order, onClick: () -> Unit) {
    val name = displayName(order.customerName).substringBefore(' ')
    val text = order.etaSeconds
        ?.let { stringResource(Res.string.active_delivery_eta, name, etaMinutes(it)) }
        ?: stringResource(Res.string.active_delivery, name)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 4.dp,
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(horizontal = FikaTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs),
        ) {
            SolarIcon(SolarIcons.Bold.Plane, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Seamless centered bottom navigation with no dividing line.
 * A vertical fade mask lets scrolling content disappear cleanly into the surface whitespace. The fade is eased
 * (several stops) rather than a straight two-stop ramp, which shows a faint line where it starts.
 */
@Composable
private fun SeamlessBottomNav(
    selected: Tab,
    initials: String?,
    avatarBytes: ByteArray?,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val surface = MaterialTheme.colorScheme.surface
    Column(modifier.fillMaxWidth()) {
        // Eased gradient mask instead of a hairline border
        Box(
            Modifier
                .fillMaxWidth()
                .height(NavFadeHeight)
                .background(
                    Brush.verticalGradient(
                        0f to surface.copy(alpha = 0f),
                        0.25f to surface.copy(alpha = 0.08f),
                        0.5f to surface.copy(alpha = 0.35f),
                        0.75f to surface.copy(alpha = 0.75f),
                        1f to surface,
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(surface)
                .navigationBarsPadding()
                .padding(top = 4.dp, bottom = 12.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                SeamlessNavItem(
                    tab = tab,
                    selected = tab == selected,
                    initials = initials,
                    avatarBytes = avatarBytes,
                    onClick = { onSelect(tab) },
                )
            }
        }
    }
}

@Composable
private fun SeamlessNavItem(
    tab: Tab,
    selected: Boolean,
    initials: String?,
    avatarBytes: ByteArray?,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val label = stringResource(tab.label)
    val pillColor by animateColorAsState(
        targetValue = if (selected && tab != Tab.Account) scheme.primaryContainer else Color.Transparent,
        animationSpec = tween(150),
        label = "nav-pill",
    )
    val iconColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = tween(150),
        label = "nav-icon",
    )

    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 36.dp)
            .clip(CircleShape)
            .background(pillColor)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (tab == Tab.Account) {
            RiderAvatar(initials = initials, size = 28.dp, ring = selected, avatarBytes = avatarBytes)
        } else {
            val solarIcon = if (selected) tab.selectedIcon else tab.icon
            SolarIcon(
                icon = solarIcon,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}