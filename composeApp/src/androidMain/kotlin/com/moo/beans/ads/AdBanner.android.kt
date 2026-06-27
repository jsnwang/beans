package com.moo.beans.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

@Composable
actual fun AdBanner(modifier: Modifier) {
    val adView = remember { mutableStateOf<AdView?>(null) }

    LaunchedEffect(Unit) {
        // We initialize the AdView once and keep it
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp), // Fixed height to prevent layout shifts
        factory = { context ->
            val metrics = context.resources.displayMetrics
            val widthDp = (metrics.widthPixels / metrics.density).toInt()
            val adaptiveSize =
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
            
            AdView(context).apply {
                setAdSize(adaptiveSize)
                adUnitId = AdUnits.ANDROID_BANNER_TEST
                // Delay loading to offload the main thread during initial composition
                post {
                    loadAd(AdRequest.Builder().build())
                }
            }.also { adView.value = it }
        },
        update = { /* No-op, we don't want to re-load on every recomposition */ }
    )
}
