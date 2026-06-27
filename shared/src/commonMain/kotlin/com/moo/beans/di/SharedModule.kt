package com.moo.beans.di

import com.moo.beans.data.GeminiReceiptScanner
import com.moo.beans.data.ModelConfig
import com.moo.beans.data.OfflineModelManager
import com.moo.beans.data.ReceiptScanner
import com.moo.beans.data.ReceiptsRepository
import com.moo.beans.data.SplitterRepository
import com.moo.beans.data.ThemeRepository
import com.moo.beans.viewmodel.CalculatorViewModel
import com.moo.beans.viewmodel.PeopleViewModel
import com.moo.beans.viewmodel.ReceiptsViewModel
import com.moo.beans.viewmodel.SettingsViewModel
import com.moo.beans.viewmodel.WizardViewModel
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.dsl.module

val sharedModule: Module = module {
    single { Json { ignoreUnknownKeys = true; isLenient = true } }
    single { ThemeRepository(get()) }
    single { SplitterRepository(get()) }
    single { ReceiptsRepository(get(), get()) }
    single {
        HttpClient {
            install(ContentNegotiation) {
                json(get())
            }
        }
    }
    // Receipt scanning runs through Gemini (cloud). On-device (NobodyWho / SmolVLM / Gemma 3) was
    // tried but the only NobodyWho-compatible model (Gemma 3 4B) is ~1-2 min/scan on the CPU-only
    // Android binary — too slow to ship. The on-device code (NobodyWho*, OfflineModelManager) is kept
    // compiling but unbound; to go back, bind the platform on-device `ReceiptScanner` again and
    // restore the splash gate in BeansApp.
    single<ReceiptScanner> { GeminiReceiptScanner(get(), get()) }
    single { ModelConfig() }
    single { OfflineModelManager(get(), get(), getOrNull()) }
    factory { CalculatorViewModel(get()) }
    factory { SettingsViewModel(get(), get(), get()) }
    factory { WizardViewModel(get(), get(), get()) }
    factory { ReceiptsViewModel(get()) }
    factory { PeopleViewModel(get()) }
}
