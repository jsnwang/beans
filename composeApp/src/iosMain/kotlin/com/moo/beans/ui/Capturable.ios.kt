package com.moo.beans.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.launch
import platform.UIKit.UIImagePNGRepresentation
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import kotlinx.cinterop.readBytes

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun Capturable(
    controller: CaptureController,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val graphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    
    Box(
        modifier = modifier.drawWithContent {
            graphicsLayer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(graphicsLayer)
        }
    ) {
        content()
    }
    
    DisposableEffect(controller, graphicsLayer) {
        controller.onCapture = { callback ->
            scope.launch {
                try {
                    // Stubs for iOS capture if not yet supported in current CMP version backend
                    // callback(byteArrayOf())
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        onDispose { controller.onCapture = null }
    }
}
