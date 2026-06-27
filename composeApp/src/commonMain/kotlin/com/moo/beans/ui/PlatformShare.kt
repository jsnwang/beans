package com.moo.beans.ui

import androidx.compose.runtime.Composable

/**
 * Interface for triggering the platform-native sharing sheet.
 * Can share text and/or an image (as ByteArray).
 */
@Composable
expect fun rememberLauncherShare(): (text: String, image: ByteArray?) -> Unit
