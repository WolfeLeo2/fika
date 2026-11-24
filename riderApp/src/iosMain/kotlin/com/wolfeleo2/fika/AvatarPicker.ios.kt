package com.wolfeleo2.fika

import androidx.compose.runtime.Composable

@Composable
actual fun rememberAvatarPicker(onImagePicked: (ByteArray) -> Unit): () -> Unit = {}
