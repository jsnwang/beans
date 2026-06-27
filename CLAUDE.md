# CLAUDE.md — Beans

Project instructions for Claude Code. Cross-cutting Kotlin / KMP / Compose principles live in the **global** `~/.claude/CLAUDE.md`; this file only covers Beans-specific decisions and what overrides the defaults.

## Session handoff at ~90% context

When you notice your context usage is approaching ~90% (the harness shows usage; estimate from how much you've read/written and how compressed older messages are), proactively write a **handoff note** so the next agent can pick up cleanly. The note should cover:

- **Goal**: the original ask the user gave at the start of the session, plus any refinements
- **What's done**: concrete changes shipped — files touched and the why, not just the what
- **What's in-flight**: any half-finished edit, broken build, or test failure (be honest about state)
- **What's next**: the immediate next 1–3 steps in priority order
- **Gotchas the next agent should know**: design decisions the user pushed back on, build commands that work/don't, anything the next agent could re-derive incorrectly

Write it as a single chat message (the user copies it into the next agent's first prompt). Don't dump it to a file unless the user asks — they want it inline so they can edit before passing it on. Don't wait for the user to ask; the trigger is your context usage, not their prompt.

## What Beans Is

KMP + Compose Multiplatform tip calculator + receipt splitter. Targets **Android** and **iOS** (no web, no desktop). Shipped from a single shared codebase: per-screen ViewModel + `XxxUiState` data class, state via `StateFlow`, collected with `collectAsStateWithLifecycle()`.

## Module Layout

```
beans/
├─ shared/             # KMP module — business logic + viewmodels + data layer
│  ├─ src/commonMain/  # data, viewmodels, DI declarations, utility
│  ├─ src/androidMain/ # platform Koin module (Android filesDir DataStore path)
│  └─ src/iosMain/     # platform Koin module (NSDocumentDirectory DataStore path)
├─ composeApp/         # Compose Multiplatform UI — exports the iOS framework
│  ├─ src/commonMain/  # screens, theme, root NavHost (BeansApp)
│  ├─ src/androidMain/ # CameraX + ML Kit + Accompanist actuals + Android theme actual
│  └─ src/iosMain/     # AVFoundation + Vision actuals + iOS theme actual + MainViewController
├─ androidApp/         # Android entry point: Application + MainActivity + Manifest + signing
├─ iosApp/             # Xcode project (generated from project.yml via xcodegen)
└─ gradle/libs.versions.toml   # version catalog — no hardcoded versions in build.gradle.kts
```

## Build Commands

### Android
```bash
./gradlew :androidApp:assembleDebug
./gradlew :androidApp:assembleRelease
./gradlew :androidApp:bundleRelease   # AAB for Play
./gradlew :shared:allTests            # KMP test aggregator (jvm + iosX64 + iosSimulatorArm64)
./gradlew check                       # all verification: tests + lint
./gradlew :androidApp:lint
./gradlew clean
```

### iOS (macOS only — won't run on Windows)
```bash
brew install xcodegen cocoapods       # one-time
cd iosApp && xcodegen generate         # generates iosApp.xcodeproj from project.yml
cd iosApp && pod install               # creates iosApp.xcworkspace + builds ComposeApp.framework via Gradle
open iosApp/iosApp.xcworkspace        # build & run from Xcode
```

The `:composeApp` Cocoapods integration runs `./gradlew :composeApp:syncFramework` automatically during `pod install`.

## Architecture

```
                 ┌────────────────┐    ┌────────────────┐
                 │  androidApp    │    │     iosApp     │
                 │ MainActivity   │    │   iOSApp.swift │
                 │ BeansApplication│    │  ContentView   │
                 │ (initKoin)     │    │ (initKoinIos)  │
                 └────────┬───────┘    └────────┬───────┘
                          │   BeansApp()         │ MainViewController()
                          ▼                      ▼
                 ┌────────────────────────────────────────────────┐
                 │                composeApp                      │
                 │  BeansApp → BeansTheme → BeansNav              │
                 │    └─ Root NavHost                             │
                 │         ├─ MainScreen (tab Scaffold)           │
                 │         │    └─ Tab NavHost: Calc/People/      │
                 │         │       Receipts/Settings + AdBanner   │
                 │         ├─ wizardGraph (nested) — slides up    │
                 │         └─ WIZARD_CAMERA_ROUTE — slides up     │
                 │  CameraCaptureScreen (expect)                  │
                 └────────────────┬───────────────────────────────┘
                                  │ koinViewModel<...>
                                  ▼
                 ┌────────────────────────────────────────┐
                 │              shared                    │
                 │  ViewModels, repositories, models      │
                 │  Koin sharedModule + expect platformModule│
                 │  DataStoreFactory (commonMain)         │
                 └────────────────────────────────────────┘
```

## Key Files

### `shared/src/commonMain`
- `data/ThemeRepository.kt` — `darkPreference: Flow<DarkModePreference>`, `setDarkPreference(...)`. App-wide cross-cutting state.
- `data/DarkModePreference.kt` — `enum { System, Light, Dark }`.
- `data/SplitterRepository.kt` — wraps DataStore for `SAVED_NAMES`.
- `data/SplitterModels.kt` — `LineItem`, `Person`, `PersonTotal`. IDs via `kotlin.uuid.Uuid` (experimental, opt-in).
- `data/ReceiptScanner.kt` — `interface ReceiptScanner { suspend fun scan(jpeg: ByteArray): ScannedReceipt }` + `ReceiptScanException`. `ScannedReceipt(items, tip?, tax?, name?)` — tip, tax, and name are pre-filled into the wizard when present (`name` only adopted if the user hasn't named the receipt yet). **Scanning runs through Gemini cloud** (bound in `SharedModule`); the on-device path is kept compiling but unbound (see below).
- **Cloud scanning (active).** `ReceiptScanner` is bound in `SharedModule` to `GeminiReceiptScanner` — POSTs the JPEG to `gemini-2.5-flash:generateContent` with a `response_schema`. Key flows `local.properties` → `BuildConfig.GEMINI_API_KEY` → `initKoin` → `GeminiConfig`. ~1–2 s/scan, online.
- **On-device scanning (tried, reverted, kept unbound).** NobodyWho / llama.cpp was wired up but reverted: it works, but the only NobodyWho-compatible model (**Gemma 3 4B**) is ~1–2 min/scan on the CPU-only Android `.so` — too slow to ship. Why model choice was constrained: NobodyWho 1.1.0 injects images expecting llama.cpp's standard `<__media__>` marker and exposes no template override, so a model whose GGUF template emits a different image token (e.g. SmolVLM's `<image>`) throws `Media marker mismatch: found 0 media markers in template but received 1 media items` on every scan — which ruled out tiny VLMs. The code below stays compiled for a revert (re-bind `NobodyWhoReceiptScanner` in `PlatformModule.android.kt` + restore the `OfflineModelSplash` gate in `BeansApp`):
  - `data/ModelConfig.kt` (commonMain) — model + `mmproj` HF URLs (currently `hf://NobodyWho/Google_Gemma3-4B-GGUF`). **Any on-device model must have a NobodyWho-compatible (`<__media__>`) chat template.**
  - `data/OfflineModelManager.kt` (commonMain) — `state: StateFlow<ModelState>` (`NotReady | Downloading(fraction) | Ready | Error`) + `startDownload()/retry()/preload()`; persists `OFFLINE_MODEL_READY`. Bound but no longer gates the UI.
  - `androidMain/data/NobodyWhoModelLoader.kt` — `Model.download(...)` + a lazily-loaded warm `Chat.fromPath(...)` (`contextSize = 2048`).
  - `androidMain/data/NobodyWhoReceiptScanner.kt` — temp-file JPEG → warm `Chat` with `Prompt(Prompt.Text, Prompt.Image)`, **lenient JSON parse (+1 retry)**, streams tokens with a heartbeat log (tag `ReceiptScanner`) and rethrows `CancellationException`.
- `data/GeminiReceiptScanner.kt` — **active** Ktor impl: POSTs the JPEG to `gemini-2.5-flash:generateContent` with a `response_schema`.
- `data/GeminiConfig.kt` / `data/GeminiDto.kt` — config (API key) + request/response @Serializable DTOs.
- `data/PreferencesKeys.kt` — DataStore keys.
- `data/DataStoreFactory.kt` — `createDataStore(producePath: () -> String)` using `PreferenceDataStoreFactory.createWithPath` (okio path).
- `data/SplitRule.kt` — `enum { Even, Proportional }` — how tip/tax divides between people.
- `data/ReceiptSource.kt` — `enum { Scan, Manual }` — how the receipt's items are entered.
- `data/WizardStep.kt` — ordered enum of the add-receipt wizard steps; drives the progress bar.
- `data/ReceiptsRepository.kt` — persists `Receipt` objects to DataStore. `Receipt` carries a `createdAt` (epoch millis; `0L` for legacy receipts saved before dates existed) — set to "now" for new receipts and **preserved across edits** so a receipt keeps its original date. The Receipts list is sorted/grouped by `createdAt` (see `ReceiptsViewModel`), so delete→undo (`restore`) re-sorts a receipt back into its original day/position automatically.
- `viewmodel/*` — `CalculatorViewModel`, `SettingsViewModel`, `WizardViewModel`, `ReceiptsViewModel` + `XxxUiState` siblings. Use multiplatform `ViewModel` + `viewModelScope`. `WizardViewModel` handles new/edit flows; receipts are persisted to DataStore on completion.
- `util/Money.kt` — `Double.toFixed2()`, `Double.toMoney()` — pure-Kotlin replacements for `String.format("%.2f", ...)` and `BigDecimal.HALF_UP`.
- `di/SharedModule.kt` — Koin module: repos + `HttpClient` (Ktor with `ContentNegotiation` JSON) + `ReceiptScanner` as `single`; ViewModels as `factory` (KMP Koin doesn't have the `viewModel` DSL — that's Android-only; `koinViewModel<T>()` from `koin-compose-viewmodel` resolves the factory).
- `di/PlatformModule.kt` — `expect val platformModule: Module`.
- `di/InitKoin.kt` — `initKoin(geminiApiKey, ...)` entry point used by both apps. Registers `GeminiConfig(geminiApiKey)`.

### `shared/src/androidMain`
- `di/PlatformModule.android.kt` — single `DataStore<Preferences>` using `androidContext().filesDir`.

### `shared/src/iosMain`
- `di/PlatformModule.ios.kt` — single `DataStore<Preferences>` using `NSFileManager` `NSDocumentDirectory`.
- `di/InitKoinIos.kt` — `initKoinIos(geminiApiKey: String)` Swift-callable wrapper. Swift reads the key from `Info.plist` and calls `InitKoinIosKt.doInitKoinIos(geminiApiKey: ...)`.

### `composeApp/src/commonMain`
- `BeansApp.kt` — wraps `BeansNav` in `BeansTheme` and boots straight in (no model-download gate, since scanning is cloud Gemini; the `OfflineModelSplash` gate was removed but kept in the codebase for the on-device revert). `BeansNav` is a **two-NavHost** structure: a **root NavHost** with three destinations (`MAIN_ROUTE`, `WIZARD_ROUTE` via `wizardGraph`, `WIZARD_CAMERA_ROUTE`), and an inner **tab NavHost** inside `MainScreen` for Calculator/People/Receipts/Settings. The wizard and camera routes slide up vertically (modal feel); the tab NavHost cross-fades between tabs. `AdBanner` is rendered as a persistent overlay inside `MainScreen` so it stays alive across tab switches and the wizard slides over it.
- `ui/Screen.kt` — sealed tab routes (`Calculator`, `People`, `Receipts`, `Settings`) + companion route constants: `MAIN_ROUTE`, `WIZARD_ROUTE`, `WIZARD_PEOPLE_ROUTE`, `WIZARD_ITEMS_ROUTE`, `WIZARD_ASSIGN_ROUTE`, `WIZARD_TIP_ROUTE`, `WIZARD_TAX_ROUTE`, `WIZARD_TOTALS_ROUTE`, `WIZARD_CAMERA_ROUTE`. The wizard pattern carries `receiptId` + `source` + `import` args; `wizardRoute(source)` launches a new receipt with the source picked from the `+` sheet, and `wizardImportRoute()` launches the import flow (`source=Scan&import=true`) so the Items step auto-opens the photo picker and scans inline (no dedicated import page).
- `ui/CalculatorScreen.kt` — bill input, tip slider, lock toggle (Material `Icons.Filled.Lock` / `LockOpen` — no `R.drawable`).
- `ui/SettingsScreen.kt` — Light/System/Dark segmented selector, min/max tip stepper pair.
- `ui/PeopleScreen.kt` — balance overview screen.
- `ui/ReceiptsScreen.kt` — saved receipts in a `LazyColumn` grouped by day with **sticky** `DateHeader`s (labels from `util/formatLongDate`), newest first; each `ReceiptCard` expands to edit/share/breakdown and delete with snackbar undo. Falls back to `EmptyState` when there are none.
- `ui/components/EmptyState.kt` — centered icon + title + message, used by the placeholder screens.
- `ui/nav/BeansBottomBar.kt` — custom 5-slot bottom bar: four tabs flanking the center `+` slot. Replaces Material `NavigationBar`. **Flat** (no `tonalElevation`, no `shadowElevation`). The bar only *reserves* the center slot (a `Spacer`); the `+` itself is drawn as a **persistent overlay** in `BeansApp`'s `MainScreen` (always on top, above the dim scrim) so its 0°→45° `+`→`×` rotation is one continuous animation, never a swap. Exposes the reusable `BeansFab` composable + `BeansBarHeight` / `BeansFabSize` constants the overlay uses to position itself exactly over the reserved slot.
- `ui/wizard/` — the add-receipt wizard. `WizardGraph.kt` (nested nav graph, shared `WizardViewModel` scoped to the graph entry; accepts entry/exit transition params from the root NavHost; per-step transitions slide horizontally left for forward nav, right for back). The **Items** step is the start destination and seeds the view model from the launch args (`receiptId` for edit, `source` for new). `WizardScaffold.kt` (top bar with `statusBarsPadding` + circular Back + Close bubbles + progress; bottom bar: centered `BigPillButton` with `imePadding` so it lifts above the keyboard). `steps/` order: **Items → People → Payer → Assign → Tax → Tip → Totals** (7 steps; **Items** is the start, so selecting a source from the `+` lands you straight on Items — pre-filled for Scan/Import, blank for Manual). Source is chosen up front from the `+` sheet (not a step); the receipt name is folded into the Totals step. `components/` (`PeoplePicker`, `AssignableItemRow`, `TotalsCard`, `MoneyTextField`, `RuleToggle` — now only used in Settings, `SplitPreview` — unused after Tip/Tax redesign).
- `ui/wizard/steps/TotalsStep.kt` — final step; its title is an **editable receipt name** (`EditableReceiptName`): when pre-filled (e.g. from a scan) it shows the name with a pencil to tap into edit mode; when blank it starts in edit mode with a "Name this receipt" placeholder. Bound to `WizardViewModel.setName` / `WizardUiState.name`.
- `ui/components/` — shared bubbly atoms. `BigMoneyField` (filled tonal container, big centered text, `$`-prefix `VisualTransformation`, auto-shrinks via `rememberFittingFontSize` for large-font-scale users), `BigQuestion` (top-left `headlineLarge` prompt), `BigPillButton` (centered pill, `CircleShape`, wraps content), `AutoShrinkText` + `rememberFittingFontSize` (single-line text that synchronously fits to width via `TextMeasurer`).
- `ui/CameraCaptureScreen.kt` — `expect Composable` taking `onReceiptParsed: (ScannedReceipt) -> Unit` + `onDone`. Each platform actual: capture JPEG → call `ReceiptScanner.scan(jpeg)` (injected via Koin) → hand the full result back. No on-device OCR — parsing is fully cloud-side via Gemini.
- **Import from Photos has no dedicated screen.** Picking from the photo library is handled inline by the wizard's Items step: `WizardGraph` registers `rememberImagePicker { viewModel.scanImage(it) }` (expect/actual in `ui/PlatformPicker.kt`) and, when launched via `wizardImportRoute()` (`import=true` arg), auto-opens it once (guarded by a `rememberSaveable` flag so it doesn't re-fire on back-nav). `WizardViewModel.scanImage(bytes)` flips `WizardUiState.scanning`/`scanError`, and `ItemsStep` renders a `ScanningOverlay` spinner / dismissible `ScanErrorBanner` ("Try another photo" → re-pick, "Enter manually" → `clearScanError`). Camera scanning still flows through the separate `WIZARD_CAMERA_ROUTE` + `ingestParsedReceipt`.
- `ui/theme/Theme.kt` — `BeansTheme(darkPreference)`. Always tries `expect platformSystemColorScheme(useDarkTheme)` first, falls back to a fixed default seed via material-kolor. Passes `beansTypography()` and `beansShapes` into `MaterialTheme`.
- `ui/theme/BeansTypography.kt` — bubbly Material 3 `Typography` overrides (display/headline use `FontWeight.Black`; sizes bumped). Existing `MaterialTheme.typography.*` callers pick up the new scale automatically.
- `ui/theme/BeansShapes.kt` — `Shapes` overrides one notch rounder than Material defaults (medium=20dp, large=28dp, extraLarge=36dp).
- `ui/theme/ThemeOption.kt` — removed (accent color picker is out of scope).

### `composeApp/src/commonMain` (cont.)
- `ads/AdBanner.kt` — `expect Composable AdBanner(modifier)`. Rendered as a persistent overlay aligned to the bottom of `MainScreen` (above the bottom nav, below the tab content), positioned via `Box` align. Stays alive across tab switches — Android impl loads the `AdView` off the main thread and fades it in via `graphicsLayer` alpha so the FAB-to-wizard transition isn't blocked by ad inflation. Naturally hidden when the wizard or camera slides over `MainScreen`.
- `ads/Ads.kt` — `expect fun startAds()` + `AdUnits` constants (currently Google's TEST IDs).

### `composeApp/src/androidMain`
- `ui/CameraCaptureScreen.android.kt` — Accompanist permissions + CameraX `PreviewView` (via `AndroidView`). On capture, reads JPEG bytes from `ImageProxy.planes[0].buffer` (via `suspendCancellableCoroutine`) and hands them to the injected `ReceiptScanner`.
- `ui/theme/Theme.android.kt` — returns `dynamic{Light,Dark}ColorScheme(LocalContext.current)` on API 31+; null on lower.
- `ads/AdBanner.android.kt` — wraps `com.google.android.gms.ads.AdView` in `AndroidView`. Banner size = `AdSize.BANNER` (320×50).
- `ads/Ads.android.kt` — `MobileAds.initialize(getKoin().get<Context>())`. Called from `BeansApplication.onCreate` after Koin setup.

### `composeApp/src/iosMain`
- `MainViewController.kt` — `fun MainViewController(): UIViewController = ComposeUIViewController { BeansApp() }`. Swift calls this.
- `ui/CameraCaptureScreen.ios.kt` — AVFoundation (`AVCaptureSession` + `AVCapturePhotoOutput` + `AVCaptureVideoPreviewLayer`) embedded in `UIKitView`. `AVCapturePhoto.fileDataRepresentation()` → ByteArray (via `memcpy` + `usePinned`) → injected `ReceiptScanner`. `PhotoCaptureDelegate : NSObject(), AVCapturePhotoCaptureDelegateProtocol`.
- `ui/theme/Theme.ios.kt` — returns `null` (no system Material You on iOS — falls back to default seed).
- `ads/AdBanner.ios.kt` — wraps `GADBannerView` (Google-Mobile-Ads-SDK Cocoapod) in `UIKitView`; pulls `rootViewController` from `LocalUIViewController`.
- `ads/Ads.ios.kt` — `GADMobileAds.sharedInstance().startWithCompletionHandler(null)`. Called from `iOSApp.swift` after Koin init.

### `androidApp/src/main`
- `BeansApplication.kt` — `initKoin(geminiApiKey = BuildConfig.GEMINI_API_KEY) { androidLogger(); androidContext(this) }`. The key is sourced from `local.properties` (`gemini.api.key=…`) and exposed via a `buildConfigField` in `androidApp/build.gradle.kts`.
- `MainActivity.kt` — `setContent { BeansApp() }`. Uses `WindowCompat.setDecorFitsSystemWindows(window, false)` for edge-to-edge, and toggles `WindowInsetsControllerCompat`'s `isAppearanceLightStatusBars` based on the resolved theme so status-bar icons stay visible in both light and dark modes.

### `iosApp/`
- `iosApp/iOSApp.swift` — `@main` entry. Reads `GEMINI_API_KEY` from `Info.plist`, calls `InitKoinIosKt.doInitKoinIos(geminiApiKey:)` once, wraps `ContentView()`.
- `iosApp/ContentView.swift` — `UIViewControllerRepresentable` wrapping `MainViewControllerKt.MainViewController()`.
- `project.yml` — xcodegen source of truth. **Do not commit `iosApp.xcodeproj`** — it's regenerated.
- `Podfile` — pulls in `ComposeApp` framework via `:composeApp/`.

## Tech Stack

| Concern | Pick | Notes |
|---|---|---|
| Kotlin | 2.1.0 (K2) | Compose compiler is now a separate plugin (`org.jetbrains.kotlin.plugin.compose`) |
| AGP | 8.9.1 | Required by CameraX 1.6.x — bumped from 8.7.3 |
| Gradle | 8.11.1 | Minimum for AGP 8.9.x — bumped from 8.10.2 |
| Android compileSdk | 36 | Required by CameraX 1.6.x — bumped from 35. `targetSdk` stays at 35. |
| Android minSdk | 26 | Bumped from 24 — required by NobodyWho (on-device LLM); a 3B model needs a modern 64-bit device anyway. |
| NDK | r28 | Required for Android 15's 16 KB page size — earlier NDKs ship `.so`s aligned to 4 KB, which Play rejects on 16 KB devices. NobodyWho's `libnobodywho_uniffi.so` is 16 KB-aligned (verified). |
| Compose Multiplatform | 1.7.3 | |
| Navigation | `org.jetbrains.androidx.navigation:navigation-compose:2.8.0-alpha10` | KMP variant — alpha but stable enough for current scope |
| Lifecycle/ViewModel | `org.jetbrains.androidx.lifecycle:*:2.8.4` | KMP variant; `collectAsStateWithLifecycle` works in commonMain |
| DataStore | `androidx.datastore:datastore-preferences-core:1.2.1` | KMP-capable; `createWithPath` takes okio.Path. Bumped to 1.2.1 for 16 KB page-size compat. |
| DI | Koin 4.0.0 | `koin-compose-viewmodel` for `koinViewModel<T>()` in Compose |
| material-kolor | 2.0.0 | KMP |
| Receipt parsing | **Gemini cloud** (`gemini-2.5-flash`, Ktor) | Active path. JPEG → JSON line items via `response_schema`. On-device (NobodyWho/Gemma 3 4B) was tried but reverted — too slow on the CPU-only Android `.so` (~1–2 min/scan); kept compiling-but-unbound. NobodyWho needs a `<__media__>`-compatible template (SmolVLM's `<image>` throws "Media marker mismatch"), so tiny VLMs were ruled out. NobodyWho ABIs arm64-v8a/x86_64; iOS on-device = never wired. |
| HTTP client | Ktor 3.0.2 | commonMain — was for Gemini; kept for the Gemini revert path (OkHttp engine on Android, Darwin on iOS). |
| On-device LLM | NobodyWho 1.1.0 | `ai.nobodywho:nobodywho-android` (Android/JVM only — iOS is a separate Swift package). GGUF via llama.cpp; EUPL-1.2. |
| Camera (Android) | CameraX 1.6.1 | androidMain only |
| Camera (iOS) | AVFoundation | iosMain only |
| Permissions (Android) | Accompanist 0.36.0 | androidMain only |
| Permissions (iOS) | `AVCaptureDevice.requestAccessForMediaType` | iosMain only |
| UUID | `kotlin.uuid.Uuid` (experimental) | commonMain — opt-in `@OptIn(ExperimentalUuidApi::class)` |

## Project-Specific Tech Decisions

- **DI**: Koin (not Hilt — Hilt is Android-only and breaks KMP; not kotlin-inject-anvil — Koin is simpler for this scope).
- **No hand-rolled ViewModelFactory** — `koinViewModel<T>()` from `koin-compose-viewmodel` resolves the factory binding declared in `sharedModule`. Old `BeansViewModelFactory` is removed.
- **DataStore stored as okio.Path** in commonMain; per-platform path resolution (Android `filesDir`, iOS `NSDocumentDirectory`) lives in the platform Koin module — not in expect/actual.
- **Accent color** — no user-facing picker. Android always uses Material You via dynamic{Light,Dark}ColorScheme (API 31+); iOS has no equivalent so it falls back to a fixed default seed via material-kolor. Encoded as a single expect Composable returning `ColorScheme?`.
- **Currency formatting** — `Double.toFixed2()` / `toMoney()` in `shared/.../util/Money.kt`. **Do not** reach for `BigDecimal` / `String.format` / `java.util.Locale` — JVM-only, won't compile on iOS.
- **IDs** — `kotlin.uuid.Uuid.random().toString()`. **Do not** use `java.util.UUID`.

## DataStore Keys (all in `data/PreferencesKeys.kt`)

| Key | Type | Default | Purpose |
|-----|------|---------|---------|
| `TIP_PERCENT` | Int | 15 | Current tip percentage |
| `LOCK` | Boolean | false | Lock tip slider |
| `SAVED_NAMES` | String | `""` | Newline-delimited recurring names |
| `TIP_MIN` | Int | 10 | Minimum tip % on slider |
| `TIP_MAX` | Int | 20 | Maximum tip % on slider |
| `DEFAULT_TIP_RULE` | String | `"Proportional"` | App-wide default for tip split (`SplitRule.name`); editable in Settings |
| `DEFAULT_TAX_RULE` | String | `"Proportional"` | App-wide default for tax split (`SplitRule.name`); editable in Settings |

## Screens (bottom nav)

Five-slot bottom bar: four tabs around a centered `+` FAB.

| Slot | Status | Purpose |
|--------|--------|---------|
| Calculator | shipped | Tip calc, lock toggle, tip % slider |
| People | shipped | Aggregate balances of who owes whom |
| `+` FAB | shipped | Opens a speed-dial mini-sheet (Scan with Camera / Import from Photos / Manual Entry) that launches the wizard |
| Receipts | shipped | Saved receipts grouped by day with sticky date headers (newest first); edit/breakdown/share/delete-undo |
| Settings | shipped | Drill-down list for Dark Mode, Tip/Tax preferences, Support, and Pro |

Tapping `+` opens a **Material 3 modal bottom sheet** (`AddReceiptSheet`) with three full-width rounded rows: **Scan with Camera**, **Import from Photos**, **Manual Entry**. (It replaced an earlier fixed-width "speech-bubble" speed dial that cramped/wrapped under large dynamic font scales — the sheet is full-width so rows just grow vertically.) The `+` overlay still rotates to `×` while open (behind the sheet's scrim); picking a row animates the sheet closed (`sheetState.hide()`) before firing the action. State is a single `addMenuExpanded` boolean. The first two set source = Scan and push the camera / import screen over the wizard graph (the screen scans the image and pre-fills items, tip, tax, and the receipt name); Manual goes straight into the wizard. The wizard then walks: **Items** (review/edit parsed line items — the landing screen) → **People** (searchable list with initials avatars + "Recent" grid) → **Payer** (who paid) → **Assign items to people** (avatar-based grid selection) → **Tax** (direct input) → **Tip** (direct input + link to Tip Calculator) → **Totals** (review + edit the receipt name). The wizard itself slides up modally over `MainScreen`; internal step transitions slide horizontally. The "How should tip/tax be split?" rule is a global Setting. Receipts are persisted to DataStore when "Finish & Save" is clicked on the Totals step.

## KMP Gotchas Worth Knowing

- **Swift sees `init*` Kotlin functions with a `do` prefix.** `fun initKoinIos()` is `InitKoinIosKt.doInitKoinIos()` in Swift — `init` collides with Swift initializers, so K/N renames it. Same applies to anything else named `initX`.
- **`composeApp` is what iOS links, not `shared`.** `composeApp/build.gradle.kts` declares `framework { export(project(":shared")) }` so Swift sees both modules' types through one framework. Don't add a `binaries.framework` block to `:shared` — that produces a second framework Cocoapods won't link.
- **No `composeResources` strings yet.** `CalculatorScreen` inlines "TIP" / "TOTAL" rather than using `Res.string.*`. If localization is added, switch to `compose.components.resources` properly (artifact is already in `commonMain.dependencies`).
- **`menuAnchor()` deprecation.** `ExposedDropdownMenuBox` in Material3 1.3+ deprecates the no-arg `menuAnchor()` in favor of `menuAnchor(MenuAnchorType.PrimaryNotEditable)`. Compiles with a warning; update if quietness matters.
- **DataStore + okio.** `createDataStore { producePath() }` takes a `String` path (resolved to `okio.Path` internally). Don't try to pass `java.io.File` — that's JVM-only.
- **16 KB page size (Android 15).** App is compiled with NDK r28 and CameraX 1.6.1 + DataStore 1.2.1 for ELF alignment compatibility. Don't add any native-code dependency without confirming it ships 16 KB-aligned `.so`s — Play will reject otherwise.
- **Edge-to-edge.** Root `Box` paints the background, system bar icon colors are driven from `MainActivity` via `WindowInsetsControllerCompat`. Screens that contain interactive elements at the top/bottom must apply `statusBarsPadding()` and/or `navigationBarsPadding()` themselves (`WizardScaffold` already does, `MainScreen` insets its tab content from the bottom nav + ad height).

## Building from Windows

The user's primary dev machine is Windows. Android builds run there. **iOS builds require macOS** (Kotlin/Native iOS targets only compile on macOS). For iOS:
- Use a Mac (or Codemagic / GitHub Actions macOS runner).
- The Kotlin/iOS code compiles fine when invoked from a macOS host — it's just the `linkRelease*Framework*Ios*` tasks that need macOS.
- Don't expect `./gradlew :composeApp:linkDebugFrameworkIosArm64` to work on Windows.

## Receipt scanning (Gemini cloud)

The wizard's Scan/Import paths capture or pick a JPEG (downscaled to ~1280px to cap tokens) and POST it to **Gemini 2.5 Flash** (`generateContent`) with a `response_schema` of `{items:[{description, price}], tip?, tax?, name?}` — `items` exclude subtotals/totals/payment/discount/vendor lines; `name` is the vendor or an item-based guess; `tip`/`tax` only when printed. Bound in `SharedModule` as `single<ReceiptScanner> { GeminiReceiptScanner(get(), get()) }`. ~1–2 s/scan, online.

### On-device scanning — tried, reverted, kept unbound

On-device (NobodyWho / llama.cpp, `shared/androidMain`) was wired up but reverted. It works, but the only NobodyWho-compatible model (**Gemma 3 4B**) is ~1–2 min/scan on the CPU-only Android `.so` — too slow to ship.

- **Template constraint (why no tiny VLM).** NobodyWho 1.1.0 injects images expecting llama.cpp's `<__media__>` marker and exposes no template override; SmolVLM's GGUF template emits `<image>` via a typed-content path NobodyWho never populates, so it throws `Media marker mismatch: found 0 media markers in template but received 1 media items` on every scan. Gemma 3 (`hf://NobodyWho/Google_Gemma3-4B-GGUF`) is llama.cpp's reference vision template and works — but is big/slow.
- **Reverting back on-device:** re-bind `single<ReceiptScanner> { NobodyWhoReceiptScanner(...) }` in `PlatformModule.android.kt`, restore the `OfflineModelSplash` gate in `BeansApp` (currently `BeansApp` boots straight into `BeansNav`), and point `ModelConfig` at a `<__media__>`-compatible model. The on-device classes (`NobodyWho*`, `OfflineModelManager`, `OfflineModelSplash`) all still compile; `NobodyWhoModelLoader` keeps a warm `Chat` (`contextSize = 2048`), and `NobodyWhoReceiptScanner` streams tokens with a heartbeat log (tag `ReceiptScanner`).
- iOS on-device was never wired (NobodyWho Kotlin is Android-only). With Gemini in commonMain, iOS scanning works through the cloud like Android.

### Gemini setup

1. Create a Gemini API key in [Google AI Studio](https://aistudio.google.com/app/apikey).
2. **Restrict it** in the GCP console:
   - Application restrictions → Android apps → add `com.moo.beans` + your signing-key SHA-1 fingerprint
   - Application restrictions → iOS apps → add bundle ID `com.moo.beans` (or whatever you ship)
   - API restrictions → restrict to Generative Language API
3. Set a daily quota cap and a billing alert.
4. Drop the key into:
   - **Android**: `local.properties` → `gemini.api.key=AIzaSy…` (gitignored; read by `androidApp/build.gradle.kts` into `BuildConfig.GEMINI_API_KEY`).
   - **iOS**: `iosApp/Configuration/Config.xcconfig` (gitignored) → `GEMINI_API_KEY = AIzaSy…`; reference it from `Info.plist` as `$(GEMINI_API_KEY)`; `iOSApp.swift` reads it via `Bundle.main.object(forInfoDictionaryKey: "GEMINI_API_KEY")` and passes it to `InitKoinIosKt.doInitKoinIos(geminiApiKey:)`.

### Why this key-shipping model is acceptable

The key ships inside the binary and can be extracted (`apktool`/`strings` on the APK, `class-dump` on the IPA — minutes of work). Mitigations:
- Per-platform app-identity restrictions enforced server-side by Google — a leaked key won't work outside a properly-signed copy of this app.
- Daily quota caps the blast radius if the key is abused.
- If usage outgrows that risk profile, move the call behind a Cloud Function and ship only an app-auth token.

### Cost

Gemini 2.5 Flash vision: a typical receipt photo is ~4–8 image tiles ≈ 1000–2000 input tokens at $0.30/M = **~$0.0005/receipt**. Output is ~100 tokens at $2.50/M = negligible.

## Monetization

### Ads (shipped — test IDs)
AdMob banner pinned above the bottom nav bar, persistent across Calculator/Splitter/Settings, hidden on the camera screen along with the nav bar. Implementation in `composeApp/.../ads/` via expect/actual: Google Mobile Ads SDK on Android, `Google-Mobile-Ads-SDK` Cocoapod on iOS.

**Currently using Google's TEST IDs** — they always serve test ads. Swap before release:
- Android app ID: `androidApp/src/main/AndroidManifest.xml` — `com.google.android.gms.ads.APPLICATION_ID` meta-data
- Android banner unit ID: `composeApp/.../ads/Ads.kt` — `AdUnits.ANDROID_BANNER_TEST`
- iOS app ID: `iosApp/iosApp/Info.plist` — `GADApplicationIdentifier`
- iOS banner unit ID: `composeApp/.../ads/Ads.kt` — `AdUnits.IOS_BANNER_TEST`

### Pre-release compliance work (not done yet)
- **UMP consent flow** — required for EEA/UK/CH users before serving personalized ads. Wire `UserMessagingPlatform` (Android) and `UMP` (iOS) before `startAds()`.
- **App Tracking Transparency** — iOS 14.5+ prompt via `ATTrackingManager` for personalized ads. Without it, iOS serves only non-personalized ads.
- **SKAdNetworkItems** — `Info.plist` has only Google's primary identifier; if AdMob mediation is enabled, paste the full ~75-entry list from [Google's docs](https://developers.google.com/admob/ios/quick-start#update_your_infoplist).
- **Play Data Safety form** + **Apple App Privacy Nutrition Label** — declare AdMob's data collection in both stores.
- **`app-ads.txt`** on the marketing domain.

### Pro IAP (not implemented)
One-time non-consumable purchase that gates the ad.
- Play Billing Library on Android, StoreKit 2 on iOS.
- Pricing: $1.99.
- `HAS_PRO` boolean key in DataStore caches entitlement. Verify against Play Billing / StoreKit on app start — don't trust the cached flag alone.
- When `HAS_PRO == true`, return early from `AdBanner` (or skip rendering it in `BeansApp`).
