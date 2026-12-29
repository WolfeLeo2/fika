package com.wolfeleo2.fika

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.bold.CheckSquare
import io.github.wolfeleo2.solaricons.core.SolarIcon
import com.wolfeleo2.fika.orders.ShopInfo
import com.wolfeleo2.fika.orders.initials
import com.wolfeleo2.fika.settings.ThemeMode
import com.wolfeleo2.fika.settings.UpdateState
import com.wolfeleo2.fika.theme.FikaTheme
import com.wolfeleo2.fika.theme.segmentedShapes
import fika.riderapp.generated.resources.*
import io.github.wolfeleo2.solaricons.linear.AltArrowDown
import io.github.wolfeleo2.solaricons.linear.AltArrowRight
import io.github.wolfeleo2.solaricons.linear.Bill
import io.github.wolfeleo2.solaricons.linear.Card
import io.github.wolfeleo2.solaricons.linear.Exit
import io.github.wolfeleo2.solaricons.linear.MapPoint
import io.github.wolfeleo2.solaricons.linear.Moon
import io.github.wolfeleo2.solaricons.linear.Phone
import io.github.wolfeleo2.solaricons.linear.Shop
import io.github.wolfeleo2.solaricons.linear.Smartphone
import io.github.wolfeleo2.solaricons.linear.Sun
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Gap between rows inside one segmented settings group. */
private val SegmentGap = 2.dp

private fun ThemeMode.labelRes(): StringResource = when (this) {
    ThemeMode.System -> Res.string.account_theme_system
    ThemeMode.Light -> Res.string.account_theme_light
    ThemeMode.Dark -> Res.string.account_theme_dark
}

private data class AccountInfoItem(
    val icon: SolarIcon,
    val label: String,
    val value: String,
    val onClick: (() -> Unit)? = null,
)

/**
 * Pixel / Material 3 Expressive Account & Settings screen.
 * Centered identity header, segmented preference groups with an inline theme switcher,
 * shop details, and a confirmation sheet that warns before signing out during an active delivery.
 */
@Composable
fun AccountScreen(
    name: String?,
    shop: ShopInfo?,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    locationPermission: Boolean = true,
    hasActiveDelivery: Boolean = false,
    appVersion: String? = null,
    canCheckUpdates: Boolean = false,
    updateState: UpdateState = UpdateState.Idle,
    onCheckUpdates: () -> Unit = {},
    avatarBytes: ByteArray? = null,
    isUploadingAvatar: Boolean = false,
    onAvatarPick: (ByteArray) -> Unit = {},
    onOpenLocationSettings: () -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current
    val shopSubtitle = buildString {
        shop?.name?.takeIf { it.isNotBlank() }?.let { append(it) }
        shop?.town?.takeIf { it.isNotBlank() }?.let {
            if (isNotEmpty()) append(", ")
            append(it)
        }
    }.takeIf { it.isNotBlank() }

    AccountScreenContent(
        name = name,
        shopSubtitle = shopSubtitle,
        themeMode = themeMode,
        onThemeChange = onThemeChange,
        onSignOut = onSignOut,
        contentPadding = contentPadding,
        locationPermission = locationPermission,
        hasActiveDelivery = hasActiveDelivery,
        avatarBytes = avatarBytes,
        isUploadingAvatar = isUploadingAvatar,
        onAvatarPick = onAvatarPick,
        infoItems = buildList {
            shop?.shopCode?.takeIf { it.isNotBlank() }?.let {
                add(AccountInfoItem(SolarIcons.Linear.Shop, stringResource(Res.string.account_shop_code), it))
            }
            shop?.tillNumber?.takeIf { it.isNotBlank() }?.let {
                add(AccountInfoItem(SolarIcons.Linear.Card, stringResource(Res.string.account_till_number), it))
            }
            shop?.paybillNumber?.takeIf { it.isNotBlank() }?.let { paybill ->
                val paybillValue = shop.paybillAccount?.takeIf { it.isNotBlank() }
                    ?.let { "$paybill, Acc $it" } ?: paybill
                add(
                    AccountInfoItem(
                        SolarIcons.Linear.Bill,
                        stringResource(Res.string.account_paybill),
                        paybillValue
                    )
                )
            }
            shop?.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                add(
                    AccountInfoItem(
                        icon = SolarIcons.Linear.Phone,
                        label = stringResource(Res.string.account_call_shop),
                        value = phone,
                        onClick = { uriHandler.openUri("tel:$phone") },
                    ),
                )
            }
            appVersion?.takeIf { it.isNotBlank() }?.let {
                add(
                    AccountInfoItem(
                        SolarIcons.Linear.Smartphone,
                        stringResource(Res.string.account_app_version),
                        it
                    )
                )
            }
            if (canCheckUpdates) {
                val release = (updateState as? UpdateState.Available)?.release
                add(
                    AccountInfoItem(
                        SolarIcons.Linear.Smartphone,
                        stringResource(Res.string.account_updates),
                        when (updateState) {
                            UpdateState.Idle -> ""
                            UpdateState.Checking -> stringResource(Res.string.account_updates_checking)
                            UpdateState.UpToDate -> stringResource(Res.string.account_updates_latest)
                            UpdateState.Failed -> stringResource(Res.string.account_updates_failed)
                            is UpdateState.Available -> stringResource(Res.string.account_updates_available, updateState.release.version)
                        },
                        onClick = { if (release != null) uriHandler.openUri(release.url) else onCheckUpdates() },
                    ),
                )
            }
        },
        onOpenLocationSettings = onOpenLocationSettings,
    )
}

/**
 * Overload accepting basic string properties, for previews or simplified callers.
 */
@Composable
fun AccountScreen(
    name: String?,
    shop: String?,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    locationPermission: Boolean = true,
    hasActiveDelivery: Boolean = false,
    shopCode: String? = null,
    appVersion: String? = null,
    avatarBytes: ByteArray? = null,
    isUploadingAvatar: Boolean = false,
    onAvatarPick: (ByteArray) -> Unit = {},
    onOpenLocationSettings: () -> Unit = {},
) {
    AccountScreenContent(
        name = name,
        shopSubtitle = shop,
        themeMode = themeMode,
        onThemeChange = onThemeChange,
        onSignOut = onSignOut,
        contentPadding = contentPadding,
        locationPermission = locationPermission,
        hasActiveDelivery = hasActiveDelivery,
        avatarBytes = avatarBytes,
        isUploadingAvatar = isUploadingAvatar,
        onAvatarPick = onAvatarPick,
        infoItems = buildList {
            shopCode?.takeIf { it.isNotBlank() }?.let {
                add(AccountInfoItem(SolarIcons.Linear.Shop, stringResource(Res.string.account_shop_code), it))
            }
            appVersion?.takeIf { it.isNotBlank() }?.let {
                add(
                    AccountInfoItem(
                        SolarIcons.Linear.Smartphone,
                        stringResource(Res.string.account_app_version),
                        it
                    )
                )
            }
        },
        onOpenLocationSettings = onOpenLocationSettings,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AccountScreenContent(
    name: String?,
    shopSubtitle: String?,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    locationPermission: Boolean,
    hasActiveDelivery: Boolean,
    avatarBytes: ByteArray?,
    isUploadingAvatar: Boolean,
    onAvatarPick: (ByteArray) -> Unit,
    infoItems: List<AccountInfoItem>,
    onOpenLocationSettings: () -> Unit,
) {
    val spacing = FikaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    var showSignOutSheet by rememberSaveable { mutableStateOf(false) }
    val pickAvatar = rememberAvatarPicker(onAvatarPick)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.md,
            end = spacing.md,
            top = contentPadding.calculateTopPadding() + spacing.sm,
            bottom = contentPadding.calculateBottomPadding() + spacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        item(key = "header") {
            Text(
                text = stringResource(Res.string.account_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = scheme.onSurface,
            )
        }

        // Centered identity block with clickable avatar
        item(key = "identity") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = spacing.xs, bottom = spacing.xxs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                RiderAvatar(
                    initials = initials(name),
                    size = 80.dp,
                    avatarBytes = avatarBytes,
                    showEditBadge = true,
                    isUploading = isUploadingAvatar,
                    onClick = pickAvatar,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.account_rider_fallback),
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface,
                    )
                    shopSubtitle?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Group 1: Preferences (Theme + Location access)
        item(key = "preferences") {
            Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                ThemePreferenceRow(
                    themeMode = themeMode,
                    onThemeChange = onThemeChange,
                    shapes = segmentedShapes(index = 0, count = 2),
                )
                LocationAccessRow(
                    locationPermission = locationPermission,
                    onClick = onOpenLocationSettings,
                    shapes = segmentedShapes(index = 1, count = 2),
                )
            }
        }

        // Group 2: Shop & app metadata (only rendered when values are supplied)
        if (infoItems.isNotEmpty()) {
            item(key = "meta") {
                Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                    infoItems.forEachIndexed { index, item ->
                        InfoRow(
                            icon = item.icon,
                            label = item.label,
                            value = item.value,
                            shapes = segmentedShapes(index = index, count = infoItems.size),
                            onClick = item.onClick,
                        )
                    }
                }
            }
        }

        // Separated destructive action
        item(key = "sign-out") {
            Surface(
                onClick = { showSignOutSheet = true },
                modifier = Modifier.fillMaxWidth().padding(top = spacing.xs),
                shape = FikaTheme.shapes.large,
                color = scheme.surfaceContainer,
                contentColor = scheme.error,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SolarIcon(SolarIcons.Linear.Exit, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(Res.string.account_sign_out),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    if (showSignOutSheet) {
        SignOutConfirmationSheet(
            hasActiveDelivery = hasActiveDelivery,
            onDismiss = { showSignOutSheet = false },
            onConfirm = {
                showSignOutSheet = false
                onSignOut()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemePreferenceRow(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    shapes: ListItemShapes,
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        SegmentedListItem(
            onClick = { expanded = true },
            shapes = shapes,
            colors = ListItemDefaults.segmentedColors(containerColor = scheme.surfaceContainer),
            leadingContent = {
                SolarIcon(
                    icon = when (themeMode) {
                        ThemeMode.Dark -> SolarIcons.Linear.Moon
                        ThemeMode.Light -> SolarIcons.Linear.Sun
                        ThemeMode.System -> SolarIcons.Linear.Sun
                    },
                    contentDescription = null,
                    primaryColor = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            supportingContent = {
                Text(
                    text = stringResource(themeMode.labelRes()),
                    color = scheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                SolarIcon(
                    icon = SolarIcons.Linear.AltArrowDown,
                    contentDescription = null,
                    primaryColor = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            },
        ) {
            Text(
                text = stringResource(Res.string.account_theme),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(stringResource(mode.labelRes())) },
                    onClick = {
                        onThemeChange(mode)
                        expanded = false
                    },
                    leadingIcon = {
                        SolarIcon(
                            icon = when (mode) {
                                ThemeMode.Dark -> SolarIcons.Linear.Moon
                                ThemeMode.Light -> SolarIcons.Linear.Sun
                                ThemeMode.System -> SolarIcons.Linear.Sun
                            },
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = if (themeMode == mode) {
                        {
                            SolarIcon(
                                icon = SolarIcons.Bold.CheckSquare,
                                contentDescription = null,
                                primaryColor = scheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else null,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LocationAccessRow(
    locationPermission: Boolean,
    onClick: () -> Unit,
    shapes: ListItemShapes,
) {
    val scheme = MaterialTheme.colorScheme
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(containerColor = scheme.surfaceContainer),
        leadingContent = {
            SolarIcon(
                icon = SolarIcons.Linear.MapPoint,
                contentDescription = null,
                primaryColor = if (locationPermission) scheme.onSurfaceVariant else scheme.error,
                modifier = Modifier.size(20.dp),
            )
        },
        supportingContent = {
            Text(
                text = stringResource(
                    if (locationPermission) Res.string.account_location_allowed
                    else Res.string.account_location_needed,
                ),
                color = if (locationPermission) scheme.onSurfaceVariant else scheme.error,
            )
        },
        trailingContent = {
            SolarIcon(
                icon = SolarIcons.Linear.AltArrowRight,
                contentDescription = null,
                primaryColor = scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        },
    ) {
        Text(
            text = stringResource(Res.string.account_location_access),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InfoRow(
    icon: SolarIcon,
    label: String,
    value: String,
    shapes: ListItemShapes,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    SegmentedListItem(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = scheme.surfaceContainer,
            disabledContainerColor = scheme.surfaceContainer,
            disabledContentColor = scheme.onSurface,
            disabledLeadingContentColor = scheme.onSurfaceVariant,
            disabledTrailingContentColor = scheme.onSurfaceVariant,
        ),
        leadingContent = {
            SolarIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                primaryColor = if (onClick != null) scheme.primary else scheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (onClick != null) scheme.primary else scheme.onSurfaceVariant,
                )
                if (onClick != null) {
                    SolarIcon(
                        icon = SolarIcons.Linear.AltArrowRight,
                        contentDescription = null,
                        primaryColor = scheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignOutConfirmationSheet(
    hasActiveDelivery: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val spacing = FikaTheme.spacing
    val medium = ButtonDefaults.MediumContainerHeight
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(Res.string.account_sign_out_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onSurface,
                )
                Text(
                    text = stringResource(
                        if (hasActiveDelivery) Res.string.account_sign_out_active_warning
                        else Res.string.account_sign_out_body,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Button(
                    onClick = onConfirm,
                    shapes = ButtonDefaults.shapesFor(medium),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.error,
                        contentColor = scheme.onError,
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = medium),
                ) {
                    Text(
                        text = stringResource(Res.string.account_sign_out),
                        style = ButtonDefaults.textStyleFor(medium),
                    )
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapesFor(medium),
                    modifier = Modifier.fillMaxWidth().heightIn(min = medium),
                ) {
                    Text(
                        text = stringResource(Res.string.action_cancel),
                        style = ButtonDefaults.textStyleFor(medium),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun AccountScreenPreview() {
    FikaTheme {
        AccountScreen(
            name = "Leo Munene",
            shop = ShopInfo(
                name = "Fika Roastery",
                phone = "+254712345678",
                tillNumber = "584920",
                paybillNumber = "522522",
                paybillAccount = "123456",
                shopCode = "FIKA01",
                town = "Nakuru",
            ),
            themeMode = ThemeMode.System,
            onThemeChange = {},
            onSignOut = {},
            contentPadding = PaddingValues(0.dp),
            locationPermission = true,
            hasActiveDelivery = false,
            appVersion = "1.0.0",
        )
    }
}
