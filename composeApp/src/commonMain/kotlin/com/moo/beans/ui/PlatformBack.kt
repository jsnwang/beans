package com.moo.beans.ui

import androidx.compose.runtime.Composable

/**
 * Intercepts the platform back gesture/button while [enabled]. On Android this is the system back;
 * iOS has no system back button at the navigation root, so the actual there is a no-op.
 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/** Returns an action that closes the app. No-op on iOS (apps don't programmatically exit there). */
@Composable
expect fun rememberAppExiter(): () -> Unit
