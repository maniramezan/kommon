# kommon Agent Instructions

## Purpose

This repo owns a reusable, Hilt-free, Kotlin-first Android/JVM helper library extracted from
production apps (initially ExampleApp). Keep the library product-agnostic and reusable across
projects: generic contracts and algorithms live here; app-specific domain models, concrete DTOs,
Room entities/DAOs, and DI wiring stay in the consuming app.

`AGENTS.md` is the source of truth for agent guidance. Keep `CLAUDE.md` thin and point back to
this file.

## Required Skill Loading

Repo-local skills live in `skills/` for all agents and encode this repo's own workflows — load the
matching one first:

- `kommon-new-module` — adding a module (settings, Dokka list, README/AGENTS tables, fakes).
- `kommon-extract-component` — porting code out of a product app (ExampleApp) into `kommon`.
- `kommon-sync-engine` — any change to `:sync` (invariant checklist + test pattern).
- `kommon-verify` — how to verify a change, including when Google Maven is unreachable.
- `kommon-tracking` — consuming generic tracking scopes and Compose exposure.

Also load the best matching installed skill before non-trivial planning, implementation, or review
work:

- `android-gradle-logic` for Gradle convention plugins, version catalogs, and module wiring.
- `gradle-build-performance` for slow Gradle builds, CI time, or dependency graph cost.
- `kmp-library-conventions` (from the KMPComponents repo's `skills/`) for public API shape, ABI
  baselines, version-compatibility and target changes (notably `:design-system`), and release rules
  shared with KMPComponents and kmp-code-editor. This file keeps kommon's own values.

When adding or updating dependencies, check the latest stable version online first when network
access is available, then pin the verified version in `gradle/libs.versions.toml`.

## Repository Map

- `:foundation` — `BaseViewModel`, `LoadingState` (+ `map`, `loadingStateOf {}`), `LoadingError`
  (throwable → user-facing message classifier), the `KommonLogger` logging seam (+ `TimberLogger`
  bridge with an optional `ReleaseLogSink`), and a pure-Kotlin `isValidEmail()`. No other module
  dependencies.
- `:sync` — the generic delta-sync engine: `SyncEngine`, `SyncResourceAdapter`, `SyncableEntity`/
  `SyncState`, the `SyncRequest`/`SyncResponse` wire envelope, `SyncCursorStore`, `SyncTelemetrySink`,
  and `SyncStatusTracker` (a sink exposing per-resource `SyncResourceStatus` as a `StateFlow`).
  Depends on `:foundation` only. This is the highest-value, most-tested module — treat its
  invariants (ack guard, pending guard, tombstone reconciliation, pagination drain + non-advancing
  cursor guard, per-resource isolation, cancellation transparency) as load-bearing; see the KDoc on
  `SyncEngine` and `SyncEngineTest` before changing it. Load the `kommon-sync-engine` skill first.
- `:authsession` — `AuthRepository` (composing `AuthStateProvider`, `AnonymousAuth`,
  `EmailPasswordAuth`, `SocialAuth`), `AuthUser`, `AuthSessionStore`, `AuthSessionInitializer` (with
  an observable `AuthWarmUpState` and `awaitWarmUp()`),
  `authSignInErrorMessage()`. Depends on `:foundation` for the logging seam.
- `:analytics-core` — `AnalyticsClient` port, `AnalyticsEvent`, `NoOp`/`Logging`/
  `CompositeAnalyticsClient` (per-client failure isolation), `AnalyticsPayloadSanitizer` with a
  configurable `AnalyticsPayloadPolicy` (limits + key redaction), and the `SanitizingAnalyticsClient` decorator. Depends on
  `:foundation`.
- `:analytics-debug` — `AnalyticsDebugStore`, `AnalyticsCaptureClient` decorator. Depends on
  `:analytics-core`.
- `:tracking` — generic typed location snapshots, validated scope builders, tracking sink, exposure
  policy and thread-safe appearance ledger. Depends on `:foundation`.
- `:tracking-compose` — opt-in, non-rendering Compose scope, tap and lifecycle/visibility exposure
  bindings. Depends on `:tracking`; it does not render UI.
- `:crashreporting` — `CrashlyticsClient` port, `NoOpCrashlyticsClient`, `RecordingCrashlyticsClient`
  (a test double shipped in `main`, not `test`, so consumer apps can use it directly). No deps.
- `:telemetry` — `OpenTelemetryClient` port, `SpanKind`/`SpanStatus` constants, the `trace {}`
  timing helper, and the `AnalyticsOpenTelemetryClient` bridge. Depends on `:analytics-core`.
- `:remoteconfig` — `RemoteConfigClient` port, `ConfigKey` (validated; `ConfigKey.bool/string/int/
  double` factories), `ConfigValue`/`ConfigValueType`, `ResolvedConfigEntry`/`ValueSource`, and
  `ConfigResolver` + `ConfigOverrideSource` (the override → remote → default resolution every
  provider bridge should reuse). Deliberately carries **no** built-in key registry — apps own their
  own `object AppConfigKeys { val ALL_KEYS = ... }`.
- `:remoteconfig-debug` — `LocalOverrideStore` (SharedPreferences-backed debug override store; a
  `ConfigOverrideSource`). Depends on `:remoteconfig` and `:foundation`.
- `:parsing` — `LocalizedValueParser`, `JsonEncodedStringArrayParser`. No deps beyond
  kotlinx-serialization.
- `:speech` — `SpeechRecognizing` / `AndroidSpeechRecognitionSession` (cold `Flow` of
  `SpeechRecognitionEvent` over `android.speech.SpeechRecognizer`), `SpeechSynthesizing` /
  `AndroidSpeechSynthesisSession` (over `TextToSpeech`), `SpeechModelAssets` (on-device model
  status/download), `SpeechVoice` ranking, and the pure `TranscriptAlignment` (word-level edit
  distance, port of the Swift `SwiftCommonsSpeech` semantics). Android-framework calls sit behind
  thin internal backends (`RecognizerBackend`, `TtsBackend`, `ModelBackend`) so the run logic
  (`SpeechRecognitionRunner`, `SpeechSynthesisRunner`) and result mapping are plain JVM tests.
  Depends on `:foundation` only. **Local-only by default**: `SpeechRecognitionConfiguration.requiresOnDevice`
  (true) never creates the default `createSpeechRecognizer`, and `SpeechSynthesisRequest.allowsNetworkVoices`
  (false) filters network voices and disables network synthesis; `Ready(recognizer)` reports the
  `RecognizerKind` used and `isOnDeviceRecognitionAvailable(context)` lets apps check up front. Keep
  that default when changing the module.
- `:testing` — fakes for consumer unit tests (`FakeSyncCursorStore`, `RecordingAnalyticsClient`,
  `FakeRemoteConfigClient`, `RecordingLogger`, `FakeAuthRepository`, `FakeAuthTokenProvider`,
  `InMemoryAuthSessionStore`, `FakeSpeechRecognizer`, `FakeSpeechSynthesizer`, `RecordingTrackingSink`).
  Depends on `:foundation`, `:sync`, `:authsession`, `:analytics-core`, `:remoteconfig`, `:speech`
  and `:tracking` as `api` on the test classpath. When you add a port, add a matching fake here.
- `:design-system` — Kotlin Multiplatform (Android, JVM, iOS, Wasm) platform-neutral design tokens
  (`ColorToken`, spacing/shape/typography/motion tokens, `ThemeTokens`, `KommonDesignTokens`) and
  WCAG helpers (`relativeLuminance`, `contrastRatio`). `ColorSchemeTokens` has nine required roles
  plus optional ones (`null` = renderer derives it). No Compose types; renderers live in
  `KMPComponents`. Uses the KMP Android plugin directly rather than `kommon.android.library`, so it
  is not covered by the JaCoCo gate; its public API is guarded by `checkKotlinAbi` against
  `design-system/api/` (run `./gradlew :design-system:updateKotlinAbi` for intended changes).
- `:debug-ui` — Compose debug screens (`RemoteConfigDebugScreen`, `AnalyticsDebugScreen`) built with
  Compose Material 3. Depends on `:remoteconfig-debug` and `:analytics-debug`. The only module allowed
  to contain rendered UI; pure logic lives in `*Model.kt` files with plain JVM tests, composables
  are tested with Robolectric Compose tests and excluded from the JaCoCo ratio.
- `build-logic/` — Gradle convention plugin (`kommon.android.library`), JaCoCo gate, and the
  release-AAR API validation wiring (`ApiValidation.kt`, `ExtractApiClassesTask.kt`).
- `config/detekt/detekt.yml` — shared detekt overrides.

## Current Architecture Decisions

- **Extraction posture**: only genuinely generic, domain-agnostic code belongs here. When porting
  something new from a product app, split it the way `:sync`/`:remoteconfig` were split — generic
  contract/algorithm in `kommon`, concrete adapters/DTOs/entities/product fields stay in the app.
  See the extraction rationale recorded in the PR/commit history for `:sync`, `:remoteconfig`, and
  `:authsession` for worked examples of exactly where that line was drawn.
- **DI-agnostic by design**: no module depends on Hilt, Koin, or any other DI framework. Classes
  take plain constructor parameters; consumers wire them with whatever DI they use. Do not add
  `@Inject`/`@Singleton` annotations to library classes.
- **Logging seam, not a concrete logger**: library classes that need to log take a `KommonLogger`
  (default `NoOpLogger`) from `:foundation` rather than importing Timber/android.util.Log directly.
  `TimberLogger` is the one concrete bridge implementation, and it lives in `:foundation` precisely
  so consumers can opt in without forcing Timber on everyone else.
- **No networking; rendered UI is opt-in**: HTTP transport belongs in `kenwork`.
  Platform-neutral design tokens stay in `:design-system`; general-purpose rendered components
  live in `KMPComponents`. Compose is restricted to `:debug-ui` for rendered debug stores and
  `:tracking-compose` for non-rendering scope and visibility bindings. Both are opt-in and use
  published Compose artifacts; neither depends on KMPComponents.
- The library is pre-1.0 (see the latest GitHub Release for the current version); breaking API
  changes are still acceptable but must be called out explicitly with a `!` commit type or a
  `BREAKING CHANGE:` footer (the release workflow bumps minor for either while pre-1.0), since
  ExampleApp is the intended first consumer and every merge to
  `main` publishes a release.

## Build Logic And Dependency Shape

- Shared Gradle behavior lives in `build-logic/convention` (`AndroidLibraryConventionPlugin`,
  `Jacoco.kt`). Reuse those conventions instead of duplicating
  Android/Kotlin setup in module build files.
- Module inclusion lives in `settings.gradle.kts`; update it when module topology changes.
- Version pins live in `gradle/libs.versions.toml`; update the catalog instead of hardcoding
  versions in build scripts.
- Every module except `:design-system` (Kotlin Multiplatform) applies `kommon.android.library` even
  where the code is pure Kotlin (matches the
  sibling `kenwork`/`ComposeUIComponents` convention of publishing everything as an Android library
  artifact with Robolectric available for tests that need it).
- `explicit-api = strict` is enabled for all non-test compilations — every public declaration needs
  an explicit visibility modifier and return type.
- Every `kommon.android.library` module has an `api/<module>.api` JVM signature baseline.
  The convention wires BCV's task types directly to the release AAR's `classes.jar`, bypassing
  AGP 9 built-in Kotlin detection. `check` runs `apiCheck`; empty dumps fail. For intentional
  API changes, run `:<module>:apiDump`, review the baseline diff, and commit it with the code.
  This does not validate Android resources, manifests, or dependency exposure. `:design-system`
  retains its separate multiplatform `checkKotlinAbi`/`updateKotlinAbi` workflow.

## Coverage And Testing Conventions

- `check` runs ktlint, detekt, Android lint, unit tests, and a JaCoCo line-coverage gate
  (minimum 70%) per module. Run `./gradlew check` (or a scoped `:module:check`) before considering
  a change done.
- Test stack matches ExampleApp's own conventions: JUnit4 + MockK (prefer `mockk(relaxed = true)`
  plus `coEvery`/`coVerify`/`slot()`/`capture()` over hand-rolled fakes for interaction tests),
  Turbine for Flow assertions, `kotlinx-coroutines-test` (`runTest`, `backgroundScope`,
  `testScheduler.runCurrent()`/`advanceUntilIdle()` for scope-launched coroutines under test).
- Robolectric is available (`org.robolectric:robolectric`, `androidx.test.ext:junit`) for classes
  that touch `android.*` APIs (e.g. `SharedPreferences`, `Patterns`). **Known limitation**: in this
  AGP9/Kotlin toolchain combination, JaCoco does not measure line coverage for classes only
  exercised via `RobolectricTestRunner` — they read as 0% covered even when their tests pass. The
  known-affected classes (`TimberLogger`, `LocalOverrideStore`, `:debug-ui` composables) are excluded
  from the coverage ratio in `build-logic/convention/.../Jacoco.kt`'s `COVERAGE_EXCLUSIONS`. Keep
  writing real Robolectric tests for these classes regardless — the exclusion is about the metric,
  not about skipping verification. If you add a new Android-framework-dependent class, write its
  test the same way and add it to that exclusion list rather than lowering the module's coverage
  threshold.
- Prefer pure-Kotlin implementations over `android.*` APIs when behavior allows it (e.g.
  `isValidEmail()` reimplements `Patterns.EMAIL_ADDRESS`): consumers' plain JVM unit tests run with
  `isReturnDefaultValues = true`, where Android stubs silently return `null`/`0`.
- `SyncEngineTest` is the reference example for testing a generic contract: it defines its own
  `TestEntity`/`TestResourceAdapter`/`TestApi` fixtures rather than reusing app-specific types, and
  every test name documents the invariant it's protecting (ack guard, tombstone guard, pagination
  drain, etc.) — follow that pattern for new generic-engine tests.

## Publishing

- Version is sourced from the release workflow's computed bare SemVer tag. Release automation
  injects `VERSION_NAME` during publish; do not hardcode or hand-edit a release version elsewhere.
- `GROUP=io.github.maniramezan.kommon` and POM metadata live in `gradle.properties`.
- `com.vanniktech.maven-publish` + Dokka are applied automatically to every `com.android.library`
  module via the root `build.gradle.kts` `subprojects` block — new modules don't need to opt in
  manually, just add them to the `dokka(project(":..."))` list in the root `build.gradle.kts` so
  their KDoc is included in the aggregated site.
- CI/release workflow (`.github/workflows/ci.yml`, `release.yml`, `docs.yml`) mirrors the direct
  post-CI auto-release setup used in sibling repos. `release.yml` requires four repo secrets to
  actually publish to Maven Central: `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`,
  `SIGNING_IN_MEMORY_KEY`, `SIGNING_IN_MEMORY_KEY_PASSWORD`.
  Release tagging uses `RELEASE_PLEASE_APP_ID` and `RELEASE_PLEASE_APP_PRIVATE_KEY`; that GitHub
  App installation must allow Contents write and Workflows write. Token creation checks those
  permissions before publishing, so a missing workflow permission cannot strand a Maven release.
- Remote: `https://github.com/maniramezan/kommon`.

## Library Code Conventions

- **Coroutine cancellation is never swallowed.** Anything that catches `Throwable` or uses
  `runCatching` around suspending work must rethrow `CancellationException` first (see
  `SyncEngine.runCatchingNonCancellation`, `AuthSessionInitializer.runContained`,
  `loadingStateOf`).
- **Background work must not crash the host.** Long-lived coroutines launched into a
  library-owned or caller-provided scope contain and log failures via `KommonLogger`.
- **Observational side channels are isolated.** Telemetry, analytics fan-out, and logging must
  never change the outcome of the primary operation (`SyncEngine.reportTelemetry`,
  `CompositeAnalyticsClient`).
- **Inject time.** Take a `clockMs: () -> Long = System::currentTimeMillis` parameter instead of
  calling the clock directly, so tests are deterministic.
- **Validate at construction.** Value types that can be mis-declared (`ConfigKey`,
  `ColorToken`) `require(...)` their invariants in `init`, so misconfiguration fails at startup.
- One public type per file, named after the file, unless the types are a tiny sealed family.

## Build And Verification

```bash
./gradlew check                 # full check: tests, ktlint, detekt, lint, jacoco gate — all modules
./gradlew :sync:check           # scoped check for a single module
./gradlew ktlintFormat          # auto-fix formatting before committing
./gradlew dokkaGenerate         # aggregated KDoc site (build/dokka/html) — CI runs this too
./gradlew clean check           # verify from a clean state before a release
```

For dependency/build-logic changes, also run the affected module's `assemble`/`test` tasks and
inspect generated dependency or build failures before broadening scope.

If `./gradlew` cannot resolve AGP (sandboxed agents without access to `dl.google.com`), follow the
`kommon-verify` skill's JVM-only fallback and state in the PR which checks could not run locally.
