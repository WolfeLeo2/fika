package com.wolfeleo2.fika

import androidx.compose.runtime.Composable

/** Launches a photo picker to choose a new profile picture. [onImagePicked] receives the chosen image bytes. */
@Composable
expect fun rememberAvatarPicker(onImagePicked: (ByteArray) -> Unit): () -> Unit
