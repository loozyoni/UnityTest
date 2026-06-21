# UnityNews - Two-App Exercise

This repo holds **both halves** of the two-app exercise: a backend
Android app that owns the article dataset and exposes a typed AIDL
bound service, and a UI Android app that binds to it and renders the
filtered list with Compose.

## Module layout

| Module           | Type                | What lives there                                                                                  |
| ---------------- | ------------------- | -------------------------------------------------------------------------------------------------- |
| `:ipc-contract`  | Android library     | The wire surface: AIDL files + Parcelables + constants. Both apps depend on it.                   |
| `:backend-app`   | Android application | Bundles `articles.json`, parses + filters, and implements the AIDL service.                       |
| `:ui-app`        | Android application | Compose UI (data/domain/presentation), Hilt, AIDL client via `ArticleClientRepository`. |

`:ui-app` depends on `:ipc-contract` **only** - never on
`:backend-app`. The two APKs talk exclusively over the binder surface
declared in `:ipc-contract`.

## How the apps talk

```
+-------------+      bindService, signature-permission       +-----------------+
|   UI App    |  --------------------------------------->    |  Backend App    |
| com.example |  <---------------------------------------    |  com.example    |
|  .news.ui   |       AIDL: getArticles(criteria, cb)        |  .news.backend  |
|             |       AIDL: cb.onResult(ArticlesResponse)    |  ArticleService |
+-------------+                                              +-----------------+
```

The UI app builds an explicit `Intent` to the backend's `ArticleService`
(via the constants in `IpcConstants`), binds with the `READ_ARTICLES`
signature-level permission, and invokes `getArticles(criteria, callback)`.
The backend parses the bundled JSON once, applies the filter predicates
on a background dispatcher, and replies asynchronously.

## Architecture decisions

Why AIDL instead of ContentProvider, why Coil, why two APKs, and other
tradeoffs are documented in [`ARCHITECTURE.md`](ARCHITECTURE.md).

## Building

```bash
./gradlew :backend-app:assembleDebug
./gradlew :ui-app:assembleDebug
./gradlew :ipc-contract:assemble
```

This is a stock Android Studio / AGP project; no extra setup required.

## Installing both APKs

The two APKs **must be signed with the same certificate** so the UI
app's runtime grant of the `signature`-level `READ_ARTICLES` permission
succeeds. Because both modules live in this repo, they share the
default debug keystore automatically.

Install order does not matter, but installing the backend first means
the UI's first bind attempt will succeed without a retry.

```bash
adb install backend-app/build/outputs/apk/debug/backend-app-debug.apk
adb install ui-app/build/outputs/apk/debug/ui-app-debug.apk

# or, in one shot:
./gradlew :backend-app:installDebug :ui-app:installDebug
```

Open the backend app once after install: it shows
`Backend running. <N> articles loaded.` confirming the data layer is
healthy. Then open the UI app from the launcher; it binds to the
backend on first use, fetches the unfiltered list, and renders it.

## Verifying the wiring (without the UI app)

You can prove the binder surface works in two ways:

1. Run the instrumentation test:
   ```bash
   ./gradlew :backend-app:connectedDebugAndroidTest
   ```
   `ArticleServiceBindTest` binds to the real service and exercises every
   filter shape over AIDL.

2. From a UI prototype, use the constants in `IpcConstants`:
   ```kotlin
   val intent = Intent(IpcConstants.BIND_ARTICLE_SERVICE_ACTION).apply {
       component = ComponentName(
           IpcConstants.BACKEND_PACKAGE,
           IpcConstants.SERVICE_CLASS_NAME,
       )
   }
   bindService(intent, connection, Context.BIND_AUTO_CREATE)
   ```

## Tests

```bash
./gradlew test                     # unit tests, both modules
./gradlew connectedDebugAndroidTest # instrumentation test on a device/emulator
```

## See also

* [`ARCHITECTURE.md`](ARCHITECTURE.md) - design decisions and tradeoffs
  (IPC vs ContentProvider, Coil, Compose, Hilt, etc.).
* [`backend-app/README.md`](backend-app/README.md) - service contract,
  threading model, security boundary in detail.
* [`ui-app/README.md`](ui-app/README.md) - signature permission, the
  `FilterControl` extension point, and threading on the client side.
* [`AI_TOOLING.md`](AI_TOOLING.md) - how AI tooling was used on this
  project (required write-up).
