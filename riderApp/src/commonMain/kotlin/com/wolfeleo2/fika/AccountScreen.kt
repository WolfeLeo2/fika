package com.wolfeleo2.fika

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import com.wolfeleo2.fika.theme.HeroBlock
import com.wolfeleo2.fika.theme.HeroHeadline
import com.wolfeleo2.fika.theme.Road
import com.wolfeleo2.fika.theme.bigButtonShapes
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

/** Who is signed in and to which shop, the till number to read out, then settings and shop details. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val spacing = FikaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    var showSignOutSheet by rememberSaveable { mutableStateOf(false) }
    val pickAvatar = rememberAvatarPicker(onAvatarPick)
    val row = Modifier.padding(horizontal = spacing.md)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        item(key = "hero") {
            HeroBlock(Road.Bend, contentPadding.calculateTopPadding()) {
                Text(
                    stringResource(Res.string.account_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    modifier = Modifier.semantics { heading() },
                )
                Row(
                    Modifier.padding(top = spacing.xl),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RiderAvatar(
                        initials = initials(name),
                        size = 80.dp,
                        avatarBytes = avatarBytes,
                        showEditBadge = true,
                        isUploading = isUploadingAvatar,
                        onClick = pickAvatar,
                        // White on the blue block: the pale blue default disappears into it in dark mode.
                        containerColor = FikaTheme.hero.content,
                        contentColor = FikaTheme.hero.container,
                    )
                    Column(Modifier.weight(1f)) {
                        HeroHeadline(name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.account_rider_fallback), maxSize = 36.sp)
                        val shopLine = listOfNotNull(shop?.name, shop?.town).filter { it.isNotBlank() }.joinToString(", ")
                        if (shopLine.isNotEmpty()) {
                            Text(shopLine, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = spacing.xxs))
                        }
                    }
                }
            }
        }

        shop?.tillNumber?.takeIf { it.isNotBlank() }?.let { till ->
            item(key = "till") { TillCard(till, row) }
        }

        item(key = "preferences") {
            Column(row, verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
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

        val shopRows: List<@Composable (ListItemShapes) -> Unit> = buildList {
            shop?.shopCode?.takeIf { it.isNotBlank() }?.let { code ->
                add { InfoRow(SolarIcons.Linear.Shop, stringResource(Res.string.account_shop_code), code, it) }
            }
            shop?.paybillNumber?.takeIf { it.isNotBlank() }?.let { paybill ->
                val value = shop.paybillAccount?.takeIf { it.isNotBlank() }?.let { "$paybill, Acc $it" } ?: paybill
                add { InfoRow(SolarIcons.Linear.Bill, stringResource(Res.string.account_paybill), value, it) }
            }
            shop?.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                add {
                    InfoRow(SolarIcons.Linear.Phone, stringResource(Res.string.account_call_shop), phone, it) {
                        uriHandler.openUri("tel:$phone")
                    }
                }
            }
        }
        if (shopRows.isNotEmpty()) {
            item(key = "shop") {
                Column(row, verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                    shopRows.forEachIndexed { index, content -> content(segmentedShapes(index, shopRows.size)) }
                }
            }
        }

        if (canCheckUpdates) {
            item(key = "updates") {
                val release = (updateState as? UpdateState.Available)?.release
                InfoRow(
                    icon = SolarIcons.Linear.Smartphone,
                    label = stringResource(Res.string.account_updates),
                    value = when (updateState) {
                        UpdateState.Idle -> appVersion?.let { stringResource(Res.string.account_version, it) }.orEmpty()
                        UpdateState.Checking -> stringResource(Res.string.account_updates_checking)
                        UpdateState.UpToDate -> stringResource(Res.string.account_updates_latest)
                        UpdateState.Failed -> stringResource(Res.string.account_updates_failed)
                        is UpdateState.Available -> stringResource(Res.string.account_updates_available, updateState.release.version)
                    },
                    shapes = segmentedShapes(0, 1),
                    modifier = row,
                ) { if (release != null) uriHandler.openUri(release.url) else onCheckUpdates() }
            }
        } else if (!appVersion.isNullOrBlank()) {
            item(key = "version") {
                InfoRow(SolarIcons.Linear.Smartphone, stringResource(Res.string.account_app_version), appVersion, segmentedShapes(0, 1), row)
            }
        }

        item(key = "sign-out") {
            OutlinedButton(
                onClick = { showSignOutSheet = true },
                shapes = bigButtonShapes(),
                border = BorderStroke(2.dp, scheme.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.error),
                modifier = row.fillMaxWidth().heightIn(min = 60.dp),
            ) {
                Text(stringResource(Res.string.account_sign_out), style = MaterialTheme.typography.titleLarge)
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

/** Read out loud to customers paying by M-Pesa, so it is the largest thing under the hero. */
@Composable
private fun TillCard(till: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth(),
        shape = FikaTheme.shapes.large,
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
    ) {
        Row(
            Modifier.padding(horizontal = FikaTheme.spacing.lg, vertical = FikaTheme.spacing.md).semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.account_till_number), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.account_till_hint), style = MaterialTheme.typography.bodyMedium)
            }
            Text(till, style = MaterialTheme.typography.displaySmall)
        }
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
                    primaryColor = scheme.primary,
                    modifier = Modifier.size(24.dp),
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
                primaryColor = if (locationPermission) scheme.primary else scheme.error,
                modifier = Modifier.size(24.dp),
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
    modifier: Modifier = Modifier,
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
            disabledLeadingContentColor = scheme.primary,
            disabledSupportingContentColor = scheme.onSurfaceVariant,
        ),
        leadingContent = {
            SolarIcon(icon = icon, contentDescription = null, primaryColor = scheme.primary, modifier = Modifier.size(24.dp))
        },
        supportingContent = if (value.isEmpty()) null else {
            { Text(value) }
        },
        trailingContent = if (onClick == null) null else {
            {
                SolarIcon(
                    icon = SolarIcons.Linear.AltArrowRight,
                    contentDescription = null,
                    primaryColor = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    ) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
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
        Surface(color = MaterialTheme.colorScheme.surface) {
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
}
