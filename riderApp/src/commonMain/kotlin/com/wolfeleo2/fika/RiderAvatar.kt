package com.wolfeleo2.fika

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.boldduotone.Camera
import io.github.wolfeleo2.solaricons.boldduotone.User
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.Camera
import org.jetbrains.compose.resources.decodeToImageBitmap

/** The rider's avatar: photo if available, fallback initials in a circle, person icon until they load. */
@Composable
fun RiderAvatar(
    initials: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    avatarBytes: ByteArray? = null,
    ring: Boolean = false,
    showEditBadge: Boolean = false,
    isUploading: Boolean = false,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val scheme = MaterialTheme.colorScheme
    val imageBitmap = remember(avatarBytes) {
        avatarBytes?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .then(if (ring) Modifier.border(2.dp, scheme.primary, CircleShape) else Modifier)
                .then(if (onClick != null) Modifier.clip(CircleShape).clickable(onClick = onClick) else Modifier),
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                } else if (initials != null) {
                    Text(
                        text = initials,
                        style = if (size < 40.dp) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleMedium,
                    )
                } else {
                    SolarIcon(SolarIcons.BoldDuotone.User, contentDescription = null, modifier = Modifier.size(size / 2))
                }

                if (isUploading) {
                    Surface(
                        color = scheme.scrim.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(size / 2.5f),
                                strokeWidth = 2.dp,
                                color = scheme.primary,
                            )
                        }
                    }
                }
            }
        }

        if (showEditBadge && (size >= 48.dp)) {
            val badgeSize = (size / 3f).coerceIn(24.dp, 32.dp)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(badgeSize)
                    .border(2.dp, scheme.surface, CircleShape),
                shape = CircleShape,
                color = scheme.primary,
                contentColor = scheme.onPrimary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SolarIcon(
                        icon = SolarIcons.Linear.Camera,
                        contentDescription = null,
                        modifier = Modifier.size(badgeSize * 0.55f),
                    )
                }
            }
        }
    }
}
