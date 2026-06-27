package com.moo.beans.ui

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.moo.beans.data.ReceiptScanException
import com.moo.beans.data.ReceiptScanner
import com.moo.beans.data.ScannedReceipt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.koin.compose.koinInject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalPermissionsApi::class)
@Composable
actual fun CameraCaptureScreen(
    onReceiptParsed: (ScannedReceipt) -> Unit,
    onDone: () -> Unit,
) {
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    LaunchedEffect(Unit) {
        if (!cameraPermission.status.isGranted) {
            cameraPermission.launchPermissionRequest()
        }
    }
    when {
        cameraPermission.status.isGranted -> CameraView(onReceiptParsed, onDone)
        cameraPermission.status.shouldShowRationale -> PermissionMessage(
            message = "Camera access lets the app scan a receipt and pre-fill items.",
            actionLabel = "Grant",
            onAction = { cameraPermission.launchPermissionRequest() },
            onCancel = onDone,
        )
        else -> PermissionMessage(
            message = "Waiting for camera permission…",
            actionLabel = "Request",
            onAction = { cameraPermission.launchPermissionRequest() },
            onCancel = onDone,
        )
    }
}

private data class CapturedPhoto(val jpeg: ByteArray, val rotationDegrees: Int)

@Composable
private fun CameraView(
    onReceiptParsed: (ScannedReceipt) -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scanner = koinInject<ReceiptScanner>()
    val scope = rememberCoroutineScope()
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val executor = remember { ContextCompat.getMainExecutor(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    val scanning = scanJob?.isActive == true

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture,
                )
            } catch (_: Exception) {
                // Provider can fail to bind; the user can back out.
            }
        }, executor)
        onDispose {
            try {
                if (providerFuture.isDone) {
                    providerFuture.get().unbindAll()
                }
            } catch (_: Exception) {
                // Best-effort teardown.
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        if (scanning && snapshot == null) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        }

        snapshot?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        if (scanning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    Text("Processing receipt…", color = Color.White)
                }
            }
        }

        scanError?.let { err ->
            Text(
                text = err,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(8.dp),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (scanning) {
                CameraCancelButton(onClick = {
                    scanJob?.cancel()
                    scanJob = null
                    snapshot = null
                })
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CameraCancelButton(onClick = onDone)
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        Button(
                            onClick = {
                                scanError = null
                                snapshot = previewView.bitmap?.asImageBitmap()
                                scanJob = scope.launch {
                                    try {
                                        val captured = captureJpeg(imageCapture, executor)
                                        snapshot = decodeToImageBitmap(captured.jpeg, captured.rotationDegrees)
                                        val result = scanner.scan(captured.jpeg)
                                        if (result.items.isEmpty()) {
                                            scanError = "No items detected — try again or add manually"
                                            snapshot = null
                                        } else {
                                            onReceiptParsed(result)
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        scanError = (e as? ReceiptScanException)?.message
                                            ?: "Capture failed: ${e.message ?: "unknown"}"
                                        snapshot = null
                                    }
                                }
                            },
                            modifier = Modifier.size(64.dp).clip(CircleShape),
                        ) {}
                    }
                    Spacer(Modifier.size(72.dp))
                }
            }
        }
    }
}

private suspend fun captureJpeg(
    imageCapture: ImageCapture,
    executor: java.util.concurrent.Executor,
): CapturedPhoto = suspendCancellableCoroutine { cont ->
    imageCapture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
        override fun onCaptureSuccess(image: ImageProxy) {
            try {
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                cont.resume(CapturedPhoto(bytes, image.imageInfo.rotationDegrees))
            } catch (e: Exception) {
                cont.resumeWithException(e)
            } finally {
                image.close()
            }
        }

        override fun onError(exc: ImageCaptureException) {
            cont.resumeWithException(exc)
        }
    })
}

private fun decodeToImageBitmap(jpeg: ByteArray, rotationDegrees: Int): ImageBitmap {
    val bitmap = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)
    val oriented = if (rotationDegrees == 0) bitmap else {
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
    return oriented.asImageBitmap()
}

/** A high-contrast Cancel pill that stays legible over the live camera viewfinder. */
@Composable
private fun CameraCancelButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Black.copy(alpha = 0.5f),
            contentColor = Color.White,
        ),
    ) {
        Text("Cancel")
    }
}

@Composable
private fun PermissionMessage(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancel) { Text("Back") }
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}
