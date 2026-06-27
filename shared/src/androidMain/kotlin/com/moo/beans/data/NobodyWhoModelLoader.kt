package com.moo.beans.data

import ai.nobodywho.Chat
import ai.nobodywho.Model
import ai.nobodywho.buildSampler
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Android on-device backend (NobodyWho / llama.cpp). [download] fetches + caches the GGUF files
 * (without loading them into RAM); [chat] lazily loads them from cache into a warm [Chat] reused for
 * the session, so the heavy model isn't resident until the first scan.
 */
class NobodyWhoModelLoader(private val config: ModelConfig) : OnDeviceModelLoader {

    private val mutex = Mutex()
    private var warmChat: Chat? = null

    override suspend fun download(onProgress: (Float) -> Unit) {
        // Big base model first (~0..0.75), then the projector (~0.75..1.0). Gemma 3 4B Q4_K_M is
        // ~2.49 GB and its BF16 mmproj ~0.85 GB, so the model is ~75% of the ~3.3 GB total.
        Model.download(config.modelUrl, onDownloadProgress = { d, t -> onProgress(stage(0f, 0.75f, d, t)) })
        Model.download(config.mmprojUrl, onDownloadProgress = { d, t -> onProgress(stage(0.75f, 1f, d, t)) })
        onProgress(1f)
    }

    suspend fun chat(): Chat = mutex.withLock {
        warmChat ?: Chat.fromPath(
            modelPath = config.modelUrl,
            projectionModelPath = config.mmprojUrl,
            systemPrompt = SYSTEM_PROMPT,
            // NOTE: NobodyWho's Android 1.1.0 .so has no GPU backend (CPU-only — no Vulkan compiled
            // in), so this runs on CPU regardless. A large vision model is therefore very slow here;
            // model choice (size) is the only real speed lever until upstream ships Android GPU.
            useGpu = true,
            // A receipt prompt is ~222 tokens (Gemma packs the image into ~256), so 8192 was wildly
            // oversized and its KV cache wasted RAM — on an 8 GB phone that fed GC thrashing that
            // crawled inference. 2048 comfortably fits the prompt + JSON reply while cutting the
            // cache footprint. Bump back up only if you hit "not enough messages to shift".
            contextSize = 2048u,
            // Near-greedy decoding: deterministic, well-formed JSON, no rambling.
            sampler = buildSampler { temperature(0.1f) },
        ).also { warmChat = it }
    }

    private fun stage(base: Float, span: Float, downloaded: ULong, total: ULong): Float =
        if (total == 0uL) base
        else (base + span * (downloaded.toDouble() / total.toDouble()).toFloat()).coerceIn(0f, 1f)
}
