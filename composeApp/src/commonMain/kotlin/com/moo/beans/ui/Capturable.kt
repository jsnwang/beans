package com.moo.beans.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

class CaptureController {
    var onCapture: ((callback: (ByteArray) -> Unit) -> Unit)? = null
    
    fun capture(callback: (ByteArray) -> Unit) {
        onCapture?.invoke(callback)
    }
}

@Composable
fun rememberCaptureController() = androidx.compose.runtime.remember { CaptureController() }

@Composable
expect fun Capturable(
    controller: CaptureController,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
)
