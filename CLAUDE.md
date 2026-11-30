# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

RSS Cat Hub (`com.mckimquyen.reader`) is a single-module Android RSS reader forked from Read You. Jetpack Compose + Material You UI, Hilt, Room, WorkManager. Gradle root project is `RSS_Cat_Hub`, the only module is `:app`. Toolchain (see `build.gradle`, `app/build.gradle`): AGP 8.6.1, Kotlin 2.1.0, Java 17, compile/target SDK 37, min SDK 26.

## Build and test

Variants are `dev`/`prod` flavors (dimension `channel`) x `debug`/`release`.

```bash
./gradlew assembleProdDebug                 # what is installed on a phone for manual checks
./gradlew lintDevDebug
./gradlew testDevDebugUnitTest              # full JVM suite (~4,400 tests, ~10 min with --rerun-tasks)
./gradlew testDevDebugUnitTest --tests "com.mckimquyen.reader.domain.filter.SmartFilterEngineTest"
./gradlew connectedDevDebugAndroidTest      # needs a device
./gradlew bundleProdRelease                 # store AAB; see "Secrets" first
```

- Room and Hilt use **KAPT, not KSP**. Keep the `--add-exports` flags in `gradle.properties` (`org.gradle.jvmargs`, `kotlin.daemon.jvmargs`) or annotation processing fails on JDK 17. `org.gradle.java.home` there is a machine path.
- `-q` plus a `grep -v warning` filter can swallow the real failure reason; when a Gradle run fails with no message, rerun without `-q` and read the "What went wrong" block.
- JVM tests under `app/src/test` use JUnit4, MockK, Robolectric (`@Config(sdk = [34])`). Compose tests that must lay out text use `GraphicsMode.NATIVE`. Test results are `app/build/test-results/testDevDebugUnitTest/*.xml`.
- A source-level test (reads `src/main/...` with `File("src/main/java")` or `File("app/src/main/java")`) is the house pattern for guarding a rule that no behavior test can reach (back handling, ad placement, resource completeness). Check a new one by mutating the source and seeing it go red; `tools/jvm_mutate.sh` does that and always restores the file.

## Secrets and release builds

Nothing sensitive is committed. `app/build.gradle` reads ONE private file, `myKeyStore/com.mckimquyen.reader/app.properties` (plus the keystore next to it), from `READER_PRIVATE_CONFIG_DIR` or two hard-coded machine paths (an explicit env var wins and never falls back). `myKeyStore` is a separate private repo, not part of this one.

- Debug/test/lint work without it (ad ids fall back to Google sample ids).
- A task whose name contains `release` or `bundle` fails fast if a key is missing or an ad id is Google's sample id. `-PallowTestAdIds=true` is only for a device test of a release build that will never ship.
- `keystore.properties` in the repo root is a stale leftover, gitignored; signing no longer reads it.
- Bump `versionCode`/`versionName` in `app/build.gradle` for every build that reaches a store.

## Architecture

Source root `app/src/main/java/com/mckimquyen/reader/`.

- `domain/` holds persisted models, Room DAOs and use-case services (`domain/sv/`); feature logic such as `zen/`, `watchdog/`, `oracle/` sits beside them. `infrastructure/` implements platform and data integrations (DI, DB, DataStore prefs, network and RSS parsing, audio, services, on-device AI). `ui/` is a single-activity Compose app.
- `RssSv.get(accountTypeId)` selects an `AbstractRssRepository` implementation. Backend changes belong behind that contract; UI must not call providers directly. `SyncWorker` does scheduled sync through WorkManager; `RApp` disables the default WorkManager initializer and supplies the Hilt worker factory.
- Navigation: one `NavHost` in `ui/page/common/HomeEntry.kt`, routes in `RouteName`, shared `animatedComposable` in `ui/ext/ExtNavGraphBuilder.kt`. A page that stays composed under the screens opened from it (Feeds) must only enable a `BackHandler` while it is the current route, otherwise its handler wins over `NavHost` and swipe-back on a child screen leaves the app. Do not add `BackHandler { navController.popBackStack() }`; `NavHost` already pops.
- Preferences are one `*Pref` per DataStore key, aggregated in `infrastructure/pref/Settings.kt` and exposed through `SettingsProvider` / `LocalSettings`. `AccountSettingsProvider` does the same per account. Never create a Room `Flow` in a composable body (`remember(key) { dao.query() }` instead): it restarts on every recomposition and loops.
- Locale is a startup constraint. `RApp` and `MainActivity` apply it in `attachBaseContext()` from `SharedPreferences("locale_prefs")`, key `"languages"`; `LanguagesPref.put()` mirrors DataStore into it because DataStore is not available that early. Keep the mirror. `resourceConfigurations` in `app/build.gradle` must match the maintained `values-*` folders (38 `strings.xml` including `values`), or translations are stripped; `translate_strings.py` helps.
- Compose `Dialog`/sheet windows get their own insets: call `DialogEdgeToEdge()` and add safe-drawing padding inside each (`EdgeToEdgeDialogsInsetSourceTest` enforces it). Use `FlowRow` (not `Row` with `weight`) where a translated label or a 1.3x font can squeeze neighbors; use `fillMaxRowHeight()` when two buttons share a line.
- Ads, consent and VIP come from the `AdmobApplovinWrapper` SDK (`com.roy.sdkadbmob.AdManager`), configured in `RApp.setupAdmob()`; `ui/.../ComposeBannerAd` wraps the banner. App Open shows on return from background, banners only on the reading screen, an interstitial at most every third "next article" (`InterstitialPacer`), rewarded ads grant VIP days. The app never shows an interstitial on Back or when leaving a screen (`AdPolicySourceTest`). See `doc/AD.MD` for the integration rules.

## Debugging on a phone

- `adb logcat -s roy93~Flow:D` shows `AppLog` trace lines (`nav`, `back`, `ad`...). `BackTrace` (back key, tap, nav stack, lifecycle) is trace only. `roy93~Ad*` is the SDK's own tag. Only log screen names, ids and counts, never user text or keys.
- Never wipe app data to force a state (consent, DataStore). Back it up byte-exact first: `python3 tools/device/device_backup.py backup|restore <serial> <dir>` (needs a debuggable build because it uses `run-as`, so a release-signed install cannot be backed up). `tools/device/pixel_gate.py <serial> <launcher-package>` checks a phone is idle before a launch.
- The test phone shows a Google test ad on every return from background; close it before judging any Back test. Check `topResumedActivity` before an `adb input tap`, and never use `am start` to resume (it stacks extra `MainActivity` instances).

## Docs

`doc/task/` holds task and audit notes (`bug-audit-*`, `REL-0x` release checklists, `i18n-machine-translation-doubts.md` which must list every AI-translated string batch). `README.md` describes the upstream fork and user-facing features.
