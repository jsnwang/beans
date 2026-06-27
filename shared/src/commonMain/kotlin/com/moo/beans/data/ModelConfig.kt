package com.moo.beans.data

/**
 * Source of the on-device vision model. NobodyWho downloads + caches GGUF files by URL (the `hf://`
 * scheme resolves to Hugging Face). The model and its matching `mmproj` projector are trained
 * together, so both must come from the same repo/quant. Swap these to change models.
 *
 * NOTE: verify these exact Hugging Face paths resolve (repo + filenames) before relying on them —
 * a wrong path surfaces as a download failure on first launch.
 */
data class ModelConfig(
    val modelUrl: String = DEFAULT_MODEL_URL,
    val mmprojUrl: String = DEFAULT_MMPROJ_URL,
) {
    companion object {
        // Gemma 3 4B (Q4_K_M, ~2.49 GB) + its BF16 projector (~851 MB), from NobodyWho's own
        // published vision repo. We must use a model whose GGUF chat template is compatible with
        // NobodyWho's multimodal pipeline: NobodyWho injects images expecting llama.cpp's standard
        // `<__media__>` marker, but SmolVLM's template emits the model-specific `<image>` token via a
        // typed-content path NobodyWho never populates — so SmolVLM throws "Media marker mismatch:
        // found 0 media markers in template but received 1 media items" on every scan. Gemma 3 is
        // llama.cpp's reference vision template and is the model NobodyWho validates against.
        //
        // Trade-off: NobodyWho's Android .so is CPU-only (no Vulkan), so a 4B model is slow per scan
        // (tens of seconds to minutes on a phone) and the one-time download is ~3.3 GB. This is the
        // cost of correctness — no tiny VLM is known to ship a NobodyWho-compatible template.
        const val DEFAULT_MODEL_URL =
            "hf://NobodyWho/Google_Gemma3-4B-GGUF/gemma-3-4b-it-Q4_K_M.gguf"
        const val DEFAULT_MMPROJ_URL =
            "hf://NobodyWho/Google_Gemma3-4B-GGUF/mmproj-BF16.gguf"
    }
}
