package com.moo.beans.ui

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

@Composable
actual fun rememberLauncherShare(): (text: String, image: ByteArray?) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text, image ->
            val intent = Intent(Intent.ACTION_SEND).apply {
                if (image != null) {
                    type = "image/png"
                    try {
                        val cachePath = File(context.cacheDir, "shared_images")
                        cachePath.mkdirs()
                        val file = File(cachePath, "receipt_summary.png")
                        FileOutputStream(file).use { out ->
                            out.write(image)
                        }
                        
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        
                        clipData = android.content.ClipData.newRawUri("Receipt", uri)
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        
                        // Explicitly NOT adding EXTRA_TEXT here so only the image shows
                    } catch (e: Exception) {
                        e.printStackTrace()
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                } else {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            }
            context.startActivity(Intent.createChooser(intent, "Share receipt summary"))
        }
    }
}
