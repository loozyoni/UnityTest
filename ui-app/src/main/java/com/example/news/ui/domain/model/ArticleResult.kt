package com.example.news.ui.domain.model

import com.example.news.ipc.Article

/**
 * Outcome of [com.example.news.ui.domain.repository.ArticleRepository.getArticles].
 *
 * Modeled as a sealed hierarchy rather than a `try`/`catch` exception
 * tunnel because every failure mode the presentation layer cares about
 * is anticipated: the backend maps internal exceptions to a stable
 * [com.example.news.ipc.ErrorCode], and bind / connection failures map
 * to a small, finite set of UI-facing categories.
 */
sealed class ArticleResult {

    data class Success(
        val articles: List<Article>,
        val totalCount: Int,
    ) : ArticleResult()

    /**
     * @param code one of the values in [com.example.news.ipc.ErrorCode],
     *             or [CODE_SERVICE_UNAVAILABLE] when the bind itself
     *             never produced a working stub.
     */
    data class Error(
        val code: Int,
        val message: String?,
    ) : ArticleResult()

    companion object {
        /**
         * Returned when the binder connection never produced a usable
         * service. Outside the [com.example.news.ipc.ErrorCode] numeric
         * range so existing backend codes are preserved.
         */
        const val CODE_SERVICE_UNAVAILABLE: Int = 1000
    }
}
