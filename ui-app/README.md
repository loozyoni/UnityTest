# UI App (`:ui-app`)

The presentation half of the two-app exercise. It owns no filter logic
and no JSON parsing — it renders what the backend returns over AIDL,
organized as **data / domain / presentation**.

* `applicationId = com.example.news.ui`
* Depends on `:ipc-contract` only (not on `:backend-app`).
* Compose + Material 3, Hilt + KSP, Coil, Kotlin Coroutines.

## Module layout

```
ui-app/src/main/java/com/example/news/ui
  MainActivity.kt
  NewsUiApplication.kt         - @HiltAndroidApp

  domain/
    model/
      ArticleResult            - sealed Success / Error
    repository/
      ArticleRepository        - domain contract

  data/
    ipc/
      ArticleServiceConnection - bindService wrapper, lazy + rebindable
      ServiceUnavailableException
    repository/
      ArticleClientRepository  - ArticleRepository impl (AIDL + coroutines)

  presentation/
    news/
      UiState, UiError
      NewsListViewModel        - @HiltViewModel, single-flight requests
      NewsListScreen           - Scaffold + LazyColumn + ModalBottomSheet
      ArticleCard              - Coil AsyncImage + placeholder color
    filters/
      FilterDraft              - in-progress selection (UI -> wire mapper)
      FilterControl            - interface
      TitleQueryFilterControl
      RatingFilterControl
      FilterPanel

  di/
    DataModule                 - ArticleServiceConnection, ArticleRepository
    FilterModule               - @IntoSet bindings of FilterControls
```

### Layer rules

| Layer | Depends on | Contains |
|---|---|---|
| **presentation** | domain | Compose UI, ViewModels, `FilterDraft` |
| **domain** | `:ipc-contract` wire types only | `ArticleRepository`, `ArticleResult` |
| **data** | domain + Android IPC | `ArticleClientRepository`, binder connection |

Presentation never imports `data.*` directly; it injects
`ArticleRepository` from the domain layer.

## Security: signature-level permission

The backend declares
`<permission android:name="com.example.news.permission.READ_ARTICLES"
android:protectionLevel="signature" />` and requires it on its
`ArticleService`. This UI app declares the matching `<uses-permission>`
in its manifest.

The platform grants the permission **only** when both APKs are signed
with the same certificate. If they are not, `bindService` either
returns `false` or the platform calls `onNullBinding`; either way the
client surfaces a `ServiceUnavailable` UI error rather than crashing.

`<queries>` declares the backend package so Android 11+ package
visibility lets us resolve the explicit `ComponentName`.

## Adding a new filter type

1. Add a field to [`FilterCriteria`](../ipc-contract/src/main/java/com/example/news/ipc/FilterCriteria.kt)
   and update the backend `FilterEngine`.
2. Add a field to [`FilterDraft`](src/main/java/com/example/news/ui/presentation/filters/FilterDraft.kt)
   and update `toCriteria`.
3. Implement a new [`FilterControl`](src/main/java/com/example/news/ui/presentation/filters/FilterControl.kt).
4. Bind it in [`FilterModule`](src/main/java/com/example/news/ui/di/FilterModule.kt)
   with `@Binds @IntoSet`.

`FilterPanel`, `NewsListViewModel`, and `NewsListScreen` stay unchanged.

## Threading contract

* `ArticleServiceConnection.acquire()` triggers `bindService` on first
  use; hard failures throw `ServiceUnavailableException`.
* `ArticleClientRepository.getArticles(...)` bridges AIDL callbacks to
  a suspending `ArticleResult`.
* `NewsListViewModel.apply(draft)` cancels any in-flight job before
  starting a new one.

## Swapping the repository for a fake (tests)

**Unit tests** inject a fake [ArticleRepository] directly into
[NewsListViewModel](src/test/java/com/example/news/ui/presentation/news/NewsListViewModelTest.kt).

**Instrumentation tests** use `createAndroidComposeRule<ComponentActivity>()`
and pass a [FakeArticleRepository](src/androidTest/java/com/example/news/ui/FakeArticleRepository.kt)
into [NewsListScreen](src/main/java/com/example/news/ui/presentation/news/NewsListScreen.kt)
(no Hilt test APK). See
[NewsListScreenTest](src/androidTest/java/com/example/news/ui/NewsListScreenTest.kt).

## Out of scope

Login, filter persistence, pagination, and article detail screen — per
the brief.
