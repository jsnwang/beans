package com.moo.beans.ui

import android.app.Activity
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun ScreenshotObserver(onScreenshot: () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val context = LocalContext.current
        val activity = context as? Activity
        val callback = remember(onScreenshot) {
            Activity.ScreenCaptureCallback { onScreenshot() }
        }
        DisposableEffect(activity, callback) {
            activity?.registerScreenCaptureCallback(context.mainExecutor, callback)
            onDispose {
                try {
                    activity?.unregisterScreenCaptureCallback(callback)
                } catch (_: Exception) {
                }
            }
        }
    }
}
