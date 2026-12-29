package com.wolfeleo2.fika.auth

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wolfeleo2.fika.LightStatusBarIcons
import com.wolfeleo2.fika.rememberReducedMotion
import com.wolfeleo2.fika.theme.FikaTheme
import com.wolfeleo2.fika.theme.HeroBlock
import com.wolfeleo2.fika.theme.Road
import com.wolfeleo2.fika.theme.bigButtonShapes
import fika.riderapp.generated.resources.*
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.bold.Shop
import io.github.wolfeleo2.solaricons.boldduotone.Phone
import io.github.wolfeleo2.solaricons.core.SolarIcon
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SignInRoute(viewModel: SignInViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LightStatusBarIcons()
    SignInScreen(
        state = state,
        onShopCodeChange = viewModel::onShopCodeChange,
        onRetryShop = viewModel::onRetryShop,
        onChangeShop = viewModel::onChangeShop,
        onPhoneChange = viewModel::onPhoneChange,
        onPinChange = viewModel::onPinChange,
        onSubmit = viewModel::onSubmit,
    )
}

/**
 * Two steps on one screen: the shop code, then phone and PIN once the shop is known, so the rider sees
 * whose shop they are signing in to before typing anything secret.
 */
@Composable
fun SignInScreen(
    state: SignInUiState,
    onShopCodeChange: (String) -> Unit,
    onRetryShop: () -> Unit,
    onChangeShop: () -> Unit,
    onPhoneChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    var showHelpSheet by rememberSaveable { mutableStateOf(value = false) }
    val spacing = FikaTheme.spacing
    val shop = (state.shop as? ShopState.Found)?.shop?.takeIf { !state.shopSuspended }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The blue block makes room for the keyboard, so the fields and the button stay in view while typing.
        val density = LocalDensity.current
        val ime = WindowInsets.ime
        val typing by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val heroHeight by animateDpAsState(
            targetValue = if (typing) topInset + 128.dp else (maxHeight * 0.42f).coerceIn(topInset + 128.dp, 400.dp),
            animationSpec = if (rememberReducedMotion()) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "hero",
        )
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
            HeroBlock(Road.Mark, topInset, Modifier.heightIn(min = heroHeight)) {
                Text(
                    text = stringResource(Res.string.sign_in_title),
                    style = MaterialTheme.typography.displayMedium.copy(lineHeight = 1.05.em),
                    modifier = Modifier.semantics { heading() },
                )
            }
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                if (shop == null) {
                    ShopCodeStep(state, onShopCodeChange, onRetryShop)
                } else {
                    AccountStep(state, shop, onChangeShop, onPhoneChange, onPinChange, onSubmit)
                }
                TextButton(
                    onClick = { showHelpSheet = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.sign_in_help_button),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showHelpSheet) {
        SignInHelpSheet(
            state = state,
            onDismiss = { showHelpSheet = false },
        )
    }
}

@Composable
private fun ShopCodeStep(state: SignInUiState, onShopCodeChange: (String) -> Unit, onRetry: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val error = when (state.shop) {
        ShopState.Idle, ShopState.Checking -> null
        // A working shop moves on to the next step, so a found shop can only be a paused one here.
        is ShopState.Found -> Res.string.error_shop_suspended
        ShopState.NotFound -> Res.string.error_shop_not_found
        ShopState.RateLimited -> Res.string.error_shop_rate_limited
        ShopState.NetworkError -> Res.string.error_no_connection
    }
    Text(stringResource(Res.string.sign_in_shop_code), style = MaterialTheme.typography.titleLarge)
    ShopCodeField(code = state.shopCode, onCodeChange = onShopCodeChange, isError = error != null)
    Text(
        text = stringResource(
            error ?: if (state.shop == ShopState.Checking) Res.string.shop_checking else Res.string.sign_in_shop_code_hint,
        ),
        style = MaterialTheme.typography.bodyLarge,
        color = if (error != null) scheme.error else scheme.onSurfaceVariant,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    if (state.shop == ShopState.NetworkError || state.shop == ShopState.RateLimited) {
        BigButton(onClick = onRetry) { Text(stringResource(Res.string.action_try_again), style = MaterialTheme.typography.titleMedium) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AccountStep(
    state: SignInUiState,
    shop: Shop,
    onChangeShop: () -> Unit,
    onPhoneChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val phoneFocus = remember { FocusRequester() }
    // Someone who just typed the code is mid-flow, so carry on to the phone number. On a return visit, stay calm.
    LaunchedEffect(Unit) { if (!state.rememberedShop) phoneFocus.requestFocus() }

    ShopRow(shop, onChangeShop)
    FieldBox(
        value = state.phone,
        onValueChange = onPhoneChange,
        label = stringResource(Res.string.phone_label),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
        textStyle = MaterialTheme.typography.titleLarge,
        modifier = Modifier.focusRequester(phoneFocus),
        placeholder = stringResource(Res.string.phone_placeholder),
    )
    PinField(pin = state.pin, onPinChange = onPinChange, onDone = onSubmit)
    state.error?.let {
        Text(
            text = errorText(it),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    BigButton(onClick = onSubmit, enabled = state.canSubmit) {
        if (state.submitting) {
            LoadingIndicator(Modifier.size(28.dp))
        } else {
            Text(stringResource(Res.string.sign_in_button), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BigButton(onClick: () -> Unit, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shapes = bigButtonShapes(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        content = content,
    )
}

/** Whose shop this is, with the way back to the shop code. */
@Composable
private fun ShopRow(shop: Shop, onChangeShop: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val logo = remember(shop) { shop.logoBytes?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.sm)) {
        Box(
            Modifier.size(56.dp).clip(FikaTheme.shapes.surface).background(scheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (logo != null) {
                Image(logo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                SolarIcon(SolarIcons.Bold.Shop, null, Modifier.size(28.dp), primaryColor = scheme.onPrimaryContainer)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = shop.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextButton(onChangeShop, contentPadding = PaddingValues(0.dp)) { Text(stringResource(Res.string.sign_in_change_shop)) }
        }
    }
}

/** The app's text field: outlined so it reads against the ground in sunlight, with a real label for TalkBack. */
@Composable
internal fun FieldBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    placeholder: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        textStyle = textStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        placeholder = placeholder?.let { { Text(it, style = textStyle) } },
        shape = FikaTheme.shapes.surface,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = scheme.surfaceContainerLowest,
            unfocusedContainerColor = scheme.surfaceContainerLowest,
            unfocusedBorderColor = scheme.outline,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SignInHelpSheet(
    state: SignInUiState,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val foundShop = (state.shop as? ShopState.Found)?.shop
    val shopPhone = foundShop?.phone
    val medium = ButtonDefaults.MediumContainerHeight

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = FikaTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FikaTheme.spacing.lg)
                .padding(bottom = FikaTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(FikaTheme.spacing.md),
        ) {
            Text(
                text = stringResource(Res.string.help_sheet_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (foundShop != null) stringResource(Res.string.help_sheet_shop_desc, foundShop.name)
                else stringResource(Res.string.help_sheet_generic_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Calling the shop is the way out of this sheet; Close is only the escape hatch.
            if (shopPhone != null) {
                Button(
                    onClick = { uriHandler.openUri("tel:$shopPhone") },
                    shapes = ButtonDefaults.shapesFor(medium),
                    modifier = Modifier.fillMaxWidth().height(medium),
                ) {
                    SolarIcon(SolarIcons.BoldDuotone.Phone, contentDescription = null)
                    Spacer(Modifier.width(FikaTheme.spacing.xs))
                    Text(
                        text = stringResource(Res.string.help_action_call_shop, shopPhone),
                        style = ButtonDefaults.textStyleFor(medium),
                    )
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.close))
            }
        }
    }
}

@Composable
private fun errorText(error: SignInError): String = stringResource(
    when (error) {
        SignInError.InvalidPhone -> Res.string.error_invalid_phone
        SignInError.InvalidCredentials -> Res.string.error_invalid_credentials
        SignInError.UserBanned -> Res.string.error_user_banned
        SignInError.NoConnection -> Res.string.error_no_connection
        SignInError.Unknown -> Res.string.error_unknown
    },
)

@Composable
private fun PreviewSignIn(state: SignInUiState, dark: Boolean = false) {
    FikaTheme(darkTheme = dark) {
        Surface(Modifier.fillMaxSize()) {
            SignInScreen(
                state = state,
                onShopCodeChange = {},
                onRetryShop = {},
                onChangeShop = {},
                onPhoneChange = {},
                onPinChange = {},
                onSubmit = {},
            )
        }
    }
}

@Preview
@Composable
private fun SignInCodePreview() = PreviewSignIn(SignInUiState(shopCode = "K7Q2"))

@Preview
@Composable
private fun SignInShopPreview() = PreviewSignIn(
    SignInUiState(
        shopCode = "K7Q2MX",
        shop = ShopState.Found(Shop(name = "Amani Boutique", logoBytes = null, status = ShopStatus.Active, phone = "+254700000000")),
        rememberedShop = true,
        phone = "0712345678",
        pin = "1234",
    ),
)

@Preview
@Composable
private fun SignInNoConnectionDarkPreview() =
    PreviewSignIn(SignInUiState(shopCode = "K7Q2MX", shop = ShopState.NetworkError, rememberedShop = true), dark = true)
