# BetterDSGet · Android

Native Synology Download Station client, offline-capable. Kotlin + Jetpack
Compose (Material 3), two modules: `:app` (UI, navigation, widgets, WorkManager)
and `:dsm` (DSM Web API client, no Android UI). Manual DI through
`AppContainer`. No new dependencies unless explicitly requested.

## Language
- Default to English for everything.
- Write code, identifiers, comments, doc comments, test names, README, agent
  docs and commit messages in English.
- UI strings live in `res/values/strings.xml` and are English too; never
  hardcode user-visible text outside the resources. Only add translations when
  asked (there are none yet, so keep `values/` the single source).

## Writing code
- When entering unfamiliar ground (new AndroidX/Compose/Navigation 3/Glance
  API), look up current docs with the Context7 MCP first (`resolve-library-id` →
  `query-docs`); fall back to a web search when it is unavailable or has no
  match. Otherwise follow the style of the surrounding code.
- Make the smallest change that fully works, including callers, tests and
  fixtures it breaks.
- Keep the dependency direction: `:app` depends on `:dsm`, never the reverse.
  Network, parsing, serialization and DSM quirks belong in `:dsm`; anything
  touching `Context`, Compose or `WorkManager` belongs in `:app`.
- Every new non-trivial flow (branch, loop, parser, size/speed formatting,
  sorting, URL or credential handling) ships with a JVM test. `:app` tests are
  plain JUnit over pure state logic; `:dsm` tests run against the in-process
  `com.sun.net.httpserver.HttpServer` stub in `DsmClientTest`.
- The DSM session is the source of truth for tasks, RSS and settings. The UI
  observes `Flow`/`StateFlow` and never blocks a frame on the network; polling
  is a preference (`PollInterval`).
- Persisted shapes must keep decoding what earlier builds wrote. Keep the
  legacy branch when you change a pinned DataStore key (`ProfileCodec`,
  `TitleTagCodec`, `RecentDownloadsStore`) and cover it with a test; a store
  that silently drops old data is a data-loss bug.
- A feature is done only when `./gradlew testDebugUnitTest` is green,
  `./gradlew lintDebug` is clean and `./gradlew :app:assembleDebug` builds.

## Checking the UI
- There is no Compose UI acceptance test harness and no Robolectric/MockWebServer
  dependency; do not add one implicitly. Verify UI and state via JVM tests on
  the ViewModel/logic you changed, then build and smoke check on an Android 36
  emulator against the mock DSM server (`query.cgi`, `auth.cgi`, tasks, RSS, BT
  search, Core.File and settings) — this works without a NAS.
- Debug builds ship helpers for those smoke checks: `DebugNsdActivity` (fake
  NAS over Bonjour), `DebugWatchActivity` and `DebugWatchReceiver`
  (`adb shell am broadcast -a dev.betterdsget.DEBUG_WATCH`), and
  `DebugWidgetActivity` (pin the widget).
- Prefer `@Preview` composables under `ui/previews` for layout-only verification
  instead of screenshot loops.
- If a UI change genuinely needs assertion coverage, say so and ask before
  adding test dependencies.
- A release build is `./gradlew :app:assembleRelease`; release is minified and
  resource-shrunk, so run it when you touch ProGuard-sensitive code (reflection,
  `@Serializable` models, Glance receivers).

## File size
- 150–300 lines: ideal for screens, components, ViewModels, scoped services
  or utilities. Do not split further if the code loses cohesion.
- 300–500 lines: the usual sweet spot, a module with one clear responsibility.
- 500–1000: acceptable only if it holds a single cohesive responsibility;
  look for natural split points (state, UI, data access, utilities).
- Over 1000: split it by responsibility unless it is generated code, fixtures or
  a lockfile. `TasksScreen.kt` (1.6k) and `TaskDetailScreen.kt` (1.2k) already
  overrun this; do not grow them, and split when you next touch them.
- Prioritise large files with high churn, not every long file.
- Test: if you cannot describe what the file does in one sentence without
  joining unrelated tasks with "and", split it.

## Commits
- Atomic commits: one logical change per commit, describable in one sentence
  without "and".
- Only commit a working state: tests pass, lint is clean and the app builds.
- Messages in English, short and imperative (`Add title tags with badges`,
  `Fix Download Station task creation on DSM 7`).
- BEFORE any commit/reset/rebase: run `git status` and `git log` — multiple
  agent sessions work on this repo in parallel. Never reset a HEAD you did
  not create, and stage only your own hunks.

## Finishing a task
- When a completed task changed project code: commit it.
- Cutting a release: bump `versionCode` and `versionName` in
  `app/build.gradle.kts`, commit it as `Bump version to vX.Y.Z (versionCode N)`,
  then run `./gradlew :app:assembleRelease`. Report the new version in your
  final message. Pushing a `v*` tag triggers the release CI job in
  `.github/workflows/ci.yml`; do not push tags or create GitHub releases unless
  asked.
- `local.properties` and any signing material stay out of git.
- Documentation and text-only changes (e.g. `.md` files) are committed but do
  not need a release build.
