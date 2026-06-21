# `:backend-app`

The Android application that owns the article dataset and serves it to
other apps over a typed AIDL surface.

## Public IPC contract

All wire types live in [`:ipc-contract`](../ipc-contract); this module
implements them.

| Constant (`IpcConstants`)        | Value                                                          |
| -------------------------------- | -------------------------------------------------------------- |
| `BACKEND_PACKAGE`                | `com.example.news.backend`                                     |
| `SERVICE_CLASS_NAME`             | `com.example.news.backend.ipc.ArticleService`                  |
| `BIND_ARTICLE_SERVICE_ACTION`    | `com.example.news.ipc.action.BIND_ARTICLE_SERVICE`             |
| `PERMISSION_READ_ARTICLES`       | `com.example.news.permission.READ_ARTICLES` (signature-level)  |
| `API_VERSION`                    | `1`                                                            |

The service exposes:

```aidl
interface IArticleService {
    int getApiVersion();
    void getArticles(in FilterCriteria criteria, in IArticlesCallback callback);
}
```

`getArticles` is asynchronous: the backend replies via the `oneway`
`IArticlesCallback` so neither side ever blocks on the other's main
thread.

## Architecture

```
+---------------------------+
|    AndroidManifest        |   exported, signature-permission gated
|    <service ArticleService>|
+-------------+-------------+
              |
              v
+---------------------------+   one binder thread per call
|   ArticleService          |   - Binder.getCallingUid() snapshot
|   (IArticleService.Stub)  |   - dispatches to Default coroutine
+-------------+-------------+
              |
              v
+---------------------------+
|   ArticleRepository       |   - lazy load articles.json once
|   (data layer, cached)    |   - thread-safe DCL
+-------------+-------------+
              |
              v
+---------------------------+
|   FilterEngine            |   - one predicate per criterion
|   (pure Kotlin, testable) |   - AND-folded
+---------------------------+
```

| Layer    | Package                                  | Notes                                                                                    |
| -------- | ---------------------------------------- | ---------------------------------------------------------------------------------------- |
| `data`   | `com.example.news.backend.data`          | `ArticleJsonParser`, `ArticleRepository`, `ArticleJsonSource` (testable seam).            |
| `domain` | `com.example.news.backend.domain`        | `FilterEngine` + `ArticleFilter` predicates. Pure Kotlin, no Android types.               |
| `ipc`    | `com.example.news.backend.ipc`           | `ArticleService` (the bound `Service`), `CallerVerifier` for caller identity logging.     |
| `ui`     | `com.example.news.backend.ui`            | A minimal launcher activity so the APK is independently launchable per the brief.        |

## Launcher UI (XML)

The status screen uses XML + AppCompat (`activity_main.xml`), not Compose.
`:ui-app` owns the product UI; here we only need a launchable smoke test.
That keeps this module free of the Compose toolchain and shows we can work
with classic View layouts when they are enough.

## Security model

1. **Signature-level permission.** The backend declares
   `com.example.news.permission.READ_ARTICLES` with
   `protectionLevel="signature"`. Only apps signed with the same
   certificate as the backend APK can hold it - the user can't grant it,
   no malicious app can request it.
2. **Manifest permission on the service.** `<service android:permission=...>`
   makes the platform reject `bindService` calls that don't hold the
   permission, before our code runs.
3. **Explicit intents only.** Callers must supply the explicit
   `ComponentName`; the service is also not discoverable by category, so
   intent-resolver tricks won't redirect to a different service.
4. **Defense-in-depth in `ArticleService`.** Every call captures the
   caller UID on the binder thread and resolves it to package names for
   audit logs. An optional package allowlist is wired through
   `CallerVerifier` (off by default; the signature gate is sufficient for
   the trust model).
5. **No write surface.** The AIDL has no setters, no URIs are exposed, no
   file descriptors leave the process. Only filtered `Article` Parcelables
   cross the binder.
6. **Untrusted input.** All caller-supplied strings (e.g. `titleQuery`)
   are treated as opaque bytes and fed only to a case-insensitive
   `String.contains` - no SQL, no reflection, no regex compilation, no
   filesystem path construction. Out-of-range RGB channels coming back
   from a malformed JSON are caught at parse time, not at IPC time.

## Threading contract

* `IArticleService.Stub` callbacks arrive on a Binder thread (the platform
  manages a small pool inside this process).
* The stub captures all binder-identity-dependent inputs synchronously,
  then dispatches the actual JSON parse + filter to a `Dispatchers.Default`
  coroutine in a `SupervisorJob`-rooted scope, so a slow caller cannot
  starve other binder threads.
* Replies go back through the caller-supplied callback. `RemoteException`
  (caller process died mid-flight) is logged and swallowed - a
  misbehaving caller cannot crash the backend.
* The repository's load-once cache uses double-checked locking over a
  `@Volatile` field; concurrent first-time callers serialize through one
  lock and then read lock-free.

## Wire format versioning

Every Parcelable in `:ipc-contract` writes a `WIRE_VERSION` int as its
first field; readers reject unknown versions with a meaningful error
message. `IArticleService.getApiVersion()` provides a coarser handshake
so a UI built against contract `N+1` can downgrade gracefully against a
backend on contract `N`.

## Adding a new filter type

1. Add a field to `FilterCriteria` in `:ipc-contract` (and bump
   `WIRE_VERSION` and `IpcConstants.API_VERSION` if the change is not
   binary-compatible).
2. Add a new `ArticleFilter` and append it to `FilterEngine.filtersFor`.
3. The UI app picks up the new field through `:ipc-contract` - **no other
   call site changes**.

## Tests

* **Unit (JVM, JUnit 4):** `FilterEngineTest`, `ArticleJsonParserTest`
  (Robolectric for `org.json`), `ArticleRepositoryTest`,
  `CallerVerifierTest`.
* **Unit (`:ipc-contract`, Robolectric):** `RgbColorTest`,
  `ArticleParcelTest`, `FilterCriteriaParcelTest`,
  `ArticlesResponseParcelTest` - exercise every Parcelable wire format
  through a real `Parcel`.
* **Instrumented:** `ArticleServiceBindTest` binds to the real service
  inside the test APK and exercises every filter shape over the live
  binder.
