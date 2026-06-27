package com.moo.beans.data

data class GeminiConfig(val apiKey: String) {
    val isConfigured: Boolean get() = apiKey.isNotBlank()
}
