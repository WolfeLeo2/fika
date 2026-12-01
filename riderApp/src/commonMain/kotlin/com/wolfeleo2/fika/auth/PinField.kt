package com.wolfeleo2.fika.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wolfeleo2.fika.theme.FikaTheme
import fika.riderapp.generated.resources.Res
import fika.riderapp.generated.resources.pin_a11y_empty
import fika.riderapp.generated.resources.pin_a11y_progress
import org.jetbrains.compose.resources.stringResource

/** Six PIN boxes over one hidden text field; filled boxes show a dot. The keyboard's Done key calls [onDone]. */
@Composable
fun PinField(
    pin: String,
    onPinChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    length: Int = PIN_LENGTH,
) {
    val cellShape = FikaTheme.shapes.surface
    val scheme = MaterialTheme.colorScheme
    val description = if (pin.isEmpty()) stringResource(Res.string.pin_a11y_empty)
    else stringResource(Res.string.pin_a11y_progress, pin.length, length)
    BasicTextField(
        value = pin,
        onValueChange = onPinChange,
        modifier = modifier.semantics { contentDescription = description },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        cursorBrush = SolidColor(scheme.primary),
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FikaTheme.spacing.xs)) {
                repeat(length) { i ->
                    val filled = i < pin.length
                    val active = i == pin.length
                    Box(
                        Modifier
                            .weight(1f)
                            .height(58.dp)
                            .background(if (filled) scheme.primaryContainer else scheme.surfaceContainerLowest, cellShape)
                            // Outlined like the text fields so empty cells stay visible against the ground in sunlight.
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) scheme.primary else scheme.outline,
                                shape = cellShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (filled) Box(Modifier.size(10.dp).background(scheme.onPrimaryContainer, CircleShape)) // unslop-anything-ignore status-dot
                    }
                }
            }
        },
    )
}
