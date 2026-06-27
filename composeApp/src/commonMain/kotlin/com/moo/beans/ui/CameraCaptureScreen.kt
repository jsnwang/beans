package com.moo.beans.ui

import androidx.compose.runtime.Composable
import com.moo.beans.data.ScannedReceipt

@Composable
expect fun CameraCaptureScreen(
    onReceiptParsed: (ScannedReceipt) -> Unit,
    onDone: () -> Unit,
)
