package com.moo.beans.di

import com.moo.beans.data.GeminiConfig
import com.moo.beans.data.OfflineModelManager
import com.moo.beans.data.SplitterRepository
import com.moo.beans.data.ThemeRepository
import kotlinx.coroutines.runBlocking
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

fun initKoin(
    geminiApiKey: String,
    extraModules: List<Module> = emptyList(),
    appDeclaration: KoinAppDeclaration = {},
): KoinApplication = startKoin {
    appDeclaration()
    val configModule = module { single { GeminiConfig(geminiApiKey) } }
    modules(sharedModule, platformModule, configModule, *extraModules.toTypedArray())
}.also { app ->
    // Pre-resolve persisted settings (dark mode, default split rules) before the first
    // composition so cold start doesn't flash wrong values. DataStore reads run on
    // Dispatchers.IO; blocking the init thread for ~10-50ms beats the visual jank.
    runBlocking {
        app.koin.get<ThemeRepository>().preload()
        app.koin.get<SplitterRepository>().preload()
        app.koin.get<OfflineModelManager>().preload()
    }
}
