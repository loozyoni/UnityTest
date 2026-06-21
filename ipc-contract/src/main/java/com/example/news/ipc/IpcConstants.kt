package com.example.news.ipc

/**
 * Identifiers shared by the backend and any caller (e.g. the UI app) for
 * locating and binding to the article service.
 *
 * These are part of the public contract; changing any of them is a breaking
 * change to the IPC surface.
 */
object IpcConstants {

    /** applicationId of the backend APK. */
    const val BACKEND_PACKAGE: String = "com.example.news.backend"

    /** Fully-qualified class name of the bound [android.app.Service]. */
    const val SERVICE_CLASS_NAME: String = "com.example.news.backend.ipc.ArticleService"

    /** Action name on the bind intent. Callers build an explicit intent: */
    const val BIND_ARTICLE_SERVICE_ACTION: String =
        "com.example.news.ipc.action.BIND_ARTICLE_SERVICE"

    /**
     * Custom signature-level permission required to bind to the service.
     * Callers must declare `<uses-permission>` for this and be signed with
     * the same certificate as the backend APK.
     */
    const val PERMISSION_READ_ARTICLES: String =
        "com.example.news.permission.READ_ARTICLES"

    /**
     * Current contract version. Bumped when a backwards-incompatible change
     * is made to any AIDL signature or Parcelable wire format. Callers can
     * call [IArticleService.getApiVersion] to negotiate.
     */
    const val API_VERSION: Int = 1
}
