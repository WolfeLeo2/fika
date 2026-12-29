package com.wolfeleo2.fika.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wolfeleo2.fika.theme.FikaTheme
import fika.riderapp.generated.resources.Res
import fika.riderapp.generated.resources.pin_a11y_empty
import fika.riderapp.generated.resources.pin_a11y_progress
import fika.riderapp.generated.resources.pin_label
import fika.riderapp.generated.resources.sign_in_shop_code
import org.jetbrains.compose.resources.stringResource

/** The shop code in six boxes over one hidden text field, so it reads like the code the owner handed over. */
@Composable
internal fun ShopCodeField(code: String, onCodeChange: (String) -> Unit, isError: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val description = stringResource(Res.string.sign_in_shop_code)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        modifier = modifier.semantics { contentDescription = description },
        singleLine = true,
        interactionSource = interaction,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs)) {
                repeat(SHOP_CODE_LENGTH) { i ->
                    val active = focused && i == code.length
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 68.dp)
                            .background(scheme.surfaceContainerLowest, FikaTheme.shapes.surface)
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (isError) scheme.error else if (active) scheme.primary else scheme.outline,
                                shape = FikaTheme.shapes.surface,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        code.getOrNull(i)?.let { Text(it.toString(), style = MaterialTheme.typography.headlineMedium) }
                    }
                }
            }
        },
    )
}

/** The PIN as one outlined field with a dot per digit. The keyboard's Done key calls [onDone]. */
@Composable
fun PinField(
    pin: String,
    onPinChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    length: Int = PIN_LENGTH,
) {
    val scheme = MaterialTheme.colorScheme
    val description = if (pin.isEmpty()) stringResource(Res.string.pin_a11y_empty)
    else stringResource(Res.string.pin_a11y_progress, pin.length, length)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = pin,
        onValueChange = onPinChange,
        modifier = modifier.semantics { contentDescription = description },
        singleLine = true,
        interactionSource = interaction,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .background(scheme.surfaceContainerLowest, FikaTheme.shapes.surface)
                    .border(
                        width = if (focused) 2.dp else 1.dp,
                        color = if (focused) scheme.primary else scheme.outline,
                        shape = FikaTheme.shapes.surface,
                    )
                    .padding(horizontal = FikaTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.sm),
            ) {
                Text(
                    text = stringResource(Res.string.pin_label),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (focused) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                repeat(length) { i ->
                    Box(
                        Modifier.size(16.dp).then(
                            if (i < pin.length) Modifier.background(scheme.onSurface, CircleShape)
                            else Modifier.border(2.dp, scheme.outline, CircleShape),
                        ),
                    )
                }
            }
        },
    )
}
