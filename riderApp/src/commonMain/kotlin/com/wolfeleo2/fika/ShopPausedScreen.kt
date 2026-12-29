package com.wolfeleo2.fika

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wolfeleo2.fika.theme.FikaTheme
import fika.riderapp.generated.resources.Res
import fika.riderapp.generated.resources.account_sign_out
import fika.riderapp.generated.resources.error_shop_suspended
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.Shop
import org.jetbrains.compose.resources.stringResource

/** The shop is suspended: nothing else in the app works until the owner sorts it out. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShopPausedScreen(onSignOut: () -> Unit) {
    val medium = ButtonDefaults.MediumContainerHeight
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(FikaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(FikaTheme.spacing.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SolarIcon(
            SolarIcons.Linear.Shop,
            contentDescription = null,
            primaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Text(
            stringResource(Res.string.error_shop_suspended),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Button(
            onClick = onSignOut,
            shapes = ButtonDefaults.shapesFor(medium),
            modifier = Modifier.fillMaxWidth().heightIn(min = medium),
        ) {
            Text(stringResource(Res.string.account_sign_out), style = ButtonDefaults.textStyleFor(medium))
        }
    }
}

@Preview
@Composable
private fun ShopPausedScreenPreview() {
    FikaTheme { ShopPausedScreen(onSignOut = {}) }
}
