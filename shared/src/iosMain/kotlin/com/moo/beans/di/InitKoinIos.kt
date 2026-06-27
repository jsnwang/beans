package com.moo.beans.di

/** Swift-callable Koin entry point. Pass the Gemini API key from Info.plist. */
fun initKoinIos(geminiApiKey: String) {
    initKoin(geminiApiKey = geminiApiKey)
}
