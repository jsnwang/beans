package com.moo.beans.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplicationUserDidTakeScreenshotNotification

@Composable
actual fun ScreenshotObserver(onScreenshot: () -> Unit) {
    val observer = remember(onScreenshot) {
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationUserDidTakeScreenshotNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
            usingBlock = { _ -> onScreenshot() }
        )
    }
    DisposableEffect(observer) {
        onDispose {
            NSNotificationCenter.defaultCenter.removeObserver(observer)
        }
    }
}
