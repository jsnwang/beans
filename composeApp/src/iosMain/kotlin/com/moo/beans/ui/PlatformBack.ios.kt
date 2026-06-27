package com.moo.beans.ui

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS has no system back button at the navigation root — nothing to intercept.
}

@Composable
actual fun rememberAppExiter(): () -> Unit = {}
