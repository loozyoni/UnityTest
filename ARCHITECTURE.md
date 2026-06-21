# Architecture & Design Decisions

This document explains **why** the project is shaped the way it is:
what we chose, what we rejected, and the tradeoffs involved. For
module-specific wiring (manifest entries, class layout, test fakes),
see [`backend-app/README.md`](backend-app/README.md) and
[`ui-app/README.md`](ui-app/README.md).

---

## 1. Two separate APKs (not one app with two modules)

**Context.** The brief requires a backend app that owns the data and a
UI app that consumes it. They must be installable and runnable as
separate applications.

**Decision.** Two application modules (`:backend-app`, `:ui-app`) in
one Gradle repo, sharing only `:ipc-contract`.

**Alternatives considered.**

| Alternative | Why not here |
|---|---|
| Single APK, two feature modules | Violates the "two apps" requirement. |
| Two repos | Harder to keep the contract in sync during development. |
| UI depends on `:backend-app` | Breaks the boundary; the UI would compile against backend internals. |

**Tradeoffs.**

- **Pro:** Enforces a real IPC boundary; mirrors production multi-app setups.
- **Pro:** Both APKs share the debug keystore in one repo, so signature permission "just works" in dev.
- **Con:** Must install both APKs; the UI shows an error if the backend is missing.
- **Con:** Contract changes require coordinating two apps + the shared library.

**When you'd choose differently.** If the products ship on different
release trains or are owned by different teams, split into two repos
and publish `:ipc-contract` as a versioned artifact.

---

## 2. AIDL bound Service (not ContentProvider)

**Context.** The UI needs *filtered* articles from the backend. The
backend owns the JSON file, parsing, and filter logic. The wire shape
is rich (nested `placeholderColor`, list of articles, total count).

**Decision.** An exported `ArticleService` implementing
`IArticleService` over Binder, with callback-based
`getArticles(criteria, callback)`.

**Alternatives considered.**

| Alternative | Fit for this brief |
|---|---|
| **ContentProvider** | Good for tabular CRUD and `ContentResolver` queries. Here it forces `selection`/`projection` strings or opaque `Bundle` args to express filter criteria — essentially re-implementing RPC on top of a cursor API. Nested types like `RgbColor` become flattened columns or JSON blobs in a single column. |
| **Broadcast / Intent extras** | Fire-and-forget; no typed request/response, no back-pressure, awkward for "give me a list". |
| **FileProvider + shared storage** | Backend would write filtered JSON to disk; UI reads it. Race conditions, no live permission model, extra I/O. |
| **Socket / HTTP localhost** | Works but heavy for same-device, same-user, trusted pair; needs port management and a server in the backend. |
| **Messenger** | Lighter than full AIDL but still manual message protocol design; AIDL generates the stubs we need. |

**Tradeoffs.**

- **Pro:** Typed interface — `FilterCriteria`, `Article`, `ArticlesResponse` are compile-time checked on both sides via `:ipc-contract`.
- **Pro:** Filter logic stays in the backend; the wire never exposes SQL or raw JSON paths.
- **Pro:** Async callback maps cleanly to Kotlin coroutines on the UI side (`suspend fun getArticles`).
- **Pro:** Signature permission gates who can bind; no accidental exposure to arbitrary apps.
- **Con:** More boilerplate than ContentProvider (AIDL files, Parcelables, service lifecycle).
- **Con:** Binder disconnects when the backend process dies; the client must rebind (`ArticleServiceConnection`).
- **Con:** AIDL contract changes are breaking unless versioned carefully (`getApiVersion()`).

**When you'd choose ContentProvider.** Multiple untrusted consumers need
read-only access to a stable tabular schema (contacts, media). Or the
platform / another app expects a `content://` URI (e.g. document
pickers). For "call a function with criteria, get a typed result,"
AIDL is the better fit.

---

## 3. Shared `:ipc-contract` library

**Context.** Both APKs must agree on types, constants, and AIDL
signatures without the UI compiling against backend code.

**Decision.** A small Android library module containing AIDL interfaces,
Parcelables, and `IpcConstants`.

**Tradeoffs.**

- **Pro:** Single source of truth for the wire format.
- **Pro:** `:ui-app` has zero dependency on `:backend-app`.
- **Con:** Any incompatible Parcelable or AIDL change requires bumping `API_VERSION` and handling old clients.
- **Con:** Slightly more Gradle ceremony than inlining types in one app.

---

## 4. Signature-level permission

**Context.** Only the trusted UI app should bind to `ArticleService`.
The backend must not serve arbitrary installed apps.

**Decision.** Backend declares
`com.example.news.permission.READ_ARTICLES` with
`protectionLevel="signature"`. UI declares `<uses-permission>`; the
platform grants it at install time when certificates match.

**Alternatives considered.**

| Alternative | Why not |
|---|---|
| `normal` permission | Any app could declare it and bind. |
| `dangerous` + runtime prompt | User could grant a malicious app access. |
| No permission, check package name in service | Spoofable; doesn't scale to multiple trusted callers. |
| Not exported + explicit intent only | Still need a permission or UID check; signature permission is the standard pattern for same-developer app pairs. |

**Tradeoffs.**

- **Pro:** Strong, automatic pairing for same-signing-key builds.
- **Pro:** No runtime permission dialog for the user.
- **Con:** UI and backend **must** share a signing key (debug keystore in dev, same release key in prod).
- **Con:** Cannot distribute the UI to users who don't also have *your* signed backend.

---

## 5. Callback-based AIDL + coroutines (not blocking Binder calls)

**Context.** Parsing and filtering can take non-trivial time. Blocking
the Binder thread would risk ANRs and thread starvation.

**Decision.** `getArticles` returns immediately; the backend replies on
a background dispatcher via `IArticlesCallback`. The UI wraps this in
`suspendCancellableCoroutine` inside `BinderArticleClient`.

**Tradeoffs.**

- **Pro:** Neither app's main thread blocks on IPC.
- **Pro:** Natural fit for `viewModelScope.launch` and cancellation when the user taps Apply again.
- **Con:** More code than a synchronous AIDL method (callback stub, error paths, null response handling).
- **Con:** Late callbacks after cancellation are ignored — correct, but worth documenting (see `ui-app/README.md`).

---

## 6. Filter logic in the backend (not the UI)

**Context.** The brief states the backend serves data and applies
filters; the UI sends criteria and renders results.

**Decision.** `FilterEngine` in `:backend-app` applies all predicates.
The UI sends `FilterCriteria` and displays `ArticlesResponse`.

**Tradeoffs.**

- **Pro:** Single place to fix filter bugs; UI stays thin.
- **Pro:** Dataset never crosses the boundary unfiltered (smaller payloads when filters are selective).
- **Con:** Every new filter type needs a backend change *and* a contract field — unavoidable for server-side filtering.

---

## 7. Pluggable `FilterControl` + Hilt multibinding (UI)

**Context.** The brief requires that adding a new filter type should
not require a structural rewrite of the UI app.

**Decision.** Each filter is a `FilterControl` implementation bound
into a Hilt `@IntoSet`. `FilterPanel` iterates the set; `FilterDraft`
maps to `FilterCriteria` for the wire.

**Alternatives considered.**

| Alternative | Why not |
|---|---|
| Monolithic filter composable | Every new filter edits one giant file and the ViewModel. |
| Reflection / plugin APKs | Overkill for this exercise. |
| Filter UI defined in `:ipc-contract` | Contract module must stay Android-UI-free. |

**Tradeoffs.**

- **Pro:** Add a filter = new class + one `@Binds @IntoSet` line.
- **Pro:** `FilterPanel`, `NewsListScreen`, and `NewsListViewModel` stay unchanged.
- **Con:** Indirection — harder to see all filters at a glance without opening `FilterModule`.

---

## 8. Jetpack Compose + Material 3 (not XML Views)

**Context.** Single screen in `:ui-app`: list + filter bottom sheet.
`:backend-app` uses a minimal XML status screen instead — see
[`backend-app/README.md`](backend-app/README.md#launcher-ui-xml).

**Decision.** Compose + Material 3 in `:ui-app` (`TopAppBar`,
`ModalBottomSheet`, `FilterChip`, `LazyColumn`).

**Alternatives considered.**

| Alternative | Why not here |
|---|---|
| XML + RecyclerView + Fragments | More files and boilerplate for one list and one sheet. |
| Compose Multiplatform | No KMP requirement; adds complexity. |
| WebView / hybrid | Unnecessary for native list + image cards. |

**Tradeoffs.**

- **Pro:** Declarative UI; filter sheet state is local to composables.
- **Pro:** Less ceremony than Fragment transactions for a bottom sheet.
- **Con:** Compose compiler plugin + BOM versioning (Kotlin 2.x).
- **Con:** Instrumentation tests need Compose test APIs and idle synchronization.

---

## 9. Coil (not Glide or Picasso)

**Context.** Article cards load remote images over the network. Each
card must show `placeholderColor` until the bitmap arrives.

**Decision.** Coil 2.x with `coil-compose` and `AsyncImage`.

**Alternatives considered.**

| Library | Tradeoff |
|---|---|
| **Glide** | Very mature, large ecosystem. Compose integration is via `GlideImage` / community wrappers; heavier API surface for a simple list. |
| **Picasso** | Lightweight, familiar. No first-class Compose API; would use `AndroidView` or custom integration. |
| **Manual `ImageLoader` + `rememberAsyncImagePainter`** | Reinventing caching, cancellation, and lifecycle. |

**Tradeoffs.**

- **Pro:** `AsyncImage` is idiomatic Compose; minimal setup.
- **Pro:** Respects `placeholderColor` as a `Modifier.background` behind the image — simple and matches the brief.
- **Pro:** Coroutine-based; aligns with the rest of the stack.
- **Con:** Glide still wins in very large apps with complex transformation pipelines.
- **Con:** Requires `INTERNET` permission and network on device/emulator for real image URLs.

---

## 10. Hilt + KSP (not manual DI or KAPT)

**Context.** Both apps need singletons (`ArticleRepository`,
`ArticleServiceConnection`, `FilterControl` set) and test seams.

**Decision.** Hilt 2.59.x with KSP on AGP 9.

**Alternatives considered.**

| Alternative | Why not |
|---|---|
| Manual constructor injection | Fine for tiny apps; doesn't scale to multibinding and `@HiltViewModel`. |
| Koin | Lighter, but less compile-time validation; team already standardized on Hilt in backend. |
| KAPT | Slower builds; KSP is the forward path with Kotlin 2.x. |

**Tradeoffs.**

- **Pro:** `@TestInstallIn` makes swapping `ArticleClient` for fakes straightforward.
- **Pro:** `@IntoSet` for filter controls is built-in.
- **Con:** AGP 9 required Hilt upgrade and `android.disallowKotlinSourceSets=false` workaround in `gradle.properties`.
- **Con:** More generated code and annotation processors than a hand-wired graph.

---

## 11. Bundled JSON in assets (not Room / remote API)

**Context.** The exercise supplies a fixed `articles.json` file; no
network fetch of the dataset, no user accounts.

**Decision.** `backend-app/src/main/assets/articles.json`, parsed once
by `ArticleRepository` (lazy, thread-safe).

**Tradeoffs.**

- **Pro:** Matches the brief exactly; no backend server to run.
- **Pro:** Deterministic tests.
- **Con:** No live updates without shipping a new backend APK.
- **Con:** Entire dataset loaded into memory — acceptable at exercise scale, not at millions of rows.

**When you'd choose differently.** Production news apps typically use
a remote API + local cache (Room). The IPC layer would stay the same;
only the backend data source would change.

---

## 12. Explicitly out of scope

These were intentionally not built (per the brief):

| Feature | Reason deferred |
|---|---|
| Filter persistence | Brief: no per-user preferences. |
| Pagination | Brief: full filtered list in one response. |
| Article detail screen | Brief: list only. |
| Login / auth | Brief: no accounts. |

Adding any of these should not require changing the core IPC choice;
extend `FilterCriteria`, add new AIDL methods, or add UI routes in
`:ui-app` only.

---

## Summary

| Layer | Choice | Main reason |
|---|---|---|
| Inter-app communication | AIDL bound Service | Typed RPC with rich Parcelables; filter logic stays server-side |
| Security | Signature permission | Only same-signed UI can bind |
| Contract | `:ipc-contract` | Shared types without UI → backend compile dependency |
| UI toolkit | Compose + Material 3 (`:ui-app`); XML status screen (`:backend-app`) | Compose for real UI; Views for a one-screen smoke test |
| Images | Coil | Native Compose support, simple placeholder story |
| DI | Hilt + KSP | Multibinding, ViewModels, test fakes |
| Data | Bundled JSON | Exercise requirement |

For operational details (install order, test commands, class-level
maps), start at [`README.md`](README.md).
