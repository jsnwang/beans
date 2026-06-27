package com.moo.beans.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.moo.beans.data.DATA_STORE_FILE_NAME
import com.moo.beans.data.NobodyWhoModelLoader
import com.moo.beans.data.OnDeviceModelLoader
import com.moo.beans.data.createDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<DataStore<Preferences>> {
        createDataStore {
            androidContext().filesDir.resolve(DATA_STORE_FILE_NAME).absolutePath
        }
    }

    // On-device scanning (NobodyWho / llama.cpp) is kept wired-but-unused: the loader still resolves
    // so the code compiles, but no `ReceiptScanner` is bound here — scanning goes through the cloud
    // `GeminiReceiptScanner` bound in sharedModule (Gemma 3 4B was too slow on the CPU-only binary).
    // To revert to on-device, re-add `single<ReceiptScanner> { NobodyWhoReceiptScanner(...) }` here.
    single { NobodyWhoModelLoader(get()) }
    single<OnDeviceModelLoader> { get<NobodyWhoModelLoader>() }
}
