package com.moo.beans.data

/**
 * Platform hook that fetches + caches the on-device model files. Implemented per platform
 * (Android via NobodyWho; iOS via the Swift package in Phase 2). Absent on platforms without an
 * on-device backend, in which case offline scanning is simply unavailable.
 */
interface OnDeviceModelLoader {
    /**
     * Ensures the model + projector are downloaded and cached, reporting progress as a 0f..1f
     * fraction. Suspends until done; throws on failure.
     */
    suspend fun download(onProgress: (Float) -> Unit)
}
