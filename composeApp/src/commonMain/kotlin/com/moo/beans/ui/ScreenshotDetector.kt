package com.moo.beans.ui

import androidx.compose.runtime.Composable

/**
 * Observes system screenshot events.
 */
@Composable
expect fun ScreenshotObserver(onScreenshot: () -> Unit)
