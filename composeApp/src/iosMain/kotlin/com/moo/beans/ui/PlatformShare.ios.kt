package com.moo.beans.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberLauncherShare(): (text: String, image: ByteArray?) -> Unit {
    return remember {
        { text, image ->
            val items = mutableListOf<Any>(text)
            
            image?.let { bytes ->
                val nsData = bytes.usePinned { pinned ->
                    NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
                }
                UIImage.imageWithData(nsData)?.let { uiImage ->
                    items.add(uiImage)
                }
            }

            val activityViewController = UIActivityViewController(items, null)
            
            val window = UIApplication.sharedApplication.keyWindow
            val rootViewController = window?.rootViewController
            
            rootViewController?.let { vc ->
                // To support iPad, we must set the popover source.
                // In K/N, popoverPresentationController is accessed via getter or property.
                activityViewController.popoverPresentationController?.sourceView = vc.view
                vc.presentViewController(activityViewController, animated = true, completion = null)
            }
        }
    }
}
